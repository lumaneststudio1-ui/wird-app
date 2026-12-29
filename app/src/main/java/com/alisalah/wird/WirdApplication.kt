package com.alisalah.wird

import android.app.Application
import com.alisalah.wird.audio.WirdAudioManager
import com.alisalah.wird.data.content.ContentRepository
import com.alisalah.wird.data.local.WirdDatabase
import com.alisalah.wird.data.local.WirdPreferences
import com.alisalah.wird.reminders.ReminderScheduler

class WirdApplication : Application() {
    lateinit var database: WirdDatabase
        private set
    lateinit var preferences: WirdPreferences
        private set
    lateinit var contentRepository: ContentRepository
        private set
    lateinit var audioManager: WirdAudioManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = WirdDatabase.getInstance(this)
        preferences = WirdPreferences(this)
        contentRepository = ContentRepository(this)
        audioManager = WirdAudioManager(this)
        ReminderScheduler.ensureNotificationChannels(this)
    }

    override fun onTerminate() {
        audioManager.release()
        super.onTerminate()
    }
}
