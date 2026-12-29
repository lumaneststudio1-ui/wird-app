# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# WorkManager
-keep class com.alisalah.wird.reminders.** { *; }

# Media3 ExoPlayer & Extractors
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.datasource.** { *; }
-keep class androidx.media3.extractor.** { *; }
-dontwarn androidx.media3.**

# AppWidget & Receivers
-keep class com.alisalah.wird.widget.** { *; }
