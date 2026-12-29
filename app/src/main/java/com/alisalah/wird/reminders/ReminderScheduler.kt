package com.alisalah.wird.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.alisalah.wird.data.local.WirdPreferences
import com.alisalah.wird.data.local.WirdSettings
import com.alisalah.wird.data.model.PrayerName
import com.alisalah.wird.prayer.PrayerTimeCalculator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object ReminderConstants {
    const val CHANNEL_ADHKAR = "wird_adhkar_channel"
    const val CHANNEL_SALAWAT = "wird_salawat_channel"
    const val CHANNEL_PRAYER = "wird_prayer_channel"

    const val EXTRA_KIND = "extra_kind"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_TARGET_CATEGORY = "extra_target_category"
    const val EXTRA_TARGET_TAB = "extra_target_tab"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    const val REQ_MORNING = 2001
    const val REQ_EVENING = 2002
    const val REQ_SLEEP = 2003
    const val REQ_SALAWAT = 2004
    const val REQ_FAJR = 2101
    const val REQ_DHUHR = 2102
    const val REQ_ASR = 2103
    const val REQ_MAGHRIB = 2104
    const val REQ_ISHA = 2105
}

object ReminderScheduler {

    fun ensureNotificationChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val adhkarChannel = NotificationChannel(
            ReminderConstants.CHANNEL_ADHKAR,
            "تذكير الأذكار اليومية",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تنبيهات أذكار الصباح والمساء والنوم"
        }

        val salawatChannel = NotificationChannel(
            ReminderConstants.CHANNEL_SALAWAT,
            "الصلاة على النبي ﷺ",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تذكير يومي لطيف بالصلاة على النبي ﷺ"
        }

        val prayerChannel = NotificationChannel(
            ReminderConstants.CHANNEL_PRAYER,
            "مواقيت الصلاة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيهات دخول أوقات الصلوات الخمس"
        }

        nm.createNotificationChannels(listOf(adhkarChannel, salawatChannel, prayerChannel))
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun ensureDailyRescheduleWork(context: Context) {
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "wird_daily_reminder_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun rescheduleAllFromPrefs(context: Context) {
        val settings = WirdPreferences(context).getSnapshot()
        rescheduleAll(context, settings)
    }

    fun rescheduleAll(context: Context, s: WirdSettings) {
        ensureNotificationChannels(context)

        // 1. Adhkar & Salawat reminders
        scheduleOrCancelDaily(
            context = context,
            enabled = s.morningReminderEnabled,
            requestCode = ReminderConstants.REQ_MORNING,
            hour = s.morningHour,
            minute = s.morningMinute,
            channel = ReminderConstants.CHANNEL_ADHKAR,
            title = "أذكار الصباح",
            body = "ابدأ يومك بذكر الله وطمأنينة القلب — ضغطة واحدة لفتح ورد الصباح.",
            targetCategory = "morning",
            targetTab = "adhkar"
        )

        scheduleOrCancelDaily(
            context = context,
            enabled = s.eveningReminderEnabled,
            requestCode = ReminderConstants.REQ_EVENING,
            hour = s.eveningHour,
            minute = s.eveningMinute,
            channel = ReminderConstants.CHANNEL_ADHKAR,
            title = "أذكار المساء",
            body = "وقت السكينة وحفظ المساء — افتح ورد المساء الآن.",
            targetCategory = "evening",
            targetTab = "adhkar"
        )

        scheduleOrCancelDaily(
            context = context,
            enabled = s.sleepReminderEnabled,
            requestCode = ReminderConstants.REQ_SLEEP,
            hour = s.sleepHour,
            minute = s.sleepMinute,
            channel = ReminderConstants.CHANNEL_ADHKAR,
            title = "أذكار النوم",
            body = "اختم يومك بآية الكرسي والمعوذات وأذكار النوم.",
            targetCategory = "sleep",
            targetTab = "adhkar"
        )

        scheduleOrCancelDaily(
            context = context,
            enabled = s.salawatReminderEnabled,
            requestCode = ReminderConstants.REQ_SALAWAT,
            hour = s.salawatHour,
            minute = s.salawatMinute,
            channel = ReminderConstants.CHANNEL_SALAWAT,
            title = "صلِّ على النبي ﷺ",
            body = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ — مَن صلَّى عليَّ صلاةً صلَّى الله عليه بها عشراً.",
            targetCategory = null,
            targetTab = "tasbih"
        )

        // 2. Prayer Time Alerts (calculated offline for today/tomorrow)
        val today = LocalDate.now()
        val timesToday = PrayerTimeCalculator.calculateForZone(
            date = today,
            latitude = s.latitude,
            longitude = s.longitude,
            method = s.calculationMethod,
            asrMadhab = s.asrMadhab
        )
        val timesTomorrow = PrayerTimeCalculator.calculateForZone(
            date = today.plusDays(1),
            latitude = s.latitude,
            longitude = s.longitude,
            method = s.calculationMethod,
            asrMadhab = s.asrMadhab
        )

        val prayerConfigs = listOf(
            Triple(PrayerName.FAJR, ReminderConstants.REQ_FAJR, s.fajrAlertEnabled),
            Triple(PrayerName.DHUHR, ReminderConstants.REQ_DHUHR, s.dhuhrAlertEnabled),
            Triple(PrayerName.ASR, ReminderConstants.REQ_ASR, s.asrAlertEnabled),
            Triple(PrayerName.MAGHRIB, ReminderConstants.REQ_MAGHRIB, s.maghribAlertEnabled),
            Triple(PrayerName.ISHA, ReminderConstants.REQ_ISHA, s.ishaAlertEnabled)
        )

        val nowMin = LocalTime.now().hour * 60 + LocalTime.now().minute
        for ((prayer, reqCode, enabled) in prayerConfigs) {
            val todayMin = timesToday.minutesFor(prayer)
            val triggerDateTime = if (todayMin > nowMin) {
                LocalDateTime.of(today, LocalTime.of(todayMin / 60, todayMin % 60))
            } else {
                val tMin = timesTomorrow.minutesFor(prayer)
                LocalDateTime.of(today.plusDays(1), LocalTime.of(tMin / 60, tMin % 60))
            }
            scheduleOrCancelAt(
                context = context,
                enabled = enabled,
                requestCode = reqCode,
                triggerAtMillis = triggerDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                channel = ReminderConstants.CHANNEL_PRAYER,
                title = "حان وقت صلاة ${prayer.arabicName}",
                body = "تذكير بوقت صلاة ${prayer.arabicName} حسب توقيت ${s.cityName}.",
                targetCategory = null,
                targetTab = "prayer"
            )
        }
    }

    private fun scheduleOrCancelDaily(
        context: Context,
        enabled: Boolean,
        requestCode: Int,
        hour: Int,
        minute: Int,
        channel: String,
        title: String,
        body: String,
        targetCategory: String?,
        targetTab: String
    ) {
        val now = LocalDateTime.now()
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val millis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        scheduleOrCancelAt(context, enabled, requestCode, millis, channel, title, body, targetCategory, targetTab)
    }

    private fun scheduleOrCancelAt(
        context: Context,
        enabled: Boolean,
        requestCode: Int,
        triggerAtMillis: Long,
        channel: String,
        title: String,
        body: String,
        targetCategory: String?,
        targetTab: String
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderConstants.EXTRA_KIND, channel)
            putExtra(ReminderConstants.EXTRA_TITLE, title)
            putExtra(ReminderConstants.EXTRA_BODY, body)
            putExtra(ReminderConstants.EXTRA_TARGET_CATEGORY, targetCategory)
            putExtra(ReminderConstants.EXTRA_TARGET_TAB, targetTab)
            putExtra(ReminderConstants.EXTRA_NOTIF_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            am.cancel(pendingIntent)
            return
        }

        try {
            if (canScheduleExactAlarms(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }
}
