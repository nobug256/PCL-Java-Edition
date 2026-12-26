package org.pcl_je.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * PCL 风格的界面内嵌弹窗。
 *
 * 弹窗由当前 Composable 树中的遮罩层和卡片组成，不会创建新的系统窗口。
 * 使用时将 [PclDialog] 放在页面根 `Box` 的最后一个子节点，以便覆盖在页面内容上方。
 *
 * @param visible 是否显示
 * @param onDismissRequest 请求关闭（点击遮罩或外部逻辑触发）
 * @param title 弹窗标题
 * @param width 弹窗宽度
 * @param dismissOnBackdropClick 点击遮罩是否关闭
 * @param content 弹窗正文
 * @param buttons 底部按钮，通常放置一个或多个 [Button]
 */
@Composable
fun PclDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    width: Dp = 460.dp,
    dismissOnBackdropClick: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    backgroundColor: Color = Color.Black.copy(alpha = 0.2f),
    tintColor: Color = PclControlPalette.accent
) {
    logger.trace("PclDialog composed visible={} title={} width={} dismissOnBackdropClick={}", visible, title, width, dismissOnBackdropClick)
    val transition = updateTransition(targetState = visible, label = "PclDialogTransition")

    val scrimAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 180) },
        label = "dialogScrimAlpha"
    ) { isVisible -> if (isVisible) 1f else 0f }

    val cardAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 160) },
        label = "dialogCardAlpha"
    ) { isVisible -> if (isVisible) 1f else 0f }

    // 0 表示已归位（完全显示），1 表示处于下方待弹出状态。
    val slideProgress by transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                tween(durationMillis = 360, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = 220, easing = FastOutSlowInEasing)
            }
        },
        label = "dialogSlideProgress"
    ) { isVisible -> if (isVisible) 0f else 1f }

    // 从略微倾斜的状态回正，使用弹簧动画保留轻微的回正过冲。
    val tiltAngle by transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
            } else {
                tween(durationMillis = 220)
            }
        },
        label = "dialogTiltAngle"
    ) { isVisible -> if (isVisible) 0f else -7f }

    // 隐藏后继续保留几帧动画，直到遮罩和卡片完全淡出。
    if (!visible && scrimAlpha <= 0.001f && cardAlpha <= 0.001f) {
        logger.trace("PclDialog hidden, skip composition title={}", title)
        return
    }

    val shape = RoundedCornerShape(12.dp)
    val backdropInteraction = remember { MutableInteractionSource() }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null,
                    enabled = visible,
                    onClick = {
                        if (dismissOnBackdropClick) {
                            logger.debug("PclDialog backdrop clicked, dismiss title={}", title)
                            onDismissRequest()
                        } else {
                            logger.trace("PclDialog backdrop clicked, dismiss disabled title={}", title)
                        }
                    }
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(width)
                .graphicsLayer {
                    alpha = cardAlpha
                    translationY = slideProgress * 260.dp.toPx()
                    rotationZ = tiltAngle
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                }
                .clip(shape)
                .background(PclControlPalette.dialogSurface)
                .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
                // 吃掉卡片范围内的点击，避免穿透到遮罩层。
                .pointerInput(Unit) {
                    detectTapGestures { }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Text(
                    text = title,
                    color = tintColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 28.sp
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(tintColor)
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    content = content
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = buttons
                )
            }
        }
    }
}