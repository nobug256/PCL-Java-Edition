package org.pcl_je.ui.pages

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.launcherMc.getVersionList
import org.pcl_je.plugin.Config
import org.pcl_je.plugin.PageContribution
import org.pcl_je.plugin.PageScope
import org.pcl_je.plugin.PclPage
import org.pcl_je.ui.components.SimpleListItem
import java.io.File

private var select by mutableStateOf("test1")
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

        Column (modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp),
                horizontalAlignment = Alignment.Start
            ) {
                val config: Config = Config(".PCL_JE/config.json")

                val list: ArrayList<ItemIndex> = arrayListOf()

                if (! config["minecraft_version_folder"].exists) {
                    config["minecraft_version_folder"] = ".minecraft/versions/"
                }

                if (! config["select_version_id"].exists) {
                    config["select_version_id"] = ""
                }

                val versionList = getVersionList(File(config["minecraft_version_folder"].toStr))

                for (i in versionList) {
                    list.add(ItemIndex(i.id, {config["select_version_id"] = i.id}))
                }

                for (i in list) {
                    SimpleListItem(i.action_, i.text_, selected = (i.text_ == config["select_version_id"].toStr), modifier = Modifier.fillMaxWidth().height(100.dp))
                }

            }
        }

    }
}