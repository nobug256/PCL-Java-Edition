package org.pcl_je.plugin

import androidx.compose.runtime.Composable

/**
 * 贡献点接口。
 *
 * 所有贡献点实现类都要求无参构造，加载器通过反射实例化后调用这里的 Composable 方法。
 * 图标等较大数据通过接口属性提供，而不是放进注解参数。
 */

/** 页面内容贡献点（右侧主内容区）。 */
interface PageContribution {
    /** 标题栏导航按钮使用的 SVG 图标字符串，null 表示纯文字。 */
    val iconSvg: String? get() = null

    @Composable
    fun Content()
}

/** 侧边栏贡献点（左侧栏，按 [PclPage.sidebarWidthDp] 预留宽度）。 */
interface SidebarContribution {
    @Composable
    fun Content()
}

/** 标题栏贡献点（整条标题栏，可复用宿主提供的 [DefaultTitleBar] 组合）。 */
interface TitleBarContribution {
    @Composable
    fun Content(scope: TitleBarScope)
}

/** 标题栏按钮贡献点（默认标题栏或自定义标题栏中的按钮）。 */
interface TitleBarButtonContribution {
    /** 按钮图标 SVG 字符串。 */
    val iconSvg: String? get() = null

    @Composable
    fun Content(scope: TitleBarButtonScope)
}

/** 窗口控制抽象，使 UI 层与具体窗口实现（Compose Window / 测试桩）解耦。 */
interface WindowController {
    fun minimize()
    fun toggleMaximize() {}
    fun close()
    val isMaximized: Boolean get() = false
}

/** 标题栏作用域：提供导航、窗口控制和注册表访问。 */
class TitleBarScope(
    val titleBarId: String,
    val selectedPageId: String,
    val window: WindowController,
    val registries: PclRegistries,
    val appTitle: String = "PCL Java Edition",
    private val navigate: (String) -> Unit
) {
    /** 请求切换到指定页面（由宿主校验页面是否存在）。 */
    fun selectPage(pageId: String) = navigate(pageId)

    fun pages(): List<PageDescriptor> = registries.pages.all()

    /** 挂载到当前标题栏、位于指定分区的按钮（已排序）。 */
    fun buttons(position: TitleBarButtonPosition): List<TitleBarButtonDescriptor> =
        registries.titleBarButtonsFor(titleBarId).filter { it.position == position }
}

/** 标题栏按钮作用域。 */
class TitleBarButtonScope(
    val titleBarId: String,
    val selectedPageId: String,
    val window: WindowController,
    val descriptor: TitleBarButtonDescriptor,
    val registries: PclRegistries
)
