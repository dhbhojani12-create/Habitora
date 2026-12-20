package com.habitora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.habitora.app.data.Frequency
import com.habitora.app.data.HabitEntity
import com.habitora.app.data.ScreenTimeReader
import com.habitora.app.data.TrackType
import com.habitora.app.domain.Palette
import com.habitora.app.ui.HabitoraViewModel
import com.habitora.app.ui.components.habitColor
import java.time.LocalDate
import java.util.Locale

private val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditHabitScreen(
    vm: HabitoraViewModel,
    habitId: Long?,
    onClose: () -> Unit,
    requestNotificationPermission: () -> Unit,
) {
    var loaded by remember { mutableStateOf(habitId == null) }
    var base by remember { mutableStateOf<HabitEntity?>(null) }

    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(Palette.emojis.first()) }
    var colorIndex by remember { mutableStateOf(0) }
    var frequency by remember { mutableStateOf(Frequency.DAILY) }
    var daysMask by remember { mutableStateOf(HabitEntity.ALL_DAYS_MASK) }
    var weeklyTarget by remember { mutableStateOf(3) }
    var dailyGoal by remember { mutableStateOf(1) }
    var unit by remember { mutableStateOf("") }
    var reminder by remember { mutableStateOf(false) }
    var reminderMinutes by remember { mutableStateOf(9 * 60) }
    var showTime by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var trackType by remember { mutableStateOf(TrackType.MANUAL) }
    var limitMinutes by remember { mutableStateOf(180) }
    val hasAccess by vm.hasUsageAccess.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(habitId) {
        if (habitId != null) {
            vm.load(habitId)?.let { h ->
                base = h
                name = h.name; note = h.note; emoji = h.emoji; colorIndex = h.colorIndex
                frequency = h.frequency; daysMask = h.daysMask; weeklyTarget = h.weeklyTarget
                dailyGoal = h.dailyGoal; unit = h.unit
                reminder = h.reminderEnabled; reminderMinutes = h.reminderMinutes
                trackType = h.trackType; limitMinutes = h.limitMinutes
            }
            loaded = true
        }
    }

    val accent = habitColor(colorIndex)

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                if (habitId == null) "New habit" else "Edit habit",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
        }

        if (!loaded) return@Column

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Preview + name
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) { Text(emoji, style = MaterialTheme.typography.headlineMedium) }
                Spacer(Modifier.width(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); nameError = false },
                    label = { Text("Habit name") },
                    singleLine = true,
                    isError = nameError,
                    supportingText = { if (nameError) Text("Give your habit a name") },
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(120) },
                label = { Text("Motivation (optional)") },
                placeholder = { Text("Why does this matter to you?") },
                modifier = Modifier.fillMaxWidth(),
            )

            Section("Icon") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Palette.emojis.forEach { e ->
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (e == emoji) accent.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .then(
                                    if (e == emoji) Modifier.border(2.dp, accent, CircleShape) else Modifier
                                )
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center
                        ) { Text(e, style = MaterialTheme.typography.titleLarge) }
                    }
                }
            }

            Section("Colour") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Palette.colors.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .clickable { colorIndex = i },
                            contentAlignment = Alignment.Center
                        ) {
                            if (i == colorIndex) Icon(Icons.Filled.Check, null, tint = Color.White)
                        }
                    }
                }
            }

            Section("Tracking") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = trackType == TrackType.MANUAL,
                        onClick = { trackType = TrackType.MANUAL },
                        label = { Text("I tap to record") },
                    )
                    FilterChip(
                        selected = trackType == TrackType.SCREEN_TIME_LIMIT,
                        onClick = { trackType = TrackType.SCREEN_TIME_LIMIT },
                        label = { Text("Screen time limit") },
                    )
                }
                if (trackType == TrackType.SCREEN_TIME_LIMIT) {
                    Spacer(Modifier.height(12.dp))
                    Stepper(
                        label = "Daily limit",
                        value = limitMinutes,
                        range = 15..1440,
                        onChange = { limitMinutes = it },
                        step = 15,
                        display = { ScreenTimeReader.format(it) },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Habitora reads your phone's screen time on this device only. " +
                            "A day counts once it ends with your use under the limit.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!hasAccess) {
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            context.startActivity(ScreenTimeReader.settingsIntent(context))
                        }) { Text("Allow usage access") }
                    }
                }
            }

            if (trackType == TrackType.MANUAL) {
            Section("How often") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Frequency.DAILY to "Every day",
                        Frequency.SPECIFIC_DAYS to "Certain days",
                        Frequency.WEEKLY_TARGET to "X per week",
                    ).forEach { (f, label) ->
                        FilterChip(
                            selected = frequency == f,
                            onClick = { frequency = f },
                            label = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                when (frequency) {
                    Frequency.SPECIFIC_DAYS -> Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dayLetters.forEachIndexed { i, letter ->
                            val on = (daysMask shr i) and 1 == 1
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (on) accent else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable {
                                        val next = daysMask xor (1 shl i)
                                        if (next != 0) daysMask = next // keep at least one day
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    letter,
                                    color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    Frequency.WEEKLY_TARGET -> Stepper(
                        label = "Times per week",
                        value = weeklyTarget,
                        range = 1..7,
                        onChange = { weeklyTarget = it }
                    )
                    Frequency.DAILY -> Unit
                }
            }

            Section("Daily goal") {
                Stepper(
                    label = if (dailyGoal == 1) "Just check it off" else "Times per day",
                    value = dailyGoal,
                    range = 1..99,
                    onChange = { dailyGoal = it }
                )
                if (dailyGoal > 1) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it.take(14) },
                        label = { Text("Unit (e.g. glasses, pages)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Section("Reminder") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Remind me", style = MaterialTheme.typography.bodyLarge)
                        if (reminder) {
                            Text(
                                formatMinutes(reminderMinutes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent,
                                modifier = Modifier.clickable { showTime = true }
                            )
                        }
                    }
                    Switch(
                        checked = reminder,
                        onCheckedChange = {
                            reminder = it
                            if (it) requestNotificationPermission()
                        }
                    )
                }
            }

            }

            Spacer(Modifier.height(8.dp))
        }

        Button(
            onClick = {
                if (name.isBlank()) {
                    nameError = true
                    return@Button
                }
                val limitMode = trackType == TrackType.SCREEN_TIME_LIMIT
                val habit = (base ?: HabitEntity(
                    name = name,
                    startEpochDay = LocalDate.now().toEpochDay()
                )).copy(
                    name = name.trim(),
                    note = note.trim(),
                    emoji = emoji,
                    colorIndex = colorIndex,
                    frequency = if (limitMode) Frequency.DAILY else frequency,
                    daysMask = daysMask,
                    weeklyTarget = weeklyTarget,
                    dailyGoal = if (limitMode) 1 else dailyGoal,
                    unit = if (!limitMode && dailyGoal > 1) unit.trim() else "",
                    reminderEnabled = !limitMode && reminder,
                    reminderMinutes = reminderMinutes,
                    trackType = trackType,
                    limitMinutes = limitMinutes,
                )
                vm.save(habit, onSaved = onClose)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding()
                .height(54.dp),
        ) {
            Text(if (habitId == null) "Create habit" else "Save changes", style = MaterialTheme.typography.titleMedium)
        }
    }

    if (showTime) {
        val state = rememberTimePickerState(
            initialHour = reminderMinutes / 60,
            initialMinute = reminderMinutes % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    reminderMinutes = state.hour * 60 + state.minute
                    showTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } },
            title = { Text("Reminder time") },
            text = { TimePicker(state = state) }
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        content()
    }
}

@Composable
private fun Stepper(
    label: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
    step: Int = 1,
    display: (Int) -> String = { it.toString() },
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        IconButton(onClick = { if (value - step >= range.first) onChange(value - step) }) {
            Icon(Icons.Filled.Remove, contentDescription = "Less")
        }
        Text(display(value), style = MaterialTheme.typography.titleMedium, modifier = Modifier.widthIn(min = 28.dp))
        IconButton(onClick = { if (value + step <= range.last) onChange(value + step) }) {
            Icon(Icons.Filled.Add, contentDescription = "More")
        }
    }
}

fun formatMinutes(total: Int): String {
    val h = total / 60
    val m = total % 60
    val suffix = if (h < 12) "AM" else "PM"
    val h12 = when (val x = h % 12) { 0 -> 12; else -> x }
    return String.format(Locale.getDefault(), "%d:%02d %s", h12, m, suffix)
}
