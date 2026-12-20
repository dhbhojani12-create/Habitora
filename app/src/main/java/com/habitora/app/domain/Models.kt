package com.habitora.app.domain

import com.habitora.app.data.HabitEntity

/** A habit joined with everything the UI needs to render it for a given day. */
data class HabitUi(
    val habit: HabitEntity,
    val todayCount: Int,
    val doneToday: Boolean,
    val scheduledToday: Boolean,
    val weekDone: Int,
    val streak: StreakInfo,
    val doneDays: Set<Long>,
    val counts: Map<Long, Int>,
    val rate30: Float,
    val rate7: Float,
    val totalCompletions: Int,
)

data class OverallStats(
    val activeHabits: Int,
    val completedToday: Int,
    val dueToday: Int,
    val rate7: Float,
    val rate30: Float,
    val bestCurrentStreak: Int,
    val totalCompletions: Int,
    /** epochDay -> fraction of due habits finished that day (0f..1f) for the heatmap. */
    val dayIntensity: Map<Long, Float>,
    /** Last 7 days, oldest first: (epochDay, finished, due). */
    val week: List<Triple<Long, Int, Int>>,
)

object Palette {
    /** Accent colours as ARGB longs, indexed by HabitEntity.colorIndex. */
    val colors = listOf(
        0xFF6C5CE7, // violet
        0xFF00B894, // mint
        0xFFFF7675, // coral
        0xFFFDCB6E, // amber
        0xFF0984E3, // blue
        0xFFE84393, // pink
        0xFF00CEC9, // teal
        0xFFFD79A8, // rose
        0xFF55EFC4, // lime
        0xFFA29BFE, // lavender
    )

    val emojis = listOf(
        "💧", "🏃", "📚", "🧘", "💪", "🥗", "😴", "✍️", "🎸", "🧠",
        "🚭", "💊", "🪥", "🚶", "🧹", "🌱", "☀️", "📵", "🙏", "💰",
    )
}
