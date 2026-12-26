package org.pcl_je.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 下拉框 / 日期 / 时间选择器共用的触发器外观。
 */
@Composable
internal fun PclPickerField(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    expanded: Boolean = false,
    isPlaceholder: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    logger.trace("PclPickerField composed text={} enabled={} expanded={} isPlaceholder={}", text, enabled, expanded, isPlaceholder)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            expanded -> PclControlPalette.accent
            hovered && enabled -> PclControlPalette.borderHover
            else -> PclControlPalette.border
        },
        animationSpec = tween(140),
        label = "pickerFieldBorder"
    )
    val backgroundColor by animateColorAsState(
        targetValue = if (expanded) PclControlPalette.surfaceRaised else PclControlPalette.field,
        animationSpec = tween(140),
        label = "pickerFieldBackground"
    )

    Row(
        modifier = modifier
            .height(40.dp)
            .fillMaxWidth()
            .clip(PclControlShape)
            .background(backgroundColor)
            .border(1.dp, borderColor, PclControlShape)
            .hoverable(interactionSource, enabled = enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    logger.debug("PclPickerField clicked text={} enabled={} expanded={}", text, enabled, expanded)
                    onClick()
                }
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            color = when {
                !enabled -> PclControlPalette.textMuted
                isPlaceholder -> PclControlPalette.textMuted
                else -> Color.White
            },
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            trailing()
        }
    }
}

@Composable
internal fun PclSmallIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    logger.trace("PclSmallIconButton composed enabled={}", enabled)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val backgroundColor by animateColorAsState(
        targetValue = if (hovered && enabled) Color.White.copy(alpha = 0.08f) else Color.Transparent,
        animationSpec = tween(120),
        label = "smallIconButtonBackground"
    )
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .hoverable(interactionSource, enabled = enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    logger.debug("PclSmallIconButton clicked enabled={}", enabled)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
internal fun PclChevronIcon(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    color: Color = PclControlPalette.textSecondary,
) {
    logger.trace("PclChevronIcon composed expanded={}", expanded)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(160),
        label = "chevronRotation"
    )
    Canvas(modifier = modifier.size(16.dp).rotate(rotation)) {
        val stroke = 1.7.dp.toPx()
        val path = Path().apply {
            moveTo(size.width * 0.22f, size.height * 0.38f)
            lineTo(size.width * 0.5f, size.height * 0.64f)
            lineTo(size.width * 0.78f, size.height * 0.38f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun PclCalendarIcon(
    modifier: Modifier = Modifier,
    color: Color = PclControlPalette.textSecondary,
) {
    logger.trace("PclCalendarIcon composed")
    Canvas(modifier = modifier.size(16.dp)) {
        val stroke = 1.6.dp.toPx()
        val left = size.width * 0.14f
        val top = size.height * 0.22f
        val right = size.width * 0.86f
        val bottom = size.height * 0.88f
        drawRoundRect(
            color = color,
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = color,
            start = Offset(left, size.height * 0.42f),
            end = Offset(right, size.height * 0.42f),
            strokeWidth = stroke
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.34f, size.height * 0.10f),
            end = Offset(size.width * 0.34f, size.height * 0.30f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.66f, size.height * 0.10f),
            end = Offset(size.width * 0.66f, size.height * 0.30f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = 1.1.dp.toPx(),
            center = Offset(size.width * 0.38f, size.height * 0.64f)
        )
        drawCircle(
            color = color,
            radius = 1.1.dp.toPx(),
            center = Offset(size.width * 0.62f, size.height * 0.64f)
        )
    }
}

@Composable
internal fun PclClockIcon(
    modifier: Modifier = Modifier,
    color: Color = PclControlPalette.textSecondary,
) {
    logger.trace("PclClockIcon composed")
    Canvas(modifier = modifier.size(16.dp)) {
        val stroke = 1.6.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = color,
            radius = size.minDimension * 0.38f,
            center = center,
            style = Stroke(width = stroke)
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x, size.height * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(size.width * 0.72f, size.height * 0.56f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(color = color, radius = 1.4.dp.toPx(), center = center)
    }
}

/**
 * 控件展示页里用于标识控件类型的小标签。
 */
@Composable
internal fun ControlTypeLabel(text: String) {
    logger.trace("ControlTypeLabel composed text={}", text)
    Text(
        text = text,
        color = PclControlPalette.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 14.sp
    )
}