package com.habitora.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.habitora.app.HabitoraApp
import com.habitora.app.data.AppSettings
import com.habitora.app.data.HabitEntity
import com.habitora.app.data.ThemeMode
import com.habitora.app.domain.HabitUi
import com.habitora.app.domain.OverallStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class HabitoraViewModel(app: Application) : AndroidViewModel(app) {
    private val habitoraApp = app as HabitoraApp
    private val repo = habitoraApp.repository
    private val scheduler = habitoraApp.reminderScheduler
    private val settingsStore = habitoraApp.settingsStore

    val habits: StateFlow<List<HabitUi>?> = repo.observeHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val overall: StateFlow<OverallStats?> = repo.observeOverall()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val archived: StateFlow<List<HabitEntity>> = repo.observeArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<AppSettings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val screenTime = habitoraApp.screenTimeReader

    /** Minutes of phone use today; null when Usage Access hasn't been granted. */
    val screenMinutes = MutableStateFlow<Int?>(null)
    val hasUsageAccess = MutableStateFlow(false)

    /** Re-reads permission and today's usage, then judges any finished days. */
    fun refreshScreenTime() = viewModelScope.launch {
        val granted = withContext(Dispatchers.IO) { screenTime.hasPermission() }
        hasUsageAccess.value = granted
        if (!granted) {
            screenMinutes.value = null
            return@launch
        }
        screenMinutes.value = withContext(Dispatchers.IO) { screenTime.minutesToday() }
        withContext(Dispatchers.IO) { repo.syncScreenTimeHabits() }
    }

    /** Day shown on the Today screen (can be moved back up to 6 days to backfill). */
    val selectedDate = MutableStateFlow(LocalDate.now())

    fun selectDate(date: LocalDate) {
        val today = LocalDate.now()
        if (!date.isAfter(today) && !date.isBefore(today.minusDays(6))) selectedDate.value = date
    }

    fun habitFlow(id: Long) = repo.observeHabit(id)

    fun toggle(habitId: Long, date: LocalDate) = viewModelScope.launch {
        repo.toggle(habitId, date.toEpochDay())
    }

    fun adjust(habitId: Long, date: LocalDate, delta: Int) = viewModelScope.launch {
        repo.adjustCount(habitId, date.toEpochDay(), delta)
    }

    fun save(habit: HabitEntity, onSaved: () -> Unit = {}) = viewModelScope.launch {
        val id = repo.saveHabit(habit)
        repo.getHabit(id)?.let { scheduler.schedule(it) }
        onSaved()
    }

    fun archive(id: Long, archived: Boolean) = viewModelScope.launch {
        repo.setArchived(id, archived)
        repo.getHabit(id)?.let { scheduler.schedule(it) }
    }

    fun delete(id: Long) = viewModelScope.launch {
        scheduler.cancel(id)
        repo.deleteHabit(id)
    }

    fun resetProgress() = viewModelScope.launch { repo.clearAllProgress() }

    suspend fun load(id: Long): HabitEntity? = repo.getHabit(id)

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settingsStore.setThemeMode(mode) }
    fun setDynamic(enabled: Boolean) = viewModelScope.launch { settingsStore.setDynamicColor(enabled) }
    fun setHideCompleted(enabled: Boolean) = viewModelScope.launch { settingsStore.setHideCompleted(enabled) }
}
