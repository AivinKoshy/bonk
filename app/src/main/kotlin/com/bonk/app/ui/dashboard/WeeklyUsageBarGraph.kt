package com.bonk.app.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bonk.app.data.DayUsage
import com.bonk.app.ui.neumorphic.NeumorphicCard
import com.bonk.app.ui.neumorphic.NeumorphicShapeType
import com.bonk.app.ui.neumorphic.neumorphic
import com.bonk.app.ui.theme.LocalNeumorphicColors

val ReelsColor = Color(0xFFE1306C)
val ShortsColor = Color(0xFFFF0000)

@Composable
fun WeeklyUsageCard(
    weeklyUsage: List<DayUsage>,
    modifier: Modifier = Modifier
) {
    val colors = LocalNeumorphicColors.current

    // Normalize: guarantee 7 items
    val days = remember(weeklyUsage) {
        if (weeklyUsage.size == 7) weeklyUsage else {
            val today = java.time.LocalDate.now()
            (6 downTo 0).map { i ->
                val day = today.minusDays(i.toLong())
                val label = if (i == 0) "Today" else day.dayOfWeek.getDisplayName(
                    java.time.format.TextStyle.SHORT,
                    java.util.Locale.getDefault()
                )
                DayUsage(date = day, dayLabel = label, reelsSeconds = 0, shortsSeconds = 0)
            }
        }
    }

    var selectedDayIndex by remember { mutableStateOf<Int?>(null) }
    val inspectedDay = selectedDayIndex?.let { days.getOrNull(it) } ?: days.lastOrNull()

    val totalWeekSeconds = remember(days) { days.sumOf { it.totalSeconds } }
    val maxDailySeconds = remember(days) { days.maxOfOrNull { it.totalSeconds } ?: 0L }
    val scaleSeconds = remember(maxDailySeconds) { getNiceScaleMax(maxDailySeconds) }

    NeumorphicCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Title & Total
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "WEEKLY ACTIVITY",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatDuration(totalWeekSeconds) + " total",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Inspected Day Detail Pill
            if (inspectedDay != null) {
                val isToday = inspectedDay.dayLabel == "Today"
                val dayTitle = if (isToday) "Today" else inspectedDay.date.dayOfWeek.getDisplayName(
                    java.time.format.TextStyle.FULL,
                    java.util.Locale.getDefault()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphic(
                            lightShadowColor = colors.lightShadow,
                            darkShadowColor = colors.darkShadow,
                            surfaceColor = colors.surface,
                            cornerRadius = 10.dp,
                            elevation = 2.dp,
                            shapeType = NeumorphicShapeType.PRESSED
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayTitle,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Reels: ${formatDuration(inspectedDay.reelsSeconds)}",
                            color = ReelsColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "•",
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "Shorts: ${formatDuration(inspectedDay.shortsSeconds)}",
                            color = ShortsColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Main Graph with Variable Y-Axis and Baseline X-Axis
            GraphArea(
                days = days,
                scaleSeconds = scaleSeconds,
                selectedDayIndex = selectedDayIndex,
                onSelectDay = { selectedDayIndex = it }
            )
        }
    }
}

@Composable
private fun GraphArea(
    days: List<DayUsage>,
    scaleSeconds: Long,
    selectedDayIndex: Int?,
    onSelectDay: (Int) -> Unit
) {
    val colors = LocalNeumorphicColors.current
    val plotHeight = 160.dp

    // 4 Tick marks: 100%, 75%, 50%, 25%
    val ticks = remember(scaleSeconds) {
        listOf(
            scaleSeconds,
            (scaleSeconds * 0.75f).toLong(),
            (scaleSeconds * 0.50f).toLong(),
            (scaleSeconds * 0.25f).toLong()
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(plotHeight),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-Axis Variable Scale Labels Column
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                ticks.forEach { tickSeconds ->
                    Text(
                        text = formatTick(tickSeconds),
                        color = colors.textSecondary.copy(alpha = 0.7f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End
                    )
                }
                Text(
                    text = "0",
                    color = colors.textSecondary.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End
                )
            }

            // Plot Area: Gridlines, Average Guideline & Stacked Bars
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Background Horizontal Gridlines
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height

                    // Gridlines for 100%, 75%, 50%, 25%
                    val fractions = listOf(0.0f, 0.25f, 0.5f, 0.75f)
                    fractions.forEach { frac ->
                        val y = height * frac
                        drawLine(
                            color = colors.textSecondary.copy(alpha = 0.12f),
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Baseline (0 position)
                    drawLine(
                        color = colors.textSecondary.copy(alpha = 0.35f),
                        start = Offset(0f, height),
                        end = Offset(width, height),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                // 7 Stacked Bars
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEachIndexed { index, day ->
                        val isSelected = (selectedDayIndex == index) || (selectedDayIndex == null && index == 6)

                        StackedBar(
                            day = day,
                            scaleSeconds = scaleSeconds.toFloat(),
                            isSelected = isSelected,
                            onClick = { onSelectDay(index) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // X-Axis Day Labels Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp, end = 6.dp), // Align with plot area offset
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            days.forEachIndexed { index, day ->
                val isSelected = (selectedDayIndex == index) || (selectedDayIndex == null && index == 6)
                val isToday = day.dayLabel == "Today"
                val label = if (isToday) "Today" else day.dayLabel.take(3)

                Box(
                    modifier = Modifier.width(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) colors.textPrimary else colors.textSecondary.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun StackedBar(
    day: DayUsage,
    scaleSeconds: Float,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalNeumorphicColors.current

    val reelsFraction = (day.reelsSeconds / scaleSeconds).coerceIn(0f, 1f)
    val shortsFraction = (day.shortsSeconds / scaleSeconds).coerceIn(0f, 1f - reelsFraction)
    val emptyFraction = (1f - (reelsFraction + shortsFraction)).coerceAtLeast(0f)

    val animatedReels by animateFloatAsState(
        targetValue = reelsFraction,
        animationSpec = tween(durationMillis = 600),
        label = "reelsHeight"
    )
    val animatedShorts by animateFloatAsState(
        targetValue = shortsFraction,
        animationSpec = tween(durationMillis = 600),
        label = "shortsHeight"
    )

    Box(
        modifier = Modifier
            .width(32.dp)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Stacked Bar Container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Bottom
        ) {
            // Empty space above bar
            if (emptyFraction > 0f) {
                Spacer(modifier = Modifier.weight(emptyFraction.coerceAtLeast(0.001f)))
            }

            // YouTube Shorts Segment (Stacked on Top)
            if (animatedShorts > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(animatedShorts.coerceAtLeast(0.001f))
                        .clip(
                            if (animatedReels > 0f) RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                            else RoundedCornerShape(8.dp)
                        )
                        .background(ShortsColor)
                )
            }

            // Instagram Reels Segment (Bottom of Stack)
            if (animatedReels > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(animatedReels.coerceAtLeast(0.001f))
                        .clip(
                            if (animatedShorts > 0f) RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp)
                            else RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
                        )
                        .background(ReelsColor)
                )
            }

            // If completely 0, subtle 2dp active baseline indicator
            if (day.totalSeconds == 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(colors.textSecondary.copy(alpha = 0.25f))
                )
            }
        }
    }
}

/**
 * Calculates a clean upper bound for the scale based on the maximum daily usage.
 */
private fun getNiceScaleMax(maxSeconds: Long): Long {
    val base = maxOf(maxSeconds, 30 * 60L) // at least 30 minutes
    val minutes = (base + 59) / 60
    val niceMinutes = when {
        minutes <= 30 -> 30L
        minutes <= 60 -> 60L
        minutes <= 120 -> ((minutes + 29) / 30) * 30L
        else -> ((minutes + 59) / 60) * 60L
    }
    return niceMinutes * 60L
}

/**
 * Formats tick mark labels (e.g. 2.8 h, 1.7 h, 45 m, 0).
 */
private fun formatTick(seconds: Long): String {
    val mins = seconds / 60
    if (mins == 0L) return "0"
    if (mins % 60 == 0L) return "${mins / 60} h"
    if (mins >= 60) {
        val h = mins / 60.0
        return String.format(java.util.Locale.US, "%.1f h", h)
    }
    return "${mins} m"
}

private fun formatDuration(seconds: Long): String {
    if (seconds < 60) return "${seconds}s"
    val minutes = seconds / 60
    if (minutes < 60) return "${minutes}m"
    val hours = minutes / 60
    val remMinutes = minutes % 60
    return if (remMinutes > 0) "${hours}h ${remMinutes}m" else "${hours}h"
}
