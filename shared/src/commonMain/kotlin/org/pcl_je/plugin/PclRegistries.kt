package org.pcl_je.plugin

/**
 * 泛型贡献点注册表。
 *
 * - 启动加载阶段可注册；调用 [freeze] 后禁止修改（[PclRegistries.freeze] 会冻结全部注册表）。
 * - [all] 始终按 order 升序、id 字典序返回稳定顺序。
 * - 重复 ID 抛出 [RegisterConflictError]。
 */
class ContributionRegistry<T : ContributionDescriptor>(
    private val kind: String
) {
    private val values = LinkedHashMap<String, T>()
    private var frozen = false

    val isFrozen: Boolean get() = frozen

    fun register(contribution: T) {
        checkNotFrozen()
        val id = contribution.id
        if (id.isBlank()) {
            throw IllegalArgumentException("$kind contribution id must not be blank")
        }
        if (values.containsKey(id)) {
            throw RegisterConflictError("$kind '$id' is already registered!")
        }
        values[id] = contribution
    }

    fun registerAll(contributions: Iterable<T>) = contributions.forEach(::register)

    /** 移除尚未冻结的注册项，返回是否存在。 */
    fun unregister(id: String): Boolean {
        checkNotFrozen()
        return values.remove(id) != null
    }

    operator fun get(id: String): T? = values[id]

    fun contains(id: String): Boolean = values.containsKey(id)

    fun all(): List<T> = values.values.sortedWith(compareBy({ it.order }, { it.id }))

    fun size(): Int = values.size

    /** 清空（仅在未冻结时可用，主要用于测试与重新加载）。 */
    fun clear() {
        checkNotFrozen()
        values.clear()
    }

    internal fun freeze() {
        frozen = true
    }

    private fun checkNotFrozen() {
        check(!frozen) { "$kind registry is frozen: contributions can only be registered during plugin loading" }
    }
}

/**
 * 全部 UI 贡献点注册表集合。宿主 UI 只依赖这个对象，不直接依赖任何具体页面/插件实现。
 */
class PclRegistries {
    val pages = ContributionRegistry<PageDescriptor>("page")
    val sidebars = ContributionRegistry<SidebarDescriptor>("sidebar")
    val titleBars = ContributionRegistry<TitleBarDescriptor>("titlebar")
    val titleBarButtons = ContributionRegistry<TitleBarButtonDescriptor>("titlebar-button")

    /** 挂载到指定页面的侧边栏，按 order 排序。 */
    fun sidebarsForPage(pageId: String): List<SidebarDescriptor> =
        sidebars.all().filter { it.pageId == pageId }

    /** 挂载到指定标题栏的按钮；titleBarId 为空视为通配所有标题栏。 */
    fun titleBarButtonsFor(titleBarId: String): List<TitleBarButtonDescriptor> =
        titleBarButtons.all().filter { it.titleBarId.isEmpty() || it.titleBarId == titleBarId }

    /** 默认页面：优先 isDefault，否则 order 最小者；没有页面返回 null。 */
    fun defaultPage(): PageDescriptor? =
        pages.all().firstOrNull { it.isDefault } ?: pages.all().firstOrNull()

    /** 默认标题栏：优先 isDefault，否则 order 最小者；没有标题栏返回 null。 */
    fun defaultTitleBar(): TitleBarDescriptor? =
        titleBars.all().firstOrNull { it.isDefault } ?: titleBars.all().firstOrNull()

    fun freeze() {
        pages.freeze()
        sidebars.freeze()
        titleBars.freeze()
        titleBarButtons.freeze()
    }

    val isFrozen: Boolean
        get() = pages.isFrozen && sidebars.isFrozen && titleBars.isFrozen && titleBarButtons.isFrozen
}
