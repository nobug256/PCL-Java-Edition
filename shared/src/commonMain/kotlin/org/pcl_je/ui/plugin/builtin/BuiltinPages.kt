package org.pcl_je.ui.plugin.builtin

import androidx.compose.runtime.Composable
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.PageContribution
import org.pcl_je.plugin.PageScope
import org.pcl_je.plugin.PclPage
import org.pcl_je.plugin.PclSidebar
import org.pcl_je.plugin.SidebarContribution
import org.pcl_je.ui.graphics.PclIcons
import org.pcl_je.ui.pages.DownloadPage
import org.pcl_je.ui.pages.DownloadPageSideBar
import org.pcl_je.ui.pages.LaunchPage
import org.pcl_je.ui.pages.LaunchPageSideBar
import org.pcl_je.ui.pages.SettingsPage
import org.pcl_je.ui.pages.SettingsPageSideBar
import org.pcl_je.ui.pages.ToolsPage
import org.pcl_je.ui.pages.ToolsPageSideBar

private val logger: Logger = LogManager.getLogger("Core")

/** 内置页面 ID 常量。 */
object BuiltinPageIds {
    const val LAUNCH = "pcl:page/launch"
    const val DOWNLOAD = "pcl:page/download"
    const val SETTINGS = "pcl:page/settings"
    const val TOOLS = "pcl:page/tools"
}

object BuiltinSidebarIds {
    const val LAUNCH = "pcl:sidebar/launch"
    const val DOWNLOAD = "pcl:sidebar/download"
    const val SETTINGS = "pcl:sidebar/settings"
    const val TOOLS = "pcl:sidebar/tools"
}

// ===== 页面内容 =====

@PclPage(id = BuiltinPageIds.LAUNCH, title = "启动", order = 0, sidebarWidthDp = 300, isDefault = true)
class LaunchPageContribution : PageContribution {
    override val iconSvg: String
        get() {
            logger.trace("accessing builtin page icon: pageId={}", BuiltinPageIds.LAUNCH)
            return PclIcons.LAUNCH
        }

    @Composable
    override fun Content(scope: PageScope) {
        logger.debug("rendering builtin page: pageId={}, routePageId={}", BuiltinPageIds.LAUNCH, scope.route.pageId)
        LaunchPage(scope)
    }
}

@PclPage(id = BuiltinPageIds.DOWNLOAD, title = "下载", order = 1, sidebarWidthDp = 170)
class DownloadPageContribution : PageContribution {
    override val iconSvg: String
        get() {
            logger.trace("accessing builtin page icon: pageId={}", BuiltinPageIds.DOWNLOAD)
            return PclIcons.DOWNLOAD
        }

    @Composable
    override fun Content(scope: PageScope) {
        logger.debug("rendering builtin page: pageId={}, routePageId={}", BuiltinPageIds.DOWNLOAD, scope.route.pageId)
        DownloadPage()
    }
}

@PclPage(id = BuiltinPageIds.SETTINGS, title = "设置", order = 2, sidebarWidthDp = 135)
class SettingsPageContribution : PageContribution {
    override val iconSvg: String
        get() {
            logger.trace("accessing builtin page icon: pageId={}", BuiltinPageIds.SETTINGS)
            return PclIcons.SETTINGS
        }

    @Composable
    override fun Content(scope: PageScope) {
        logger.debug("rendering builtin page: pageId={}, routePageId={}", BuiltinPageIds.SETTINGS, scope.route.pageId)
        SettingsPage()
    }
}

@PclPage(id = BuiltinPageIds.TOOLS, title = "工具", order = 3, sidebarWidthDp = 120)
class ToolsPageContribution : PageContribution {
    override val iconSvg: String
        get() {
            logger.trace("accessing builtin page icon: pageId={}", BuiltinPageIds.TOOLS)
            return PclIcons.TOOLS
        }

    @Composable
    override fun Content(scope: PageScope) {
        logger.debug("rendering builtin page: pageId={}, routePageId={}", BuiltinPageIds.TOOLS, scope.route.pageId)
        ToolsPage()
    }
}

// ===== 侧边栏内容 =====

@PclSidebar(id = BuiltinSidebarIds.LAUNCH, pageId = BuiltinPageIds.LAUNCH, order = 0)
class LaunchSidebarContribution : SidebarContribution {
    @Composable
    override fun Content(scope: PageScope) {
        logger.trace("rendering builtin sidebar: sidebarId={}, pageId={}, routePageId={}", BuiltinSidebarIds.LAUNCH, BuiltinPageIds.LAUNCH, scope.route.pageId)
        LaunchPageSideBar(scope)
    }
}

@PclSidebar(id = BuiltinSidebarIds.DOWNLOAD, pageId = BuiltinPageIds.DOWNLOAD, order = 0)
class DownloadSidebarContribution : SidebarContribution {
    @Composable
    override fun Content(scope: PageScope) {
        logger.trace("rendering builtin sidebar: sidebarId={}, pageId={}, routePageId={}", BuiltinSidebarIds.DOWNLOAD, BuiltinPageIds.DOWNLOAD, scope.route.pageId)
        DownloadPageSideBar()
    }
}

@PclSidebar(id = BuiltinSidebarIds.SETTINGS, pageId = BuiltinPageIds.SETTINGS, order = 0)
class SettingsSidebarContribution : SidebarContribution {
    @Composable
    override fun Content(scope: PageScope) {
        logger.trace("rendering builtin sidebar: sidebarId={}, pageId={}, routePageId={}", BuiltinSidebarIds.SETTINGS, BuiltinPageIds.SETTINGS, scope.route.pageId)
        SettingsPageSideBar()
    }
}

@PclSidebar(id = BuiltinSidebarIds.TOOLS, pageId = BuiltinPageIds.TOOLS, order = 0)
class ToolsSidebarContribution : SidebarContribution {
    @Composable
    override fun Content(scope: PageScope) {
        logger.trace("rendering builtin sidebar: sidebarId={}, pageId={}, routePageId={}", BuiltinSidebarIds.TOOLS, BuiltinPageIds.TOOLS, scope.route.pageId)
        ToolsPageSideBar()
    }
}