package org.pcl_je.ui.plugin.host

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarScope
import org.pcl_je.ui.components.RippleBox
import org.pcl_je.ui.graphics.PclIcons
import org.pcl_je.ui.graphics.svgStringToPainter
import org.pcl_je.ui.theme.white

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 详情标题栏组合：返回箭头 + 当前页面标题 + 三个分区的扩展按钮。
 *
 * 布局与 [DefaultTitleBar] 类似，但没有顶级页面的 Tab：
 *  - 左侧：当 [TitleBarScope.canGoBack] 为 true 时显示返回箭头，点击调用 [TitleBarScope.back]；
 *    标题取自 [TitleBarScope.pageTitle]（页面可通过 `scope.setTitle(...)` 动态修改）；
 *  - 中间：CENTER 分区按钮；
 *  - 右侧：END 分区按钮（默认是窗口最小化 / 关闭，因为它们是通配按钮）。
 *
 * 内置标题栏 `pcl:titlebar/detail` 渲染的就是本组合，自定义标题栏也可以直接复用。
 */
@Composable
fun DetailTitleBar(scope: TitleBarScope) {
    logger.trace("rendering DetailTitleBar: titleBarId={}, selectedPageId={}, canGoBack={}", scope.titleBarId, scope.selectedPageId, scope.canGoBack)
    Box(modifier = Modifier.fillMaxSize()) {
        // 左侧：返回箭头 + 页面标题 + START 分区按钮
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (scope.canGoBack) {
                RippleBox(
                    onClick = {
                        logger.debug("title bar back clicked: titleBarId={}, pageId={}, route={}", scope.titleBarId, scope.selectedPageId, scope.route?.pageId)
                        scope.back()
                    },
                    modifier = Modifier.size(30.dp),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Image(
                        painter = svgStringToPainter(PclIcons.BACK, 18f, 18f),
                        contentDescription = "返回",
                        colorFilter = ColorFilter.tint(white),
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.Center)
                    )
                }
            }
            Text(
                text = scope.pageTitle.ifBlank { scope.appTitle },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = white,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 360.dp)
            )
            TitleBarButtonGroup(scope, TitleBarButtonPosition.START)
        }

        // 中间：CENTER 分区按钮
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TitleBarButtonGroup(scope, TitleBarButtonPosition.CENTER)
        }

        // 右侧：END 分区按钮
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