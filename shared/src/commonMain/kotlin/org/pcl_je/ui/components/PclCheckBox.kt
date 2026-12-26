package org.pcl_je.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * PCL 风格复选框。
 *
 * @param checked 当前是否选中
 * @param onCheckedChange 选中状态变化回调
 * @param text 可选的右侧文字，整行均可点击
 * @param enabled 是否启用
 */
@Composable
fun PclCheckBox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    enabled: Boolean = true,
) {
    logger.trace("PclCheckBox composed checked={} enabled={} text={}", checked, enabled, text)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    val borderColor by animateColorAsState(
        targetValue = when {
            checked -> if (enabled) PclControlPalette.accent else PclControlPalette.accent.copy(alpha = 0.4f)
            hovered && enabled -> PclControlPalette.borderHover
            else -> PclControlPalette.border
        },
        animationSpec = tween(150),
        label = "checkBoxBorder"
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(140),
        label = "checkBoxMark"
    )

    Row(
        modifier = modifier
            .hoverable(interactionSource, enabled = enabled)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { newValue ->
                    logger.debug("PclCheckBox toggled checked={} text={} enabled={}", newValue, text, enabled)
                    onCheckedChange(newValue)
                }
            )
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val strokeWidth = 1.5.dp.toPx()
            val corner = CornerRadius(5.dp.toPx())
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                cornerRadius = corner,
                style = Stroke(width = strokeWidth)
            )
            if (checkAlpha > 0.01f) {
                val path = Path().apply {
                    moveTo(size.width * 0.24f, size.height * 0.51f)
                    lineTo(size.width * 0.43f, size.height * 0.70f)
                    lineTo(size.width * 0.76f, size.height * 0.32f)
                }
                drawPath(
                    path = path,
                    color = PclControlPalette.accent.copy(alpha = checkAlpha),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
        if (text != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = if (enabled) Color.White else PclControlPalette.textMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}