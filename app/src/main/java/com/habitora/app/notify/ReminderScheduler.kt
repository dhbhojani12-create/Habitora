package com.habitora.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.habitora.app.data.HabitEntity
import com.habitora.app.domain.Streaks
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class ReminderScheduler(private val context: Context) {

    private val alarmManager get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun pendingIntent(habitId: Long, flags: Int = 0): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SHOW
            putExtra(ReminderReceiver.EXTRA_HABIT_ID, habitId)
        }
        return PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Schedules (or cancels, if disabled) the next reminder for [habit]. */
    fun schedule(habit: HabitEntity) {
        if (!habit.reminderEnabled || habit.archived) {
            cancel(habit.id)
            return
        }
        val trigger = nextTrigger(habit, LocalDateTime.now()) ?: return
        val millis = trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = pendingIntent(habit.id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        // Inexact-but-doze-friendly alarm: no special exact-alarm permission needed.
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    fun cancel(habitId: Long) {
        pendingIntent(habitId, PendingIntent.FLAG_NO_CREATE)?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    fun rescheduleAll(habits: List<HabitEntity>) = habits.forEach { schedule(it) }

    companion object {
        /** First date/time strictly after [now] that matches the habit's schedule. */
        fun nextTrigger(habit: HabitEntity, now: LocalDateTime): LocalDateTime? {
            val time = LocalTime.of(habit.reminderMinutes / 60, habit.reminderMinutes % 60)
            var date: LocalDate = now.toLocalDate()
            repeat(8) {
                val candidate = LocalDateTime.of(date, time)
                if (candidate.isAfter(now) && Streaks.isScheduled(habit, date)) return candidate
                date = date.plusDays(1)
            }
            return null
        }
    }
}
