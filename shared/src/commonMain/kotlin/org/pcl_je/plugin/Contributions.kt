package org.pcl_je.plugin

import androidx.compose.runtime.Composable
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 贡献点接口。
 *
 * 所有贡献点实现类都要求无参构造，加载器通过反射实例化后调用这里的 Composable 方法。
 * 图标等较大数据通过接口属性提供，而不是放进注解参数。
 */

/**
 * 页面内容贡献点（右侧主内容区）。
 *
 * [Content] 会收到当前页面的 [PageScope]：可以读取路由参数（`scope.route.args` / `scope.arg`）、
 * 保存会话状态（`scope.session`）、修改页面标题（`scope.setTitle`）以及打开子页面（`scope.push`）。
 */
interface PageContribution {
    /** 标题栏导航按钮使用的 SVG 图标字符串，null 表示纯文字。 */
    val iconSvg: String? get() = null

    @Composable
    fun Content(scope: PageScope)
}

/**
 * 侧边栏贡献点（左侧栏，按 [PclPage.sidebarWidthDp] 预留宽度）。
 *
 * [Content] 收到与页面正文相同的 [PageScope]，因此侧边栏也能读取路由参数并共享
 * `scope.session`。
 */
interface SidebarContribution {
    @Composable
    fun Content(scope: PageScope)
}

/** 标题栏贡献点（整条标题栏，可复用宿主提供的 [org.pcl_je.ui.plugin.host.DefaultTitleBar] 组合）。 */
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
    fun toggleMaximize() {
        logger.trace("WindowController.toggleMaximize default (no-op)")
    }
    fun close()
    val isMaximized: Boolean
        get() {
            logger.trace("WindowController.isMaximized default -> false")
            return false
        }
}

/**
 * 标题栏作用域：提供导航、窗口控制、当前页面信息与注册表访问。
 *
 * 标题栏通过这个对象和宿主交互：
 *  - [selectPage] 切换到某个顶级页面（作为新的根页面）；
 *  - [pushPage] / [back] 打开或关闭子页面；
 *  - [pageTitle] 是当前页面标题（页面调用 [PageScope.setTitle] 后自动更新）；
 *  - [route] 是当前路由，可读取参数。
 */
class TitleBarScope(
    val titleBarId: String,
    val selectedPageId: String,
    val window: WindowController,
    val registries: PclRegistries,
    val appTitle: String = "PCL Java Edition",
    /** 当前页面路由；没有可用页面时为 null。 */
    val route: PageRoute? = null,
    /** 当前页面标题（页面可通过 [PageScope.setTitle] 动态修改）。 */
    val pageTitle: String = "",
    /** 当前页面导航器；自定义标题栏可用它实现返回 / 打开子页面。 */
    val navigator: PageNavigator? = null,
    private val navigate: (String) -> Unit = { id -> navigator?.selectRoot(id) ?: Unit },
    /**
     * 由宿主 PclApp 传给正在滑动动画中的标题栏内容时为 true：
     * END 分区按钮由宿主固定渲染（切换时淡入淡出），这里不再重复返回。
     */
    private val hideEndButtons: Boolean = false
) {
    init {
        logger.trace("TitleBarScope created: titleBarId={} selectedPageId={}", titleBarId, selectedPageId)
    }

    /** 请求切换到指定根页面（仅 topLevel = true 的页面有效）。 */
    fun selectPage(pageId: String) {
        logger.debug("TitleBarScope.selectPage: titleBar={} page={}", titleBarId, pageId)
        navigate(pageId)
    }

    /** 可以显示在标题栏页面导航中的顶级页面（topLevel = true），已排序。 */
    fun pages(): List<PageDescriptor> {
        val result = registries.topLevelPages()
        logger.trace("TitleBarScope.pages: titleBar={} count={}", titleBarId, result.size)
        return result
    }

    /** 挂载到当前标题栏、位于指定分区的按钮（已排序）。 */
    fun buttons(position: TitleBarButtonPosition): List<TitleBarButtonDescriptor> {
        val result = if (hideEndButtons && position == TitleBarButtonPosition.END) {
            emptyList()
        } else {
            registries.titleBarButtonsFor(titleBarId).filter { it.position == position }
        }
        logger.trace("TitleBarScope.buttons: titleBar={} position={} count={}", titleBarId, position, result.size)
        return result
    }

    /** 当前页面是否不是根页面（即可以返回）。 */
    val canGoBack: Boolean
        get() {
            val result = navigator?.canGoBack ?: false
            logger.trace("TitleBarScope.canGoBack: titleBar={} -> {}", titleBarId, result)
            return result
        }

    /** 返回上一页；在根页面时返回 false。 */
    fun back(): Boolean {
        val result = navigator?.back() ?: false
        logger.debug("TitleBarScope.back: titleBar={} -> {}", titleBarId, result)
        return result
    }

    /** 打开一个子页面；页面不存在时返回 false。 */
    fun pushPage(pageId: String, args: Map<String, String> = emptyMap()): Boolean {
        val result = navigator?.push(pageId, args) ?: false
        logger.debug("TitleBarScope.pushPage: titleBar={} page={} args={} -> {}", titleBarId, pageId, args, result)
        return result
    }
}

/**
 * 标题栏按钮作用域：按钮渲染时可读取当前标题栏、页面、窗口与路由信息。
 *
 * [window] 用于最小化 / 最大化 / 关闭，[navigator] 与 [route] 方便实现自定义返回按钮等。
 */
class TitleBarButtonScope(
    val titleBarId: String,
    val selectedPageId: String,
    val window: WindowController,
    val descriptor: TitleBarButtonDescriptor,
    val registries: PclRegistries,
    /** 当前页面路由；没有可用页面时为 null。 */
    val route: PageRoute? = null,
    /** 当前页面导航器。 */
    val navigator: PageNavigator? = null
) {
    init {
        logger.trace("TitleBarButtonScope created: titleBarId={} button={}", titleBarId, descriptor.id)
    }
}