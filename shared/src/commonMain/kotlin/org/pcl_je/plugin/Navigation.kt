package org.pcl_je.plugin

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import java.util.concurrent.atomic.AtomicLong
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 页面路由：描述「当前打开的是哪个页面」。
 *
 * - [pageId] 对应 [PclPage.id]；
 * - [args] 是打开页面时传入的参数（例如实例 ID），用 [PageRoute.arg] 读取；
 * - [instanceId] 在每次构造时自动生成，用来区分「同一个页面的多次打开」。
 *   每次 [PageNavigator.push] 都会创建新的 [PageRoute] 与新的 [PageScope]，因此同一个页面
 *   在小栈里出现多次时互不影响。
 */
data class PageRoute(
    val pageId: String,
    val args: Map<String, String> = emptyMap(),
    val instanceId: String = newInstanceId()
) {
    /** 读取打开页面时传入的参数；不存在时返回 [default]。 */
    fun arg(key: String, default: String = ""): String {
        val value = args[key] ?: default
        logger.trace("PageRoute.arg: page={} instance={} key={} -> {}", pageId, instanceId, key, value)
        return value
    }

    companion object {
        /** 计数器是全局唯一 ID 的来源，必须原子自增：并发构造路由时不能撞号。 */
        private val counter = AtomicLong(0)

        private fun newInstanceId(): String {
            val id = counter.incrementAndGet()
            logger.trace("PageRoute.newInstanceId -> page-{}", id)
            return "page-$id"
        }
    }
}

/**
 * 页面会话：与一条 [PageRoute] 实例绑定的状态容器。
 *
 * 页面与它的侧边栏拿到的是同一个 [PageSession]，可以在这里保存「离开页面时不想丢」的数据。
 * 只要路由还留在栈中、或页面退出动画还在播放，会话就保持有效；被弹出后随路由一起释放。
 *
 * 示例：
 * ```kotlin
 * scope.session["instanceId"] = instanceId
 * val current: String? = scope.session["instanceId"]
 * ```
 */
class PageSession {
    private val values = mutableStateMapOf<String, Any?>()

    /** 读取会话状态；类型不匹配时会抛出 ClassCastException，与普通 Map 一致。 */
    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(key: String): T? {
        val value = values[key] as T?
        logger.trace("PageSession.get: key={} exists={}", key, value != null)
        return value
    }

    /** 写入会话状态；传入 null 等价于 [remove]。 */
    operator fun <T> set(key: String, value: T) {
        logger.debug("PageSession.set: key={} value={}", key, value != null)
        if (value == null) values.remove(key) else values[key] = value
    }

    fun remove(key: String) {
        logger.debug("PageSession.remove: key={}", key)
        values.remove(key)
    }

    @Suppress("unused")
    fun clear() {
        logger.debug("PageSession.clear: sizeBefore={}", values.size)
        values.clear()
    }

    fun contains(key: String): Boolean {
        val result = values.containsKey(key)
        logger.trace("PageSession.contains: key={} -> {}", key, result)
        return result
    }

    val keys: Set<String>
        get() {
            logger.trace("PageSession.keys: size={}", values.size)
            return values.keys
        }
}

/**
 * 页面作用域：页面、侧边栏、标题栏能拿到的「当前页面上下文」。
 *
 * - [route]：当前路由（参数在这里）；
 * - [session]：当前页面实例的会话状态；
 * - [title]：页面标题的 [State]，标题栏读取它即可自动响应 [setTitle]；
 * - [navigator]：页面导航器，页面内可以继续 [push] 子页面或 [back] 返回。
 *
 * 页面正文与挂在它下面的所有侧边栏收到的是同一个 [PageScope] 实例。
 */
class PageScope internal constructor(
    val route: PageRoute,
    val navigator: PageNavigator,
    val session: PageSession,
    private val titleState: MutableState<String>
) {
    /** 当前页面标题，可被标题栏安全读取（变化时自动重组）。 */
    val title: State<String>
        get() {
            logger.trace("PageScope.title: page={}", route.pageId)
            return titleState
        }

    /** 当前页面标题的值。 */
    val currentTitle: String
        get() {
            val value = titleState.value
            logger.trace("PageScope.currentTitle: page={} -> {}", route.pageId, value)
            return value
        }

    /** 修改当前页面标题；标题栏若读取了 [title] / `pageTitle`，会自动刷新。 */
    fun setTitle(title: String) {
        logger.debug("PageScope.setTitle: page={} old={} new={}", route.pageId, titleState.value, title)
        titleState.value = title
    }

    /** 打开一个子页面（入栈）。页面不存在时返回 false。 */
    fun push(pageId: String, args: Map<String, String> = emptyMap()): Boolean {
        val result = navigator.push(pageId, args)
        logger.debug("PageScope.push: from={} to={} args={} -> {}", route.pageId, pageId, args, result)
        return result
    }

    /** 返回上一页；已经在根页面时返回 false。 */
    fun back(): Boolean {
        val result = navigator.back()
        logger.debug("PageScope.back: from={} -> {}", route.pageId, result)
        return result
    }

    /** 读取路由参数。 */
    fun arg(key: String, default: String = ""): String {
        val value = route.arg(key, default)
        logger.trace("PageScope.arg: page={} key={} -> {}", route.pageId, key, value)
        return value
    }
}

/**
 * 页面导航器：维护一个全局的页面栈。
 *
 * - 根页面：[selectRoot]，只能切换到 `@PclPage(topLevel = true)` 的页面，会清空当前栈；
 * - 子页面：[push] 入栈，[back] 出栈；
 * - 当前路由通过 [current] 读取（是 Compose 状态，变化时读取方会自动重组）。
 *
 * 桌面端默认实现是 [DefaultPageNavigator]，由 [org.pcl_je.ui.plugin.host.PclApp] 创建；
 * 单元测试或自定义宿主可以直接实现本接口。
 */
interface PageNavigator {
    /** 当前显示的路由；没有任何页面时为 null。 */
    val current: PageRoute?

    /** 当前页面下面是否还有上一页（即能否返回）。 */
    val canGoBack: Boolean

    /** 当前完整的页面栈（从根页面到栈顶）。 */
    val stack: List<PageRoute>

    /** 打开子页面并入栈；页面不存在时返回 false。 */
    fun push(pageId: String, args: Map<String, String> = emptyMap()): Boolean

    /** 弹出栈顶页面；已经在根页面时返回 false。 */
    fun back(): Boolean

    /** 切换到某个根页面并清空栈；页面不存在或不是顶级页面时返回 false。 */
    fun selectRoot(pageId: String): Boolean

    /** 获取某条路由对应的页面作用域（同一条路由多次调用返回同一个实例）。 */
    fun scopeFor(route: PageRoute): PageScope
}

/**
 * 默认的 [PageNavigator] 实现。
 *
 * @param registries 贡献点注册表，用于校验页面是否存在、是否顶级以及读取默认页面与标题。
 * @param initialPageId 起始根页面；为 null 或不合法时使用 [PclRegistries.defaultPage]。
 */
class DefaultPageNavigator(
    private val registries: PclRegistries,
    initialPageId: String? = null
) : PageNavigator {

    private val routes = mutableStateListOf<PageRoute>()
    private val scopes = HashMap<String, PageScope>()

    init {
        val initial = initialPageId?.let { registries.pages[it] } ?: registries.defaultPage()
        if (initial != null) {
            val route = PageRoute(initial.id)
            routes.add(route)
            scopes[route.instanceId] = newScope(route, initial.title)
            logger.debug("DefaultPageNavigator.init: initialPage={} instance={}", initial.id, route.instanceId)
        } else {
            logger.warn("DefaultPageNavigator.init: no available page (initialPageId=$initialPageId)")
        }
    }

    override val current: PageRoute?
        get() {
            val route = routes.lastOrNull()
            logger.trace("DefaultPageNavigator.current: page={}", route?.pageId)
            return route
        }

    override val canGoBack: Boolean
        get() {
            val result = routes.size > 1
            logger.trace("DefaultPageNavigator.canGoBack -> {} (stack={})", result, routes.size)
            return result
        }

    override val stack: List<PageRoute>
        get() {
            val snapshot = routes.toList()
            logger.trace("DefaultPageNavigator.stack: depth={}", snapshot.size)
            return snapshot
        }

    override fun push(pageId: String, args: Map<String, String>): Boolean {
        val page = registries.pages[pageId]
        if (page == null) {
            logger.warn("DefaultPageNavigator.push: page not found: $pageId")
            return false
        }
        val route = PageRoute(pageId, args.toMap())
        routes.add(route)
        scopes[route.instanceId] = newScope(route, page.title)
        logger.debug("DefaultPageNavigator.push: page={} instance={} args={} depth={}", pageId, route.instanceId, args, routes.size)
        return true
    }

    override fun back(): Boolean {
        if (routes.size <= 1) {
            logger.trace("DefaultPageNavigator.back: ignored (at root)")
            return false
        }
        val removed = routes.removeAt(routes.lastIndex)
        release(removed)
        logger.debug("DefaultPageNavigator.back: popped page={} instance={}", removed.pageId, removed.instanceId)
        return true
    }

    override fun selectRoot(pageId: String): Boolean {
        val page = registries.pages[pageId]
        if (page == null) {
            logger.warn("DefaultPageNavigator.selectRoot: page not found: $pageId")
            return false
        }
        if (!page.topLevel) {
            logger.warn("DefaultPageNavigator.selectRoot: page is not topLevel: $pageId")
            return false
        }
        if (routes.size == 1 && routes[0].pageId == pageId) {
            logger.trace("DefaultPageNavigator.selectRoot: already at root page={}", pageId)
            return true
        }

        val oldRoutes = routes.toList()
        routes.clear()
        oldRoutes.forEach(::release)

        val route = PageRoute(pageId)
        routes.add(route)
        scopes[route.instanceId] = newScope(route, page.title)
        logger.debug("DefaultPageNavigator.selectRoot: page={} instance={} cleared={}", pageId, route.instanceId, oldRoutes.size)
        return true
    }

    override fun scopeFor(route: PageRoute): PageScope {
        val existing = scopes[route.instanceId]
        if (existing != null) {
            logger.trace("DefaultPageNavigator.scopeFor: cached page={} instance={}", route.pageId, route.instanceId)
            return existing
        }
        val created = newScope(route, registries.pages[route.pageId]?.title ?: route.pageId)
        scopes[route.instanceId] = created
        logger.debug("DefaultPageNavigator.scopeFor: created page={} instance={}", route.pageId, route.instanceId)
        return created
    }

    private fun newScope(route: PageRoute, title: String): PageScope {
        logger.trace("DefaultPageNavigator.newScope: page={} instance={} title={}", route.pageId, route.instanceId, title)
        return PageScope(
            route = route,
            navigator = this,
            session = PageSession(),
            titleState = mutableStateOf(title)
        )
    }

    /**
     * 从导航器里移除该路由的 scope。不清空 session：正在播放退出动画的旧页面仍持有它，
     * 动画结束后随 scope 一起被回收。
     */
    private fun release(route: PageRoute) {
        logger.trace("DefaultPageNavigator.release: page={} instance={}", route.pageId, route.instanceId)
        scopes.remove(route.instanceId)
    }
}