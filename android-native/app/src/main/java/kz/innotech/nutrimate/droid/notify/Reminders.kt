package kz.innotech.nutrimate.droid.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import kz.innotech.nutrimate.droid.MainActivity
import kz.innotech.nutrimate.droid.R
import kz.innotech.nutrimate.droid.data.AppData
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.NotifyKind
import kz.innotech.nutrimate.droid.data.PlannedNotification
import kz.innotech.nutrimate.droid.data.ReminderGateway
import kz.innotech.nutrimate.droid.data.Repository
import kz.innotech.nutrimate.droid.data.SmartNotify
import kz.innotech.nutrimate.droid.data.now
import kz.innotech.nutrimate.droid.l10n.AppCurrency
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Локальные уведомления без сервера (Reminders.swift): расчёт — в SmartNotify, здесь только WorkManager,
 * каналы и кнопки «Готовить / Через час / Не сегодня / В список». Вызывать с главного потока.
 */
object Reminders {
    const val EXTRA_ID = "nutrimate.notify.id"
    const val EXTRA_RECIPE = "nutrimate.notify.recipe"

    const val ACTION_LATER = "kz.innotech.nutrimate.droid.NOTIFY_LATER"
    const val ACTION_SKIP = "kz.innotech.nutrimate.droid.NOTIFY_SKIP"
    const val ACTION_TO_LIST = "kz.innotech.nutrimate.droid.NOTIFY_TO_LIST"

    private const val TAG_SMART = "nutrimate.smart"
    private const val TAG_LATER = "nutrimate.later"
    private const val REFRESH_WORK = "nutrimate.refresh"
    private const val PREFS = "nutrimate-notify"
    private const val SCHEDULED = "scheduled"
    private const val DELIVERED_DAY = "deliveredDay"
    private const val DELIVERED_COUNT = "deliveredCount"

    /** Открытое приложение: изменения из уведомлений идут через него, иначе его сохранение их затрёт. */
    var live: AppStore? = null

    fun dataFile(c: Context): File = File(c.filesDir, "nutrimate.json")

    /** Текущие данные: из открытого приложения или из файла (тогда выставляем язык и валюту). */
    fun current(c: Context): AppData = live?.data ?: Repository(dataFile(c)).load().also {
        AppLang.current = it.language
        AppCurrency.current = it.effectiveCurrency
    }

    private fun channelId(kind: NotifyKind) = "smart-" + kind.name.lowercase()

    /** Отдельный канал на каждый вид; названия — на языке приложения, поэтому обновляются при каждом планировании. */
    private fun createChannels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        for (kind in NotifyKind.entries) {
            val (name, about) = when (kind) {
                NotifyKind.EXPIRING -> L("Food about to expire") to L("The evening before and in the morning")
                NotifyKind.MEAL -> L("Meal ideas") to L("Breakfast, lunch and dinner from what you have")
                NotifyKind.SHOPPING -> L("Time to restock") to L("Things you usually buy that ran out")
                NotifyKind.WEEKLY -> L("Weekly result") to L("Sunday: how much food and money you saved")
            }
            val importance = if (kind == NotifyKind.EXPIRING || kind == NotifyKind.MEAL) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
            nm.createNotificationChannel(NotificationChannel(channelId(kind), name, importance).apply { description = about })
        }
    }

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun scheduled(c: Context): Map<String, Long> = prefs(c).getStringSet(SCHEDULED, null).orEmpty().mapNotNull { s ->
        val fire = s.substringAfterLast('|').toLongOrNull() ?: return@mapNotNull null
        s.substringBeforeLast('|') to fire
    }.toMap()

    private fun request(n: PlannedNotification, tag: String, later: Boolean): OneTimeWorkRequest {
        val input = Data.Builder()
            .putString("id", n.id).putString("day", n.day).putLong("fire", n.fire).putString("kind", n.kind.name)
            .putString("title", n.title).putString("body", n.body).putString("recipe", n.recipe)
            .putString("shopping", n.shopping.joinToString("\n")).putBoolean("later", later)
            .build()
        return OneTimeWorkRequest.Builder(NotifyWorker::class.java)
            .setInitialDelay((n.fire - now()).coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setInputData(input).addTag(tag).build()
    }

    fun read(d: Data): PlannedNotification? {
        val id = d.getString("id") ?: return null
        val kind = NotifyKind.entries.firstOrNull { it.name == d.getString("kind") } ?: return null
        return PlannedNotification(
            id, d.getString("day").orEmpty(), d.getLong("fire", 0L), kind, d.getString("title").orEmpty(), d.getString("body").orEmpty(),
            d.getString("recipe"), d.getString("shopping").orEmpty().split("\n").filter { it.isNotEmpty() },
        )
    }

    /** Планирует заново; отложенные «через час» не трогаем. */
    fun reschedule(c: Context, data: AppData): List<PlannedNotification> {
        if (!data.notifications) return emptyList()
        createChannels(c)
        val t = now()
        val plan = SmartNotify.plan(data, t)
        val old = scheduled(c)
        val wm = WorkManager.getInstance(c)
        for (id in SmartNotify.outdated(old, plan.map { it.id }.toSet(), t)) wm.cancelUniqueWork(id)
        for (n in plan) wm.enqueueUniqueWork(n.id, ExistingWorkPolicy.REPLACE, request(n, TAG_SMART, false))
        prefs(c).edit().putStringSet(SCHEDULED, SmartNotify.scheduledAfter(old, plan, t).map { "${it.key}|${it.value}" }.toSet()).apply()
        // раз в 8 часов пересчитываем и без открытия приложения
        val refresh = PeriodicWorkRequest.Builder(RefreshWorker::class.java, 8, TimeUnit.HOURS).setInitialDelay(8, TimeUnit.HOURS).build()
        wm.enqueueUniquePeriodicWork(REFRESH_WORK, ExistingPeriodicWorkPolicy.KEEP, refresh)
        return plan
    }

    fun clear(c: Context) {
        val wm = WorkManager.getInstance(c)
        wm.cancelAllWorkByTag(TAG_SMART)
        wm.cancelAllWorkByTag(TAG_LATER)
        wm.cancelUniqueWork(REFRESH_WORK)
        prefs(c).edit().remove(SCHEDULED).apply()
    }

    fun later(c: Context, n: PlannedNotification) {
        val at = now() + 3_600_000L
        val copy = n.copy(day = SmartNotify.dayKey(at), fire = at)
        WorkManager.getInstance(c).enqueueUniqueWork("$TAG_LATER.${n.id}", ExistingWorkPolicy.REPLACE, request(copy, TAG_LATER, true))
    }

    fun dismiss(c: Context, id: String) = NotificationManagerCompat.from(c).cancel(id.hashCode())

    private fun allowed(c: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(c).areNotificationsEnabled()

    /** Показать запланированное, если оно всё ещё уместно (тихие часы, «не сегодня», не больше трёх в день). */
    fun deliver(c: Context, n: PlannedNotification, later: Boolean) {
        val data = current(c)
        val t = now()
        val today = SmartNotify.dayKey(t)
        val p = prefs(c)
        val count = if (p.getString(DELIVERED_DAY, null) == today) p.getInt(DELIVERED_COUNT, 0) else 0
        if (!allowed(c) || !SmartNotify.mayDeliver(data, n.kind, n.fire, count, later, t)) return
        createChannels(c)
        show(c, n)
        if (!later) p.edit().putString(DELIVERED_DAY, today).putInt(DELIVERED_COUNT, count + 1).apply()
    }

    private fun open(c: Context, n: PlannedNotification, action: String): PendingIntent {
        val i = Intent(c, MainActivity::class.java)
            .setData(Uri.parse("nutrimate://notify/${n.id}/$action"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_ID, n.id).putExtra(EXTRA_RECIPE, n.recipe)
        return PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun send(c: Context, n: PlannedNotification, action: String): PendingIntent {
        val i = Intent(c, NotifyActionReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("nutrimate://notify/${n.id}"))
            .putExtra(EXTRA_ID, n.id).putExtra(EXTRA_RECIPE, n.recipe)
            .putExtra("kind", n.kind.name).putExtra("title", n.title).putExtra("body", n.body)
            .putExtra("shopping", n.shopping.toTypedArray())
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun show(c: Context, n: PlannedNotification) {
        val b = NotificationCompat.Builder(c, channelId(n.kind))
            .setSmallIcon(R.drawable.ic_stat_bell)
            .setColor(0xFF6A041C.toInt())
            .setContentTitle(n.title)
            .setContentText(n.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(n.body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open(c, n, "open"))
        if (n.recipe != null) b.addAction(0, L("Cook"), open(c, n, "cook"))
        else if (n.shopping.isNotEmpty()) b.addAction(0, L("To the list"), send(c, n, ACTION_TO_LIST))
        b.addAction(0, L("In an hour"), send(c, n, ACTION_LATER))
        b.addAction(0, L("Not today"), send(c, n, ACTION_SKIP))
        try {
            NotificationManagerCompat.from(c).notify(n.id.hashCode(), b.build())
        } catch (e: SecurityException) {
            // разрешение отозвали между проверкой и показом
        }
    }
}

/** Планировщик для открытого приложения. */
class AndroidReminders(private val context: Context) : ReminderGateway {
    override fun reschedule(data: AppData) = Reminders.reschedule(context, data)
    override fun clear() = Reminders.clear(context)
}
