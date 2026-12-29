package com.alisalah.wird.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.alisalah.wird.MainActivity
import com.alisalah.wird.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureNotificationChannels(context)

        val channel = intent.getStringExtra(ReminderConstants.EXTRA_KIND)
            ?: ReminderConstants.CHANNEL_ADHKAR
        val title = intent.getStringExtra(ReminderConstants.EXTRA_TITLE) ?: "وِرد"
        val body = intent.getStringExtra(ReminderConstants.EXTRA_BODY) ?: "ألا بذكر الله تطمئن القلوب"
        val targetCategory = intent.getStringExtra(ReminderConstants.EXTRA_TARGET_CATEGORY)
        val targetTab = intent.getStringExtra(ReminderConstants.EXTRA_TARGET_TAB) ?: "home"
        val notifId = intent.getIntExtra(ReminderConstants.EXTRA_NOTIF_ID, 2001)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReminderConstants.EXTRA_TARGET_CATEGORY, targetCategory)
            putExtra(ReminderConstants.EXTRA_TARGET_TAB, targetTab)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (canNotify) {
            val notification = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_wird_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(contentPendingIntent)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.rescheduleAllFromPrefs(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
