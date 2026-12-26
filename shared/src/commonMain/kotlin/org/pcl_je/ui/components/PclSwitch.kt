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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * PCL 风格开关，整行可点击。
 */
@Composable
fun PclSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    enabled: Boolean = true,
) {
    logger.trace("PclSwitch composed checked={} text={} enabled={}", checked, text, enabled)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(180),
        label = "switchThumb"
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            checked -> if (enabled) PclControlPalette.accent else PclControlPalette.accent.copy(alpha = 0.4f)
            hovered && enabled -> Color.White.copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.14f)
        },
        animationSpec = tween(180),
        label = "switchTrack"
    )

    Row(
        modifier = modifier
            .hoverable(interactionSource, enabled = enabled)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { newValue ->
                    logger.debug("PclSwitch toggled checked={} text={} enabled={}", newValue, text, enabled)
                    onCheckedChange(newValue)
                }
            )
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(width = 42.dp, height = 24.dp)) {
            val thumbRadius = 8.dp.toPx()
            val padding = (size.height - thumbRadius * 2f) / 2f
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = CornerRadius(size.height / 2f)
            )
            if (hovered && enabled) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = thumbRadius + 3.dp.toPx(),
                    center = Offset(
                        x = padding + thumbRadius + (size.width - padding * 2f - thumbRadius * 2f) * thumbProgress,
                        y = size.height / 2f
                    )
                )
            }
            drawCircle(
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.6f),
                radius = thumbRadius,
                center = Offset(
                    x = padding + thumbRadius + (size.width - padding * 2f - thumbRadius * 2f) * thumbProgress,
                    y = size.height / 2f
                )
            )
        }
        if (text != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                color = if (enabled) Color.White else PclControlPalette.textMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}