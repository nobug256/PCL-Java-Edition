package org.pcl_je.plugin

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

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

    val isFrozen: Boolean
        get() {
            logger.trace("ContributionRegistry[{}].isFrozen -> {}", kind, frozen)
            return frozen
        }

    fun register(contribution: T) {
        logger.debug("ContributionRegistry[{}].register: id={}", kind, contribution.id)
        checkNotFrozen()
        val id = contribution.id
        if (id.isBlank()) {
            logger.warn("ContributionRegistry[$kind].register: blank id rejected")
            throw IllegalArgumentException("$kind contribution id must not be blank")
        }
        if (values.containsKey(id)) {
            logger.warn("ContributionRegistry[$kind].register: duplicate id=$id")
            throw RegisterConflictError("$kind '$id' is already registered!")
        }
        values[id] = contribution
        logger.trace("ContributionRegistry[{}].register: registered id={} size={}", kind, id, values.size)
    }

    fun registerAll(contributions: Iterable<T>) {
        logger.debug("ContributionRegistry[{}].registerAll: start", kind)
        contributions.forEach(::register)
        logger.debug("ContributionRegistry[{}].registerAll: done size={}", kind, values.size)
    }

    /** 移除尚未冻结的注册项，返回是否存在。 */
    @Suppress("unused")
    fun unregister(id: String): Boolean {
        checkNotFrozen()
        val removed = values.remove(id) != null
        logger.debug("ContributionRegistry[{}].unregister: id={} removed={}", kind, id, removed)
        return removed
    }

    operator fun get(id: String): T? {
        val value = values[id]
        logger.trace("ContributionRegistry[{}].get: id={} found={}", kind, id, value != null)
        return value
    }

    fun contains(id: String): Boolean {
        val result = values.containsKey(id)
        logger.trace("ContributionRegistry[{}].contains: id={} -> {}", kind, id, result)
        return result
    }

    fun all(): List<T> {
        val result = values.values.sortedWith(compareBy({ it.order }, { it.id }))
        logger.trace("ContributionRegistry[{}].all: count={}", kind, result.size)
        return result
    }

    fun size(): Int {
        val result = values.size
        logger.trace("ContributionRegistry[{}].size -> {}", kind, result)
        return result
    }

    /** 清空（仅在未冻结时可用，主要用于测试与重新加载）。 */
    @Suppress("unused")
    fun clear() {
        checkNotFrozen()
        logger.debug("ContributionRegistry[{}].clear: sizeBefore={}", kind, values.size)
        values.clear()
    }

    internal fun freeze() {
        logger.info("ContributionRegistry[$kind].freeze: frozen=true count=${values.size}")
        frozen = true
    }

    private fun checkNotFrozen() {
        if (frozen) {
            logger.warn("ContributionRegistry[$kind] is frozen: registration rejected")
        }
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

    init {
        logger.debug("PclRegistries initialized")
    }

    /** 挂载到指定页面的侧边栏，按 order 排序。 */
    fun sidebarsForPage(pageId: String): List<SidebarDescriptor> {
        val result = sidebars.all().filter { it.pageId == pageId }
        logger.trace("PclRegistries.sidebarsForPage: pageId={} count={}", pageId, result.size)
        return result
    }

    /** 挂载到指定标题栏的按钮；titleBarId 为空视为通配所有标题栏。 */
    fun titleBarButtonsFor(titleBarId: String): List<TitleBarButtonDescriptor> {
        val result = titleBarButtons.all().filter { it.titleBarId.isEmpty() || it.titleBarId == titleBarId }
        logger.trace("PclRegistries.titleBarButtonsFor: titleBarId={} count={}", titleBarId, result.size)
        return result
    }

    /** 顶级页面（topLevel = true），已按 order 排序，供默认标题栏导航使用。 */
    fun topLevelPages(): List<PageDescriptor> {
        val result = pages.all().filter { it.topLevel }
        logger.trace("PclRegistries.topLevelPages: count={}", result.size)
        return result
    }

    /** 默认页面：优先 isDefault，否则 order 最小者；没有页面返回 null。 */
    fun defaultPage(): PageDescriptor? {
        val result = pages.all().firstOrNull { it.isDefault } ?: pages.all().firstOrNull()
        logger.trace("PclRegistries.defaultPage -> {}", result?.id)
        return result
    }

    /** 默认标题栏：优先 isDefault，否则 order 最小者；没有标题栏返回 null。 */
    fun defaultTitleBar(): TitleBarDescriptor? {
        val result = titleBars.all().firstOrNull { it.isDefault } ?: titleBars.all().firstOrNull()
        logger.trace("PclRegistries.defaultTitleBar -> {}", result?.id)
        return result
    }

    /**
     * 解析页面实际使用的标题栏：
     *  1. 页面 `titleBarId` 为空 → 默认标题栏；
     *  2. 指定的标题栏已注册 → 使用它；
     *  3. 指定的标题栏不存在 → 输出警告日志并回退到默认标题栏。
     */
    fun titleBarFor(page: PageDescriptor): TitleBarDescriptor? {
        if (page.titleBarId.isBlank()) {
            val fallback = defaultTitleBar()
            logger.trace("PclRegistries.titleBarFor: page={} uses default titlebar={}", page.id, fallback?.id)
            return fallback
        }
        val explicit = titleBars[page.titleBarId]
        if (explicit == null) {
            logger.warn(
                "page '${page.id}' references unknown titlebar '${page.titleBarId}', falling back to default"
            )
        } else {
            logger.trace("PclRegistries.titleBarFor: page={} titlebar={}", page.id, explicit.id)
        }
        return explicit ?: defaultTitleBar()
    }

    fun freeze() {
        logger.info("PclRegistries.freeze: freezing all contribution registries")
        pages.freeze()
        sidebars.freeze()
        titleBars.freeze()
        titleBarButtons.freeze()
    }

    val isFrozen: Boolean
        get() {
            val result = pages.isFrozen && sidebars.isFrozen && titleBars.isFrozen && titleBarButtons.isFrozen
            logger.trace("PclRegistries.isFrozen -> {}", result)
            return result
        }
}