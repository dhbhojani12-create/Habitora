package com.habitora.app.domain

import com.habitora.app.data.Frequency
import com.habitora.app.data.HabitEntity
import java.time.DayOfWeek
import java.time.LocalDate

data class StreakInfo(val current: Int, val best: Int, val unit: String)

object Streaks {

    /** Is this habit due on [date]? WEEKLY_TARGET habits can be done any day. */
    fun isScheduled(habit: HabitEntity, date: LocalDate): Boolean = when (habit.frequency) {
        Frequency.DAILY, Frequency.WEEKLY_TARGET -> true
        Frequency.SPECIFIC_DAYS -> (habit.daysMask shr (date.dayOfWeek.value - 1)) and 1 == 1
    }

    fun weekStart(date: LocalDate): LocalDate =
        date.minusDays((date.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())

    /**
     * [doneDays] holds epoch days on which the daily goal was met.
     *
     * Daily / specific-day habits: streak counts consecutive *scheduled* days done.
     * Today never breaks a streak while it is still open.
     * Weekly-target habits: streak counts consecutive weeks (Mon-Sun) that hit the target.
     */
    fun compute(habit: HabitEntity, doneDays: Set<Long>, today: LocalDate): StreakInfo {
        val start = LocalDate.ofEpochDay(
            minOf(habit.startEpochDay, doneDays.minOrNull() ?: habit.startEpochDay)
        )
        return if (habit.frequency == Frequency.WEEKLY_TARGET) {
            weekly(habit, doneDays, start, today)
        } else {
            daily(habit, doneDays, start, today)
        }
    }

    private fun daily(
        habit: HabitEntity,
        done: Set<Long>,
        start: LocalDate,
        today: LocalDate
    ): StreakInfo {
        // Current streak: walk backwards from today.
        var current = 0
        var d = today
        if (isScheduled(habit, today) && today.toEpochDay() !in done) d = today.minusDays(1)
        while (!d.isBefore(start)) {
            if (!isScheduled(habit, d)) {
                d = d.minusDays(1)
                continue
            }
            if (d.toEpochDay() in done) {
                current++
                d = d.minusDays(1)
            } else break
        }

        // Best streak: walk forwards.
        var best = 0
        var run = 0
        d = start
        while (!d.isAfter(today)) {
            if (isScheduled(habit, d)) {
                if (d.toEpochDay() in done) {
                    run++
                    if (run > best) best = run
                } else if (d != today) {
                    run = 0
                }
            }
            d = d.plusDays(1)
        }
        return StreakInfo(current, maxOf(best, current), "day")
    }

    private fun weekly(
        habit: HabitEntity,
        done: Set<Long>,
        start: LocalDate,
        today: LocalDate
    ): StreakInfo {
        val perWeek = done.groupingBy { weekStart(LocalDate.ofEpochDay(it)).toEpochDay() }.eachCount()
        val target = habit.weeklyTarget.coerceAtLeast(1)
        fun hit(w: LocalDate) = (perWeek[w.toEpochDay()] ?: 0) >= target

        var current = 0
        var w = weekStart(today)
        if (!hit(w)) w = w.minusWeeks(1)
        val firstWeek = weekStart(start)
        while (!w.isBefore(firstWeek) && hit(w)) {
            current++
            w = w.minusWeeks(1)
        }

        var best = 0
        var run = 0
        w = firstWeek
        val thisWeek = weekStart(today)
        while (!w.isAfter(thisWeek)) {
            if (hit(w)) {
                run++
                if (run > best) best = run
            } else if (w != thisWeek) {
                run = 0
            }
            w = w.plusWeeks(1)
        }
        return StreakInfo(current, maxOf(best, current), "week")
    }

    /** Number of completed days inside the Mon-Sun week containing [date]. */
    fun doneInWeek(done: Set<Long>, date: LocalDate): Int {
        val ws = weekStart(date).toEpochDay()
        return done.count { it in ws..(ws + 6) }
    }

    /**
     * Completion rate over the last [days] days ending today, 0f..1f.
     * Scheduled days only; weekly-target habits are measured against their
     * proportional share of the target.
     */
    fun completionRate(
        habit: HabitEntity,
        done: Set<Long>,
        today: LocalDate,
        days: Int
    ): Float {
        val habitStart = LocalDate.ofEpochDay(habit.startEpochDay)
        val from = maxOf(today.minusDays((days - 1).toLong()), habitStart)
        if (from.isAfter(today)) return 0f
        var expected = 0f
        var achieved = 0f
        var d = from
        val perDayShare = habit.weeklyTarget.coerceAtLeast(1) / 7f
        while (!d.isAfter(today)) {
            if (habit.frequency == Frequency.WEEKLY_TARGET) {
                expected += perDayShare
                if (d.toEpochDay() in done) achieved += 1f
            } else if (isScheduled(habit, d)) {
                expected += 1f
                if (d.toEpochDay() in done) achieved += 1f
            }
            d = d.plusDays(1)
        }
        return if (expected <= 0f) 0f else (achieved / expected).coerceIn(0f, 1f)
    }
}
