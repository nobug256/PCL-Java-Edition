package org.pcl_je.ui.plugin.builtin

import androidx.compose.runtime.Composable
import org.pcl_je.plugin.PclTitleBar
import org.pcl_je.plugin.PclTitleBarButton
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarButtonScope
import org.pcl_je.plugin.TitleBarContribution
import org.pcl_je.plugin.TitleBarScope
import org.pcl_je.plugin.PclPlugin
import org.pcl_je.plugin.Plugin
import org.pcl_je.ui.plugin.host.DefaultTitleBar
import org.pcl_je.ui.plugin.host.IconTitleBarButtonContribution

object BuiltinTitleBarIds {
    const val DEFAULT = "pcl:titlebar/default"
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
class BuiltinPlugin : Plugin

@PclTitleBar(id = BuiltinTitleBarIds.DEFAULT, order = 0, isDefault = true)
class DefaultTitleBarContribution : TitleBarContribution {
    @Composable
    override fun Content(scope: TitleBarScope) = DefaultTitleBar(scope)
}

@PclTitleBarButton(
    id = BuiltinTitleBarButtonIds.MINIMIZE,
    titleBarId = BuiltinTitleBarIds.DEFAULT,
    position = TitleBarButtonPosition.END,
    order = 0,
    tooltip = "最小化"
)
class MinimizeTitleBarButtonContribution : IconTitleBarButtonContribution() {
    override val iconSvg: String get() = PclIcons.MINIMIZE
    override fun onClick(scope: TitleBarButtonScope) = scope.window.minimize()
}

@PclTitleBarButton(
    id = BuiltinTitleBarButtonIds.CLOSE,
    titleBarId = BuiltinTitleBarIds.DEFAULT,
    position = TitleBarButtonPosition.END,
    order = 10,
    tooltip = "关闭"
)
class CloseTitleBarButtonContribution : IconTitleBarButtonContribution() {
    override val iconSvg: String get() = PclIcons.CLOSE
    override fun onClick(scope: TitleBarButtonScope) = scope.window.close()
}
