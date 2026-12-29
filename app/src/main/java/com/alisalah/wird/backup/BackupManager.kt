package com.alisalah.wird.backup

import android.content.Context
import android.net.Uri
import com.alisalah.wird.data.local.CustomListEntity
import com.alisalah.wird.data.local.CustomListItemEntity
import com.alisalah.wird.data.local.DailyTaskEntity
import com.alisalah.wird.data.local.DailyTaskLogEntity
import com.alisalah.wird.data.local.DhikrProgressEntity
import com.alisalah.wird.data.local.FavoriteEntity
import com.alisalah.wird.data.local.TasbihDailyLogEntity
import com.alisalah.wird.data.local.TasbihPresetEntity
import com.alisalah.wird.data.local.WirdDao
import com.alisalah.wird.data.local.WirdPreferences
import com.alisalah.wird.data.local.WirdSettings
import com.alisalah.wird.data.model.AsrMadhab
import com.alisalah.wird.data.model.CalculationMethod
import com.alisalah.wird.data.model.ReciterOption
import com.alisalah.wird.data.model.WirdPalette
import com.alisalah.wird.data.model.WirdThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    private const val BACKUP_SCHEMA_VERSION = 1

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        dao: WirdDao,
        prefs: WirdPreferences
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJson(dao, prefs.getSnapshot())
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("تعذّر فتح ملف النسخة الاحتياطية للكتابة.")
            "تم حفظ النسخة الاحتياطية بنجاح."
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        dao: WirdDao,
        prefs: WirdPreferences
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("تعذّر قراءة ملف النسخة الاحتياطية.")
            restoreFromJson(raw, dao, prefs)
            "تمت استعادة بياناتك وإعداداتك بنجاح."
        }
    }

    suspend fun buildBackupJson(dao: WirdDao, s: WirdSettings): String {
        val root = JSONObject()
        root.put("app", "com.alisalah.wird")
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("palette", s.palette.key)
            put("themeMode", s.themeMode.key)
            put("fontScale", s.fontScale.toDouble())
            put("hapticEnabled", s.hapticEnabled)
            put("autoAdvanceDhikr", s.autoAdvanceDhikr)
            put("showScholarlyNotes", s.showScholarlyNotes)
            put("readerListMode", s.readerListMode)
            put("tasbihDailyGoal", s.tasbihDailyGoal)
            put("reciter", s.reciter.id)
            put("ttsSpeed", s.ttsSpeed.toDouble())
            put("morningReminderEnabled", s.morningReminderEnabled)
            put("morningHour", s.morningHour)
            put("morningMinute", s.morningMinute)
            put("eveningReminderEnabled", s.eveningReminderEnabled)
            put("eveningHour", s.eveningHour)
            put("eveningMinute", s.eveningMinute)
            put("sleepReminderEnabled", s.sleepReminderEnabled)
            put("sleepHour", s.sleepHour)
            put("sleepMinute", s.sleepMinute)
            put("salawatReminderEnabled", s.salawatReminderEnabled)
            put("salawatHour", s.salawatHour)
            put("salawatMinute", s.salawatMinute)
            put("cityName", s.cityName)
            put("latitude", s.latitude)
            put("longitude", s.longitude)
            put("calculationMethod", s.calculationMethod.key)
            put("asrMadhab", s.asrMadhab.key)
            put("fajrAlertEnabled", s.fajrAlertEnabled)
            put("dhuhrAlertEnabled", s.dhuhrAlertEnabled)
            put("asrAlertEnabled", s.asrAlertEnabled)
            put("maghribAlertEnabled", s.maghribAlertEnabled)
            put("ishaAlertEnabled", s.ishaAlertEnabled)
        }
        root.put("settings", settingsObj)

        root.put("favorites", JSONArray().apply {
            dao.getAllFavorites().forEach { f ->
                put(JSONObject().put("dhikrId", f.dhikrId).put("createdAt", f.createdAt))
            }
        })

        root.put("customLists", JSONArray().apply {
            dao.getAllCustomLists().forEach { l ->
                put(
                    JSONObject()
                        .put("id", l.id)
                        .put("name", l.name)
                        .put("description", l.description)
                        .put("createdAt", l.createdAt)
                )
            }
        })

        root.put("customListItems", JSONArray().apply {
            dao.getAllCustomListItems().forEach { item ->
                put(
                    JSONObject()
                        .put("listId", item.listId)
                        .put("dhikrId", item.dhikrId)
                        .put("addedAt", item.addedAt)
                )
            }
        })

        root.put("tasbihPresets", JSONArray().apply {
            dao.getAllTasbihPresets().forEach { p ->
                put(
                    JSONObject()
                        .put("id", p.id)
                        .put("title", p.title)
                        .put("phrase", p.phrase)
                        .put("targetCount", p.targetCount)
                        .put("totalAllTime", p.totalAllTime)
                        .put("isDefault", p.isDefault)
                        .put("sortOrder", p.sortOrder)
                )
            }
        })

        root.put("tasbihDailyLogs", JSONArray().apply {
            dao.getAllTasbihLogs().forEach { l ->
                put(
                    JSONObject()
                        .put("dateKey", l.dateKey)
                        .put("presetId", l.presetId)
                        .put("count", l.count)
                        .put("updatedAt", l.updatedAt)
                )
            }
        })

        root.put("dhikrProgress", JSONArray().apply {
            dao.getAllDhikrProgress().forEach { p ->
                put(
                    JSONObject()
                        .put("dateKey", p.dateKey)
                        .put("dhikrId", p.dhikrId)
                        .put("currentCount", p.currentCount)
                        .put("completed", p.completed)
                        .put("updatedAt", p.updatedAt)
                )
            }
        })

        root.put("dailyTasks", JSONArray().apply {
            dao.getAllDailyTasks().forEach { t ->
                put(
                    JSONObject()
                        .put("id", t.id)
                        .put("title", t.title)
                        .put("linkedCategoryId", t.linkedCategoryId ?: JSONObject.NULL)
                        .put("isDefault", t.isDefault)
                        .put("sortOrder", t.sortOrder)
                        .put("isEnabled", t.isEnabled)
                )
            }
        })

        root.put("dailyTaskLogs", JSONArray().apply {
            dao.getAllTaskLogs().forEach { l ->
                put(
                    JSONObject()
                        .put("dateKey", l.dateKey)
                        .put("taskId", l.taskId)
                        .put("completed", l.completed)
                        .put("completedAt", l.completedAt)
                )
            }
        })

        return root.toString(2)
    }

    suspend fun restoreFromJson(raw: String, dao: WirdDao, prefs: WirdPreferences) {
        val root = JSONObject(raw)
        require(root.optString("app") == "com.alisalah.wird") {
            "هذا الملف ليس نسخة احتياطية صالحة لتطبيق وِرد."
        }

        root.optJSONObject("settings")?.let { o ->
            val current = prefs.getSnapshot()
            prefs.saveAll(
                current.copy(
                    palette = WirdPalette.fromKey(o.optString("palette", current.palette.key)),
                    themeMode = WirdThemeMode.fromKey(o.optString("themeMode", current.themeMode.key)),
                    fontScale = o.optDouble("fontScale", current.fontScale.toDouble()).toFloat(),
                    hapticEnabled = o.optBoolean("hapticEnabled", current.hapticEnabled),
                    autoAdvanceDhikr = o.optBoolean("autoAdvanceDhikr", current.autoAdvanceDhikr),
                    showScholarlyNotes = o.optBoolean("showScholarlyNotes", current.showScholarlyNotes),
                    readerListMode = o.optBoolean("readerListMode", current.readerListMode),
                    tasbihDailyGoal = o.optInt("tasbihDailyGoal", current.tasbihDailyGoal),
                    reciter = ReciterOption.fromId(o.optString("reciter", current.reciter.id)),
                    ttsSpeed = o.optDouble("ttsSpeed", current.ttsSpeed.toDouble()).toFloat(),
                    morningReminderEnabled = o.optBoolean("morningReminderEnabled", current.morningReminderEnabled),
                    morningHour = o.optInt("morningHour", current.morningHour),
                    morningMinute = o.optInt("morningMinute", current.morningMinute),
                    eveningReminderEnabled = o.optBoolean("eveningReminderEnabled", current.eveningReminderEnabled),
                    eveningHour = o.optInt("eveningHour", current.eveningHour),
                    eveningMinute = o.optInt("eveningMinute", current.eveningMinute),
                    sleepReminderEnabled = o.optBoolean("sleepReminderEnabled", current.sleepReminderEnabled),
                    sleepHour = o.optInt("sleepHour", current.sleepHour),
                    sleepMinute = o.optInt("sleepMinute", current.sleepMinute),
                    salawatReminderEnabled = o.optBoolean("salawatReminderEnabled", current.salawatReminderEnabled),
                    salawatHour = o.optInt("salawatHour", current.salawatHour),
                    salawatMinute = o.optInt("salawatMinute", current.salawatMinute),
                    cityName = o.optString("cityName", current.cityName),
                    latitude = o.optDouble("latitude", current.latitude),
                    longitude = o.optDouble("longitude", current.longitude),
                    calculationMethod = CalculationMethod.fromKey(o.optString("calculationMethod", current.calculationMethod.key)),
                    asrMadhab = AsrMadhab.fromKey(o.optString("asrMadhab", current.asrMadhab.key)),
                    fajrAlertEnabled = o.optBoolean("fajrAlertEnabled", current.fajrAlertEnabled),
                    dhuhrAlertEnabled = o.optBoolean("dhuhrAlertEnabled", current.dhuhrAlertEnabled),
                    asrAlertEnabled = o.optBoolean("asrAlertEnabled", current.asrAlertEnabled),
                    maghribAlertEnabled = o.optBoolean("maghribAlertEnabled", current.maghribAlertEnabled),
                    ishaAlertEnabled = o.optBoolean("ishaAlertEnabled", current.ishaAlertEnabled)
                )
            )
        }

        root.optJSONArray("favorites")?.let { arr ->
            dao.clearAllFavorites()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(FavoriteEntity(o.getString("dhikrId"), o.optLong("createdAt", System.currentTimeMillis())))
                }
            }
            if (list.isNotEmpty()) dao.addFavorites(list)
        }

        root.optJSONArray("customLists")?.let { arr ->
            dao.clearAllCustomLists()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CustomListEntity(
                            id = o.getLong("id"),
                            name = o.getString("name"),
                            description = o.optString("description", ""),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (list.isNotEmpty()) dao.insertCustomLists(list)
        }

        root.optJSONArray("customListItems")?.let { arr ->
            dao.clearAllCustomListItems()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CustomListItemEntity(
                            listId = o.getLong("listId"),
                            dhikrId = o.getString("dhikrId"),
                            addedAt = o.optLong("addedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (list.isNotEmpty()) dao.addCustomListItems(list)
        }

        root.optJSONArray("tasbihPresets")?.let { arr ->
            if (arr.length() > 0) {
                dao.clearAllTasbihPresets()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            TasbihPresetEntity(
                                id = o.getLong("id"),
                                title = o.getString("title"),
                                phrase = o.getString("phrase"),
                                targetCount = o.optInt("targetCount", 33),
                                totalAllTime = o.optLong("totalAllTime", 0L),
                                isDefault = o.optBoolean("isDefault", false),
                                sortOrder = o.optInt("sortOrder", i)
                            )
                        )
                    }
                }
                dao.insertTasbihPresets(list)
            }
        }

        root.optJSONArray("tasbihDailyLogs")?.let { arr ->
            dao.clearAllTasbihLogs()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TasbihDailyLogEntity(
                            dateKey = o.getString("dateKey"),
                            presetId = o.getLong("presetId"),
                            count = o.optInt("count", 0),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (list.isNotEmpty()) dao.upsertTasbihLogs(list)
        }

        root.optJSONArray("dhikrProgress")?.let { arr ->
            dao.clearAllDhikrProgress()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DhikrProgressEntity(
                            dateKey = o.getString("dateKey"),
                            dhikrId = o.getString("dhikrId"),
                            currentCount = o.optInt("currentCount", 0),
                            completed = o.optBoolean("completed", false),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (list.isNotEmpty()) dao.upsertProgressList(list)
        }

        root.optJSONArray("dailyTasks")?.let { arr ->
            if (arr.length() > 0) {
                dao.clearAllDailyTasks()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            DailyTaskEntity(
                                id = o.getLong("id"),
                                title = o.getString("title"),
                                linkedCategoryId = if (o.isNull("linkedCategoryId")) null else o.optString("linkedCategoryId"),
                                isDefault = o.optBoolean("isDefault", false),
                                sortOrder = o.optInt("sortOrder", i),
                                isEnabled = o.optBoolean("isEnabled", true)
                            )
                        )
                    }
                }
                dao.insertDailyTasks(list)
            }
        }

        root.optJSONArray("dailyTaskLogs")?.let { arr ->
            dao.clearAllTaskLogs()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DailyTaskLogEntity(
                            dateKey = o.getString("dateKey"),
                            taskId = o.getLong("taskId"),
                            completed = o.optBoolean("completed", false),
                            completedAt = o.optLong("completedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (list.isNotEmpty()) dao.upsertTaskLogs(list)
        }
    }
}
