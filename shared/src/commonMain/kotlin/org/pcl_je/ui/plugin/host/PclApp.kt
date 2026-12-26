package org.pcl_je.ui.plugin.host

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCirc
import androidx.compose.animation.core.EaseInOutExpo
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.DefaultPageNavigator
import org.pcl_je.plugin.PageDescriptor
import org.pcl_je.plugin.PageNavigator
import org.pcl_je.plugin.PageRoute
import org.pcl_je.plugin.PageScope
import org.pcl_je.plugin.PclRegistries
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarDescriptor
import org.pcl_je.plugin.TitleBarScope
import org.pcl_je.plugin.WindowController
import org.pcl_je.ui.theme.backgroundBrush
import org.pcl_je.ui.theme.boxColor
import org.pcl_je.ui.theme.titleColor

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 应用主界面宿主。
 *
 * 宿主只读取 [PclRegistries] 与 [PageNavigator]，不引用任何具体页面、侧边栏、标题栏实现：
 *  - 标题栏：按当前页面的 `titleBarId` 通过 [PclRegistries.titleBarFor] 解析（未知 ID 回退默认标题栏）；
 *  - 页面内容：当前路由对应页面描述符的 `content`，并把同一个 [PageScope] 传给页面与侧边栏；
 *  - 侧边栏：`registries.sidebarsForPage(pageId)`，宽度取页面描述符的 `sidebarWidthDp`；
 *  - 导航栈：默认使用 [DefaultPageNavigator]（以默认页面为根）；可通过 [navigator] 传入自定义实现；
 *  - [overlay]：位于最顶层的根级浮层（例如设置弹窗宿主）。
 *  - [titleBarDragArea]：标题栏拖拽区域包装器；桌面端传入 `WindowDraggableArea { ... }`，
 *    这样 commonMain 宿主不需要依赖 WindowScope（预览 / 测试环境可以保持默认空实现）。
 *
 * 页面被弹出后仍可能处于退出动画中，所以动画的目标状态使用 [PageFrame]：它同时快照了
 * 路由、页面描述符与 [PageScope]，旧页面动画期间仍能读取自己的会话与标题状态。
 *
 * 标题栏切换（解析出的标题栏 ID 变化）时：标题栏主体从右侧滑入、旧主体向左滑出；
 * 右侧 END 分区按钮（最小化 / 关闭等）固定在原位，只做淡入淡出。
 */
@Composable
fun PclApp(
    registries: PclRegistries,
    windowController: WindowController,
    appTitle: String = "PCL Java Edition",
    overlay: @Composable () -> Unit = {},
    titleBarDragArea: @Composable (@Composable () -> Unit) -> Unit = { content -> content() },
    navigator: PageNavigator? = null
) {
    val nav = navigator ?: remember(registries) { DefaultPageNavigator(registries) }
    val route = nav.current
    val selectedPage = route?.let { registries.pages[it.pageId] }
    val pageScope = route?.let { nav.scopeFor(it) }
    val frame: PageFrame? = if (route != null && selectedPage != null && pageScope != null) {
        PageFrame(route, selectedPage, pageScope)
    } else {
        null
    }
    val pageTitle = pageScope?.title?.value ?: selectedPage?.title ?: appTitle
    logger.trace("rendering PclApp: appTitle={}, routePageId={}, selectedPageId={}, pageTitle={}", appTitle, route?.pageId, selectedPage?.id, pageTitle)

    Box(modifier = Modifier.padding(8.dp)) {
        // 主窗口
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(brush = backgroundBrush)
        ) {
            // = 标题栏 =
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clipToBounds()
                    .background(titleColor)
            ) {
                val titleBar = if (selectedPage != null) {
                    registries.titleBarFor(selectedPage)
                } else {
                    registries.defaultTitleBar()
                }
                logger.trace("title bar resolved: selectedPageId={}, titleBarId={}", selectedPage?.id, titleBar?.id)
                val titleFrame = titleBar?.let { bar ->
                    val createScope = { hideEndButtons: Boolean ->
                        TitleBarScope(
                            titleBarId = bar.id,
                            selectedPageId = route?.pageId.orEmpty(),
                            window = windowController,
                            registries = registries,
                            appTitle = appTitle,
                            route = route,
                            pageTitle = pageTitle,
                            navigator = nav,
                            navigate = { id ->
                                logger.debug("navigating to root page: pageId={}, fromPageId={}, titleBarId={}", id, route?.pageId, bar.id)
                                nav.selectRoot(id)
                            },
                            hideEndButtons = hideEndButtons
                        )
                    }
                    TitleBarFrame(
                        descriptor = bar,
                        contentScope = createScope(true),
                        endScope = createScope(false)
                    )
                } ?: TitleBarFrame(null, null, null)

                titleBarDragArea {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = titleFrame,
                            contentKey = { it.descriptor?.id },
                            transitionSpec = {
                                slideInHorizontally(
                                    tween(220, easing = EaseInOutCirc)
                                ) { it / 5 } togetherWith
                                        slideOutHorizontally(
                                            tween(220, easing = EaseInOutCirc)
                                        ) { -it / 5 }
                            },
                            label = "titleBar"
                        ) { current ->
                            Box(modifier = Modifier.fillMaxSize()) {
                                val bar = current.descriptor
                                val scope = current.contentScope
                                if (bar != null && scope != null) {
                                    logger.trace("rendering title bar content: titleBarId={}, selectedPageId={}", bar.id, scope.selectedPageId)
                                    key(bar.id) {
                                        bar.content(scope)
                                    }
                                } else {
                                    Text(
                                        text = appTitle,
                                        color = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(start = 30.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 右侧 END 按钮（最小化 / 关闭等）固定在原位，只做淡入淡出
                AnimatedContent(
                    targetState = titleFrame,
                    contentKey = { it.descriptor?.id },
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(220))
                    },
                    modifier = Modifier.align(Alignment.CenterEnd),
                    label = "titleBarEndButtons"
                ) { current ->
                    val scope = current.endScope
                    if (scope != null) {
                        Row(
                            modifier = Modifier.padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TitleBarButtonGroup(scope, TitleBarButtonPosition.END)
                        }
                    }
                }
            }

            // = 窗口内容（页面 + 侧边栏）=
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp)
                    .background(Color(0x0))
            ) {
                val targetWidth: Dp = (selectedPage?.sidebarWidthDp ?: 0).dp
                val widthAnim = remember { Animatable(targetWidth, Dp.VectorConverter) }
                LaunchedEffect(targetWidth) {
                    logger.debug("sidebar width changed: pageId={}, targetWidthDp={}", selectedPage?.id, targetWidth.value)
                    widthAnim.animateTo(
                        targetValue = targetWidth,
                        animationSpec = tween(220, easing = EaseInOutExpo)
                    )
                    logger.debug("sidebar width animation finished: pageId={}, widthDp={}", selectedPage?.id, widthAnim.value.value)
                }

                // 页面内容
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = widthAnim.value)
                ) {
                    AnimatedContent(
                        targetState = frame,
                        transitionSpec = {
                            (slideInVertically { -it / 5 } + fadeIn(tween(120))) togetherWith
                                    (slideOutVertically { it / 5 } + fadeOut(tween(120)))
                        },
                        label = "page"
                    ) { current ->
                        if (current != null) {
                            logger.trace("rendering page content: pageId={}, instanceId={}", current.page.id, current.route.instanceId)
                            key(current.route.instanceId) {
                                current.page.content(current.scope)
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(text = "没有可用的页面，请检查插件配置。", color = Color.White)
                            }
                        }
                    }
                }

                // 侧边栏
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(widthAnim.value)
                        .background(boxColor)
                ) {
                    AnimatedContent(
                        targetState = frame,
                        transitionSpec = {
                            (slideInHorizontally { -it / 5 } + fadeIn(tween(120))) togetherWith
                                    (slideOutVertically { it / 5 } + fadeOut(tween(120)))
                        },
                        label = "sidebar"
                    ) { current ->
                        if (current != null) {
                            val sidebars = registries.sidebarsForPage(current.route.pageId)
                            logger.trace("rendering sidebars: pageId={}, sidebarIds={}", current.route.pageId, sidebars.map { it.id })
                            if (sidebars.isNotEmpty()) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    sidebars.forEach { sidebar ->
                                        key(sidebar.id) {
                                            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                                                sidebar.content(current.scope)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 根层级浮层（覆盖标题栏、内容区和侧边栏）
            overlay()
        }
    }
}

/** 动画目标：把路由、页面描述符和页面作用域绑定在一起，退出动画期间旧作用域仍然可用。 */
private data class PageFrame(
    val route: PageRoute,
    val page: PageDescriptor,
    val scope: PageScope
) {
    init {
        logger.trace("PageFrame created: pageId={}, routeInstanceId={}", page.id, route.instanceId)
    }
}

/**
 * 标题栏动画目标：快照当前标题栏、滑动内容作用域与固定 END 按钮作用域。
 *
 * `contentKey` 只比较标题栏 ID，所以同一个标题栏跨页面复用时不会重复播放滑入动画；
 * 切换标题栏时：主体从右侧滑入、旧主体向左滑出；END 按钮固定在右侧并淡入淡出。
 */
private data class TitleBarFrame(
    val descriptor: TitleBarDescriptor?,
    val contentScope: TitleBarScope?,
    val endScope: TitleBarScope?
) {
    init {
        logger.trace("TitleBarFrame created: titleBarId={}", descriptor?.id)
    }
}