package kz.innotech.nutrimate.droid.ui.recipes

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/** Локальное уведомление таймера готовки — сработает и при выключенном экране. */
object CookAlarm {
    private const val CHANNEL = "cook-timer"
    private const val ACTION = "kz.innotech.nutrimate.droid.COOK_TIMER"

    private fun intent(c: Context, key: String) = Intent(c, CookTimerReceiver::class.java).setAction("$ACTION.$key")

    fun schedule(c: Context, key: String, atMillis: Long, title: String, body: String, channelName: String) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val i = intent(c, key).putExtra("title", title).putExtra("body", body).putExtra("channel", channelName)
        val pi = PendingIntent.getBroadcast(c, key.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        runCatching {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    fun cancel(c: Context, key: String) {
        val pi = PendingIntent.getBroadcast(c, key.hashCode(), intent(c, key), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) ?: return
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi)
        pi.cancel()
    }

    internal fun show(c: Context, id: Int, title: String, body: String, channelName: String) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, channelName, NotificationManager.IMPORTANCE_HIGH))
        val open = c.packageManager.getLaunchIntentForPackage(c.packageName)
        val n = Notification.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title).setContentText(body)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(open?.let { PendingIntent.getActivity(c, 0, it, PendingIntent.FLAG_IMMUTABLE) })
            .build()
        nm.notify(id, n)
    }
}

class CookTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        CookAlarm.show(
            context, intent.action.hashCode(),
            intent.getStringExtra("title") ?: return, intent.getStringExtra("body").orEmpty(), intent.getStringExtra("channel") ?: "Timer",
        )
    }
}
