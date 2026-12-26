package org.pcl_je.ui.plugin.builtin

import androidx.compose.runtime.Composable
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.PclTitleBar
import org.pcl_je.plugin.PclTitleBarButton
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarButtonScope
import org.pcl_je.plugin.TitleBarContribution
import org.pcl_je.plugin.TitleBarScope
import org.pcl_je.plugin.PclPlugin
import org.pcl_je.plugin.Plugin
import org.pcl_je.ui.graphics.PclIcons
import org.pcl_je.ui.plugin.host.DefaultTitleBar
import org.pcl_je.ui.plugin.host.DetailTitleBar
import org.pcl_je.ui.plugin.host.IconTitleBarButtonContribution

private val logger: Logger = LogManager.getLogger("Core")

object BuiltinTitleBarIds {
    const val DEFAULT = "pcl:titlebar/default"

    /** 详情页/子页标题栏：返回箭头 + 当前页面标题 + 挂载到该标题栏的按钮。 */
    const val DETAIL = "pcl:titlebar/detail"
}

object BuiltinTitleBarButtonIds {
    const val MINIMIZE = "pcl:titlebar-button/minimize"
    const val CLOSE = "pcl:titlebar-button/close"
}

/**
 * 内置插件：生命周期为空实现，仅用于在插件列表中展示，并作为外部插件的写法示例。
 * 内置页面/标题栏等贡献点属于核心贡献（注解 plugin 字段留空），始终注册。
 */
@PclPlugin(id = "pcl:builtin", name = "PCL 内置插件", version = "1.0.0", description = "PCL Java Edition 内置界面")
class BuiltinPlugin : Plugin {
    init {
        logger.info("builtin plugin initialized: pluginId=pcl:builtin")
    }
}

@PclTitleBar(id = BuiltinTitleBarIds.DEFAULT, order = 0, isDefault = true)
class DefaultTitleBarContribution : TitleBarContribution {
    @Composable
    override fun Content(scope: TitleBarScope) {
        logger.trace("rendering builtin title bar: titleBarId={}, selectedPageId={}", BuiltinTitleBarIds.DEFAULT, scope.selectedPageId)
        DefaultTitleBar(scope)
    }
}

@PclTitleBar(id = BuiltinTitleBarIds.DETAIL, order = 1)
class DetailTitleBarContribution : TitleBarContribution {
    @Composable
    override fun Content(scope: TitleBarScope) {
        logger.trace("rendering builtin title bar: titleBarId={}, selectedPageId={}, canGoBack={}", BuiltinTitleBarIds.DETAIL, scope.selectedPageId, scope.canGoBack)
        DetailTitleBar(scope)
    }
}

// 窗口按钮不指定 titleBarId（留空 = 通配所有标题栏），因此默认标题栏与详情标题栏都能看到它们。
@PclTitleBarButton(
    id = BuiltinTitleBarButtonIds.MINIMIZE,
    position = TitleBarButtonPosition.END,
    order = 0,
    tooltip = "最小化"
)
class MinimizeTitleBarButtonContribution : IconTitleBarButtonContribution() {
    override val iconSvg: String
        get() {
            logger.trace("accessing title bar button icon: buttonId={}", BuiltinTitleBarButtonIds.MINIMIZE)
            return PclIcons.MINIMIZE
        }

    override fun onClick(scope: TitleBarButtonScope) {
        logger.debug("window minimize clicked: buttonId={}, titleBarId={}, selectedPageId={}", BuiltinTitleBarButtonIds.MINIMIZE, scope.titleBarId, scope.selectedPageId)
        scope.window.minimize()
    }
}

@PclTitleBarButton(
    id = BuiltinTitleBarButtonIds.CLOSE,
    position = TitleBarButtonPosition.END,
    order = 10,
    tooltip = "关闭"
)
class CloseTitleBarButtonContribution : IconTitleBarButtonContribution() {
    override val iconSvg: String
        get() {
            logger.trace("accessing title bar button icon: buttonId={}", BuiltinTitleBarButtonIds.CLOSE)
            return PclIcons.CLOSE
        }

    override fun onClick(scope: TitleBarButtonScope) {
        logger.debug("window close clicked: buttonId={}, titleBarId={}, selectedPageId={}", BuiltinTitleBarButtonIds.CLOSE, scope.titleBarId, scope.selectedPageId)
        scope.window.close()
    }
}