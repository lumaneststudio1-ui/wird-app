package com.alisalah.wird.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WirdDao {
    // --- Dhikr Progress ---
    @Query("SELECT * FROM dhikr_progress WHERE dateKey = :dateKey")
    fun observeProgressForDate(dateKey: String): Flow<List<DhikrProgressEntity>>

    @Query("SELECT * FROM dhikr_progress")
    suspend fun getAllDhikrProgress(): List<DhikrProgressEntity>

    @Query("SELECT * FROM dhikr_progress WHERE dateKey = :dateKey AND dhikrId = :dhikrId LIMIT 1")
    suspend fun getProgress(dateKey: String, dhikrId: String): DhikrProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entry: DhikrProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgressList(entries: List<DhikrProgressEntity>)

    @Query("DELETE FROM dhikr_progress WHERE dateKey = :dateKey AND dhikrId IN (:dhikrIds)")
    suspend fun resetProgressForDhikrIds(dateKey: String, dhikrIds: List<String>)

    @Query("DELETE FROM dhikr_progress")
    suspend fun clearAllDhikrProgress()

    @Query("SELECT dateKey, COUNT(*) AS total FROM dhikr_progress WHERE completed = 1 GROUP BY dateKey ORDER BY dateKey DESC LIMIT 30")
    fun observeCompletedDhikrByDate(): Flow<List<DateCountSummary>>

    // --- Tasbih ---
    @Query("SELECT * FROM tasbih_presets ORDER BY sortOrder ASC, id ASC")
    fun observeTasbihPresets(): Flow<List<TasbihPresetEntity>>

    @Query("SELECT * FROM tasbih_presets ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTasbihPresets(): List<TasbihPresetEntity>

    @Query("SELECT COUNT(*) FROM tasbih_presets")
    suspend fun countTasbihPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbihPreset(preset: TasbihPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbihPresets(presets: List<TasbihPresetEntity>)

    @Update
    suspend fun updateTasbihPreset(preset: TasbihPresetEntity)

    @Query("UPDATE tasbih_presets SET totalAllTime = totalAllTime + :delta WHERE id = :presetId")
    suspend fun incrementTasbihAllTime(presetId: Long, delta: Long)

    @Query("DELETE FROM tasbih_presets WHERE id = :presetId")
    suspend fun deleteTasbihPreset(presetId: Long)

    @Query("DELETE FROM tasbih_presets")
    suspend fun clearAllTasbihPresets()

    @Query("SELECT * FROM tasbih_daily_logs WHERE dateKey = :dateKey")
    fun observeTasbihLogsForDate(dateKey: String): Flow<List<TasbihDailyLogEntity>>

    @Query("SELECT * FROM tasbih_daily_logs")
    suspend fun getAllTasbihLogs(): List<TasbihDailyLogEntity>

    @Query("SELECT * FROM tasbih_daily_logs WHERE dateKey = :dateKey AND presetId = :presetId LIMIT 1")
    suspend fun getTasbihLog(dateKey: String, presetId: Long): TasbihDailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasbihLog(log: TasbihDailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasbihLogs(logs: List<TasbihDailyLogEntity>)

    @Query("DELETE FROM tasbih_daily_logs")
    suspend fun clearAllTasbihLogs()

    @Query("SELECT dateKey, COALESCE(SUM(count), 0) AS total FROM tasbih_daily_logs GROUP BY dateKey ORDER BY dateKey DESC LIMIT 30")
    fun observeTasbihDailyTotals(): Flow<List<DateCountSummary>>

    // --- Favorites ---
    @Query("SELECT * FROM favorites ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites")
    suspend fun getAllFavorites(): List<FavoriteEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE dhikrId = :dhikrId)")
    suspend fun isFavorite(dhikrId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorites(favorites: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE dhikrId = :dhikrId")
    suspend fun removeFavorite(dhikrId: String)

    @Query("DELETE FROM favorites")
    suspend fun clearAllFavorites()

    // --- Custom Lists ---
    @Query("SELECT * FROM custom_lists ORDER BY createdAt DESC")
    fun observeCustomLists(): Flow<List<CustomListEntity>>

    @Query("SELECT * FROM custom_lists")
    suspend fun getAllCustomLists(): List<CustomListEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomList(list: CustomListEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomLists(lists: List<CustomListEntity>)

    @Query("DELETE FROM custom_lists WHERE id = :listId")
    suspend fun deleteCustomList(listId: Long)

    @Query("DELETE FROM custom_lists")
    suspend fun clearAllCustomLists()

    @Query("SELECT * FROM custom_list_items ORDER BY addedAt DESC")
    fun observeAllCustomListItems(): Flow<List<CustomListItemEntity>>

    @Query("SELECT * FROM custom_list_items")
    suspend fun getAllCustomListItems(): List<CustomListItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addCustomListItem(item: CustomListItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addCustomListItems(items: List<CustomListItemEntity>)

    @Query("DELETE FROM custom_list_items WHERE listId = :listId AND dhikrId = :dhikrId")
    suspend fun removeCustomListItem(listId: Long, dhikrId: String)

    @Query("DELETE FROM custom_list_items WHERE listId = :listId")
    suspend fun removeAllItemsInList(listId: Long)

    @Query("DELETE FROM custom_list_items")
    suspend fun clearAllCustomListItems()

    // --- Daily Wird Tasks ---
    @Query("SELECT * FROM daily_tasks WHERE isEnabled = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeEnabledDailyTasks(): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllDailyTasks(): List<DailyTaskEntity>

    @Query("SELECT COUNT(*) FROM daily_tasks")
    suspend fun countDailyTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyTask(task: DailyTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyTasks(tasks: List<DailyTaskEntity>)

    @Query("DELETE FROM daily_tasks WHERE id = :taskId")
    suspend fun deleteDailyTask(taskId: Long)

    @Query("DELETE FROM daily_tasks")
    suspend fun clearAllDailyTasks()

    @Query("SELECT * FROM daily_task_logs WHERE dateKey = :dateKey")
    fun observeTaskLogsForDate(dateKey: String): Flow<List<DailyTaskLogEntity>>

    @Query("SELECT * FROM daily_task_logs")
    suspend fun getAllTaskLogs(): List<DailyTaskLogEntity>

    @Query("SELECT * FROM daily_task_logs WHERE dateKey = :dateKey AND taskId = :taskId LIMIT 1")
    suspend fun getTaskLog(dateKey: String, taskId: Long): DailyTaskLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskLog(log: DailyTaskLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskLogs(logs: List<DailyTaskLogEntity>)

    @Query("DELETE FROM daily_task_logs")
    suspend fun clearAllTaskLogs()

    @Query("SELECT dateKey, COUNT(*) AS total FROM daily_task_logs WHERE completed = 1 GROUP BY dateKey ORDER BY dateKey DESC LIMIT 30")
    fun observeCompletedTasksByDate(): Flow<List<DateCountSummary>>
}
