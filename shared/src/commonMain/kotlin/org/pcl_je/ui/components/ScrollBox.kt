package org.pcl_je.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.ui.functions.lighten

private val logger: Logger = LogManager.getLogger("Core")

/** 滚动条滑块的位置与尺寸（单位：px）。 */
private data class ScrollbarGeometry(
    val thumbTop: Float,
    val thumbHeight: Float,
    val travel: Float
)

private fun scrollbarGeometry(
    viewportHeight: Float,
    maxScroll: Int,
    scroll: Int,
    margin: Float,
    minThumbHeight: Float
): ScrollbarGeometry {
    val trackHeight = (viewportHeight - margin * 2f).coerceAtLeast(1f)
    val contentHeight = viewportHeight + maxScroll
    val ratio = if (contentHeight > 0f) viewportHeight / contentHeight else 1f
    val thumbHeight = (trackHeight * ratio).coerceIn(minOf(minThumbHeight, trackHeight), trackHeight)
    val travel = (trackHeight - thumbHeight).coerceAtLeast(0f)
    val fraction = if (maxScroll > 0) (scroll.toFloat() / maxScroll).coerceIn(0f, 1f) else 0f
    return ScrollbarGeometry(
        thumbTop = margin + travel * fraction,
        thumbHeight = thumbHeight,
        travel = travel
    )
}

/**
 * 以 [Box] 为基底的可垂直滚动容器，右侧带自定义滚动条。
 *
 * 内容区域直接使用 [verticalScroll]，[content] 是 [BoxScope] 作用域，
 * 列表项可以用 [RippleBox] 包裹以获得悬停/按压反馈。
 *
 * 滚动条滑块颜色状态（切换时带 120ms 颜色渐变）：
 * - 非悬停：`scrollbarColor.copy(alpha = 0.5f)`
 * - 悬停：`scrollbarColor.copy(alpha = 0.8f)`
 * - 按压/拖拽：`scrollbarColor.lighten(0.2f).copy(alpha = 1f)`
 *
 * 滚动条会根据容器尺寸与内容高度自动显示/隐藏：内容不再溢出时整体透明度渐隐至 0，
 * 重新溢出时渐显；隐藏期间不响应指针事件，并重置悬停/按压状态。
 *
 * 支持拖动滑块、点击轨道跳转以及滚轮滚动（滑块覆盖区域不会截断滚轮）。
 *
 * @param modifier 外部修饰符，尺寸由调用方决定
 * @param state 滚动状态，默认 [rememberScrollState]
 * @param contentPadding 内容区内边距
 * @param scrollbarColor 滚动条基础色，默认主题强调色
 * @param scrollbarWidth 滑块宽度
 * @param scrollbarMargin 滑块距离容器上下右边缘的间距
 * @param scrollbarMinHeight 滑块最小高度
 * @param scrollbarHitPadding 滑块可交互区域向左右额外扩展的宽度，让细滚动条更容易悬停/拖动
 * @param scrollbarFadeMillis 滚动条显示/隐藏的渐变动画时长（毫秒）
 * @param content 滚动内容
 */
@Composable
fun ScrollBox(
    modifier: Modifier = Modifier,
    state: ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    scrollbarColor: Color = PclControlPalette.accent,
    scrollbarWidth: Dp = 4.dp,
    scrollbarMargin: Dp = 2.dp,
    scrollbarMinHeight: Dp = 24.dp,
    scrollbarHitPadding: Dp = 6.dp,
    scrollbarFadeMillis: Int = 180,
    content: @Composable BoxScope.() -> Unit
) {
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var scrollbarHovered by remember { mutableStateOf(false) }
    var scrollbarPressed by remember { mutableStateOf(false) }

    val canScroll = state.maxValue > 0 && viewportSize.height > 0

    val thumbColor by animateColorAsState(
        targetValue = when {
            canScroll && scrollbarPressed -> scrollbarColor.lighten(0.2f).copy(alpha = 1f)
            canScroll && scrollbarHovered -> scrollbarColor.copy(alpha = 0.8f)
            else -> scrollbarColor.copy(alpha = 0.5f)
        },
        animationSpec = tween(120),
        label = "ScrollBoxScrollbarColor"
    )

    val scrollbarVisibility by animateFloatAsState(
        targetValue = if (canScroll) 1f else 0f,
        animationSpec = tween(scrollbarFadeMillis),
        label = "ScrollBoxScrollbarVisibility"
    )

    // 内容不再溢出时（包括悬停/拖拽期间尺寸变大），重置交互状态，避免滚动条下次出现时颜色残留
    LaunchedEffect(canScroll) {
        if (!canScroll) {
            scrollbarHovered = false
            scrollbarPressed = false
        }
    }

    val density = LocalDensity.current
    val marginPx = with(density) { scrollbarMargin.toPx() }
    val minThumbPx = with(density) { scrollbarMinHeight.toPx() }
    val hitWidth = scrollbarWidth + scrollbarHitPadding * 2
    val coroutineScope = rememberCoroutineScope()

    logger.trace(
        "ScrollBox composed viewport={} maxScroll={} scroll={} hovered={} pressed={}",
        viewportSize, state.maxValue, state.value, scrollbarHovered, scrollbarPressed
    )

    Box(modifier = modifier.onSizeChanged { viewportSize = it }) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(state)
                .padding(contentPadding),
            content = content
        )

        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(hitWidth)
                .then(
                    if (canScroll) {
                        Modifier.pointerInput(state, marginPx, minThumbPx) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    when (event.type) {
                                        PointerEventType.Enter -> scrollbarHovered = true
                                        PointerEventType.Exit -> scrollbarHovered = false
                                        PointerEventType.Press -> {
                                            scrollbarPressed = true
                                            val position = event.changes.firstOrNull()?.position ?: continue
                                            val geometry = scrollbarGeometry(
                                                viewportHeight = size.height.toFloat(),
                                                maxScroll = state.maxValue,
                                                scroll = state.value,
                                                margin = marginPx,
                                                minThumbHeight = minThumbPx
                                            )
                                            val onThumb = position.y >= geometry.thumbTop &&
                                                position.y <= geometry.thumbTop + geometry.thumbHeight
                                            if (!onThumb && geometry.travel > 0f) {
                                                val fraction = ((position.y - marginPx - geometry.thumbHeight / 2f) / geometry.travel)
                                                    .coerceIn(0f, 1f)
                                                coroutineScope.launch { state.scrollTo((fraction * state.maxValue).toInt()) }
                                            }
                                            event.changes.forEach { it.consume() }
                                        }
                                        PointerEventType.Release -> {
                                            scrollbarPressed = false
                                            event.changes.forEach { it.consume() }
                                        }
                                        PointerEventType.Scroll -> {
                                            val delta = event.changes.fold(0f) { acc, change -> acc + change.scrollDelta.y }
                                            if (delta != 0f) {
                                                // 与 Compose Desktop 在 Windows 上的滚轮换算保持一致
                                                state.dispatchRawDelta(-delta * (size.height / 20f))
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                        else -> {
                                            if (event.changes.none { it.pressed } && scrollbarPressed) {
                                                scrollbarPressed = false
                                            }
                                            val change = event.changes.firstOrNull { it.pressed }
                                            if (change != null) {
                                                val dragY = change.positionChange().y
                                                if (dragY != 0f) {
                                                    val geometry = scrollbarGeometry(
                                                        viewportHeight = size.height.toFloat(),
                                                        maxScroll = state.maxValue,
                                                        scroll = state.value,
                                                        margin = marginPx,
                                                        minThumbHeight = minThumbPx
                                                    )
                                                    if (geometry.travel > 0f) {
                                                        state.dispatchRawDelta(dragY * state.maxValue / geometry.travel)
                                                    }
                                                    change.consume()
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            if (scrollbarVisibility > 0f) {
                val geometry = scrollbarGeometry(
                    viewportHeight = size.height,
                    maxScroll = state.maxValue,
                    scroll = state.value,
                    margin = marginPx,
                    minThumbHeight = minThumbPx
                )
                val barWidth = scrollbarWidth.toPx()
                drawRoundRect(
                    color = thumbColor.copy(alpha = thumbColor.alpha * scrollbarVisibility),
                    topLeft = Offset(size.width - marginPx - barWidth, geometry.thumbTop),
                    size = Size(barWidth, geometry.thumbHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}
