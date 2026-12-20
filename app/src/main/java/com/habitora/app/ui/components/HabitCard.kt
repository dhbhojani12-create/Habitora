package com.habitora.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitora.app.data.Frequency
import com.habitora.app.data.ScreenTimeReader
import com.habitora.app.data.TrackType
import com.habitora.app.domain.HabitUi
import com.habitora.app.domain.Streaks
import java.time.LocalDate

fun streakLabel(ui: HabitUi): String {
    val s = ui.streak
    val base = if (s.current > 0) "🔥 ${s.current} ${s.unit}${if (s.current == 1) "" else "s"}" else "Start your streak"
    return if (ui.habit.frequency == Frequency.WEEKLY_TARGET) {
        "$base · ${ui.weekDone}/${ui.habit.weeklyTarget} this week"
    } else base
}

@Composable
fun HabitCard(
    ui: HabitUi,
    date: LocalDate,
    onToggle: () -> Unit,
    onAdjust: (Int) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    screenMinutes: Int? = null,
) {
    val habit = ui.habit
    val accent = habitColor(habit.colorIndex)
    val count = ui.counts[date.toEpochDay()] ?: 0
    val goal = habit.dailyGoal
    val done = count >= goal
    val scheduled = Streaks.isScheduled(habit, date)
    val haptic = LocalHapticFeedback.current

    val isLimit = habit.trackType == TrackType.SCREEN_TIME_LIMIT
    val isToday = date == LocalDate.now()
    val limit = habit.limitMinutes
    val over = isLimit && isToday && screenMinutes != null && screenMinutes > limit
    val ringProgress = when {
        isLimit && isToday ->
            if (screenMinutes == null || limit <= 0) 0f else screenMinutes.toFloat() / limit
        isLimit -> if (done) 1f else 0f
        goal <= 0 -> 0f
        else -> count.toFloat() / goal
    }
    val ringColor = if (over) MaterialTheme.colorScheme.error else accent

    val container by animateColorAsState(
        if (done) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        label = "container"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, if (done) accent.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProgressRing(
                progress = ringProgress,
                color = ringColor,
                modifier = Modifier.size(54.dp),
                strokeWidth = 4.dp,
                track = accent.copy(alpha = 0.16f),
            ) {
                Text(habit.emoji, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        !scheduled -> "Rest day"
                        isLimit && !isToday ->
                            if (done) "Under ${ScreenTimeReader.format(limit)} ✓" else "Limit not met"
                        isLimit && screenMinutes == null -> "Usage access needed"
                        isLimit && over ->
                            "Over by ${ScreenTimeReader.format(screenMinutes!! - limit)} today"
                        isLimit ->
                            "${ScreenTimeReader.format(screenMinutes!!)} used · " +
                                "${ScreenTimeReader.format(limit - screenMinutes)} left"
                        goal > 1 -> "$count / $goal ${habit.unit.ifBlank { "times" }}"
                        else -> streakLabel(ui)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if ((goal > 1 || isLimit) && scheduled) {
                    Text(
                        streakLabel(ui),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (isLimit) {
                LimitBadge(done = done, over = over, accent = accent)
            } else if (goal <= 1) {
                CheckButton(done = done, accent = accent) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggle()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onAdjust(-1) }, enabled = count > 0) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                    }
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAdjust(1)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (done) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = "Increase",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LimitBadge(done: Boolean, over: Boolean, accent: Color) {
    val tint = if (over) MaterialTheme.colorScheme.error else accent
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (done) accent else tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            when {
                done -> Icons.Filled.Check
                over -> Icons.Filled.Warning
                else -> Icons.Filled.PhoneAndroid
            },
            contentDescription = null,
            tint = if (done) Color.White else tint
        )
    }
}

@Composable
fun CheckButton(done: Boolean, accent: Color, onClick: () -> Unit) {
    val fill by animateColorAsState(if (done) accent else Color.Transparent, label = "fill")
    val scale by animateFloatAsState(
        if (done) 1f else 0.94f,
        spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "scale"
    )
    Box(
        Modifier
            .size(44.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(fill)
            .border(2.dp, if (done) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (done) Icon(Icons.Filled.Check, contentDescription = "Done", tint = Color.White)
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
