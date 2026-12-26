package org.pcl_je.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")


@Composable
fun RippleBox(
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,

    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = Color.White.copy(alpha = 0.12f),
    pressColor: Color = Color.White.copy(alpha = 0.24f),

    borderColor: Color = Color.Transparent,
    borderHoverColor: Color = borderColor,
    borderWidth: Dp = 1.dp,

    shape: Shape = CircleShape,
    hoverExpandMillis: Int = 180,

    disableHoverAnimation: Boolean = false,
    disableClickAnimation: Boolean = false,

    onHover: (Float) -> Unit = {},
    content: @Composable BoxScope.() -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    var enterPosition by remember { mutableStateOf<Offset?>(null) }
    var exitPosition by remember { mutableStateOf<Offset?>(null) }

    val hoverProgress by animateFloatAsState(
        targetValue = if (isHovered) 1f else 0f,
        animationSpec = tween(hoverExpandMillis),
        label = "hoverExpand"
    )

    val animatedBorderColor by animateColorAsState(
        targetValue = if (isHovered) borderHoverColor else borderColor,
        animationSpec = tween(hoverExpandMillis),
        label = "borderColor"
    )

    val indication = remember(pressColor) { ripple(color = pressColor) }

    logger.trace("RippleBox composed hovered={} hoverProgress={} disableHoverAnimation={} disableClickAnimation={}", isHovered, hoverProgress, disableHoverAnimation, disableClickAnimation)

    onHover.invoke(hoverProgress)

    Box(
        modifier = modifier
            .clip(shape)
            // 监听鼠标进入/退出，记录扩散圆心
            .pointerInput(Unit) {
                if (!disableHoverAnimation) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            when (event.type) {
                                PointerEventType.Enter -> {
                                    enterPosition = event.changes.firstOrNull()?.position
                                    logger.trace("RippleBox pointer enter at {}", enterPosition)
                                }

                                PointerEventType.Exit -> {
                                    exitPosition = event.changes.firstOrNull()?.position
                                    logger.trace("RippleBox pointer exit at {}", exitPosition)
                                }
                            }
                        }
                    }
                }
            }
            // 默认背景色（静止态）
            .background(backgroundColor)
            // hover 扩散圆
            .drawBehind {
                if (hoverProgress > 0f && !disableHoverAnimation) {
                    val fallback = Offset(size.width / 2f, size.height / 2f)
                    val center = (if (isHovered) enterPosition else exitPosition) ?: fallback
                    val maxRadius = maxOf(
                        hypot(center.x, center.y),
                        hypot(size.width - center.x, center.y),
                        hypot(center.x, size.height - center.y),
                        hypot(size.width - center.x, size.height - center.y)
                    )
                    drawCircle(hoverColor, maxRadius * hoverProgress, center)
                }
            }
            .then(
                if (animatedBorderColor.alpha > 0f && !disableHoverAnimation)
                    Modifier.border(borderWidth, animatedBorderColor, shape)
                else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = if (!disableClickAnimation) indication else null,
                onClick = {
                    logger.debug("RippleBox clicked")
                    onClick()
                }
            ),
        content = content
    )
}