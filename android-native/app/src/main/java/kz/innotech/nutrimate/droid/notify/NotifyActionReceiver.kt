package kz.innotech.nutrimate.droid.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kz.innotech.nutrimate.droid.data.AppData
import kz.innotech.nutrimate.droid.data.NotifyKind
import kz.innotech.nutrimate.droid.data.PlannedNotification
import kz.innotech.nutrimate.droid.data.Repository
import kz.innotech.nutrimate.droid.data.SmartNotify
import kz.innotech.nutrimate.droid.data.now

/** Кнопки уведомления, которые не открывают приложение: «Через час», «Не сегодня», «В список». */
class NotifyActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = context.applicationContext
        val id = intent.getStringExtra(Reminders.EXTRA_ID) ?: return
        Reminders.dismiss(c, id)
        when (intent.action) {
            Reminders.ACTION_LATER -> {
                val kind = NotifyKind.entries.firstOrNull { it.name == intent.getStringExtra("kind") } ?: return
                val t = now()
                Reminders.later(
                    c,
                    PlannedNotification(
                        id, SmartNotify.dayKey(t), t, kind, intent.getStringExtra("title").orEmpty(), intent.getStringExtra("body").orEmpty(),
                        intent.getStringExtra(Reminders.EXTRA_RECIPE), intent.getStringArrayExtra("shopping")?.toList().orEmpty(),
                    ),
                )
            }
            Reminders.ACTION_SKIP -> {
                val store = Reminders.live
                if (store != null) store.skipNotificationsToday()
                else change(c) { it.copy(notifySkipDay = SmartNotify.dayKey(now())) }
            }
            Reminders.ACTION_TO_LIST -> {
                val names = intent.getStringArrayExtra("shopping")?.toList().orEmpty()
                val store = Reminders.live
                if (store != null) {
                    store.addShopping(names)
                    store.saveNow()
                } else change(c) { d -> d.copy(shopping = d.shopping + names.filter { it !in d.shopping }.distinct()) }
            }
        }
    }

    /** Приложение не открыто: меняем сохранённый файл и перепланируем. */
    private fun change(c: Context, block: (AppData) -> AppData) {
        val file = Reminders.dataFile(c)
        if (!file.exists()) return
        val data = block(Reminders.current(c))
        Repository(file).save(data)
        Reminders.reschedule(c, data)
    }
}
