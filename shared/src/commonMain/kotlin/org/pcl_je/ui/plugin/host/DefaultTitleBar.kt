package org.pcl_je.ui.plugin.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarButtonScope
import org.pcl_je.plugin.TitleBarScope
import org.pcl_je.ui.components.Button
import org.pcl_je.ui.theme.longMaoBlue
import org.pcl_je.ui.theme.titleColor
import org.pcl_je.ui.theme.white

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 默认标题栏组合：应用标题 + 顶级页面导航按钮 + 三个分区的扩展按钮。
 *
 * 页面导航只展示 [TitleBarScope.pages]（即 `topLevel = true` 的页面）。
 * 自定义标题栏（[org.pcl_je.plugin.TitleBarContribution]）可以直接调用本函数复用完整布局，
 * 也可以只调用 [TitleBarButtonGroup] 在自有布局中嵌入扩展按钮。
 */
@Composable
fun DefaultTitleBar(scope: TitleBarScope) {
    val selectedId = scope.selectedPageId
    val iconSize = 18.0f
    logger.trace("rendering DefaultTitleBar: titleBarId={}, selectedPageId={}", scope.titleBarId, selectedId)

    Box(modifier = Modifier.fillMaxSize()) {
        // 左侧：应用标题 + START 分区按钮
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 30.dp)
                .offset(y = (-2).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = scope.appTitle,
                fontSize = 20.sp,
                color = white
            )
            TitleBarButtonGroup(scope, TitleBarButtonPosition.START)
        }

        // 中间：页面导航 + CENTER 分区按钮
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            scope.pages().forEach { page ->
                val isSelected = page.id == selectedId
                val hasIcon = !page.iconSvg.isNullOrBlank()
                Button(
                    onClick = {
                        logger.debug("title bar page selected: titleBarId={}, pageId={}, previousPageId={}", scope.titleBarId, page.id, selectedId)
                        scope.selectPage(page.id)
                    },
                    modifier = Modifier
                        .widthIn(min = 64.dp)
                        .padding(horizontal = 4.dp),
                    width = 64.dp,
                    height = 30.dp,
                    text = page.title,
                    textColor = if (isSelected) longMaoBlue else white,
                    textFontSize = 13.sp,
                    textFontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    backgroundColor = if (isSelected) Color.White else titleColor,
                    hoverColor = if (isSelected) Color.Black.copy(alpha = 0.06f)
                    else Color.White.copy(alpha = 0.12f),
                    pressColor = if (isSelected) Color.Black.copy(alpha = 0.12f)
                    else Color.White.copy(alpha = 0.24f),
                    borderWidth = 0.dp,
                    borderColor = Color.White.copy(alpha = 0f),
                    shape = RoundedCornerShape(50),
                    hoverExpandMillis = 180,
                    svgStr = page.iconSvg,
                    svgWidth = if (hasIcon) iconSize else null,
                    svgHeight = if (hasIcon) iconSize else null,
                    svgTintColor = if (!isSelected) Color.White else titleColor
                )
            }
            TitleBarButtonGroup(scope, TitleBarButtonPosition.CENTER)
        }

        // 右侧：END 分区按钮（默认是窗口最小化 / 关闭）
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TitleBarButtonGroup(scope, TitleBarButtonPosition.END)
        }
    }
}

/** 渲染挂载到当前标题栏某一分区的扩展按钮。 */
@Composable
fun TitleBarButtonGroup(scope: TitleBarScope, position: TitleBarButtonPosition) {
    logger.trace("rendering TitleBarButtonGroup: titleBarId={}, position={}, selectedPageId={}", scope.titleBarId, position, scope.selectedPageId)
    scope.buttons(position).forEach { descriptor ->
        logger.trace("mounting title bar button: titleBarId={}, position={}, buttonId={}", scope.titleBarId, position, descriptor.id)
        key(descriptor.id) {
            val buttonScope = TitleBarButtonScope(
                titleBarId = scope.titleBarId,
                selectedPageId = scope.selectedPageId,
                window = scope.window,
                descriptor = descriptor,
                registries = scope.registries,
                route = scope.route,
                navigator = scope.navigator
            )
            descriptor.content(buttonScope)
        }
    }
}