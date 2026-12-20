package com.habitora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habitora.app.data.Frequency
import com.habitora.app.data.ScreenTimeReader
import com.habitora.app.data.TrackType
import com.habitora.app.domain.HabitUi
import com.habitora.app.domain.Streaks
import com.habitora.app.ui.HabitoraViewModel
import com.habitora.app.ui.components.Heatmap
import com.habitora.app.ui.components.StatTile
import com.habitora.app.ui.components.habitColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HabitDetailScreen(
    vm: HabitoraViewModel,
    habitId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    val ui by vm.habitFlow(habitId).collectAsState(initial = null)
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val current = ui
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "More") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text("Archive") }, onClick = {
                        menu = false
                        vm.archive(habitId, true)
                        onBack()
                    })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; confirmDelete = true })
                }
            }
        }

        if (current == null) return@Column
        val habit = current.habit
        val accent = habitColor(habit.colorIndex)

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) { Text(habit.emoji, style = MaterialTheme.typography.headlineMedium) }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(habit.name, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        scheduleSummary(current),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (habit.note.isNotBlank()) {
                Text(
                    "“${habit.note}”",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    "Current streak",
                    "${current.streak.current} ${current.streak.unit}${if (current.streak.current == 1) "" else "s"}",
                    Modifier.weight(1f), accent
                )
                StatTile(
                    "Best streak",
                    "${current.streak.best} ${current.streak.unit}${if (current.streak.best == 1) "" else "s"}",
                    Modifier.weight(1f), accent
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Last 30 days", "${(current.rate30 * 100).toInt()}%", Modifier.weight(1f), accent)
                StatTile("Total completed", "${current.totalCompletions}", Modifier.weight(1f), accent)
            }

            Text("History", style = MaterialTheme.typography.titleMedium)
            MonthCalendar(current, accent) { date -> vm.toggle(habitId, date) }

            Text("Last 17 weeks", style = MaterialTheme.typography.titleMedium)
            Heatmap(
                intensity = current.doneDays.associateWith { 1f },
                color = accent,
                weeks = 17,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete habit?") },
            text = { Text("This permanently removes the habit and all of its history.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete(habitId)
                    onBack()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

private fun scheduleSummary(ui: HabitUi): String {
    val h = ui.habit
    if (h.trackType == TrackType.SCREEN_TIME_LIMIT) {
        return "Under ${ScreenTimeReader.format(h.limitMinutes)} of screen time a day"
    }
    val freq = when (h.frequency) {
        Frequency.DAILY -> "Every day"
        Frequency.WEEKLY_TARGET -> "${h.weeklyTarget}× per week"
        Frequency.SPECIFIC_DAYS -> {
            val names = (0..6).filter { (h.daysMask shr it) and 1 == 1 }
                .joinToString(", ") {
                    java.time.DayOfWeek.of(it + 1).getDisplayName(TextStyle.SHORT, Locale.getDefault())
                }
            names
        }
    }
    val goal = if (h.dailyGoal > 1) " · ${h.dailyGoal} ${h.unit.ifBlank { "times" }}/day" else ""
    val rem = if (h.reminderEnabled) " · ⏰ ${formatMinutes(h.reminderMinutes)}" else ""
    return freq + goal + rem
}

@Composable
private fun MonthCalendar(ui: HabitUi, accent: Color, onToggle: (LocalDate) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()
    val start = LocalDate.ofEpochDay(ui.habit.startEpochDay)

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month = month.minusMonths(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium
            )
            IconButton(
                onClick = { month = month.plusMonths(1) },
                enabled = month < YearMonth.now()
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        Row(Modifier.fillMaxWidth()) {
            (1..7).forEach {
                Text(
                    java.time.DayOfWeek.of(it).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - 1
        val totalCells = ((leading + month.lengthOfMonth() + 6) / 7) * 7
        for (rowIndex in 0 until totalCells / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayNumber = rowIndex * 7 + col - leading + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (dayNumber in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayNumber)
                            val done = date.toEpochDay() in ui.doneDays
                            val future = date.isAfter(today)
                            val tracked = !date.isBefore(start)
                            val scheduled = Streaks.isScheduled(ui.habit, date)
                            val editable = !future
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(if (done) accent else Color.Transparent)
                                    .then(
                                        if (!done && date == today) Modifier.border(2.dp, accent, CircleShape)
                                        else Modifier
                                    )
                                    .clickable(enabled = editable) { onToggle(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    dayNumber.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        done -> Color.White
                                        future || !tracked || !scheduled ->
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
