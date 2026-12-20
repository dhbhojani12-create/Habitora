package com.habitora.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.habitora.app.ui.HabitoraViewModel
import com.habitora.app.ui.components.Heatmap
import com.habitora.app.ui.components.StatTile
import com.habitora.app.ui.components.WeekBars
import com.habitora.app.ui.components.habitColor

@Composable
fun InsightsScreen(vm: HabitoraViewModel, padding: PaddingValues, onOpenHabit: (Long) -> Unit) {
    val stats by vm.overall.collectAsState()
    val habits by vm.habits.collectAsState()
    val s = stats
    val list = habits.orEmpty()
    val primary = MaterialTheme.colorScheme.primary

    LazyColumn(
        Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Text("Insights", style = MaterialTheme.typography.headlineMedium) }

        if (s == null || list.isEmpty()) {
            item {
                Text(
                    "Add a few habits and complete them for a few days — your trends will show up here.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@LazyColumn
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("This week", "${(s.rate7 * 100).toInt()}%", Modifier.weight(1f))
                StatTile("Last 30 days", "${(s.rate30 * 100).toInt()}%", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Best live streak", "🔥 ${s.bestCurrentStreak}", Modifier.weight(1f))
                StatTile("Check-ins ever", "${s.totalCompletions}", Modifier.weight(1f))
            }
        }

        item {
            ChartCard("Past 7 days") {
                WeekBars(s.week, primary)
            }
        }

        item {
            ChartCard("Consistency · 17 weeks") {
                Heatmap(s.dayIntensity, primary, weeks = 17)
            }
        }

        item { Text("Habit ranking · 30 days", style = MaterialTheme.typography.titleMedium) }

        val ranked = list.sortedByDescending { it.rate30 }
        items(ranked.size) { i ->
            val ui = ranked[i]
            val accent = habitColor(ui.habit.colorIndex)
            Card(
                onClick = { onOpenHabit(ui.habit.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(0.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ui.habit.emoji, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(10.dp))
                        Text(ui.habit.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text("${(ui.rate30 * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { ui.rate30 },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.small),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.16f),
                        drawStopIndicator = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
