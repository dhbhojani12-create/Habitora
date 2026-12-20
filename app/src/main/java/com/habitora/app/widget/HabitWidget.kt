package com.habitora.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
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

internal enum class RowKind { CHECK, COUNTER, INFO }

/** One row on the widget. */
internal data class WidgetItem(
    val id: Long,
    val title: String,
    val status: String,
    val kind: RowKind,
    val done: Boolean,
    val alert: Boolean,
    val color: Color,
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
            val limit = ScreenTimeReader.format(habit.limitMinutes)
            return if (screenMinutes == null) {
                WidgetItem(habit.id, title, "Allow usage access in app", RowKind.INFO, false, false, accent)
            } else {
                val used = ScreenTimeReader.format(screenMinutes)
                WidgetItem(
                    habit.id, title, "$used used of $limit", RowKind.INFO,
                    done = false, alert = screenMinutes > habit.limitMinutes, color = accent
                )
            }
        }

        val count = ui.counts[today.toEpochDay()] ?: 0
        val goal = habit.dailyGoal
        val done = count >= goal
        return if (goal > 1) {
            val unit = habit.unit.ifBlank { "times" }
            WidgetItem(habit.id, title, "$count / $goal $unit", RowKind.COUNTER, done, false, accent)
        } else {
            val status = if (ui.streak.current > 0) "🔥 ${ui.streak.current} day streak" else ""
            WidgetItem(habit.id, title, status, RowKind.CHECK, done, false, accent)
        }
    }
}

@Composable
private fun WidgetContent(items: List<WidgetItem>) {
    val background = DayNight(day = Color(0xFFFFFFFF), night = Color(0xFF171A21))
    val primaryText = DayNight(day = Color(0xFF1A1B22), night = Color(0xFFE7E7EE))
    val secondaryText = DayNight(day = Color(0xFF5B5C6B), night = Color(0xFFA6A8B8))

    val tracked = items.filter { it.kind != RowKind.INFO }
    val finished = tracked.count { it.done }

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
            if (tracked.isNotEmpty()) {
                Text(
                    "$finished / ${tracked.size} done",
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
    val muted = DayNight(day = Color(0xFFE9E8F2), night = Color(0xFF2C3040))
    val mutedText = DayNight(day = Color(0xFF1A1B22), night = Color(0xFFE7E7EE))

    Row(
        GlanceModifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(GlanceModifier.defaultWeight()) {
            Text(
                item.title,
                style = TextStyle(color = primaryText, fontSize = 15.sp),
                maxLines = 1
            )
            if (item.status.isNotEmpty()) {
                Text(
                    item.status,
                    style = TextStyle(
                        color = if (item.alert) ColorProvider(DangerColor) else secondaryText,
                        fontSize = 12.sp
                    ),
                    maxLines = 1
                )
            }
        }

        when (item.kind) {
            RowKind.COUNTER -> {
                ActionButton(
                    label = "−",
                    background = muted,
                    textColor = mutedText,
                    action = adjust(item.id, -1)
                )
                Spacer(GlanceModifier.width(8.dp))
                ActionButton(
                    label = if (item.done) "✓" else "+",
                    background = ColorProvider(item.color),
                    textColor = ColorProvider(Color.White),
                    action = adjust(item.id, +1)
                )
            }
            RowKind.CHECK -> ActionButton(
                label = "✓",
                background = if (item.done) ColorProvider(item.color)
                else ColorProvider(item.color.copy(alpha = 0.22f)),
                textColor = if (item.done) ColorProvider(Color.White) else ColorProvider(item.color),
                action = actionRunCallback<ToggleAction>(actionParametersOf(HabitIdKey to item.id))
            )
            RowKind.INFO -> Unit
        }
    }
}

private fun adjust(habitId: Long, delta: Int): Action =
    actionRunCallback<AdjustAction>(actionParametersOf(HabitIdKey to habitId, DeltaKey to delta))

/** A big, obvious tap target. */
@Composable
private fun ActionButton(
    label: String,
    background: androidx.glance.unit.ColorProvider,
    textColor: androidx.glance.unit.ColorProvider,
    action: Action,
) {
    Box(
        GlanceModifier
            .size(40.dp)
            .cornerRadius(20.dp)
            .background(background)
            .clickable(action),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = TextStyle(color = textColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        )
    }
}

val HabitIdKey = ActionParameters.Key<Long>("habit_id")
val DeltaKey = ActionParameters.Key<Int>("delta")

/** Check-off habit: toggles today's completion. */
class ToggleAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[HabitIdKey] ?: return
        val app = context.applicationContext as HabitoraApp
        app.repository.toggle(habitId, LocalDate.now().toEpochDay())
        HabitWidget().update(context, glanceId)
    }
}

/** Counter habit: adds or removes one for today. */
class AdjustAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[HabitIdKey] ?: return
        val delta = parameters[DeltaKey] ?: return
        val app = context.applicationContext as HabitoraApp
        app.repository.adjustCount(habitId, LocalDate.now().toEpochDay(), delta)
        HabitWidget().update(context, glanceId)
    }
}

class HabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitWidget()
}
