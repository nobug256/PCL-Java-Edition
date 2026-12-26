package pcltest.fixture

import androidx.compose.runtime.Composable
import org.pcl_je.plugin.PageContribution
import org.pcl_je.plugin.PageScope
import org.pcl_je.plugin.PclPage
import org.pcl_je.plugin.PclPlugin
import org.pcl_je.plugin.PclSidebar
import org.pcl_je.plugin.PclTitleBar
import org.pcl_je.plugin.PclTitleBarButton
import org.pcl_je.plugin.Plugin
import org.pcl_je.plugin.PluginContext
import org.pcl_je.plugin.SidebarContribution
import org.pcl_je.plugin.TitleBarButtonContribution
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarButtonScope
import org.pcl_je.plugin.TitleBarContribution
import org.pcl_je.plugin.TitleBarScope

/** 测试用插件：记录生命周期回调。 */
@PclPlugin(id = "test:fixture", name = "测试插件", version = "2.0.0", description = "fixture", order = 5)
class FixturePlugin : Plugin {
    override fun onLoad(context: PluginContext) {
        loadCount++
        lastContext = context
    }

    override fun onEnable() {
        enableCount++
    }

    override fun onDisable() {
        disableCount++
    }

    companion object {
        var loadCount = 0
        var enableCount = 0
        var disableCount = 0
        var lastContext: PluginContext? = null
    }
}

@PclPage(
    id = "test:page",
    title = "测试页",
    order = 50,
    sidebarWidthDp = 111,
    isDefault = false,
    plugin = "test:fixture"
)
class FixturePage : PageContribution {
    override val iconSvg: String = "<svg/>"

    @Composable
    override fun Content(scope: PageScope) {
        scope.session["visits"] = (scope.session.get<Int>("visits") ?: 0) + 1
    }
}

/** 非顶级子页面：不出现在标题栏导航中，只能通过 PageScope.push / TitleBarScope.pushPage 打开。 */
@PclPage(
    id = "test:subpage",
    title = "子页",
    order = 51,
    sidebarWidthDp = 80,
    topLevel = false,
    titleBarId = "test:titlebar",
    plugin = "test:fixture"
)
class FixtureSubPage : PageContribution {
    @Composable
    override fun Content(scope: PageScope) = Unit
}

@PclSidebar(id = "test:sidebar", pageId = "test:page", order = 1, plugin = "test:fixture")
class FixtureSidebar : SidebarContribution {
    @Composable
    override fun Content(scope: PageScope) = Unit
}

@PclSidebar(id = "test:sub-sidebar", pageId = "test:subpage", order = 0, plugin = "test:fixture")
class FixtureSubSidebar : SidebarContribution {
    @Composable
    override fun Content(scope: PageScope) = Unit
}

@PclTitleBar(id = "test:titlebar", order = 1, plugin = "test:fixture")
class FixtureTitleBar : TitleBarContribution {
    @Composable
    override fun Content(scope: TitleBarScope) = Unit
}

@PclTitleBarButton(
    id = "test:button",
    titleBarId = "test:titlebar",
    position = TitleBarButtonPosition.START,
    order = 3,
    tooltip = "测试按钮",
    plugin = "test:fixture"
)
class FixtureTitleBarButton : TitleBarButtonContribution {
    override val iconSvg: String = "<svg/>"

    @Composable
    override fun Content(scope: TitleBarButtonScope) = Unit
}
