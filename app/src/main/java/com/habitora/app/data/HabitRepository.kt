package com.habitora.app.data

import com.habitora.app.domain.HabitUi
import com.habitora.app.domain.OverallStats
import com.habitora.app.domain.Streaks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class HabitRepository(
    private val habitDao: HabitDao,
    private val completionDao: CompletionDao,
) {
    private fun today(): LocalDate = LocalDate.now()

    /** Active habits with live stats. Re-emits when data changes. */
    fun observeHabits(): Flow<List<HabitUi>> =
        combine(habitDao.observeActive(), completionDao.observeAll()) { habits, completions ->
            val byHabit = completions.groupBy { it.habitId }
            habits.map { buildUi(it, byHabit[it.id].orEmpty()) }
        }

    fun observeHabit(id: Long): Flow<HabitUi?> =
        combine(habitDao.observeById(id), completionDao.observeAll()) { habit, completions ->
            habit?.let { h -> buildUi(h, completions.filter { it.habitId == id }) }
        }

    fun observeArchived(): Flow<List<HabitEntity>> = habitDao.observeArchived()

    fun observeOverall(): Flow<OverallStats> = observeHabits().map { list -> overall(list) }

    private fun buildUi(habit: HabitEntity, completions: List<CompletionEntity>): HabitUi {
        val t = today()
        val counts = completions.associate { it.epochDay to it.count }
        val doneDays = counts.filterValues { it >= habit.dailyGoal }.keys
        val todayCount = counts[t.toEpochDay()] ?: 0
        return HabitUi(
            habit = habit,
            todayCount = todayCount,
            doneToday = todayCount >= habit.dailyGoal,
            scheduledToday = Streaks.isScheduled(habit, t),
            weekDone = Streaks.doneInWeek(doneDays, t),
            streak = Streaks.compute(habit, doneDays, t),
            doneDays = doneDays,
            counts = counts,
            rate30 = Streaks.completionRate(habit, doneDays, t, 30),
            rate7 = Streaks.completionRate(habit, doneDays, t, 7),
            totalCompletions = doneDays.size,
        )
    }

    private fun overall(list: List<HabitUi>): OverallStats {
        val t = today()
        val dueToday = list.filter { it.scheduledToday }
        val intensity = HashMap<Long, Float>()
        val week = ArrayList<Triple<Long, Int, Int>>()

        for (offset in 119 downTo 0) {
            val d = t.minusDays(offset.toLong())
            val e = d.toEpochDay()
            val due = list.filter {
                e >= it.habit.startEpochDay && Streaks.isScheduled(it.habit, d)
            }
            val done = due.count { e in it.doneDays }
            if (due.isNotEmpty()) intensity[e] = done.toFloat() / due.size
            else if (list.any { e in it.doneDays }) intensity[e] = 1f
            if (offset < 7) week += Triple(e, done, due.size)
        }

        fun avg(f: (HabitUi) -> Float) = if (list.isEmpty()) 0f else list.map(f).average().toFloat()
        return OverallStats(
            activeHabits = list.size,
            completedToday = dueToday.count { it.doneToday },
            dueToday = dueToday.size,
            rate7 = avg { it.rate7 },
            rate30 = avg { it.rate30 },
            bestCurrentStreak = list.maxOfOrNull { it.streak.current } ?: 0,
            totalCompletions = list.sumOf { it.totalCompletions },
            dayIntensity = intensity,
            week = week,
        )
    }

    suspend fun getHabit(id: Long): HabitEntity? = habitDao.getById(id)

    suspend fun isDone(habitId: Long, epochDay: Long): Boolean {
        val habit = habitDao.getById(habitId) ?: return false
        return (completionDao.get(habitId, epochDay)?.count ?: 0) >= habit.dailyGoal
    }
    suspend fun activeHabits(): List<HabitEntity> = habitDao.getActive()

    suspend fun saveHabit(habit: HabitEntity): Long =
        if (habit.id == 0L) {
            habitDao.insert(habit.copy(sortOrder = habitDao.nextSortOrder()))
        } else {
            habitDao.update(habit)
            habit.id
        }

    suspend fun setArchived(id: Long, archived: Boolean) {
        habitDao.getById(id)?.let { habitDao.update(it.copy(archived = archived)) }
    }

    suspend fun deleteHabit(id: Long) {
        habitDao.getById(id)?.let { habitDao.delete(it) }
    }

    /** Check-off for simple habits: toggles between 0 and the full daily goal. */
    suspend fun toggle(habitId: Long, epochDay: Long) {
        val habit = habitDao.getById(habitId) ?: return
        val existing = completionDao.get(habitId, epochDay)
        if (existing != null && existing.count >= habit.dailyGoal) {
            completionDao.delete(habitId, epochDay)
        } else {
            completionDao.upsert(
                CompletionEntity(
                    id = existing?.id ?: 0,
                    habitId = habitId,
                    epochDay = epochDay,
                    count = habit.dailyGoal
                )
            )
        }
    }

    /** +1 / -1 for countable habits (e.g. glasses of water). */
    suspend fun adjustCount(habitId: Long, epochDay: Long, delta: Int) {
        val existing = completionDao.get(habitId, epochDay)
        val next = ((existing?.count ?: 0) + delta).coerceAtLeast(0)
        if (next == 0) {
            completionDao.delete(habitId, epochDay)
        } else {
            completionDao.upsert(
                CompletionEntity(
                    id = existing?.id ?: 0,
                    habitId = habitId,
                    epochDay = epochDay,
                    count = next
                )
            )
        }
    }

    /** Mark the habit fully done for a day (used by the notification action). */
    suspend fun markDone(habitId: Long, epochDay: Long) {
        val habit = habitDao.getById(habitId) ?: return
        val existing = completionDao.get(habitId, epochDay)
        completionDao.upsert(
            CompletionEntity(
                id = existing?.id ?: 0,
                habitId = habitId,
                epochDay = epochDay,
                count = habit.dailyGoal
            )
        )
    }

    suspend fun clearAllProgress() = completionDao.deleteAll()
}
