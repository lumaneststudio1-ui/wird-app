package com.alisalah.wird.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.alisalah.wird.MainActivity
import com.alisalah.wird.R
import com.alisalah.wird.data.local.WirdDatabase
import com.alisalah.wird.data.local.WirdPreferences
import com.alisalah.wird.reminders.ReminderConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class WirdAppWidgetProvider : AppWidgetProvider() {

    private data class WidgetQuote(val text: String, val source: String, val categoryId: String)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context.applicationContext, appWidgetManager, appWidgetIds, advance = false)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_DHIKR) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, WirdAppWidgetProvider::class.java))
                    updateWidgets(context.applicationContext, mgr, ids, advance = true)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        advance: Boolean
    ) {
        if (ids.isEmpty()) return
        val prefs = WirdPreferences(context)
        val settings = prefs.getSnapshot()
        val index = if (advance) {
            val next = (settings.widgetIndex + 1) % QUOTES.size
            prefs.update { it.copy(widgetIndex = next) }
            next
        } else {
            settings.widgetIndex % QUOTES.size
        }
        val quote = QUOTES[index]

        val dao = WirdDatabase.getInstance(context).wirdDao()
        val todayKey = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val tasks = dao.observeEnabledDailyTasks().first()
        val logs = dao.observeTaskLogsForDate(todayKey).first()
        val doneCount = logs.count { it.completed }
        val pct = if (tasks.isEmpty()) 0 else ((doneCount * 100) / tasks.size).coerceIn(0, 100)

        for (widgetId in ids) {
            val views = RemoteViews(context.packageName, R.layout.wird_widget_layout)
            views.setTextViewText(R.id.widget_dhikr_text, quote.text)
            views.setTextViewText(R.id.widget_dhikr_source, quote.source)
            views.setTextViewText(R.id.widget_progress_chip, "وردي اليوم: $pct٪")

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(ReminderConstants.EXTRA_TARGET_CATEGORY, quote.categoryId)
                putExtra(ReminderConstants.EXTRA_TARGET_TAB, "adhkar")
            }
            val openPi = PendingIntent.getActivity(
                context,
                3001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            val nextIntent = Intent(context, WirdAppWidgetProvider::class.java).apply {
                action = ACTION_NEXT_DHIKR
            }
            val nextPi = PendingIntent.getBroadcast(
                context,
                3002,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_next_btn, nextPi)

            manager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_NEXT_DHIKR = "com.alisalah.wird.WIDGET_NEXT_DHIKR"

        private val QUOTES = listOf(
            WidgetQuote(
                "﴿ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ ﴾",
                "سورة الرعد: ٢٨",
                "morning"
            ),
            WidgetQuote(
                "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                "متفق عليه: البخاري (6406) ومسلم (2694)",
                "morning"
            ),
            WidgetQuote(
                "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَىٰ نَفْسِي طَرْفَةَ عَيْنٍ",
                "رواه النسائي والحاكم وحسنه الألباني",
                "morning"
            ),
            WidgetQuote(
                "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
                "رواه أبو داود والترمذي وصححه الألباني — ٣ مرات",
                "evening"
            ),
            WidgetQuote(
                "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
                "متفق عليه: البخاري (3293) ومسلم (2691)",
                "evening"
            ),
            WidgetQuote(
                "اللَّهُمَّ أَعِنِّي عَلَىٰ ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ",
                "رواه أبو داود (1522) والنسائي وصححه الألباني",
                "prayer"
            ),
            WidgetQuote(
                "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا",
                "رواه أبو داود (5072) وأحمد — ٣ مرات",
                "morning"
            )
        )

        fun requestUpdateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, WirdAppWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, WirdAppWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
