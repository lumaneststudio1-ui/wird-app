package com.alisalah.wird.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.alisalah.wird.widget.WirdAppWidgetProvider

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            ReminderScheduler.rescheduleAllFromPrefs(applicationContext)
            WirdAppWidgetProvider.requestUpdateAll(applicationContext)
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}
