package kz.innotech.nutrimate.droid.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Пришло время одного запланированного уведомления. Работает на главном потоке — вместе с AppStore. */
class NotifyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.Main) {
        Reminders.read(inputData)?.let { Reminders.deliver(applicationContext, it, inputData.getBoolean("later", false)) }
        Result.success()
    }
}

/** Фоновое обновление (аналог BGAppRefresh): пересчитать план, чтобы уведомления не устаревали. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.Main) {
        val store = Reminders.live
        if (store != null) store.refreshReminders()
        else Reminders.reschedule(applicationContext, Reminders.current(applicationContext))
        Result.success()
    }
}
