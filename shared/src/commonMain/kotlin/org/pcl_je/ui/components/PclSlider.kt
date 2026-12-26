package org.pcl_je.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * PCL 风格滑块，支持点击定位和拖动。
 *
 * @param value 当前值
 * @param onValueChange 值变化回调
 * @param valueRange 取值范围
 * @param steps 离散档位数（不含两端），0 表示连续滑动
 * @param showValue 是否在右侧显示当前值
 * @param valueText 右侧数值的格式化方式
 */
@Composable
fun PclSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    showValue: Boolean = false,
    valueText: (Float) -> String = { v ->
        if (v == v.toInt().toFloat()) v.toInt().toString()
        else ((v * 10f).roundToInt() / 10f).toString()
    },
) {
    logger.trace("PclSlider composed value={} range={}..{} steps={} enabled={}", value, valueRange.start, valueRange.endInclusive, steps, enabled)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    val thumbScale by animateFloatAsState(
        targetValue = if (hovered && enabled) 1.12f else 1f,
        animationSpec = tween(130),
        label = "sliderThumbScale"
    )

    val start = valueRange.start
    val end = valueRange.endInclusive
    val range = (end - start).takeIf { it != 0f } ?: 1f
    val fraction = ((value - start) / range).coerceIn(0f, 1f)
    val segmentCount = (steps + 1).coerceAtLeast(1)

    Row(
        modifier = modifier.then(if (enabled) Modifier else Modifier.alpha(0.45f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .hoverable(interactionSource, enabled = enabled)
                .pointerInput(enabled, valueRange, steps) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        fun updateValue(x: Float) {
                            val inset = 9.dp.toPx()
                            val trackWidth = (size.width - inset * 2f).coerceAtLeast(1f)
                            val rawFraction = ((x - inset) / trackWidth).coerceIn(0f, 1f)
                            val rawValue = start + rawFraction * range
                            val snapped = if (steps > 0) {
                                val index = (rawFraction * segmentCount).roundToInt()
                                start + (end - start) * index / segmentCount
                            } else {
                                rawValue
                            }
                            val nextValue = snapped.coerceIn(start, end)
                            logger.debug("PclSlider value changed to {}", nextValue)
                            currentOnValueChange(nextValue)
                        }

                        val down = awaitFirstDown(requireUnconsumed = false)
                        updateValue(down.position.x)
                        down.consume()
                        drag(down.id) { change ->
                            updateValue(change.position.x)
                            change.consume()
                        }
                    }
                }
        ) {
            val inset = 9.dp.toPx()
            val trackHeight = 4.dp.toPx()
            val centerY = size.height / 2f
            val trackWidth = (size.width - inset * 2f).coerceAtLeast(0f)
            val activeColor = if (enabled) PclControlPalette.accent else PclControlPalette.accent.copy(alpha = 0.4f)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = Offset(inset, centerY - trackHeight / 2f),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f)
            )

            if (fraction > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(inset, centerY - trackHeight / 2f),
                    size = Size(
                        width = (trackWidth * fraction).coerceAtLeast(trackHeight),
                        height = trackHeight
                    ),
                    cornerRadius = CornerRadius(trackHeight / 2f)
                )
            }

            if (steps > 0) {
                for (index in 1..steps) {
                    val tickX = inset + trackWidth * index / segmentCount
                    drawCircle(
                        color = if (tickX <= inset + trackWidth * fraction) Color.White.copy(alpha = 0.1f)
                        else Color.White.copy(alpha = 0.28f),
                        radius = 1.5.dp.toPx(),
                        center = Offset(tickX, centerY)
                    )
                }
            }

            val thumbCenter = Offset(inset + trackWidth * fraction, centerY)
            val thumbRadius = 3.dp.toPx() * thumbScale

            drawCircle(
                color = Color.Black.copy(alpha = 0.22f),
                radius = thumbRadius + 1.dp.toPx(),
                center = Offset(thumbCenter.x, thumbCenter.y + 1.dp.toPx())
            )
            drawCircle(
                color = PclControlPalette.accent,
                radius = thumbRadius,
                center = thumbCenter
            )
            drawCircle(
                color = if (enabled) PclControlPalette.accent else PclControlPalette.accent.copy(alpha = 0.4f),
                radius = thumbRadius,
                center = thumbCenter,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        if (showValue) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = valueText(value),
                color = Color.White,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}