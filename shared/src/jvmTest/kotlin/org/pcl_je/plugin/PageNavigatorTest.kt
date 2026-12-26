package org.pcl_je.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private fun testPage(
    id: String,
    title: String,
    order: Int = 0,
    topLevel: Boolean = true,
    titleBarId: String = "",
    isDefault: Boolean = false
) = PageDescriptor(
    id = id,
    title = title,
    order = order,
    sidebarWidthDp = 0,
    isDefault = isDefault,
    iconSvg = null,
    titleBarId = titleBarId,
    topLevel = topLevel,
    content = { _ -> }
)

/** 含三个页面的测试注册表：home / tools 是顶级页面，detail 是子页面并指定了标题栏。 */
private fun testRegistries(): PclRegistries {
    val registries = PclRegistries()
    registries.pages.register(testPage("app:home", "首页", order = 0, isDefault = true))
    registries.pages.register(testPage("app:tools", "工具", order = 1))
    registries.pages.register(
        testPage("app:detail", "详情", order = 2, topLevel = false, titleBarId = "app:detail-bar")
    )
    registries.titleBars.register(
        TitleBarDescriptor(id = "app:default-bar", order = 0, isDefault = true, content = { _ -> })
    )
    registries.titleBars.register(
        TitleBarDescriptor(id = "app:detail-bar", order = 1, content = { _ -> })
    )
    return registries
}

class PageNavigatorTest {

    @Test
    fun startsAtDefaultPage() {
        val nav = DefaultPageNavigator(testRegistries())
        assertEquals("app:home", nav.current?.pageId)
        assertFalse(nav.canGoBack)
        assertEquals(listOf("app:home"), nav.stack.map { it.pageId })
    }

    @Test
    fun explicitInitialPageIsUsedWhenPresent() {
        val nav = DefaultPageNavigator(testRegistries(), initialPageId = "app:tools")
        assertEquals("app:tools", nav.current?.pageId)
        assertEquals(listOf("app:tools"), nav.stack.map { it.pageId })
    }

    @Test
    fun pushKeepsStackAndBackReturnsToParent() {
        val nav = DefaultPageNavigator(testRegistries())
        val homeScope = nav.scopeFor(nav.current!!)

        assertTrue(nav.push("app:detail", mapOf("instance" to "BMTNII")))
        assertEquals("BMTNII", nav.current!!.arg("instance"))
        assertTrue(nav.push("app:tools"))
        assertTrue(nav.canGoBack)
        assertEquals(
            listOf("app:home", "app:detail", "app:tools"),
            nav.stack.map { it.pageId }
        )
        assertEquals(mapOf("instance" to "BMTNII"), nav.stack[1].args)

        assertTrue(nav.back())
        assertEquals("app:detail", nav.current?.pageId)
        assertTrue(nav.back())
        assertEquals("app:home", nav.current?.pageId)
        assertFalse(nav.canGoBack)
        assertFalse(nav.back())
        // 根页面没有被重建：scope 与会话保持不变
        assertSame(homeScope, nav.scopeFor(nav.current!!))
    }

    @Test
    fun pushUnknownPageFails() {
        val nav = DefaultPageNavigator(testRegistries())
        assertFalse(nav.push("app:missing"))
        assertEquals("app:home", nav.current?.pageId)
        assertEquals(1, nav.stack.size)
    }

    @Test
    fun selectRootOnlyAcceptsTopLevelPages() {
        val nav = DefaultPageNavigator(testRegistries())
        nav.push("app:detail")

        assertFalse(nav.selectRoot("app:detail"))
        assertFalse(nav.selectRoot("app:missing"))
        assertEquals("app:detail", nav.current?.pageId)

        assertTrue(nav.selectRoot("app:tools"))
        assertEquals(listOf("app:tools"), nav.stack.map { it.pageId })
        assertFalse(nav.canGoBack)
    }

    @Test
    fun selectRootOnCurrentRootIsNoOp() {
        val nav = DefaultPageNavigator(testRegistries())
        val route = nav.current
        val scope = nav.scopeFor(route!!)

        assertTrue(nav.selectRoot("app:home"))
        assertEquals(route, nav.current)
        assertSame(scope, nav.scopeFor(nav.current!!))
    }

    @Test
    fun scopeTitleAndSessionArePerRouteInstance() {
        val nav = DefaultPageNavigator(testRegistries())
        val home = nav.scopeFor(nav.current!!)
        assertEquals("首页", home.title.value)
        home.setTitle("首页 - 已修改")
        assertEquals("首页 - 已修改", home.title.value)
        assertEquals("首页 - 已修改", home.currentTitle)

        home.session["counter"] = 1
        assertEquals(1, home.session.get<Int>("counter"))
        assertTrue(home.session.contains("counter"))
        assertEquals(setOf("counter"), home.session.keys)
        home.session.remove("counter")
        assertNull(home.session.get<Int>("counter"))

        nav.push("app:detail")
        val detail = nav.scopeFor(nav.current!!)
        assertNotSame(home, detail)
        assertNull(detail.session.get<Int>("counter"))

        // 同一个页面的第二次打开是新的路由实例 → 新 scope、新 session
        nav.back()
        nav.push("app:detail")
        val detailAgain = nav.scopeFor(nav.current!!)
        assertNotSame(detail, detailAgain)
        assertNotEquals(detail.route.instanceId, detailAgain.route.instanceId)
        nav.back()

        // 回到根页面后标题状态仍在
        assertSame(home, nav.scopeFor(nav.current!!))
        assertEquals("首页 - 已修改", nav.scopeFor(nav.current!!).title.value)
    }
}

class TitleBarScopeTest {

    private val window = object : WindowController {
        override fun minimize() {}
        override fun close() {}
    }

    @Test
    fun pagesAreTopLevelOnlyAndBackPushWork() {
        val registries = testRegistries()
        val nav = DefaultPageNavigator(registries)
        val scope = TitleBarScope(
            titleBarId = "app:default-bar",
            selectedPageId = nav.current?.pageId.orEmpty(),
            window = window,
            registries = registries,
            route = nav.current,
            navigator = nav
        )

        assertEquals(listOf("app:home", "app:tools"), scope.pages().map { it.id })
        assertFalse(scope.canGoBack)

        assertTrue(scope.pushPage("app:detail", mapOf("id" to "1")))
        assertTrue(scope.canGoBack)
        assertEquals("app:detail", nav.current?.pageId)
        assertTrue(scope.back())
        assertEquals("app:home", nav.current?.pageId)

        scope.selectPage("app:tools")
        assertEquals("app:tools", nav.current?.pageId)
        // 非顶级页面不能被 selectPage 直接切过去
        scope.selectPage("app:detail")
        assertEquals("app:tools", nav.current?.pageId)
    }

    @Test
    fun titleBarForResolvesExplicitDefaultAndFallback() {
        val registries = testRegistries()
        val home = registries.pages["app:home"]
        val detail = registries.pages["app:detail"]
        assertNotNull(home)
        assertNotNull(detail)

        assertEquals("app:default-bar", registries.titleBarFor(home)?.id)
        assertEquals("app:detail-bar", registries.titleBarFor(detail)?.id)

        // 指向不存在的标题栏：输出警告并回退默认
        val broken = testPage("app:broken", "未知标题栏", titleBarId = "app:missing-bar")
        assertEquals("app:default-bar", registries.titleBarFor(broken)?.id)
    }

    @Test
    fun contentScopeHidesEndButtonsButFixedScopeKeepsThem() {
        val registries = testRegistries()
        registries.titleBarButtons.register(
            TitleBarButtonDescriptor(
                id = "app:end",
                position = TitleBarButtonPosition.END,
                titleBarId = "",
                content = { _ -> }
            )
        )
        registries.titleBarButtons.register(
            TitleBarButtonDescriptor(
                id = "app:start",
                position = TitleBarButtonPosition.START,
                titleBarId = "",
                content = { _ -> }
            )
        )
        val nav = DefaultPageNavigator(registries)
        fun scope(hideEnd: Boolean) = TitleBarScope(
            titleBarId = "app:default-bar",
            selectedPageId = nav.current?.pageId.orEmpty(),
            window = window,
            registries = registries,
            route = nav.current,
            navigator = nav,
            hideEndButtons = hideEnd
        )

        // 传给滑动主体的 scope：END 被隐藏（由宿主固定渲染），START 保持可用
        val contentScope = scope(true)
        assertTrue(contentScope.buttons(TitleBarButtonPosition.END).isEmpty())
        assertEquals(
            listOf("app:start"),
            contentScope.buttons(TitleBarButtonPosition.START).map { it.id }
        )

        // 宿主固定渲染 END 按钮用的 scope：END 正常返回
        val endScope = scope(false)
        assertEquals(
            listOf("app:end"),
            endScope.buttons(TitleBarButtonPosition.END).map { it.id }
        )
    }
}
