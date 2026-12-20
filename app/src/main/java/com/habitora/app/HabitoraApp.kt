package com.habitora.app

import android.app.Application
import com.habitora.app.data.HabitRepository
import com.habitora.app.data.HabitoraDatabase
import com.habitora.app.data.SettingsStore
import com.habitora.app.notify.Notifications
import com.habitora.app.notify.ReminderScheduler

/** Tiny manual DI container — keeps the project dependency-free of Hilt/Koin. */
class HabitoraApp : Application() {

    val database by lazy { HabitoraDatabase.build(this) }
    val repository by lazy { HabitRepository(database.habitDao(), database.completionDao()) }
    val settingsStore by lazy { SettingsStore(this) }
    val reminderScheduler by lazy { ReminderScheduler(this) }

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannel(this)
    }
}
