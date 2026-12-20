package com.habitora.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.update
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNight
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.habitora.app.HabitoraApp
import com.habitora.app.MainActivity
import com.habitora.app.data.ScreenTimeReader
import com.habitora.app.data.TrackType
import com.habitora.app.domain.HabitUi
import com.habitora.app.domain.Streaks
import com.habitora.app.ui.components.habitColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** One row on the widget. */
data class WidgetItem(
    val id: Long,
    val title: String,
    val status: String,
    val indicator: String,
    val filled: Boolean,
    val color: Color,
    val tappable: Boolean,
    val countsTowardTotal: Boolean,
    val done: Boolean,
)

private val DangerColor = Color(0xFFE5484D)

class HabitWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as HabitoraApp
        val today = LocalDate.now()
        val habits = app.repository.observeHabits().first()
        val minutes = withContext(Dispatchers.IO) { app.screenTimeReader.minutesToday() }

        val items = habits
            .filter {
                today.toEpochDay() >= it.habit.startEpochDay && Streaks.isScheduled(it.habit, today)
            }
            .map { toItem(it, today, minutes) }

        provideContent { WidgetContent(items) }
    }

    private fun toItem(ui: HabitUi, today: LocalDate, screenMinutes: Int?): WidgetItem {
        val habit = ui.habit
        val accent = habitColor(habit.colorIndex)
        val title = "${habit.emoji} ${habit.name}"

        if (habit.trackType == TrackType.SCREEN_TIME_LIMIT) {
            val limit = habit.limitMinutes
            return when {
                screenMinutes == null -> WidgetItem(
                    habit.id, title, "Allow access", "", false, accent,
                    tappable = false, countsTowardTotal = false, done = false
                )
                screenMinutes > limit -> WidgetItem(
                    habit.id, title,
                    "${ScreenTimeReader.format(screenMinutes)} / ${ScreenTimeReader.format(limit)}",
                    "!", true, DangerColor,
                    tappable = false, countsTowardTotal = false, done = false
                )
                else -> WidgetItem(
                    habit.id, title,
                    "${ScreenTimeReader.format(screenMinutes)} / ${ScreenTimeReader.format(limit)}",
                    "", false, accent,
                    tappable = false, countsTowardTotal = false, done = false
                )
            }
        }

        val count = ui.counts[today.toEpochDay()] ?: 0
        val goal = habit.dailyGoal
        val done = count >= goal
        val status = when {
            goal > 1 -> "$count/$goal"
            ui.streak.current > 0 -> "🔥 ${ui.streak.current}"
            else -> ""
        }
        val indicator = when {
            done -> "✓"
            goal > 1 && count > 0 -> count.toString()
            else -> ""
        }
        return WidgetItem(
            habit.id, title, status, indicator, filled = done, color = accent,
            tappable = true, countsTowardTotal = true, done = done
        )
    }
}

@Composable
private fun WidgetContent(items: List<WidgetItem>) {
    val background = DayNight(day = Color(0xFFFFFFFF), night = Color(0xFF171A21))
    val primaryText = DayNight(day = Color(0xFF1A1B22), night = Color(0xFFE7E7EE))
    val secondaryText = DayNight(day = Color(0xFF5B5C6B), night = Color(0xFFA6A8B8))

    val total = items.count { it.countsTowardTotal }
    val finished = items.count { it.countsTowardTotal && it.done }

    Column(
        GlanceModifier
            .fillMaxSize()
            .background(background)
            .cornerRadius(22.dp)
            .appWidgetBackground()
            .padding(12.dp)
    ) {
        Row(
            GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Habitora",
                style = TextStyle(color = primaryText, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight()
            )
            if (total > 0) {
                Text(
                    "$finished / $total done",
                    style = TextStyle(color = secondaryText, fontSize = 13.sp)
                )
            }
        }
        Spacer(GlanceModifier.height(6.dp))

        if (items.isEmpty()) {
            Text(
                "No habits for today",
                style = TextStyle(color = secondaryText, fontSize = 14.sp)
            )
        } else {
            LazyColumn {
                items(items, itemId = { it.id }) { item ->
                    HabitRow(item, primaryText, secondaryText)
                }
            }
        }
    }
}

@Composable
private fun HabitRow(
    item: WidgetItem,
    primaryText: androidx.glance.unit.ColorProvider,
    secondaryText: androidx.glance.unit.ColorProvider,
) {
    val rowModifier = if (item.tappable) {
        GlanceModifier.clickable(
            actionRunCallback<QuickRecordAction>(actionParametersOf(HabitIdKey to item.id))
        )
    } else {
        GlanceModifier
    }
    val circle = if (item.filled) item.color else item.color.copy(alpha = 0.22f)
    val mark = if (item.filled) Color.White else item.color

    Row(
        GlanceModifier.fillMaxWidth().padding(vertical = 5.dp).then(rowModifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            GlanceModifier
                .size(28.dp)
                .cornerRadius(14.dp)
                .background(ColorProvider(circle)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                item.indicator,
                style = TextStyle(
                    color = ColorProvider(mark),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(GlanceModifier.width(10.dp))
        Text(
            item.title,
            style = TextStyle(color = primaryText, fontSize = 15.sp),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        if (item.status.isNotEmpty()) {
            Text(
                item.status,
                style = TextStyle(color = secondaryText, fontSize = 13.sp)
            )
        }
    }
}

val HabitIdKey = ActionParameters.Key<Long>("habit_id")

/** Runs when a widget row is tapped: records the habit without opening the app. */
class QuickRecordAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[HabitIdKey] ?: return
        val app = context.applicationContext as HabitoraApp
        app.repository.quickRecord(habitId, LocalDate.now().toEpochDay())
        HabitWidget().update(context, glanceId)
    }
}

class HabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitWidget()
}
