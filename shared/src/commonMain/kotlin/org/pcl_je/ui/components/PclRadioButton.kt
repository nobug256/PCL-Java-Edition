package org.pcl_je.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * PCL 风格单选框，通常配合 [PclRadioGroup] 使用。
 */
@Composable
fun PclRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    enabled: Boolean = true,
) {
    logger.trace("PclRadioButton composed selected={} text={} enabled={}", selected, text, enabled)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    val ringColor by animateColorAsState(
        targetValue = when {
            selected -> if (enabled) PclControlPalette.accent else PclControlPalette.accent.copy(alpha = 0.4f)
            hovered && enabled -> PclControlPalette.borderHover
            else -> PclControlPalette.border
        },
        animationSpec = tween(150),
        label = "radioRing"
    )
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "radioDot"
    )

    Row(
        modifier = modifier
            .hoverable(interactionSource, enabled = enabled)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = {
                    logger.debug("PclRadioButton clicked selected={} text={} enabled={}", selected, text, enabled)
                    onClick()
                }
            )
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val strokeWidth = 1.5.dp.toPx()
            if (hovered && enabled && !selected) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.minDimension / 2f
                )
            }
            drawCircle(
                color = ringColor,
                radius = size.minDimension / 2f - strokeWidth / 2f,
                style = Stroke(width = strokeWidth)
            )
            if (dotScale > 0.01f) {
                drawCircle(
                    color = if (enabled) PclControlPalette.accent else PclControlPalette.accent.copy(alpha = 0.4f),
                    radius = size.minDimension * 0.25f * dotScale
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

/**
 * 单选框组，提供纵向与横向两种排列方式。
 */
@Composable
fun <T> PclRadioGroup(
    options: List<T>,
    selected: T,
    onSelectedChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontal: Boolean = false,
    label: (T) -> String = { it.toString() },
) {
    logger.trace("PclRadioGroup composed options={} selected={} enabled={} horizontal={}", options.size, selected, enabled, horizontal)
    if (horizontal) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                PclRadioButton(
                    selected = option == selected,
                    onClick = {
                        logger.debug("PclRadioGroup option clicked: {}", label(option))
                        onSelectedChange(option)
                    },
                    text = label(option),
                    enabled = enabled
                )
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                PclRadioButton(
                    selected = option == selected,
                    onClick = {
                        logger.debug("PclRadioGroup option clicked: {}", label(option))
                        onSelectedChange(option)
                    },
                    text = label(option),
                    enabled = enabled
                )
            }
        }
    }
}