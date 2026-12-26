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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * PCL 风格下拉选择框。
 *
 * 展开的选项面板通过 Compose Popup 绘制在当前窗口内，不创建新的系统窗口。
 *
 * @param selected 当前选中项，为 null 时显示占位文字
 * @param options 可选项
 * @param onSelectedChange 选中项变化回调
 * @param optionLabel 选项显示文本
 */
@Composable
fun <T> PclDropdown(
    selected: T?,
    options: List<T>,
    onSelectedChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "请选择",
    enabled: Boolean = true,
    optionLabel: (T) -> String = { it.toString() },
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableStateOf(0.dp) }
    var anchorHeight by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val panelShape = RoundedCornerShape(10.dp)
    if (logger.isTraceEnabled()) {
        logger.trace("PclDropdown composed selected={} options={} enabled={} expanded={}", selected?.let(optionLabel) ?: placeholder, options.size, enabled, expanded)
    }

    Box(
        modifier = modifier.onSizeChanged {
            anchorWidth = with(density) { it.width.toDp() }
            anchorHeight = it.height
        }
    ) {
        PclPickerField(
            text = selected?.let(optionLabel) ?: placeholder,
            onClick = {
                if (enabled) {
                    expanded = !expanded
                    logger.debug("PclDropdown toggled expanded={}", expanded)
                } else {
                    logger.debug("PclDropdown click ignored, disabled")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            expanded = expanded,
            isPlaceholder = selected == null,
            trailing = { PclChevronIcon(expanded = expanded) }
        )

        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, anchorHeight + with(density) { 4.dp.roundToPx() }),
                onDismissRequest = {
                    logger.debug("PclDropdown popup dismissed by user")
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
                        .width(anchorWidth)
                        .heightIn(max = 240.dp)
                        .clip(panelShape)
                        .background(PclControlPalette.surfaceRaised)
                        .border(1.dp, PclControlPalette.border, panelShape)
                        .padding(4.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (options.isEmpty()) {
                        Text(
                            text = "暂无可选项",
                            color = PclControlPalette.textMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    options.forEach { option ->
                        PclDropdownItem(
                            label = optionLabel(option),
                            selected = option == selected,
                            onClick = {
                                logger.debug("PclDropdown option selected: {}", option)
                                onSelectedChange(option)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PclDropdownItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    logger.trace("PclDropdownItem composed label={} selected={}", label, selected)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val backgroundColor by animateColorAsState(
        targetValue = when {
            selected -> PclControlPalette.accent.copy(alpha = 0.20f)
            hovered -> Color.White.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = tween(100),
        label = "dropdownItemBackground"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    logger.trace("PclDropdownItem clicked label={} selected={}", label, selected)
                    onClick()
                }
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = if (selected) Color.White else PclControlPalette.textSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (selected) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.14f, size.height * 0.52f)
                    lineTo(size.width * 0.40f, size.height * 0.76f)
                    lineTo(size.width * 0.88f, size.height * 0.24f)
                }
                drawPath(
                    path = path,
                    color = PclControlPalette.accent,
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}