package org.pcl_je.plugin.loader

import org.pcl_je.plugin.PluginLoadConfig
import org.pcl_je.plugin.PluginState
import pcltest.fixture.FixturePlugin
import java.io.File
import java.nio.file.Files
import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.jar.JarOutputStream
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PluginLoaderTest {

    private fun testConfig(
        scanFixture: Boolean = false,
        disabledPlugins: List<String> = emptyList(),
        failOnError: Boolean = false
    ) = PluginLoadConfig(
        scanClasspath = true,
        scanPackages = if (scanFixture) listOf("org.pcl_je", "pcltest.fixture") else listOf("org.pcl_je"),
        pluginDirectories = emptyList(),
        disabledPlugins = disabledPlugins,
        pluginDataDirectory = "build/test-plugin-data",
        failOnError = failOnError
    )

    private fun load(config: PluginLoadConfig = testConfig()): LoadedPlugins =
        PluginLoader(config, log = {}).load()

    /** 把测试编译产物里的 fixture 类打成一个外部 jar，模拟分发到 plugins 目录的插件包。 */
    private fun fixtureJar(): File {
        val location = FixturePlugin::class.java.protectionDomain.codeSource.location
        val source = File(location.toURI())
        val root = Files.createTempDirectory("pcl-plugin-loader").toFile()
        root.deleteOnExit()
        val jar = File(File(root, "nested"), "fixture-plugin.jar")
        jar.parentFile.mkdirs()
        jar.deleteOnExit()

        JarOutputStream(jar.outputStream().buffered()).use { out ->
            fun addClass(relPath: String, input: java.io.InputStream) {
                out.putNextEntry(JarEntry(relPath))
                input.use { it.copyTo(out) }
                out.closeEntry()
            }

            if (source.isDirectory) {
                val classesRoot = File(source, "pcltest/fixture")
                classesRoot.walkTopDown()
                    .filter { it.isFile && it.extension == "class" }
                    .forEach { file ->
                        val rel = source.toPath().relativize(file.toPath()).toString()
                            .replace(File.separatorChar, '/')
                        addClass(rel, file.inputStream())
                    }
            } else {
                JarFile(source).use { jarFile ->
                    jarFile.entries().asSequence()
                        .filter {
                            !it.isDirectory && it.name.startsWith("pcltest/fixture/") && it.name.endsWith(".class")
                        }
                        .forEach { entry -> addClass(entry.name, jarFile.getInputStream(entry)) }
                }
            }
        }
        assertTrue(jar.length() > 0, "fixture jar should contain classes")
        return jar
    }

    @Test
    fun externalJarPluginIsDiscoveredLoadedAndClosed() {
        val jar = fixtureJar()
        val root = jar.parentFile.parentFile

        // 父加载器屏蔽 fixture 包，确保插件类确实来自外部 jar，而不是测试 classpath
        val isolatingParent = object : ClassLoader(PluginLoader::class.java.classLoader) {
            override fun loadClass(name: String, resolve: Boolean): Class<*> {
                if (name.startsWith("pcltest.fixture.")) throw ClassNotFoundException(name)
                return super.loadClass(name, resolve)
            }
        }
        val config = PluginLoadConfig(
            scanClasspath = false,
            scanPackages = emptyList(),
            pluginDirectories = listOf(root.absolutePath),
            explicitPlugins = emptyList(),
            pluginDataDirectory = "build/test-plugin-data",
            failOnError = true
        )

        val loaded = PluginLoader(config, rootClassLoader = isolatingParent, log = {}).load()
        try {
            val info = loaded.manager.get("test:fixture")
            assertNotNull(info)
            assertEquals(PluginState.ENABLED, info.state)

            // 递归扫描子目录中的 jar；内置页面没有加载（scanClasspath = false）
            val r = loaded.registries
            assertNotNull(r.pages["test:page"])
            assertEquals(111, r.pages["test:page"]!!.sidebarWidthDp)
            assertEquals(listOf("test:sidebar"), r.sidebarsForPage("test:page").map { it.id })
            assertEquals(listOf("test:titlebar"), r.titleBars.all().map { it.id })
            assertEquals(listOf("test:button"), r.titleBarButtonsFor("test:titlebar").map { it.id })
            assertNull(r.pages["pcl:page/launch"])

            // 插件类由 jar 自己的类加载器定义
            val jarPluginClass = Class.forName("pcltest.fixture.FixturePlugin", false, loaded.classLoader)
            assertTrue(jarPluginClass !== FixturePlugin::class.java)
        } finally {
            loaded.close()
        }

        assertEquals(PluginState.DISABLED, loaded.manager.get("test:fixture")?.state)
        // close() 释放了 jar 句柄：Windows 上关闭后仍可删除/覆盖插件 jar
        assertTrue(jar.delete(), "plugin jar should be releasable after close()")
    }

    @BeforeTest
    fun resetFixture() {
        FixturePlugin.loadCount = 0
        FixturePlugin.enableCount = 0
        FixturePlugin.disableCount = 0
        FixturePlugin.lastContext = null
    }

    @Test
    fun builtinContributionsAreDiscoveredFromClasspath() {
        val loaded = load()
        val r = loaded.registries

        assertEquals(
            listOf("pcl:page/launch", "pcl:page/download", "pcl:page/settings", "pcl:page/tools", "pcl:page/properties", "pcl:page/selection"),
            r.pages.all().map { it.id }
        )
        assertEquals("pcl:page/launch", r.defaultPage()?.id)

        assertEquals(4, r.sidebars.size())
        assertEquals(listOf("pcl:sidebar/launch"), r.sidebarsForPage("pcl:page/launch").map { it.id })

        assertEquals(listOf("pcl:titlebar/default", "pcl:titlebar/detail"), r.titleBars.all().map { it.id })
        assertEquals("pcl:titlebar/default", r.defaultTitleBar()?.id)

        val buttons = r.titleBarButtonsFor("pcl:titlebar/default")
        assertEquals(
            listOf("pcl:titlebar-button/minimize", "pcl:titlebar-button/close"),
            buttons.map { it.id }
        )
        assertTrue(buttons.all { it.position == org.pcl_je.plugin.TitleBarButtonPosition.END })
        // 窗口按钮是通配按钮（titleBarId 为空），详情标题栏也能拿到
        assertEquals(
            listOf("pcl:titlebar-button/minimize", "pcl:titlebar-button/close"),
            r.titleBarButtonsFor("pcl:titlebar/detail").map { it.id }
        )

        assertEquals(120, r.pages["pcl:page/tools"]?.sidebarWidthDp)
        assertTrue(r.isFrozen)
    }

    @Test
    fun customPluginContributionsAndLifecycleAreLoaded() {
        val loaded = load(testConfig(scanFixture = true))
        val r = loaded.registries

        val plugin = loaded.manager.get("test:fixture")
        assertNotNull(plugin)
        assertEquals("测试插件", plugin.metadata.name)
        assertEquals("2.0.0", plugin.metadata.version)
        assertEquals(PluginState.ENABLED, plugin.state)
        assertEquals(1, FixturePlugin.loadCount)
        assertEquals(1, FixturePlugin.enableCount)
        assertEquals("build/test-plugin-data/test_fixture", FixturePlugin.lastContext?.dataDirectory)

        val page = r.pages["test:page"]
        assertNotNull(page)
        assertEquals("测试页", page.title)
        assertEquals(111, page.sidebarWidthDp)
        assertEquals("<svg/>", page.iconSvg)

        assertEquals(listOf("test:sidebar"), r.sidebarsForPage("test:page").map { it.id })
        // 内置标题栏声明了 isDefault，因此仍为默认标题栏
        assertEquals("pcl:titlebar/default", r.defaultTitleBar()?.id)
        assertEquals(
            listOf("pcl:titlebar/default", "pcl:titlebar/detail", "test:titlebar"),
            r.titleBars.all().map { it.id }
        )

        // 测试按钮 order = 3；两个内置窗口按钮是通配按钮，order 分别为 0 和 10
        val buttons = r.titleBarButtonsFor("test:titlebar").map { it.id }
        assertEquals(
            listOf("pcl:titlebar-button/minimize", "test:button", "pcl:titlebar-button/close"),
            buttons
        )

        // 子页面：指定了标题栏、不参与顶级导航，并带有自己的侧边栏
        val subPage = r.pages["test:subpage"]
        assertNotNull(subPage)
        assertEquals("test:titlebar", subPage.titleBarId)
        assertFalse(subPage.topLevel)
        assertEquals(listOf("test:sub-sidebar"), r.sidebarsForPage("test:subpage").map { it.id })
        assertEquals("test:titlebar", r.titleBarFor(subPage)?.id)
        assertEquals("pcl:titlebar/default", r.titleBarFor(page)?.id)
        assertTrue(r.topLevelPages().none { it.id == "test:subpage" })

        // 内置插件与 fixture 插件都注册成功
        assertEquals(listOf("pcl:builtin", "test:fixture"), loaded.manager.plugins().map { it.metadata.id })

        loaded.manager.shutdown()
        assertEquals(1, FixturePlugin.disableCount)
    }

    @Test
    fun disabledPluginIsNotLoadedAndItsContributionsAreSkipped() {
        val loaded = load(testConfig(scanFixture = true, disabledPlugins = listOf("test:fixture")))
        val r = loaded.registries

        assertNull(loaded.manager.get("test:fixture"))
        assertEquals(0, FixturePlugin.loadCount)
        assertNull(r.pages["test:page"])
        assertTrue(r.sidebarsForPage("test:page").isEmpty())
        assertNull(r.titleBars["test:titlebar"])
        assertNull(r.titleBarButtons["test:button"])
        // 内置内容不受影响
        assertEquals(6, r.pages.size())
        assertEquals(2, r.titleBars.size())
    }

    @Test
    fun defaultTitleBarWinsWhenNoPluginTitleBarIsDefault() {
        val loaded = load(testConfig(scanFixture = true))
        assertEquals("pcl:titlebar/default", loaded.registries.defaultTitleBar()?.id)
        assertFalse(loaded.registries.titleBars["test:titlebar"]!!.isDefault)
    }

    @Test
    fun frozenRegistryRejectsFurtherRegistration() {
        val loaded = load()
        var failed = false
        try {
            loaded.registries.pages.register(loaded.registries.pages["pcl:page/launch"]!!)
        } catch (_: IllegalStateException) {
            failed = true
        }
        assertTrue(failed)
    }

    @Test
    fun duplicateIdThrowsRegisterConflictErrorBeforeFreeze() {
        val loaded = load()
        val registry = org.pcl_je.plugin.ContributionRegistry<org.pcl_je.plugin.PageDescriptor>("page")
        val page = loaded.registries.pages["pcl:page/launch"]!!
        registry.register(page)
        var failed = false
        try {
            registry.register(page)
        } catch (_: org.pcl_je.plugin.RegisterConflictError) {
            failed = true
        }
        assertTrue(failed)
    }
}
