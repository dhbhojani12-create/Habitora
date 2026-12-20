package com.habitora.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Frequency { DAILY, SPECIFIC_DAYS, WEEKLY_TARGET }

/** MANUAL = user taps to record. SCREEN_TIME_LIMIT = auto-tracked from phone usage. */
enum class TrackType { MANUAL, SCREEN_TIME_LIMIT }

/**
 * A habit definition.
 *
 * [daysMask] bit 0 = Monday ... bit 6 = Sunday (used by SPECIFIC_DAYS).
 * [weeklyTarget] is used by WEEKLY_TARGET ("3 times a week").
 * [dailyGoal] is how many times per day it must be done to count as complete
 * (e.g. 8 glasses of water). 1 for a simple check-off habit.
 * [startEpochDay] is the first day the habit is tracked, so history before
 * creation never counts as a miss.
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String = "",
    val emoji: String = "✅",
    val colorIndex: Int = 0,
    val frequency: Frequency = Frequency.DAILY,
    val daysMask: Int = ALL_DAYS_MASK,
    val weeklyTarget: Int = 3,
    val dailyGoal: Int = 1,
    val unit: String = "",
    val reminderEnabled: Boolean = false,
    val reminderMinutes: Int = 9 * 60,
    val startEpochDay: Long,
    val archived: Boolean = false,
    val sortOrder: Int = 0,
    val trackType: TrackType = TrackType.MANUAL,
    /** Daily screen-time allowance in minutes (SCREEN_TIME_LIMIT only). */
    val limitMinutes: Int = 180,
) {
    companion object {
        const val ALL_DAYS_MASK = 0b1111111
    }
}

@Entity(
    tableName = "completions",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId", "epochDay"], unique = true)]
)
data class CompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val epochDay: Long,
    val count: Int = 1,
)
