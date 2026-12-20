package com.habitora.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitora.app.domain.Palette
import com.habitora.app.domain.Streaks
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

fun habitColor(index: Int): Color =
    Color(Palette.colors[index.mod(Palette.colors.size)])

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 6.dp,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "ring"
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
            if (animated > 0f) {
                drawArc(
                    color, -90f, 360f * animated, false, topLeft, arc,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

/**
 * GitHub-style contribution grid. Columns are weeks (Mon..Sun rows), last column is this week.
 * [intensity] maps epochDay -> 0f..1f.
 */
@Composable
fun Heatmap(
    intensity: Map<Long, Float>,
    color: Color,
    weeks: Int,
    modifier: Modifier = Modifier,
) {
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val today = LocalDate.now()
    val firstColumn = Streaks.weekStart(today).minusWeeks((weeks - 1).toLong())
    val gap = 3.dp

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cell = (maxWidth - gap * (weeks - 1)) / weeks
        val totalHeight = cell * 7 + gap * 6
        Canvas(Modifier.fillMaxWidth().height(totalHeight)) {
            val c = cell.toPx()
            val g = gap.toPx()
            for (col in 0 until weeks) {
                for (row in 0 until 7) {
                    val date = firstColumn.plusDays((col * 7 + row).toLong())
                    if (date.isAfter(today)) continue
                    val v = intensity[date.toEpochDay()] ?: 0f
                    val fill = if (v <= 0f) empty else color.copy(alpha = 0.25f + 0.75f * v)
                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(col * (c + g), row * (c + g)),
                        size = Size(c, c),
                        cornerRadius = CornerRadius(c * 0.25f)
                    )
                }
            }
        }
    }
}

/** Seven bars, oldest first. Each entry is (epochDay, finished, due). */
@Composable
fun WeekBars(
    week: List<Triple<Long, Int, Int>>,
    color: Color,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 120.dp,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        week.forEach { (epoch, done, due) ->
            val fraction = if (due == 0) 0f else done.toFloat() / due
            val animated by animateFloatAsState(fraction, tween(700), label = "bar")
            val label = LocalDate.ofEpochDay(epoch).dayOfWeek
                .getDisplayName(TextStyle.NARROW, Locale.getDefault())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .height(chartHeight)
                        .width(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(chartHeight * animated)
                            .clip(RoundedCornerShape(10.dp))
                            .background(color)
                    )
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
