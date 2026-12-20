package com.habitora.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habitora.app.data.ScreenTimeReader
import com.habitora.app.data.TrackType
import com.habitora.app.domain.HabitUi
import com.habitora.app.domain.Streaks
import com.habitora.app.ui.HabitoraViewModel
import com.habitora.app.ui.components.HabitCard
import com.habitora.app.ui.components.ProgressRing
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay

private fun dueOn(habits: List<HabitUi>, date: LocalDate): List<HabitUi> =
    habits.filter { date.toEpochDay() >= it.habit.startEpochDay && Streaks.isScheduled(it.habit, date) }

private fun isDone(ui: HabitUi, date: LocalDate): Boolean =
    (ui.counts[date.toEpochDay()] ?: 0) >= ui.habit.dailyGoal

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Late night"
}

@Composable
fun TodayScreen(
    vm: HabitoraViewModel,
    padding: PaddingValues,
    onOpenHabit: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    val habits by vm.habits.collectAsState()
    val date by vm.selectedDate.collectAsState()
    val settings by vm.settings.collectAsState()
    val screenMinutes by vm.screenMinutes.collectAsState()
    val hasAccess by vm.hasUsageAccess.collectAsState()
    val context = LocalContext.current
    val today = LocalDate.now()

    // Keep the live screen-time reading fresh while this screen is open.
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            vm.refreshScreenTime()
        }
    }

    Box(Modifier.fillMaxSize().padding(padding)) {
        val list = habits
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text(
                        greeting(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (date == today) "Today" else date.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
            }

            item {
                DateStrip(
                    today = today,
                    selected = date,
                    habits = list.orEmpty(),
                    onSelect = vm::selectDate
                )
            }

            if (list == null) return@LazyColumn

            if (list.isEmpty()) {
                item { EmptyState(onAdd) }
                return@LazyColumn
            }

            if (!hasAccess && list.any { it.habit.trackType == TrackType.SCREEN_TIME_LIMIT }) {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        elevation = CardDefaults.cardElevation(0.dp),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Allow usage access", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Needed to measure your screen time. It stays on this phone.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = {
                                context.startActivity(ScreenTimeReader.settingsIntent(context))
                            }) { Text("Open settings") }
                        }
                    }
                }
            }

            item { SummaryCard(list, date) }

            val visible = list.filter { ui ->
                val scheduled = Streaks.isScheduled(ui.habit, date)
                val hide = settings.hideCompletedToday && scheduled && isDone(ui, date)
                !hide
            }.sortedBy { Streaks.isScheduled(it.habit, date).not() }

            items(visible, key = { it.habit.id }) { ui ->
                HabitCard(
                    ui = ui,
                    date = date,
                    onToggle = { vm.toggle(ui.habit.id, date) },
                    onAdjust = { vm.adjust(ui.habit.id, date, it) },
                    onOpen = { onOpenHabit(ui.habit.id) },
                    screenMinutes = screenMinutes,
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("New habit") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun DateStrip(
    today: LocalDate,
    selected: LocalDate,
    habits: List<HabitUi>,
    onSelect: (LocalDate) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (offset in 6 downTo 0) {
            val d = today.minusDays(offset.toLong())
            val isSelected = d == selected
            val due = dueOn(habits, d)
            val allDone = due.isNotEmpty() && due.all { isDone(it, d) }
            Column(
                Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onSelect(d) }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .width(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val fg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                Text(
                    d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = fg.copy(alpha = 0.7f),
                )
                Text(
                    d.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = fg,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                allDone -> if (isSelected) fg else MaterialTheme.colorScheme.secondary
                                else -> androidx.compose.ui.graphics.Color.Transparent
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(habits: List<HabitUi>, date: LocalDate) {
    // Limit habits are only judged once the day ends, so keep them out of today's tally.
    val due = dueOn(habits, date).filter {
        !(it.habit.trackType == TrackType.SCREEN_TIME_LIMIT && date == LocalDate.now())
    }
    val done = due.count { isDone(it, date) }
    val progress = if (due.isEmpty()) 0f else done.toFloat() / due.size
    val bestStreak = habits.maxOfOrNull { it.streak.current } ?: 0

    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = progress,
                color = MaterialTheme.colorScheme.primary,
                track = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                modifier = Modifier.size(84.dp),
                strokeWidth = 9.dp,
            ) {
                Text(
                    "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(18.dp))
            Column {
                Text(
                    when {
                        due.isEmpty() -> "Nothing scheduled"
                        done == due.size -> "All done — great work! 🎉"
                        else -> "$done of ${due.size} done"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    when {
                        due.isEmpty() -> "Enjoy the rest day."
                        done == due.size -> "Come back tomorrow to keep it going."
                        else -> "${due.size - done} to go" +
                            if (bestStreak > 1) " · best streak 🔥 $bestStreak" else ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🌱", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Text("Plant your first habit", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            "Small actions, repeated daily, compound into big change.\nTap “New habit” to begin.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
