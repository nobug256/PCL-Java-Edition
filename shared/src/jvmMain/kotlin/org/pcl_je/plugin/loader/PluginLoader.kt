package org.pcl_je.plugin.loader

import org.pcl_je.plugin.PageContribution
import org.pcl_je.plugin.PageDescriptor
import org.pcl_je.plugin.PclPage
import org.pcl_je.plugin.PclPlugin
import org.pcl_je.plugin.PclRegistries
import org.pcl_je.plugin.PclSidebar
import org.pcl_je.plugin.PclTitleBar
import org.pcl_je.plugin.PclTitleBarButton
import org.pcl_je.plugin.Plugin
import org.pcl_je.plugin.PluginInfo
import org.pcl_je.plugin.PluginLoadConfig
import org.pcl_je.plugin.PluginManager
import org.pcl_je.plugin.PluginMetadata
import org.pcl_je.plugin.SidebarContribution
import org.pcl_je.plugin.SidebarDescriptor
import org.pcl_je.plugin.TitleBarButtonContribution
import org.pcl_je.plugin.TitleBarButtonDescriptor
import org.pcl_je.plugin.TitleBarContribution
import org.pcl_je.plugin.TitleBarDescriptor
import java.io.File
import java.net.URLClassLoader
import java.util.jar.JarFile

/** 插件加载产出：注册表、生命周期管理器与已加载插件列表。 */
data class LoadedPlugins(
    val registries: PclRegistries,
    val manager: PluginManager,
    val config: PluginLoadConfig,
    /** 外部 jar 的类加载器；退出时由 [close] 释放，避免 Windows 上 jar 文件被占用。 */
    internal val classLoader: URLClassLoader? = null
) {
    val plugins: List<PluginInfo> get() = manager.plugins()

    /** 卸载全部插件并释放外部 jar 的类加载器与文件句柄。可重复调用。 */
    fun close() {
        manager.shutdown()
        try {
            classLoader?.close()
        } catch (_: Exception) {
        }
    }
}

/**
 * 基于运行期注解的插件加载器（仅 JVM 目标）。
 *
 * 加载流程：
 *  1. 发现候选类：外部插件目录的 jar → 应用 classpath（按 scanPackages 过滤）→ explicitPlugins；
 *  2. 扫描 `@PclPlugin`，实例化并注册到 [PluginManager]；
 *  3. 扫描 `@PclPage` / `@PclSidebar` / `@PclTitleBar` / `@PclTitleBarButton`，实例化并注册贡献点；
 *     归属某个插件的贡献点，仅在该插件已注册且未被禁用时注册；
 *  4. 调用 [PluginManager.loadAll] 执行生命周期；
 *  5. 冻结注册表，之后运行时只读。
 *
 * 错误策略：单个类加载/实例化失败默认记录日志并跳过；`failOnError = true` 时直接抛出。
 */
class PluginLoader(
    val config: PluginLoadConfig = PluginLoadConfig.DEFAULT,
    private val rootClassLoader: ClassLoader = PluginLoader::class.java.classLoader,
    private val log: (String) -> Unit = { println(it) }
) {
    private class Source(val className: String, val loader: ClassLoader, val origin: String)

    fun load(): LoadedPlugins {
        val registries = PclRegistries()
        val manager = PluginManager(registries, config, log)
        val sources = LinkedHashMap<String, Source>()

        // 1) 外部插件 jar（统一一个类加载器，插件间可互相依赖；父加载器优先，保证与宿主共享的 API 类型一致）
        val externalLoader = collectPluginJars()?.let { jars ->
            val urls = jars.map { it.toURI().toURL() }.toTypedArray()
            URLClassLoader(urls, rootClassLoader).also { loader ->
                for (jar in jars) {
                    for (className in classNamesInJar(jar)) {
                        sources.putIfAbsent(className, Source(className, loader, jar.absolutePath))
                    }
                }
            }
        }

        // 2) 应用 classpath（核心贡献 + 打包进应用的插件）
        if (config.scanClasspath) {
            for ((className, origin) in classNamesOnClasspath()) {
                if (config.scanPackages.none { className.startsWith("$it.") || className == it }) continue
                sources.putIfAbsent(className, Source(className, rootClassLoader, origin))
            }
        }

        // 3) 显式插件类
        for (className in config.explicitPlugins) {
            sources.putIfAbsent(
                className,
                Source(className, externalLoader ?: rootClassLoader, "explicit")
            )
        }

        val disabledPluginIds = config.disabledPlugins.toSet()

        // 第一遍：插件
        val pluginClasses = LinkedHashMap<String, Class<*>>()
        for (source in sources.values) {
            val clazz = loadClass(source) ?: continue
            if (clazz.getAnnotation(PclPlugin::class.java) != null) {
                pluginClasses[source.className] = clazz
            }
        }
        for ((className, clazz) in pluginClasses) {
            registerPlugin(className, clazz, disabledPluginIds, manager)
        }
        // explicitPlugins 里声明了 @PclPlugin 但不在候选集中的（几乎不会发生）兜底
        for (className in config.explicitPlugins) {
            if (pluginClasses.containsKey(className)) continue
            val loader = externalLoader ?: rootClassLoader
            val clazz = try {
                Class.forName(className, false, loader)
            } catch (t: Throwable) {
                report("failed to load explicit plugin class $className: ${t.message}", t)
                continue
            }
            if (clazz.getAnnotation(PclPlugin::class.java) != null) {
                registerPlugin(className, clazz, disabledPluginIds, manager)
            } else {
                report("explicit plugin $className is missing @PclPlugin annotation")
            }
        }

        // 第二遍：UI 贡献点
        if (config.discoverContributions) {
            val registeredPluginIds = manager.plugins().map { it.metadata.id }.toSet()
            for (source in sources.values) {
                val clazz = loadClass(source) ?: continue
                registerContributions(clazz, source.className, registeredPluginIds, disabledPluginIds, registries)
            }
        }

        // 生命周期
        manager.loadAll()
        registries.freeze()
        log("[plugin] loaded ${manager.plugins().size} plugins, pages=${registries.pages.size()} " +
                "sidebars=${registries.sidebars.size()} titlebars=${registries.titleBars.size()} " +
                "titlebarButtons=${registries.titleBarButtons.size()}")
        return LoadedPlugins(registries, manager, config, externalLoader)
    }

    private fun registerPlugin(
        className: String,
        clazz: Class<*>,
        disabledPluginIds: Set<String>,
        manager: PluginManager
    ) {
        val annotation = clazz.getAnnotation(PclPlugin::class.java) ?: return
        val id = annotation.id.ifBlank { className }
        if (!annotation.enabled || id in disabledPluginIds) {
            log("[plugin] skipped disabled plugin $id ($className)")
            return
        }
        if (!Plugin::class.java.isAssignableFrom(clazz)) {
            report("@PclPlugin class $className must implement org.pcl_je.plugin.Plugin")
            return
        }
        try {
            val instance = instantiate(clazz) as Plugin
            val name = annotation.name.ifBlank { id }
            manager.register(
                plugin = instance,
                metadata = PluginMetadata(
                    id = id,
                    name = name,
                    version = annotation.version,
                    description = annotation.description,
                    order = annotation.order
                ),
                source = className
            )
        } catch (t: Throwable) {
            report("failed to register plugin $className: ${t.message}", t)
        }
    }

    private fun registerContributions(
        clazz: Class<*>,
        className: String,
        registeredPluginIds: Set<String>,
        disabledPluginIds: Set<String>,
        registries: PclRegistries
    ) {
        try {
            clazz.getAnnotation(PclPage::class.java)?.let { a ->
                if (!a.enabled || a.plugin in disabledPluginIds) return@let
                if (!pluginAllowed(a.plugin, registeredPluginIds)) {
                    log("[plugin] skipped page ${a.id}: owning plugin '${a.plugin}' is not loaded")
                    return@let
                }
                val instance = instantiateAs<PageContribution>(clazz) ?: return@let
                val page = PageDescriptor(
                    id = a.id,
                    title = a.title,
                    order = a.order,
                    sidebarWidthDp = a.sidebarWidthDp,
                    isDefault = a.isDefault,
                    iconSvg = instance.iconSvg,
                    content = { instance.Content() }
                )
                registries.pages.register(page)
            }

            clazz.getAnnotation(PclSidebar::class.java)?.let { a ->
                if (!a.enabled || a.plugin in disabledPluginIds) return@let
                if (!pluginAllowed(a.plugin, registeredPluginIds)) {
                    log("[plugin] skipped sidebar $className: owning plugin '${a.plugin}' is not loaded")
                    return@let
                }
                val instance = instantiateAs<SidebarContribution>(clazz) ?: return@let
                val id = a.id.ifBlank { className }
                registries.sidebars.register(
                    SidebarDescriptor(
                        id = id,
                        pageId = a.pageId,
                        order = a.order,
                        content = { instance.Content() }
                    )
                )
            }

            clazz.getAnnotation(PclTitleBar::class.java)?.let { a ->
                if (!a.enabled || a.plugin in disabledPluginIds) return@let
                if (!pluginAllowed(a.plugin, registeredPluginIds)) {
                    log("[plugin] skipped titlebar $className: owning plugin '${a.plugin}' is not loaded")
                    return@let
                }
                val instance = instantiateAs<TitleBarContribution>(clazz) ?: return@let
                val id = a.id.ifBlank { "titlebar:$className" }
                registries.titleBars.register(
                    TitleBarDescriptor(
                        id = id,
                        order = a.order,
                        isDefault = a.isDefault,
                        content = { scope -> instance.Content(scope) }
                    )
                )
            }

            clazz.getAnnotation(PclTitleBarButton::class.java)?.let { a ->
                if (!a.enabled || a.plugin in disabledPluginIds) return@let
                if (!pluginAllowed(a.plugin, registeredPluginIds)) {
                    log("[plugin] skipped titlebar button ${a.id}: owning plugin '${a.plugin}' is not loaded")
                    return@let
                }
                val instance = instantiateAs<TitleBarButtonContribution>(clazz) ?: return@let
                registries.titleBarButtons.register(
                    TitleBarButtonDescriptor(
                        id = a.id,
                        order = a.order,
                        position = a.position,
                        titleBarId = a.titleBarId,
                        tooltip = a.tooltip,
                        iconSvg = instance.iconSvg,
                        content = { scope -> instance.Content(scope) }
                    )
                )
            }
        } catch (t: Throwable) {
            report("failed to register contributions of $className: ${t.message}", t)
        }
    }

    /** 未指定 plugin 表示核心贡献；指定时必须对应已成功注册的插件。 */
    private fun pluginAllowed(pluginId: String, registeredPluginIds: Set<String>): Boolean =
        pluginId.isBlank() || pluginId in registeredPluginIds

    private inline fun <reified T> instantiateAs(clazz: Class<*>): T? {
        if (!T::class.java.isAssignableFrom(clazz)) {
            report("${clazz.name} must implement ${T::class.java.simpleName}")
            return null
        }
        return instantiate(clazz) as? T
    }

    private fun instantiate(clazz: Class<*>): Any? {
        return try {
            val constructor = clazz.getDeclaredConstructor()
            constructor.isAccessible = true
            constructor.newInstance()
        } catch (t: Throwable) {
            report("failed to instantiate ${clazz.name} (a no-arg constructor is required): ${t.message}", t)
            null
        }
    }

    private fun loadClass(source: Source): Class<*>? {
        return try {
            Class.forName(source.className, false, source.loader)
        } catch (t: Throwable) {
            report("failed to load class ${source.className} from ${source.origin}: ${t.message}", t)
            null
        }
    }

    private fun report(message: String, cause: Throwable? = null) {
        log("[plugin-loader] $message")
        if (config.failOnError) {
            throw cause ?: IllegalStateException(message)
        }
    }

    // ===== 类发现 =====

    private fun collectPluginJars(): List<File>? {
        val jars = LinkedHashSet<File>()
        for (dirPath in config.pluginDirectories) {
            val dir = File(dirPath)
            if (!dir.isDirectory) continue
            try {
                // 递归扫描：既支持直接放在目录下的 jar，也支持 plugins/<插件名>/xxx.jar 的布局
                dir.walkTopDown()
                    .filter { it.isFile && it.extension.equals("jar", ignoreCase = true) }
                    .map { it.absoluteFile.normalize() }
                    .sortedBy { it.invariantSeparatorsPath }
                    .forEach(jars::add)
            } catch (t: Throwable) {
                report("failed to scan plugin directory ${dir.absolutePath}: ${t.message}", t)
            }
        }
        return if (jars.isEmpty()) null else jars.toList()
    }

    private fun classNamesInJar(jar: File): List<String> {
        val names = ArrayList<String>()
        try {
            JarFile(jar).use { jarFile ->
                for (entry in jarFile.entries()) {
                    if (!entry.isDirectory) {
                        val entryName = entry.name
                        if (!entryName.endsWith(".class")) continue
                        if (entryName.startsWith("META-INF/")) continue
                        val className = entryName.removeSuffix(".class").replace('/', '.')
                        if (className.endsWith("module-info") || className.endsWith("package-info")) continue
                        if (className.contains('$')) continue
                        names.add(className)
                    }
                }
            }
        } catch (t: Throwable) {
            report("failed to scan plugin jar ${jar.absolutePath}: ${t.message}", t)
        }
        return names
    }

    private fun classNamesOnClasspath(): List<Pair<String, String>> {
        val result = ArrayList<Pair<String, String>>()
        val entries = LinkedHashSet<File>()
        System.getProperty("java.class.path")
            .orEmpty()
            .split(File.pathSeparator)
            .filter { it.isNotBlank() }
            .forEach { path -> entries.add(File(path)) }
        var loader: ClassLoader? = rootClassLoader
        while (loader != null) {
            if (loader is URLClassLoader) {
                for (url in loader.urLs) {
                    try {
                        entries.add(File(url.toURI()))
                    } catch (_: Exception) {
                        // 非 file: 协议（如 jar:file:...!/）忽略
                    }
                }
            }
            loader = loader.parent
        }
        for (entry in entries) {
            if (!entry.exists()) continue
            if (entry.isDirectory) {
                val root = entry.toPath()
                try {
                    entry.walkTopDown()
                        .filter { it.isFile && it.toString().endsWith(".class") }
                        .forEach { file ->
                            val className = root.relativize(file.toPath()).toString()
                                .removeSuffix(".class")
                                .replace(File.separatorChar, '.')
                            if (!className.contains('$')) {
                                result.add(className to entry.absolutePath)
                            }
                        }
                } catch (t: Throwable) {
                    report("failed to scan classpath directory ${entry.absolutePath}: ${t.message}", t)
                }
            } else if (entry.isFile && entry.extension.equals("jar", ignoreCase = true)) {
                for (className in classNamesInJar(entry)) {
                    result.add(className to entry.absolutePath)
                }
            }
        }
        return result
    }
}
