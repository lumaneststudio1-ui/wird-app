package com.alisalah.wird.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dhikr_progress",
    primaryKeys = ["dateKey", "dhikrId"],
    indices = [Index("dateKey")]
)
data class DhikrProgressEntity(
    val dateKey: String,
    val dhikrId: String,
    val currentCount: Int,
    val completed: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "tasbih_presets")
data class TasbihPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val phrase: String,
    val targetCount: Int,
    val totalAllTime: Long = 0L,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "tasbih_daily_logs",
    primaryKeys = ["dateKey", "presetId"],
    indices = [Index("dateKey")]
)
data class TasbihDailyLogEntity(
    val dateKey: String,
    val presetId: Long,
    val count: Int,
    val updatedAt: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val dhikrId: String,
    val createdAt: Long
)

@Entity(tableName = "custom_lists")
data class CustomListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAt: Long
)

@Entity(
    tableName = "custom_list_items",
    primaryKeys = ["listId", "dhikrId"],
    indices = [Index("listId")]
)
data class CustomListItemEntity(
    val listId: Long,
    val dhikrId: String,
    val addedAt: Long
)

@Entity(tableName = "daily_tasks")
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val linkedCategoryId: String? = null,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val isEnabled: Boolean = true
)

@Entity(
    tableName = "daily_task_logs",
    primaryKeys = ["dateKey", "taskId"],
    indices = [Index("dateKey")]
)
data class DailyTaskLogEntity(
    val dateKey: String,
    val taskId: Long,
    val completed: Boolean,
    val completedAt: Long
)

data class DateCountSummary(
    val dateKey: String,
    val total: Int
)
