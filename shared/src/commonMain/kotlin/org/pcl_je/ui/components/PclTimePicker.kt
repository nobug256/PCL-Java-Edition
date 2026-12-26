package org.pcl_je.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
 * 时间值。
 */
data class PclTime(
    val hour: Int,
    val minute: Int,
) {
    init {
        require(hour in 0..23) { "hour must be in 0..23" }
        require(minute in 0..59) { "minute must be in 0..59" }
        logger.trace("PclTime created hour={} minute={}", hour, minute)
    }

    fun formatted(use24Hour: Boolean = true): String {
        logger.trace("PclTime.formatted hour={} minute={} use24Hour={}", hour, minute, use24Hour)
        if (use24Hour) {
            return "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
        }
        val suffix = if (hour < 12) "上午" else "下午"
        val twelveHour = when {
            hour % 12 == 0 -> 12
            else -> hour % 12
        }
        return "$suffix ${twelveHour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
    }
}

/**
 * PCL 风格时间选择器。
 *
 * 点击输入框后会在当前窗口内展开小时 / 分钟面板。
 *
 * @param minuteStep 分钟列表的步长，例如 5 表示 00、05、10……
 * @param use24Hour 是否以 24 小时制显示
 */
@Composable
fun PclTimePicker(
    value: PclTime,
    onValueChange: (PclTime) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    use24Hour: Boolean = true,
    minuteStep: Int = 1,
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorHeight by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val panelShape = RoundedCornerShape(12.dp)
    val safeStep = minuteStep.coerceIn(1, 59)
    val minutes = remember(safeStep) { (0..59 step safeStep).toList() }
    val hours = remember { (0..23).toList() }
    logger.trace("PclTimePicker composed value={} enabled={} use24Hour={} minuteStep={} expanded={}", value.formatted(use24Hour), enabled, use24Hour, safeStep, expanded)

    Box(
        modifier = modifier.onSizeChanged { anchorHeight = it.height }
    ) {
        PclPickerField(
            text = value.formatted(use24Hour = use24Hour),
            onClick = {
                if (enabled) {
                    expanded = !expanded
                    logger.debug("PclTimePicker toggled expanded={}", expanded)
                } else {
                    logger.debug("PclTimePicker click ignored, disabled")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            expanded = expanded,
            trailing = { PclClockIcon() }
        )

        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, anchorHeight + with(density) { 4.dp.roundToPx() }),
                onDismissRequest = {
                    logger.debug("PclTimePicker popup dismissed by user")
                    expanded = false
                },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnClickOutside = true,
                    dismissOnBackPress = true
                )
            ) {
                Row(
                    modifier = Modifier
                        .clip(panelShape)
                        .background(PclControlPalette.surfaceRaised)
                        .border(1.dp, PclControlPalette.border, panelShape)
                        .padding(6.dp)
                ) {
                    TimeColumn(
                        title = "时",
                        values = hours,
                        selected = value.hour,
                        onSelect = { hour ->
                            logger.debug("PclTimePicker hour selected: {}", hour)
                            onValueChange(PclTime(hour = hour, minute = value.minute))
                        }
                    )
                    Spacer(Modifier.width(4.dp))
                    TimeColumn(
                        title = "分",
                        values = minutes,
                        selected = value.minute,
                        onSelect = { minute ->
                            logger.debug("PclTimePicker minute selected: {}", minute)
                            onValueChange(PclTime(hour = value.hour, minute = minute))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeColumn(
    title: String,
    values: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    logger.trace("TimeColumn composed title={} selected={} items={}", title, selected, values.size)
    Column(modifier = Modifier.width(72.dp)) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
            color = PclControlPalette.textMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        val initialIndex = (values.indexOf(selected).takeIf { it >= 0 } ?: 0)
            .minus(2)
            .coerceAtLeast(0)
        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex),
            modifier = Modifier.height(176.dp)
        ) {
            items(values) { item ->
                val isSelected = item == selected
                val interactionSource = remember { MutableInteractionSource() }
                val hovered by interactionSource.collectIsHoveredAsState()
                val backgroundColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> PclControlPalette.accent.copy(alpha = 0.24f)
                        hovered -> Color.White.copy(alpha = 0.06f)
                        else -> Color.Transparent
                    },
                    animationSpec = tween(100),
                    label = "timeItemBackground"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(backgroundColor)
                        .hoverable(interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                logger.debug("TimeColumn item clicked title={} item={}", title, item)
                                onSelect(item)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.toString().padStart(2, '0'),
                        color = if (isSelected) Color.White else PclControlPalette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}