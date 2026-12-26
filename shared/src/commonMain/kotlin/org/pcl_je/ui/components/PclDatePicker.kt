package org.pcl_je.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 日期值，月份从 1 开始。
 */
data class PclDate(
    val year: Int,
    val month: Int,
    val day: Int,
) {
    init {
        require(month in 1..12) { "month must be in 1..12" }
        require(day in 1..daysInMonth(year, month)) { "day is out of range for $year-$month" }
        logger.trace("PclDate created year={} month={} day={}", year, month, day)
    }

    fun formatted(): String {
        logger.trace("PclDate.formatted year={} month={} day={}", year, month, day)
        return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${
            day.toString().padStart(2, '0')
        }"
    }
}

/**
 * PCL 风格日期选择器。
 *
 * 点击输入框后会在当前窗口内展开日历面板，支持切换年份与月份。
 */
@Composable
fun PclDatePicker(
    value: PclDate,
    onValueChange: (PclDate) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minYear: Int = 1900,
    maxYear: Int = 2100,
) {
    var expanded by remember { mutableStateOf(false) }
    var displayYear by remember { mutableStateOf(value.year) }
    var displayMonth by remember { mutableStateOf(value.month) }
    var anchorHeight by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val panelShape = RoundedCornerShape(12.dp)
    logger.trace("PclDatePicker composed value={} enabled={} expanded={} range={}..{}", value.formatted(), enabled, expanded, minYear, maxYear)

    fun shiftMonth(delta: Int) {
        val totalMonths = displayYear * 12 + (displayMonth - 1) + delta
        val targetYear = totalMonths / 12
        val targetMonth = totalMonths % 12 + 1
        if (targetYear in minYear..maxYear) {
            logger.debug("PclDatePicker month shifted delta={} -> {}-{}", delta, targetYear, targetMonth)
            displayYear = targetYear
            displayMonth = targetMonth
        } else {
            logger.warn("PclDatePicker month shift ignored delta=$delta targetYear=$targetYear range=$minYear..$maxYear")
        }
    }

    Box(
        modifier = modifier.onSizeChanged { anchorHeight = it.height }
    ) {
        PclPickerField(
            text = value.formatted(),
            onClick = {
                if (enabled) {
                    if (!expanded) {
                        displayYear = value.year
                        displayMonth = value.month
                    }
                    expanded = !expanded
                    logger.debug("PclDatePicker toggled expanded={} value={}", expanded, value.formatted())
                } else {
                    logger.debug("PclDatePicker click ignored, disabled")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            expanded = expanded,
            trailing = { PclCalendarIcon() }
        )

        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, anchorHeight + with(density) { 4.dp.roundToPx() }),
                onDismissRequest = {
                    logger.debug("PclDatePicker popup dismissed by user")
                    expanded = false
                },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnClickOutside = true,
                    dismissOnBackPress = true
                )
            ) {
                Column(
                    modifier = Modifier
                        .width(280.dp)
                        .clip(panelShape)
                        .background(PclControlPalette.surfaceRaised)
                        .border(1.dp, PclControlPalette.border, panelShape)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PclCalendarNavButton(
                            direction = -1,
                            double = true,
                            enabled = displayYear > minYear,
                            onClick = {
                                displayYear = (displayYear - 1).coerceAtLeast(minYear)
                                logger.debug("PclDatePicker year decreased to {}", displayYear)
                            }
                        )
                        PclCalendarNavButton(
                            direction = -1,
                            double = false,
                            enabled = displayYear > minYear || displayMonth > 1,
                            onClick = { shiftMonth(-1) }
                        )
                        Text(
                            text = "${displayYear}年${displayMonth}月",
                            modifier = Modifier.weight(1f),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        PclCalendarNavButton(
                            direction = 1,
                            double = false,
                            enabled = displayYear < maxYear || displayMonth < 12,
                            onClick = { shiftMonth(1) }
                        )
                        PclCalendarNavButton(
                            direction = 1,
                            double = true,
                            enabled = displayYear < maxYear,
                            onClick = {
                                displayYear = (displayYear + 1).coerceAtMost(maxYear)
                                logger.debug("PclDatePicker year increased to {}", displayYear)
                            }
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEach { weekday ->
                            Text(
                                text = weekday,
                                modifier = Modifier.weight(1f),
                                color = PclControlPalette.textMuted,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    val firstDayOffset = firstWeekdayOffset(displayYear, displayMonth)
                    val totalDays = daysInMonth(displayYear, displayMonth)
                    for (row in 0 until 6) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (column in 0 until 7) {
                                val day = row * 7 + column - firstDayOffset + 1
                                if (day in 1..totalDays) {
                                    CalendarDayCell(
                                        day = day,
                                        selected = value.year == displayYear &&
                                                value.month == displayMonth &&
                                                value.day == day,
                                        onClick = {
                                            val picked = PclDate(displayYear, displayMonth, day)
                                            logger.debug("PclDatePicker date selected {}", picked.formatted())
                                            onValueChange(picked)
                                            expanded = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).height(34.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    logger.trace("CalendarDayCell composed day={} selected={}", day, selected)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val backgroundColor by animateColorAsState(
        targetValue = when {
            selected -> PclControlPalette.accent
            hovered -> Color.White.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = tween(100),
        label = "calendarDayBackground"
    )

    Box(
        modifier = modifier
            .height(34.dp)
            .padding(2.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    logger.trace("CalendarDayCell clicked day={} selected={}", day, selected)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.toString(),
            color = if (selected) Color.White else PclControlPalette.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun PclCalendarNavButton(
    direction: Int,
    double: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    logger.trace("PclCalendarNavButton composed direction={} double={} enabled={}", direction, double, enabled)
    PclSmallIconButton(
        onClick = {
            logger.debug("PclCalendarNavButton clicked direction={} double={}", direction, double)
            onClick()
        },
        enabled = enabled
    ) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val strokeWidth = 1.5.dp.toPx()
            val color = if (enabled) {
                PclControlPalette.textSecondary
            } else {
                Color.White.copy(alpha = 0.18f)
            }
            val stroke = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            fun drawChevron(centerX: Float) {
                val halfWidth = size.width * 0.17f
                val path = Path().apply {
                    if (direction < 0) {
                        moveTo(centerX + halfWidth, size.height * 0.20f)
                        lineTo(centerX - halfWidth, size.height * 0.50f)
                        lineTo(centerX + halfWidth, size.height * 0.80f)
                    } else {
                        moveTo(centerX - halfWidth, size.height * 0.20f)
                        lineTo(centerX + halfWidth, size.height * 0.50f)
                        lineTo(centerX - halfWidth, size.height * 0.80f)
                    }
                }
                drawPath(path = path, color = color, style = stroke)
            }

            if (double) {
                if (direction < 0) {
                    drawChevron(size.width * 0.34f)
                    drawChevron(size.width * 0.68f)
                } else {
                    drawChevron(size.width * 0.32f)
                    drawChevron(size.width * 0.66f)
                }
            } else {
                drawChevron(size.width * 0.50f)
            }
        }
    }
}

internal fun isLeapYear(year: Int): Boolean {
    val leap = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
    logger.trace("isLeapYear year={} -> {}", year, leap)
    return leap
}

internal fun daysInMonth(year: Int, month: Int): Int {
    val days = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }
    logger.trace("daysInMonth year={} month={} -> {}", year, month, days)
    return days
}

/**
 * 返回当月 1 号在“周一为一周起点”下的偏移量（0..6）。
 */
internal fun firstWeekdayOffset(year: Int, month: Int): Int {
    val offsets = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val adjustedYear = if (month < 3) year - 1 else year
    val sundayBased = (adjustedYear + adjustedYear / 4 - adjustedYear / 100 + adjustedYear / 400 +
            offsets[month - 1] + 1) % 7
    val offset = (sundayBased + 6) % 7
    logger.trace("firstWeekdayOffset year={} month={} -> {}", year, month, offset)
    return offset
}