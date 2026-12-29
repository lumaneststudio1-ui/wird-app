package com.alisalah.wird.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DhikrProgressEntity::class,
        TasbihPresetEntity::class,
        TasbihDailyLogEntity::class,
        FavoriteEntity::class,
        CustomListEntity::class,
        CustomListItemEntity::class,
        DailyTaskEntity::class,
        DailyTaskLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WirdDatabase : RoomDatabase() {
    abstract fun wirdDao(): WirdDao

    companion object {
        @Volatile
        private var INSTANCE: WirdDatabase? = null

        fun getInstance(context: Context): WirdDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WirdDatabase::class.java,
                    "wird_database.db"
                ).build().also { INSTANCE = it }
            }
        }

        suspend fun seedDefaultsIfEmpty(dao: WirdDao) {
            if (dao.countTasbihPresets() == 0) {
                dao.insertTasbihPresets(
                    listOf(
                        TasbihPresetEntity(
                            title = "سبحان الله",
                            phrase = "سُبْحَانَ اللَّهِ",
                            targetCount = 33,
                            isDefault = true,
                            sortOrder = 1
                        ),
                        TasbihPresetEntity(
                            title = "الحمد لله",
                            phrase = "الْحَمْدُ لِلَّهِ",
                            targetCount = 33,
                            isDefault = true,
                            sortOrder = 2
                        ),
                        TasbihPresetEntity(
                            title = "الله أكبر",
                            phrase = "اللَّهُ أَكْبَرُ",
                            targetCount = 34,
                            isDefault = true,
                            sortOrder = 3
                        ),
                        TasbihPresetEntity(
                            title = "الاستغفار",
                            phrase = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
                            targetCount = 100,
                            isDefault = true,
                            sortOrder = 4
                        ),
                        TasbihPresetEntity(
                            title = "الصلاة على النبي ﷺ",
                            phrase = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ",
                            targetCount = 100,
                            isDefault = true,
                            sortOrder = 5
                        ),
                        TasbihPresetEntity(
                            title = "كلمتان خفيفتان",
                            phrase = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                            targetCount = 100,
                            isDefault = true,
                            sortOrder = 6
                        ),
                        TasbihPresetEntity(
                            title = "التهليل",
                            phrase = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
                            targetCount = 100,
                            isDefault = true,
                            sortOrder = 7
                        ),
                        TasbihPresetEntity(
                            title = "الحوقلة",
                            phrase = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                            targetCount = 100,
                            isDefault = true,
                            sortOrder = 8
                        )
                    )
                )
            }

            if (dao.countDailyTasks() == 0) {
                dao.insertDailyTasks(
                    listOf(
                        DailyTaskEntity(title = "أذكار الصباح", linkedCategoryId = "morning", isDefault = true, sortOrder = 1),
                        DailyTaskEntity(title = "أذكار المساء", linkedCategoryId = "evening", isDefault = true, sortOrder = 2),
                        DailyTaskEntity(title = "أذكار النوم", linkedCategoryId = "sleep", isDefault = true, sortOrder = 3),
                        DailyTaskEntity(title = "ورد التسبيح اليومي", linkedCategoryId = null, isDefault = true, sortOrder = 4),
                        DailyTaskEntity(title = "قراءة سورة المُلك", linkedCategoryId = null, isDefault = true, sortOrder = 5),
                        DailyTaskEntity(title = "الصلاة على النبي ﷺ", linkedCategoryId = null, isDefault = true, sortOrder = 6),
                        DailyTaskEntity(title = "السنن الرواتب والوتر", linkedCategoryId = null, isDefault = true, sortOrder = 7)
                    )
                )
            }
        }
    }
}
