package org.pcl_je.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * PCL 风格进度条。
 *
 * @param progress 进度，取值范围 0f..1f
 * @param height 进度条高度
 * @param indeterminate 是否为不确定进度（循环滚动）
 * @param showLabel 是否在右侧显示百分比
 */
@Composable
fun PclProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    indeterminate: Boolean = false,
    showLabel: Boolean = false,
) {
    logger.trace("PclProgressBar composed progress={} height={} indeterminate={} showLabel={}", progress, height, indeterminate, showLabel)
    if (indeterminate) {
        val infiniteTransition = rememberInfiniteTransition(label = "progressIndeterminate")
        val offset by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1300, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "progressIndeterminateOffset"
        )
        if (showLabel) {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
                ProgressTrack(
                    modifier = Modifier.weight(1f),
                    height = height,
                    indeterminateOffset = offset
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "处理中…",
                    color = PclControlPalette.textSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            ProgressTrack(
                modifier = modifier,
                height = height,
                indeterminateOffset = offset
            )
        }
    } else {
        val clamped = progress.coerceIn(0f, 1f)
        val animatedProgress by animateFloatAsState(
            targetValue = clamped,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "progressAnimated"
        )
        if (showLabel) {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
                ProgressTrack(
                    modifier = Modifier.weight(1f),
                    height = height,
                    fraction = animatedProgress
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${(animatedProgress * 100f).roundToInt()}%",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        } else {
            ProgressTrack(
                modifier = modifier,
                height = height,
                fraction = animatedProgress
            )
        }
    }
}

@Composable
private fun ProgressTrack(
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    fraction: Float = 0f,
    indeterminateOffset: Float? = null,
) {
    logger.trace("ProgressTrack composed fraction={} indeterminate={}", fraction, indeterminateOffset)
    Canvas(modifier = modifier.height(height)) {
        val radius = CornerRadius(size.height / 2f)
        val trackColor = Color.White.copy(alpha = 0.10f)
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = radius
        )

        if (indeterminateOffset != null) {
            val segmentWidth = (size.width * 0.35f).coerceAtLeast(size.height)
            val left = (size.width - segmentWidth) * indeterminateOffset
            drawRoundRect(
                color = PclControlPalette.accent,
                topLeft = Offset(left, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = radius
            )
        } else if (fraction > 0f) {
            val activeWidth = (size.width * fraction).coerceAtLeast(size.height)
                .coerceAtMost(size.width)
            drawRoundRect(
                color = PclControlPalette.accent,
                size = Size(activeWidth, size.height),
                cornerRadius = radius
            )
        }
    }
}