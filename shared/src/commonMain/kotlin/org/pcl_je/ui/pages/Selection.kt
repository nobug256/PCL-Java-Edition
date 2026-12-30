package org.pcl_je.ui.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.PageContribution
import org.pcl_je.plugin.PageScope
import org.pcl_je.plugin.PclPage
import org.pcl_je.ui.components.Button

private val logger: Logger = LogManager.getLogger("Core")

@PclPage(
    id = "pcl:page/selection",
    title = "实例选择",
    topLevel = false,                       // 不出现在默认 Tab 里，只能通过 push 打开
    titleBarId = "pcl:titlebar/detail",     // 内置详情标题栏：自带返回箭头 + 标题
    sidebarWidthDp = 300,                   // 可选：详情页自己的侧边栏
)
class Selection : PageContribution {
    init {
        logger.debug("Selection page contribution created")
    }

    @Composable
    override fun Content(scope: PageScope) {
        val instanceName = scope.arg("instance", "实例选择")
        logger.debug("Selection page content composing, pageId=pcl:page/selection, instance={}", instanceName)

        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("正在设置：$instanceName", color = Color.White)
        }

        Button(
            onClick = {
                logger.debug("Selection button clicked, navigate to pcl:page/properties")
                // 把实例名透传给设置页，否则 Properties 只会拿到默认值
                scope.push("pcl:page/properties", mapOf("instance" to instanceName))
            },
            text = "",
            width = 60.dp,
            height = 60.dp
        )
    }
}