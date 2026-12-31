package org.pcl_je.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 折叠箭头的位置。
 */
enum class CollapsibleRippleBoxArrowPosition {
    /** 箭头在标题左侧。 */
    LEFT,

    /** 箭头在标题右侧（默认）。 */
    RIGHT
}

/**
 * 可折叠的 RippleBox：标题栏本身是一个 [RippleBox]，点击后在展开与折叠之间切换。
 *
 * 折叠时箭头朝下；展开时箭头旋转 180° 朝上，内容区域带垂直展开/收起与淡入淡出动画。
 * 内容通过 [content] 插槽传入，可用 [ScrollBox] 包裹实现内部滚动。
 *
 * @param title 标题文本
 * @param modifier 作用于整个组件外框
 * @param initiallyExpanded 初始是否展开
 * @param onExpandedChange 展开状态变化回调，参数为切换后的状态
 * @param arrowPosition 折叠箭头位置，默认 [CollapsibleRippleBoxArrowPosition.RIGHT]
 * @param arrowColor 箭头颜色
 * @param arrowSize 箭头尺寸
 * @param arrowRotationMillis 箭头旋转动画时长（毫秒）
 * @param titleColor 标题颜色
 * @param titleFontSize 标题字号
 * @param titleFontWeight 标题字重
 * @param titleMaxLines 标题最大行数，超出显示省略号
 * @param backgroundColor 外框背景色
 * @param borderColor 外框边框颜色
 * @param borderWidth 外框边框宽度
 * @param shape 外框形状（同时裁剪标题栏的水波纹与内容区域）
 * @param headerHeight 标题栏高度
 * @param headerHorizontalPadding 标题栏左右内边距
 * @param titleArrowSpacing 标题与箭头之间的间距
 * @param headerHoverColor 标题栏悬停扩散颜色
 * @param headerPressColor 标题栏按压水波纹颜色
 * @param contentPadding 展开内容区域的内边距
 * @param expandAnimationMillis 内容展开/收起动画时长（毫秒）
 * @param content 展开后显示的内容
 */
@Composable
fun CollapsibleRippleBox(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},

    arrowPosition: CollapsibleRippleBoxArrowPosition = CollapsibleRippleBoxArrowPosition.RIGHT,
    arrowColor: Color = PclControlPalette.accent,
    arrowSize: Dp = 16.dp,
    arrowRotationMillis: Int = 180,

    titleColor: Color = PclControlPalette.accent,
    titleFontSize: TextUnit = 13.sp,
    titleFontWeight: FontWeight = FontWeight.SemiBold,
    titleMaxLines: Int = 1,

    backgroundColor: Color = PclControlPalette.surfaceRaised,
    borderColor: Color = PclControlPalette.accent.copy(alpha = 0.4f),
    borderWidth: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(6.dp),

    headerHeight: Dp = 38.dp,
    headerHorizontalPadding: Dp = 12.dp,
    titleArrowSpacing: Dp = 8.dp,
    headerHoverColor: Color = Color.White.copy(alpha = 0.08f),
    headerPressColor: Color = Color.White.copy(alpha = 0.16f),

    contentPadding: PaddingValues = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
    expandAnimationMillis: Int = 200,

    content: @Composable ColumnScope.() -> Unit = {}
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    if (logger.isTraceEnabled()) {
        logger.trace(
            "CollapsibleRippleBox composed title={} expanded={} arrowPosition={}",
            title, expanded, arrowPosition
        )
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(borderWidth, borderColor, shape)
    ) {
        RippleBox(
            onClick = {
                expanded = !expanded
                logger.debug("CollapsibleRippleBox '{}' toggled expanded={}", title, expanded)
                onExpandedChange(expanded)
            },
            modifier = Modifier.fillMaxWidth().height(headerHeight),
            hoverColor = headerHoverColor,
            pressColor = headerPressColor,
            shape = RectangleShape
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = headerHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (arrowPosition == CollapsibleRippleBoxArrowPosition.LEFT) {
                    CollapsibleArrow(
                        expanded = expanded,
                        color = arrowColor,
                        size = arrowSize,
                        rotationMillis = arrowRotationMillis
                    )
                    Spacer(Modifier.width(titleArrowSpacing))
                }

                Text(
                    text = title,
                    color = titleColor,
                    fontSize = titleFontSize,
                    fontWeight = titleFontWeight,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (arrowPosition == CollapsibleRippleBoxArrowPosition.RIGHT) {
                    Spacer(Modifier.width(titleArrowSpacing))
                    CollapsibleArrow(
                        expanded = expanded,
                        color = arrowColor,
                        size = arrowSize,
                        rotationMillis = arrowRotationMillis
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(expandAnimationMillis)) +
                fadeIn(animationSpec = tween(expandAnimationMillis)),
            exit = shrinkVertically(animationSpec = tween(expandAnimationMillis)) +
                fadeOut(animationSpec = tween(expandAnimationMillis))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
private fun CollapsibleArrow(
    expanded: Boolean,
    color: Color,
    size: Dp,
    rotationMillis: Int
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(rotationMillis),
        label = "collapsibleArrowRotation"
    )
    Canvas(modifier = Modifier.size(size).rotate(rotation)) {
        val stroke = 1.7.dp.toPx()
        val path = Path().apply {
            moveTo(this@Canvas.size.width * 0.22f, this@Canvas.size.height * 0.38f)
            lineTo(this@Canvas.size.width * 0.5f, this@Canvas.size.height * 0.64f)
            lineTo(this@Canvas.size.width * 0.78f, this@Canvas.size.height * 0.38f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
