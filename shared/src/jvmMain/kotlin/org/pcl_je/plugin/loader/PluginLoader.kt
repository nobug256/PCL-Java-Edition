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
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import java.io.File
import java.net.URLClassLoader
import java.util.jar.JarFile

private val logger: Logger = LogManager.getLogger("Core")

/** 插件加载产出：注册表、生命周期管理器与已加载插件列表。 */
data class LoadedPlugins(
    val registries: PclRegistries,
    val manager: PluginManager,
    val config: PluginLoadConfig,
    /** 外部 jar 的类加载器；退出时由 [close] 释放，避免 Windows 上 jar 文件被占用。 */
    internal val classLoader: URLClassLoader? = null
) {
    val plugins: List<PluginInfo>
        get() {
            val list = manager.plugins()
            logger.trace("访问已加载插件列表，数量={}", list.size)
            return list
        }

    /** 卸载全部插件并释放外部 jar 的类加载器与文件句柄。可重复调用。 */
    fun close() {
        logger.info("开始卸载全部插件并释放插件类加载器，externalLoader=${classLoader != null}")
        manager.shutdown()
        try {
            classLoader?.close()
        } catch (e: Exception) {
            logger.warn("关闭插件类加载器失败: ${e.message}", e)
        }
        logger.info("插件卸载与类加载器释放完成")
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

    init {
        logger.debug(
            "PluginLoader 初始化 scanClasspath=" + config.scanClasspath +
                "，scanPackages=" + config.scanPackages +
                "，pluginDirectories=" + config.pluginDirectories +
                "，explicitPlugins=" + config.explicitPlugins +
                "，disabledPlugins=" + config.disabledPlugins +
                "，discoverContributions=" + config.discoverContributions +
                "，failOnError=" + config.failOnError
        )
    }

    fun load(): LoadedPlugins {
        logger.info(
            "插件加载开始 scanClasspath=" + config.scanClasspath +
                "，pluginDirectories=" + config.pluginDirectories +
                "，explicitPlugins=" + config.explicitPlugins
        )
        val registries = PclRegistries()
        val manager = PluginManager(registries, config, log)
        val sources = LinkedHashMap<String, Source>()

        // 1) 外部插件 jar（统一一个类加载器，插件间可互相依赖；父加载器优先，保证与宿主共享的 API 类型一致）
        val externalLoader = collectPluginJars()?.let { jars ->
            logger.info("发现外部插件 jar 数量=${jars.size}：" + jars.joinToString { it.absolutePath })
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
            val classpathCandidates = classNamesOnClasspath()
            logger.debug("应用 classpath 候选类数量={}", classpathCandidates.size)
            for ([className, origin] in classpathCandidates) {
                if (config.scanPackages.none { className.startsWith("$it.") || className == it }) continue
                sources.putIfAbsent(className, Source(className, rootClassLoader, origin))
            }
        } else {
            logger.debug("scanClasspath=false，跳过应用 classpath 扫描")
        }

        // 3) 显式插件类
        for (className in config.explicitPlugins) {
            logger.debug("加入显式插件候选类 className={}", className)
            sources.putIfAbsent(
                className,
                Source(className, externalLoader ?: rootClassLoader, "explicit")
            )
        }
        logger.debug("候选类总数={}", sources.size)

        val disabledPluginIds = config.disabledPlugins.toSet()

        // 第一遍：插件
        val pluginClasses = LinkedHashMap<String, Class<*>>()
        for (source in sources.values) {
            val clazz = loadClass(source) ?: continue
            if (clazz.getAnnotation(PclPlugin::class.java) != null) {
                pluginClasses[source.className] = clazz
            }
        }
        logger.info("扫描到 @PclPlugin 候选类数量=${pluginClasses.size}")
        for ((className, clazz) in pluginClasses) {
            registerPlugin(className, clazz, disabledPluginIds, manager)
        }
        // explicitPlugins 里声明了 @PclPlugin 但不在候选集中的（几乎不会发生）兜底
        for (className in config.explicitPlugins) {
            if (pluginClasses.containsKey(className)) continue
            logger.debug("兜底加载显式插件类 className={}", className)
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
            logger.debug("开始扫描 UI 贡献点，已注册插件 ID={}", registeredPluginIds)
            for (source in sources.values) {
                val clazz = loadClass(source) ?: continue
                registerContributions(clazz, source.className, registeredPluginIds, disabledPluginIds, registries)
            }
        } else {
            logger.debug("discoverContributions=false，跳过 UI 贡献点扫描")
        }

        // 生命周期
        logger.info("执行插件生命周期 loadAll，插件数=${manager.plugins().size}")
        manager.loadAll()
        registries.freeze()
        logger.info(
            "注册表已冻结 pages=" + registries.pages.size() +
                "，sidebars=" + registries.sidebars.size() +
                "，titlebars=" + registries.titleBars.size() +
                "，titlebarButtons=" + registries.titleBarButtons.size()
        )
        log("[plugin] loaded ${manager.plugins().size} plugins, pages=${registries.pages.size()} " +
                "sidebars=${registries.sidebars.size()} titlebars=${registries.titleBars.size()} " +
                "titlebarButtons=${registries.titleBarButtons.size()}")
        logger.info("插件加载完成，已注册插件数=${manager.plugins().size}，候选类数=${sources.size}")
        return LoadedPlugins(registries, manager, config, externalLoader)
    }

    private fun registerPlugin(
        className: String,
        clazz: Class<*>,
        disabledPluginIds: Set<String>,
        manager: PluginManager
    ) {
        val annotation = clazz.getAnnotation(PclPlugin::class.java) ?: run {
            logger.trace("类缺少 @PclPlugin 注解，跳过插件注册 className={}", className)
            return
        }
        val id = annotation.id.ifBlank { className }
        if (!annotation.enabled || id in disabledPluginIds) {
            logger.debug("跳过已禁用插件 pluginId={} className={}", id, className)
            log("[plugin] skipped disabled plugin $id ($className)")
            return
        }
        if (!Plugin::class.java.isAssignableFrom(clazz)) {
            report("@PclPlugin class $className must implement org.pcl_je.plugin.Plugin")
            return
        }
        try {
            logger.debug("注册插件 pluginId={} className={}", id, className)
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
            logger.info("插件已注册 pluginId=$id name=$name source=$className")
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
                if (!a.enabled || a.plugin in disabledPluginIds) {
                    logger.debug("跳过已禁用页面 pageId={} plugin={} className={}", a.id, a.plugin, className)
                    return@let
                }
                if (!pluginAllowed(a.plugin, registeredPluginIds)) {
                    logger.debug("跳过页面 pageId={}：所属插件 '{}' 未加载 className={}", a.id, a.plugin, className)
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
                    titleBarId = a.titleBarId,
                    topLevel = a.topLevel,
                    content = { scope -> instance.Content(scope) }
                )
                registries.pages.register(page)
                logger.debug("注册页面 pageId={} title={} className={}", page.id, page.title, className)
            }

            clazz.getAnnotation(PclSidebar::class.java)?.let { a ->
                if (!a.enabled || a.plugin in disabledPluginIds) {
                    logger.debug("跳过已禁用侧栏 plugin={} className={}", a.plugin, className)
                    return@let
                }
                if (!pluginAllowed(a.plugin, registeredPluginIds)) {
                    logger.debug("跳过侧栏：所属插件 '{}' 未加载 className={}", a.plugin, className)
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
                        content = { scope -> instance.Content(scope) }
                    )
                )
                logger.debug("注册侧栏 sidebarId={} pageId={} className={}", id, a.pageId, className)
            }

            clazz.getAnnotation(PclTitleBar::class.java)?.let { a ->
                if (!a.enabled || a.plugin in disabledPluginIds) {
                    logger.debug("跳过已禁用标题栏 plugin={} className={}", a.plugin, className)
                    return@let
                }
                if (!pluginAllowed(a.plugin, registeredPluginIds)) {
                    logger.debug("跳过标题栏：所属插件 '{}' 未加载 className={}", a.plugin, className)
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
                logger.debug("注册标题栏 titleBarId={} className={}", id, className)
            }

            clazz.getAnnotation(PclTitleBarButton::class.java)?.let { a ->
                if (!a.enabled || a.plugin in disabledPluginIds) {
                    logger.debug("跳过已禁用标题栏按钮 buttonId={} plugin={} className={}", a.id, a.plugin, className)
                    return@let
                }
                if (!pluginAllowed(a.plugin, registeredPluginIds)) {
                    logger.debug("跳过标题栏按钮 buttonId={}：所属插件 '{}' 未加载 className={}", a.id, a.plugin, className)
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
                logger.debug("注册标题栏按钮 buttonId={} titleBarId={} className={}", a.id, a.titleBarId, className)
            }
        } catch (t: Throwable) {
            report("failed to register contributions of $className: ${t.message}", t)
        }
    }

    /** 未指定 plugin 表示核心贡献；指定时必须对应已成功注册的插件。 */
    private fun pluginAllowed(pluginId: String, registeredPluginIds: Set<String>): Boolean {
        val allowed = pluginId.isBlank() || pluginId in registeredPluginIds
        logger.trace("检查贡献点归属插件 pluginId={} allowed={}", pluginId, allowed)
        return allowed
    }

    private inline fun <reified T> instantiateAs(clazz: Class<*>): T? {
        if (!T::class.java.isAssignableFrom(clazz)) {
            report("${clazz.name} must implement ${T::class.java.simpleName}")
            return null
        }
        return instantiate(clazz) as? T
    }

    private fun instantiate(clazz: Class<*>): Any? {
        return try {
            logger.trace("实例化贡献点类 className={}", clazz.name)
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
            logger.trace("加载候选类 className={} origin={}", source.className, source.origin)
            Class.forName(source.className, false, source.loader)
        } catch (t: Throwable) {
            report("failed to load class ${source.className} from ${source.origin}: ${t.message}", t)
            null
        }
    }

    private fun report(message: String, cause: Throwable? = null) {
        if (config.failOnError) {
            if (cause != null) {
                logger.error("插件加载失败（failOnError=true，将中断启动）: $message", cause)
            } else {
                logger.error("插件加载失败（failOnError=true，将中断启动）: $message")
            }
        } else {
            if (cause != null) {
                logger.warn("插件加载问题（跳过该项）: $message", cause)
            } else {
                logger.warn("插件加载问题（跳过该项）: $message")
            }
        }
        log("[plugin-loader] $message")
        if (config.failOnError) {
            throw cause ?: IllegalStateException(message)
        }
    }

    // ===== 类发现 =====

    private fun collectPluginJars(): List<File>? {
        logger.debug("扫描外部插件目录，目录列表={}", config.pluginDirectories)
        val jars = LinkedHashSet<File>()
        for (dirPath in config.pluginDirectories) {
            val dir = File(dirPath)
            if (!dir.isDirectory) {
                logger.trace("插件目录不存在或不是目录 path={}", dir.absolutePath)
                continue
            }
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
        logger.debug("外部插件目录扫描完成，jar 数量={}", jars.size)
        return if (jars.isEmpty()) null else jars.toList()
    }

    private fun classNamesInJar(jar: File): List<String> {
        val names = ArrayList<String>()
        try {
            logger.trace("扫描 jar 内的类 path={}", jar.absolutePath)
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
        logger.trace("jar 类扫描完成 path={} classCount={}", jar.absolutePath, names.size)
        return names
    }

    private fun classNamesOnClasspath(): List<Pair<String, String>> {
        logger.debug("开始扫描应用 classpath 目录与 jar")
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
        logger.debug("应用 classpath 扫描完成，类数量={}，条目数量={}", result.size, entries.size)
        return result
    }
}