package com.alisalah.wird.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.alisalah.wird.data.model.AsrMadhab
import com.alisalah.wird.data.model.CalculationMethod
import com.alisalah.wird.data.model.ReciterOption
import com.alisalah.wird.data.model.WirdPalette
import com.alisalah.wird.data.model.WirdThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.wirdDataStore: DataStore<Preferences> by preferencesDataStore(name = "wird_prefs")

data class WirdSettings(
    val palette: WirdPalette = WirdPalette.SAKINA,
    val themeMode: WirdThemeMode = WirdThemeMode.SYSTEM,
    val fontScale: Float = 1.0f,
    val hapticEnabled: Boolean = true,
    val autoAdvanceDhikr: Boolean = true,
    val showScholarlyNotes: Boolean = true,
    val readerListMode: Boolean = false,
    val tasbihDailyGoal: Int = 100,
    val reciter: ReciterOption = ReciterOption.ALAFASY,
    val ttsSpeed: Float = 0.90f,
    // Auto-resume
    val lastCategoryId: String = "morning",
    val lastDhikrId: String = "morning_01",
    val lastDhikrIndex: Int = 0,
    val lastQuranSectionId: String = "kursi",
    // Reminders
    val morningReminderEnabled: Boolean = true,
    val morningHour: Int = 6,
    val morningMinute: Int = 0,
    val eveningReminderEnabled: Boolean = true,
    val eveningHour: Int = 16,
    val eveningMinute: Int = 30,
    val sleepReminderEnabled: Boolean = true,
    val sleepHour: Int = 22,
    val sleepMinute: Int = 0,
    val salawatReminderEnabled: Boolean = true,
    val salawatHour: Int = 11,
    val salawatMinute: Int = 0,
    // Prayer times & alerts
    val cityName: String = "مكة المكرمة",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val calculationMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA,
    val asrMadhab: AsrMadhab = AsrMadhab.SHAFI,
    val fajrAlertEnabled: Boolean = true,
    val dhuhrAlertEnabled: Boolean = true,
    val asrAlertEnabled: Boolean = true,
    val maghribAlertEnabled: Boolean = true,
    val ishaAlertEnabled: Boolean = true,
    val widgetIndex: Int = 0
)

class WirdPreferences(private val context: Context) {

    private object Keys {
        val PALETTE = stringPreferencesKey("palette")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HAPTIC = booleanPreferencesKey("haptic_enabled")
        val AUTO_ADVANCE = booleanPreferencesKey("auto_advance")
        val SHOW_NOTES = booleanPreferencesKey("show_notes")
        val READER_LIST_MODE = booleanPreferencesKey("reader_list_mode")
        val TASBIH_GOAL = intPreferencesKey("tasbih_daily_goal")
        val RECITER = stringPreferencesKey("reciter")
        val TTS_SPEED = floatPreferencesKey("tts_speed")

        val LAST_CATEGORY = stringPreferencesKey("last_category_id")
        val LAST_DHIKR = stringPreferencesKey("last_dhikr_id")
        val LAST_INDEX = intPreferencesKey("last_dhikr_index")
        val LAST_QURAN = stringPreferencesKey("last_quran_section")

        val MORNING_EN = booleanPreferencesKey("morning_rem_en")
        val MORNING_H = intPreferencesKey("morning_rem_h")
        val MORNING_M = intPreferencesKey("morning_rem_m")
        val EVENING_EN = booleanPreferencesKey("evening_rem_en")
        val EVENING_H = intPreferencesKey("evening_rem_h")
        val EVENING_M = intPreferencesKey("evening_rem_m")
        val SLEEP_EN = booleanPreferencesKey("sleep_rem_en")
        val SLEEP_H = intPreferencesKey("sleep_rem_h")
        val SLEEP_M = intPreferencesKey("sleep_rem_m")
        val SALAWAT_EN = booleanPreferencesKey("salawat_rem_en")
        val SALAWAT_H = intPreferencesKey("salawat_rem_h")
        val SALAWAT_M = intPreferencesKey("salawat_rem_m")

        val CITY_NAME = stringPreferencesKey("city_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_MADHAB = stringPreferencesKey("asr_madhab")
        val FAJR_ALERT = booleanPreferencesKey("alert_fajr")
        val DHUHR_ALERT = booleanPreferencesKey("alert_dhuhr")
        val ASR_ALERT = booleanPreferencesKey("alert_asr")
        val MAGHRIB_ALERT = booleanPreferencesKey("alert_maghrib")
        val ISHA_ALERT = booleanPreferencesKey("alert_isha")
        val WIDGET_INDEX = intPreferencesKey("widget_index")
    }

    val settingsFlow: Flow<WirdSettings> = context.wirdDataStore.data.map { p ->
        WirdSettings(
            palette = WirdPalette.fromKey(p[Keys.PALETTE]),
            themeMode = WirdThemeMode.fromKey(p[Keys.THEME_MODE]),
            fontScale = (p[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.45f),
            hapticEnabled = p[Keys.HAPTIC] ?: true,
            autoAdvanceDhikr = p[Keys.AUTO_ADVANCE] ?: true,
            showScholarlyNotes = p[Keys.SHOW_NOTES] ?: true,
            readerListMode = p[Keys.READER_LIST_MODE] ?: false,
            tasbihDailyGoal = p[Keys.TASBIH_GOAL] ?: 100,
            reciter = ReciterOption.fromId(p[Keys.RECITER]),
            ttsSpeed = (p[Keys.TTS_SPEED] ?: 0.90f).coerceIn(0.65f, 1.30f),
            lastCategoryId = p[Keys.LAST_CATEGORY] ?: "morning",
            lastDhikrId = p[Keys.LAST_DHIKR] ?: "morning_01",
            lastDhikrIndex = p[Keys.LAST_INDEX] ?: 0,
            lastQuranSectionId = p[Keys.LAST_QURAN] ?: "kursi",
            morningReminderEnabled = p[Keys.MORNING_EN] ?: true,
            morningHour = p[Keys.MORNING_H] ?: 6,
            morningMinute = p[Keys.MORNING_M] ?: 0,
            eveningReminderEnabled = p[Keys.EVENING_EN] ?: true,
            eveningHour = p[Keys.EVENING_H] ?: 16,
            eveningMinute = p[Keys.EVENING_M] ?: 30,
            sleepReminderEnabled = p[Keys.SLEEP_EN] ?: true,
            sleepHour = p[Keys.SLEEP_H] ?: 22,
            sleepMinute = p[Keys.SLEEP_M] ?: 0,
            salawatReminderEnabled = p[Keys.SALAWAT_EN] ?: true,
            salawatHour = p[Keys.SALAWAT_H] ?: 11,
            salawatMinute = p[Keys.SALAWAT_M] ?: 0,
            cityName = p[Keys.CITY_NAME] ?: "مكة المكرمة",
            latitude = p[Keys.LATITUDE] ?: 21.4225,
            longitude = p[Keys.LONGITUDE] ?: 39.8262,
            calculationMethod = CalculationMethod.fromKey(p[Keys.CALC_METHOD]),
            asrMadhab = AsrMadhab.fromKey(p[Keys.ASR_MADHAB]),
            fajrAlertEnabled = p[Keys.FAJR_ALERT] ?: true,
            dhuhrAlertEnabled = p[Keys.DHUHR_ALERT] ?: true,
            asrAlertEnabled = p[Keys.ASR_ALERT] ?: true,
            maghribAlertEnabled = p[Keys.MAGHRIB_ALERT] ?: true,
            ishaAlertEnabled = p[Keys.ISHA_ALERT] ?: true,
            widgetIndex = p[Keys.WIDGET_INDEX] ?: 0
        )
    }

    suspend fun getSnapshot(): WirdSettings = settingsFlow.first()

    suspend fun update(transform: (WirdSettings) -> WirdSettings) {
        val current = getSnapshot()
        val updated = transform(current)
        saveAll(updated)
    }

    suspend fun saveAll(s: WirdSettings) {
        context.wirdDataStore.edit { p ->
            p[Keys.PALETTE] = s.palette.key
            p[Keys.THEME_MODE] = s.themeMode.key
            p[Keys.FONT_SCALE] = s.fontScale.coerceIn(0.85f, 1.45f)
            p[Keys.HAPTIC] = s.hapticEnabled
            p[Keys.AUTO_ADVANCE] = s.autoAdvanceDhikr
            p[Keys.SHOW_NOTES] = s.showScholarlyNotes
            p[Keys.READER_LIST_MODE] = s.readerListMode
            p[Keys.TASBIH_GOAL] = s.tasbihDailyGoal.coerceAtLeast(10)
            p[Keys.RECITER] = s.reciter.id
            p[Keys.TTS_SPEED] = s.ttsSpeed.coerceIn(0.65f, 1.30f)

            p[Keys.LAST_CATEGORY] = s.lastCategoryId
            p[Keys.LAST_DHIKR] = s.lastDhikrId
            p[Keys.LAST_INDEX] = s.lastDhikrIndex
            p[Keys.LAST_QURAN] = s.lastQuranSectionId

            p[Keys.MORNING_EN] = s.morningReminderEnabled
            p[Keys.MORNING_H] = s.morningHour
            p[Keys.MORNING_M] = s.morningMinute
            p[Keys.EVENING_EN] = s.eveningReminderEnabled
            p[Keys.EVENING_H] = s.eveningHour
            p[Keys.EVENING_M] = s.eveningMinute
            p[Keys.SLEEP_EN] = s.sleepReminderEnabled
            p[Keys.SLEEP_H] = s.sleepHour
            p[Keys.SLEEP_M] = s.sleepMinute
            p[Keys.SALAWAT_EN] = s.salawatReminderEnabled
            p[Keys.SALAWAT_H] = s.salawatHour
            p[Keys.SALAWAT_M] = s.salawatMinute

            p[Keys.CITY_NAME] = s.cityName
            p[Keys.LATITUDE] = s.latitude
            p[Keys.LONGITUDE] = s.longitude
            p[Keys.CALC_METHOD] = s.calculationMethod.key
            p[Keys.ASR_MADHAB] = s.asrMadhab.key
            p[Keys.FAJR_ALERT] = s.fajrAlertEnabled
            p[Keys.DHUHR_ALERT] = s.dhuhrAlertEnabled
            p[Keys.ASR_ALERT] = s.asrAlertEnabled
            p[Keys.MAGHRIB_ALERT] = s.maghribAlertEnabled
            p[Keys.ISHA_ALERT] = s.ishaAlertEnabled
            p[Keys.WIDGET_INDEX] = s.widgetIndex
        }
    }
}
