package com.alisalah.wird.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alisalah.wird.widget.WirdAppWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.rescheduleAllFromPrefs(context.applicationContext)
                ReminderScheduler.ensureDailyRescheduleWork(context.applicationContext)
                WirdAppWidgetProvider.requestUpdateAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
