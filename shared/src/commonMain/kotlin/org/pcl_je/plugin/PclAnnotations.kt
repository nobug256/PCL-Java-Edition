package org.pcl_je.plugin

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * ========== 插件声明注解 ==========
 *
 * 插件与 UI 贡献点均通过「类 + 运行期注解」声明：
 *  - 类需要实现对应接口，并且提供无参构造（Kotlin 默认无参构造即可）；
 *  - 加载器（见 `org.pcl_je.plugin.loader.PluginLoader`）在启动阶段扫描并自动注册；
 *  - 注解里的 `plugin` 字段用于把贡献点归属到某个插件，插件被禁用时其贡献点不会注册；
 *   留空表示「核心贡献」，始终注册。
 *
 * 为什么用类而不是直接注解在 @Composable 函数上：
 * Compose 编译器会给 @Composable 函数生成额外的合成参数，运行期反射无法稳定调用；
 * 用「注解类 + 实现接口」的方式，加载器只需要 new 一个无参实例，再由 UI 宿主调用接口方法。
 */

/** 声明一个插件入口类，必须实现 [Plugin]。 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclPlugin(
    /** 全局唯一插件 ID，建议使用 `作者:插件名` 形式。 */
    val id: String,
    /** 展示名称，默认与 [id] 相同。 */
    val name: String = "",
    val version: String = "1.0.0",
    val description: String = "",
    /** 加载顺序，越大越晚加载 / 越早卸载。 */
    val order: Int = 0,
    /** 设为 false 时插件不会被加载（等效于在配置文件的 disabledPlugins 中加入该 ID）。 */
    val enabled: Boolean = true
)

/** 声明一个页面贡献点，必须实现 [PageContribution]。id 会被作为导航页面的唯一标识。 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclPage(
    val id: String,
    val title: String,
    /** 标题栏导航中的排序，越小越靠前。 */
    val order: Int = 100,
    /** 该页面左侧栏宽度（dp），0 表示不显示侧边栏。 */
    val sidebarWidthDp: Int = 0,
    /** 启动时默认选中的页面；存在多个时取 order 最小者。 */
    val isDefault: Boolean = false,
    /**
     * 页面使用的标题栏 ID（[PclTitleBar.id]）。
     * 留空表示使用默认标题栏；找不到指定 ID 时会在日志中输出警告并回退到默认标题栏。
     */
    val titleBarId: String = "",
    /**
     * 是否作为顶级页面：true 时会出现在默认标题栏的页面导航中，也可以被 PageNavigator.selectRoot 选中；
     * false 表示只能通过 PageScope.push 打开的页面（例如实例设置这类详情子页）。
     */
    val topLevel: Boolean = true,
    val enabled: Boolean = true,
    /** 所属插件 ID；留空表示核心贡献，始终注册。 */
    val plugin: String = ""
)

/** 声明一个侧边栏贡献点，必须实现 [SidebarContribution]。一个页面可以挂载多个侧边栏贡献。 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclSidebar(
    /** 侧边栏唯一 ID；留空时使用类的全限定名。 */
    val id: String = "",
    /** 挂载到哪个页面（[PclPage.id]）。 */
    val pageId: String,
    val order: Int = 0,
    val enabled: Boolean = true,
    val plugin: String = ""
)

/** 声明一个标题栏贡献点，必须实现 [TitleBarContribution]。 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclTitleBar(
    /** 标题栏唯一 ID；留空时使用 `titlebar:<全限定类名>`。 */
    val id: String = "",
    val order: Int = 0,
    /** 页面未指定 titleBarId（或其指向的标题栏不存在）时使用的默认标题栏；存在多个时取 order 最小者。 */
    val isDefault: Boolean = false,
    val enabled: Boolean = true,
    val plugin: String = ""
)

/** 标题栏按钮在标题栏中的分区。 */
enum class TitleBarButtonPosition {
    START,
    CENTER,
    END;

    companion object {
        init {
            logger.trace("TitleBarButtonPosition initialized: {}", entries.joinToString())
        }
    }
}

/** 声明一个标题栏按钮贡献点，必须实现 [TitleBarButtonContribution]。 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclTitleBarButton(
    val id: String,
    /** 挂载到哪个标题栏（[PclTitleBar.id]）；留空表示挂载到所有标题栏。 */
    val titleBarId: String = "",
    val position: TitleBarButtonPosition = TitleBarButtonPosition.END,
    val order: Int = 0,
    /** 无障碍描述 / 悬停提示文本。 */
    val tooltip: String = "",
    val enabled: Boolean = true,
    val plugin: String = ""
)