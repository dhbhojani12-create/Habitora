package com.habitora.app

import android.app.Application
import com.habitora.app.data.HabitRepository
import com.habitora.app.data.HabitoraDatabase
import com.habitora.app.data.ScreenTimeReader
import com.habitora.app.data.SettingsStore
import com.habitora.app.notify.Notifications
import com.habitora.app.notify.ReminderScheduler
import com.habitora.app.widget.HabitWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** Tiny manual DI container — keeps the project dependency-free of Hilt/Koin. */
class HabitoraApp : Application() {

    val database by lazy { HabitoraDatabase.build(this) }
    val screenTimeReader by lazy { ScreenTimeReader(this) }
    val repository by lazy {
        HabitRepository(
            database.habitDao(),
            database.completionDao(),
            screenTimeReader,
            getSharedPreferences("habitora_sync", MODE_PRIVATE)
        )
    }
    val settingsStore by lazy { SettingsStore(this) }
    val reminderScheduler by lazy { ReminderScheduler(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannel(this)
        // Keep any placed home screen widgets in sync with the database.
        appScope.launch {
            repository.observeHabits().debounce(400).collect {
                runCatching { HabitWidget().updateAll(this@HabitoraApp) }
            }
        }
    }
}
