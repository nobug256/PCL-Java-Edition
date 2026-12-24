package org.pcl_je.ui.plugin.host

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutExpo
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.pcl_je.plugin.PclRegistries
import org.pcl_je.plugin.TitleBarScope
import org.pcl_je.plugin.WindowController
import org.pcl_je.ui.theme.backgroundBrush
import org.pcl_je.ui.theme.boxColor
import org.pcl_je.ui.theme.titleColor

/**
 * 应用主界面宿主。
 *
 * 宿主只读取 [PclRegistries]，不引用任何具体页面、侧边栏、标题栏实现：
 *  - 标题栏：`registries.defaultTitleBar()` 对应的贡献点；
 *  - 页面内容：当前页面描述符的 `content`；
 *  - 侧边栏：`registries.sidebarsForPage(pageId)`，宽度取页面描述符的 `sidebarWidthDp`；
 *  - [overlay]：位于最顶层的根级浮层（例如设置弹窗宿主）。
 *  - [titleBarDragArea]：标题栏拖拽区域包装器；桌面端传入 `WindowDraggableArea { ... }`，
 *    这样 commonMain 宿主不需要依赖 WindowScope（预览 / 测试环境可以保持默认空实现）。
 */
@Composable
fun PclApp(
    registries: PclRegistries,
    windowController: WindowController,
    appTitle: String = "PCL Java Edition",
    overlay: @Composable () -> Unit = {},
    titleBarDragArea: @Composable (@Composable () -> Unit) -> Unit = { content -> content() }
) {
    val pages = registries.pages.all()
    var selectedPageId by remember {
        mutableStateOf(registries.defaultPage()?.id.orEmpty())
    }
    val selectedPage = registries.pages[selectedPageId] ?: pages.firstOrNull()
    val currentPageId = selectedPage?.id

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
                    .background(titleColor)
            ) {
                titleBarDragArea {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val titleBar = registries.defaultTitleBar()
                        if (titleBar != null) {
                            val scope = TitleBarScope(
                                titleBarId = titleBar.id,
                                selectedPageId = currentPageId.orEmpty(),
                                window = windowController,
                                registries = registries,
                                appTitle = appTitle,
                                navigate = { id ->
                                    if (registries.pages.contains(id)) {
                                        selectedPageId = id
                                    }
                                }
                            )
                            key(titleBar.id) {
                                titleBar.content(scope)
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
                    widthAnim.animateTo(
                        targetValue = targetWidth,
                        animationSpec = tween(220, easing = EaseInOutExpo)
                    )
                }

                // 页面内容
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = widthAnim.value)
                ) {
                    AnimatedContent(
                        targetState = currentPageId,
                        transitionSpec = {
                            (slideInVertically { -it / 5 } + fadeIn(tween(120))) togetherWith
                                    (slideOutVertically { it / 5 } + fadeOut(tween(120)))
                        },
                        label = "page"
                    ) { pageId ->
                        val page = pageId?.let { registries.pages[it] }
                        if (page != null) {
                            key(page.id) {
                                page.content()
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
                        targetState = currentPageId,
                        transitionSpec = {
                            (slideInHorizontally { -it / 5 } + fadeIn(tween(120))) togetherWith
                                    (slideOutVertically { it / 5 } + fadeOut(tween(120)))
                        },
                        label = "sidebar"
                    ) { pageId ->
                        val sidebars = pageId?.let { registries.sidebarsForPage(it) }.orEmpty()
                        if (sidebars.isNotEmpty()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                sidebars.forEach { sidebar ->
                                    key(sidebar.id) {
                                        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                                            sidebar.content()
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
