package com.alisalah.wird.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alisalah.wird.WirdApplication
import com.alisalah.wird.audio.AudioPlaybackState
import com.alisalah.wird.backup.BackupManager
import com.alisalah.wird.data.local.CustomListEntity
import com.alisalah.wird.data.local.CustomListItemEntity
import com.alisalah.wird.data.local.DailyTaskEntity
import com.alisalah.wird.data.local.DailyTaskLogEntity
import com.alisalah.wird.data.local.DateCountSummary
import com.alisalah.wird.data.local.DhikrProgressEntity
import com.alisalah.wird.data.local.FavoriteEntity
import com.alisalah.wird.data.local.TasbihDailyLogEntity
import com.alisalah.wird.data.local.TasbihPresetEntity
import com.alisalah.wird.data.local.WirdDatabase
import com.alisalah.wird.data.local.WirdSettings
import com.alisalah.wird.data.model.AdhkarCatalog
import com.alisalah.wird.data.model.AsrMadhab
import com.alisalah.wird.data.model.CalculationMethod
import com.alisalah.wird.data.model.CityLocation
import com.alisalah.wird.data.model.DayPrayerTimes
import com.alisalah.wird.data.model.DhikrItem
import com.alisalah.wird.data.model.PrayerName
import com.alisalah.wird.data.model.QuranCatalog
import com.alisalah.wird.data.model.QuranSection
import com.alisalah.wird.data.model.ReciterOption
import com.alisalah.wird.data.model.WirdPalette
import com.alisalah.wird.data.model.WirdThemeMode
import com.alisalah.wird.prayer.PrayerTimeCalculator
import com.alisalah.wird.reminders.ReminderScheduler
import com.alisalah.wird.widget.WirdAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class CategoryProgress(
    val completedItems: Int,
    val totalItems: Int
) {
    val fraction: Float get() = if (totalItems == 0) 0f else completedItems.toFloat() / totalItems
    val isDone: Boolean get() = totalItems > 0 && completedItems >= totalItems
}

data class DailyHistoryRow(
    val dateKey: String,
    val completedTasks: Int,
    val totalTasks: Int,
    val completedAdhkar: Int,
    val tasbihCount: Int
)

class WirdViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WirdApplication
    private val dao = app.database.wirdDao()
    private val prefs = app.preferences
    val audioManager = app.audioManager

    val adhkarCatalog: AdhkarCatalog = app.contentRepository.getAdhkarCatalog()
    val quranCatalog: QuranCatalog = app.contentRepository.getQuranCatalog()

    private val todayKey: String get() = ArabicFormatters.todayDateKey()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val settings: StateFlow<WirdSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, WirdSettings())

    val audioState: StateFlow<AudioPlaybackState> = audioManager.state

    val todayDhikrProgress: StateFlow<Map<String, DhikrProgressEntity>> =
        dao.observeProgressForDate(todayKey)
            .map { list -> list.associateBy { it.dhikrId } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val categoryProgressMap: StateFlow<Map<String, CategoryProgress>> =
        todayDhikrProgress.map { progress ->
            adhkarCatalog.categories.associate { cat ->
                val items = adhkarCatalog.itemsByCategory[cat.id].orEmpty()
                val done = items.count { progress[it.id]?.completed == true }
                cat.id to CategoryProgress(done, items.size)
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val favoriteIds: StateFlow<Set<String>> = dao.observeFavorites()
        .map { list -> list.map { it.dhikrId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val customLists: StateFlow<List<CustomListEntity>> = dao.observeCustomLists()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customListItemsMap: StateFlow<Map<Long, List<String>>> = dao.observeAllCustomListItems()
        .map { list -> list.groupBy({ it.listId }, { it.dhikrId }) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val tasbihPresets: StateFlow<List<TasbihPresetEntity>> = dao.observeTasbihPresets()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todayTasbihLogs: StateFlow<Map<Long, TasbihDailyLogEntity>> =
        dao.observeTasbihLogsForDate(todayKey)
            .map { list -> list.associateBy { it.presetId } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val tasbihHistory: StateFlow<List<DateCountSummary>> = dao.observeTasbihDailyTotals()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dailyTasks: StateFlow<List<DailyTaskEntity>> = dao.observeEnabledDailyTasks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todayTaskLogs: StateFlow<Map<Long, DailyTaskLogEntity>> =
        dao.observeTaskLogsForDate(todayKey)
            .map { list -> list.associateBy { it.taskId } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val dailyHistory: StateFlow<List<DailyHistoryRow>> = combine(
        dailyTasks,
        dao.observeCompletedTasksByDate(),
        dao.observeCompletedDhikrByDate(),
        tasbihHistory
    ) { tasks, taskSums, dhikrSums, tasbihSums ->
        val taskMap = taskSums.associate { it.dateKey to it.total }
        val dhikrMap = dhikrSums.associate { it.dateKey to it.total }
        val tasbihMap = tasbihSums.associate { it.dateKey to it.total }
        val today = LocalDate.now()
        (0..13).map { offset ->
            val key = ArabicFormatters.todayDateKey(today.minusDays(offset.toLong()))
            DailyHistoryRow(
                dateKey = key,
                completedTasks = taskMap[key] ?: 0,
                totalTasks = tasks.size,
                completedAdhkar = dhikrMap[key] ?: 0,
                tasbihCount = tasbihMap[key] ?: 0
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todayPrayerTimes: StateFlow<DayPrayerTimes> = settings.map { s ->
        PrayerTimeCalculator.calculateForZone(
            date = LocalDate.now(),
            latitude = s.latitude,
            longitude = s.longitude,
            method = s.calculationMethod,
            asrMadhab = s.asrMadhab
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        PrayerTimeCalculator.calculateForZone(LocalDate.now(), 21.4225, 39.8262)
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            WirdDatabase.seedDefaultsIfEmpty(dao)
            ReminderScheduler.ensureDailyRescheduleWork(app)
            ReminderScheduler.rescheduleAll(app, prefs.getSnapshot())
        }
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    // --- Dhikr counting & auto-resume ---
    fun incrementDhikr(item: DhikrItem, onJustCompleted: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val dateKey = todayKey
            val existing = dao.getProgress(dateKey, item.id)
            val current = existing?.currentCount ?: 0
            if (current >= item.repeatCount) return@launch
            val next = (current + 1).coerceAtMost(item.repeatCount)
            val completed = next >= item.repeatCount
            dao.upsertProgress(
                DhikrProgressEntity(
                    dateKey = dateKey,
                    dhikrId = item.id,
                    currentCount = next,
                    completed = completed,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (completed) {
                syncLinkedDailyTaskIfCategoryComplete(item.categoryId, dateKey)
                WirdAppWidgetProvider.requestUpdateAll(app)
                launch(Dispatchers.Main) { onJustCompleted() }
            }
        }
    }

    fun resetDhikr(dhikrId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertProgress(
                DhikrProgressEntity(
                    dateKey = todayKey,
                    dhikrId = dhikrId,
                    currentCount = 0,
                    completed = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun resetCategoryProgress(categoryId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = adhkarCatalog.itemsByCategory[categoryId].orEmpty().map { it.id }
            if (ids.isNotEmpty()) {
                dao.resetProgressForDhikrIds(todayKey, ids)
                WirdAppWidgetProvider.requestUpdateAll(app)
            }
        }
    }

    fun recordLastRead(categoryId: String, dhikrId: String, index: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.update {
                it.copy(
                    lastCategoryId = categoryId,
                    lastDhikrId = dhikrId,
                    lastDhikrIndex = index
                )
            }
        }
    }

    fun recordLastQuran(sectionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.update { it.copy(lastQuranSectionId = sectionId) }
        }
    }

    private suspend fun syncLinkedDailyTaskIfCategoryComplete(categoryId: String, dateKey: String) {
        val items = adhkarCatalog.itemsByCategory[categoryId].orEmpty()
        if (items.isEmpty()) return
        val allDone = items.all { dao.getProgress(dateKey, it.id)?.completed == true }
        if (!allDone) return
        val tasks = dao.getAllDailyTasks()
        tasks.filter { it.linkedCategoryId == categoryId }.forEach { task ->
            dao.upsertTaskLog(
                DailyTaskLogEntity(
                    dateKey = dateKey,
                    taskId = task.id,
                    completed = true,
                    completedAt = System.currentTimeMillis()
                )
            )
        }
    }

    // --- Daily Wird tasks ---
    fun toggleDailyTask(taskId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val dateKey = todayKey
            val current = dao.getTaskLog(dateKey, taskId)?.completed ?: false
            dao.upsertTaskLog(
                DailyTaskLogEntity(
                    dateKey = dateKey,
                    taskId = taskId,
                    completed = !current,
                    completedAt = System.currentTimeMillis()
                )
            )
            WirdAppWidgetProvider.requestUpdateAll(app)
        }
    }

    fun addCustomDailyTask(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val maxOrder = dao.getAllDailyTasks().maxOfOrNull { it.sortOrder } ?: 0
            dao.insertDailyTask(
                DailyTaskEntity(
                    title = clean,
                    linkedCategoryId = null,
                    isDefault = false,
                    sortOrder = maxOrder + 1,
                    isEnabled = true
                )
            )
            WirdAppWidgetProvider.requestUpdateAll(app)
        }
    }

    fun deleteDailyTask(taskId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteDailyTask(taskId)
            WirdAppWidgetProvider.requestUpdateAll(app)
        }
    }

    // --- Tasbih ---
    fun incrementTasbih(preset: TasbihPresetEntity, onTargetReached: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val dateKey = todayKey
            val existing = dao.getTasbihLog(dateKey, preset.id)
            val newCount = (existing?.count ?: 0) + 1
            dao.upsertTasbihLog(
                TasbihDailyLogEntity(
                    dateKey = dateKey,
                    presetId = preset.id,
                    count = newCount,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.incrementTasbihAllTime(preset.id, 1L)

            // Mark "ورد التسبيح اليومي" when daily goal is reached
            val goal = settings.value.tasbihDailyGoal
            val todayTotal = (dao.getAllTasbihLogs().filter { it.dateKey == dateKey }.sumOf { it.count })
            if (todayTotal >= goal) {
                dao.getAllDailyTasks()
                    .firstOrNull { it.title.contains("التسبيح") }
                    ?.let { task ->
                        dao.upsertTaskLog(DailyTaskLogEntity(dateKey, task.id, true, System.currentTimeMillis()))
                    }
                WirdAppWidgetProvider.requestUpdateAll(app)
            }

            if (preset.targetCount > 0 && newCount % preset.targetCount == 0) {
                launch(Dispatchers.Main) { onTargetReached() }
            }
        }
    }

    fun resetTodayTasbihForPreset(presetId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertTasbihLog(
                TasbihDailyLogEntity(
                    dateKey = todayKey,
                    presetId = presetId,
                    count = 0,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun addTasbihPreset(title: String, phrase: String, targetCount: Int) {
        val cleanTitle = title.trim()
        val cleanPhrase = phrase.trim().ifEmpty { cleanTitle }
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val nextOrder = (dao.getAllTasbihPresets().maxOfOrNull { it.sortOrder } ?: 0) + 1
            dao.insertTasbihPreset(
                TasbihPresetEntity(
                    title = cleanTitle,
                    phrase = cleanPhrase,
                    targetCount = targetCount.coerceIn(1, 10000),
                    totalAllTime = 0L,
                    isDefault = false,
                    sortOrder = nextOrder
                )
            )
        }
    }

    fun deleteTasbihPreset(presetId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteTasbihPreset(presetId)
        }
    }

    fun setTasbihDailyGoal(goal: Int) {
        updateSettings { it.copy(tasbihDailyGoal = goal.coerceIn(10, 10000)) }
    }

    // --- Favorites & Custom Lists ---
    fun toggleFavorite(dhikrId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.isFavorite(dhikrId)) {
                dao.removeFavorite(dhikrId)
            } else {
                dao.addFavorite(FavoriteEntity(dhikrId, System.currentTimeMillis()))
            }
        }
    }

    fun createCustomList(name: String, description: String = "") {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertCustomList(
                CustomListEntity(
                    name = clean,
                    description = description.trim(),
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteCustomList(listId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.removeAllItemsInList(listId)
            dao.deleteCustomList(listId)
        }
    }

    fun toggleItemInCustomList(listId: Long, dhikrId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = customListItemsMap.value[listId].orEmpty()
            if (dhikrId in current) {
                dao.removeCustomListItem(listId, dhikrId)
            } else {
                dao.addCustomListItem(CustomListItemEntity(listId, dhikrId, System.currentTimeMillis()))
            }
        }
    }

    // --- Settings, Themes, Reminders, Prayer ---
    fun updateSettings(rescheduleAlarms: Boolean = false, transform: (WirdSettings) -> WirdSettings) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.update(transform)
            if (rescheduleAlarms) {
                ReminderScheduler.rescheduleAll(app, prefs.getSnapshot())
            }
        }
    }

    fun setPalette(palette: WirdPalette) = updateSettings { it.copy(palette = palette) }
    fun setThemeMode(mode: WirdThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setFontScale(scale: Float) = updateSettings { it.copy(fontScale = scale.coerceIn(0.85f, 1.45f)) }
    fun setHapticEnabled(enabled: Boolean) = updateSettings { it.copy(hapticEnabled = enabled) }
    fun setAutoAdvance(enabled: Boolean) = updateSettings { it.copy(autoAdvanceDhikr = enabled) }
    fun setShowScholarlyNotes(enabled: Boolean) = updateSettings { it.copy(showScholarlyNotes = enabled) }
    fun setReaderListMode(listMode: Boolean) = updateSettings { it.copy(readerListMode = listMode) }
    fun setReciter(reciter: ReciterOption) = updateSettings { it.copy(reciter = reciter) }
    fun setTtsSpeed(speed: Float) = updateSettings { it.copy(ttsSpeed = speed.coerceIn(0.65f, 1.30f)) }

    fun selectCity(city: CityLocation) {
        updateSettings(rescheduleAlarms = true) {
            it.copy(
                cityName = "${city.nameAr}، ${city.countryAr}",
                latitude = city.latitude,
                longitude = city.longitude
            )
        }
        showMessage("تم تحديث الموقع إلى ${city.nameAr}")
    }

    fun setCustomCoordinates(cityLabel: String, latitude: Double, longitude: Double) {
        updateSettings(rescheduleAlarms = true) {
            it.copy(cityName = cityLabel, latitude = latitude, longitude = longitude)
        }
        showMessage("تم تحديد موقعك: $cityLabel")
    }

    fun setCalculationMethod(method: CalculationMethod) {
        updateSettings(rescheduleAlarms = true) { it.copy(calculationMethod = method) }
    }

    fun setAsrMadhab(madhab: AsrMadhab) {
        updateSettings(rescheduleAlarms = true) { it.copy(asrMadhab = madhab) }
    }

    fun togglePrayerAlert(prayer: PrayerName, enabled: Boolean) {
        updateSettings(rescheduleAlarms = true) { s ->
            when (prayer) {
                PrayerName.FAJR -> s.copy(fajrAlertEnabled = enabled)
                PrayerName.DHUHR -> s.copy(dhuhrAlertEnabled = enabled)
                PrayerName.ASR -> s.copy(asrAlertEnabled = enabled)
                PrayerName.MAGHRIB -> s.copy(maghribAlertEnabled = enabled)
                PrayerName.ISHA -> s.copy(ishaAlertEnabled = enabled)
                PrayerName.SUNRISE -> s
            }
        }
    }

    // --- Audio & Offline Cache ---
    fun downloadQuranSection(section: QuranSection) {
        viewModelScope.launch {
            val ok = audioManager.downloadSectionForOffline(section, settings.value.reciter)
            if (ok) {
                showMessage("تم حفظ تلاوة ${section.title} للعمل دون إنترنت.")
            }
        }
    }

    fun downloadCategoryAdhkar(categoryId: String) {
        val catItems = adhkarCatalog.itemsByCategory[categoryId].orEmpty()
        val catTitle = adhkarCatalog.categoriesById[categoryId]?.title ?: "الأذكار"
        viewModelScope.launch {
            val ok = audioManager.downloadCategoryAdhkarForOffline(categoryId, catItems)
            if (ok) {
                showMessage("تم حفظ صوتيات $catTitle للعمل دون إنترنت.")
            }
        }
    }

    fun importCustomAudioForDhikr(dhikrId: String, uri: Uri) {
        viewModelScope.launch {
            val ok = audioManager.importCustomDhikrAudio(dhikrId, uri)
            showMessage(
                if (ok) "تم ربط الملف الصوتي بهذا الذكر للعمل دون إنترنت."
                else "تعذّر استيراد الملف الصوتي."
            )
        }
    }

    fun clearAudioCache() {
        audioManager.clearDownloadedAudio()
        showMessage("تم تفريغ التلاوات المحفوظة مؤقتاً.")
    }

    // --- Backup & Restore ---
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.exportToUri(app, uri, dao, prefs)
            showMessage(result.getOrElse { it.message ?: "تعذّر التصدير." })
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.importFromUri(app, uri, dao, prefs)
            if (result.isSuccess) {
                ReminderScheduler.rescheduleAll(app, prefs.getSnapshot())
                WirdAppWidgetProvider.requestUpdateAll(app)
            }
            showMessage(result.getOrElse { it.message ?: "تعذّر الاستيراد." })
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.stopAll()
    }
}
