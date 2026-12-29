# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# WorkManager
-keep class com.alisalah.wird.reminders.** { *; }

# Media3
-dontwarn androidx.media3.**

# AppWidget & Receivers
-keep class com.alisalah.wird.widget.** { *; }
