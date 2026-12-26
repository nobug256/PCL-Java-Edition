package org.pcl_je.plugin.loader

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.PluginLoadConfig

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 一行接入插件系统：
 *
 * ```kotlin
 * val loaded = PluginBootstrap.load()                    // 使用默认配置 / plugins.json
 * val loaded = PluginBootstrap.load("config/my.json")    // 指定配置文件
 * val loaded = PluginBootstrap.load(config = PluginLoadConfig(...)) // 纯代码配置
 * ```
 */
object PluginBootstrap {
    fun load(
        configPath: String? = null,
        config: PluginLoadConfig? = null,
        rootClassLoader: ClassLoader = PluginBootstrap::class.java.classLoader,
        log: (String) -> Unit = { println(it) }
    ): LoadedPlugins {
        logger.info(
            "插件引导开始 configPath=" + (configPath ?: "<default>") +
                "，内置配置=" + (config != null) +
                "，rootClassLoader=" + rootClassLoader.javaClass.name
        )
        val effectiveConfig = config ?: PluginConfigLoader.load(configPath, rootClassLoader, log).also {
            logger.debug("插件配置加载完成，来源=<loader>")
        }
        logger.trace(
            "生效插件配置 scanClasspath=" + effectiveConfig.scanClasspath +
                "，scanPackages=" + effectiveConfig.scanPackages +
                "，pluginDirectories=" + effectiveConfig.pluginDirectories +
                "，explicitPlugins=" + effectiveConfig.explicitPlugins +
                "，disabledPlugins=" + effectiveConfig.disabledPlugins +
                "，discoverContributions=" + effectiveConfig.discoverContributions +
                "，failOnError=" + effectiveConfig.failOnError
        )
        val loaded = PluginLoader(effectiveConfig, rootClassLoader, log).load()
        logger.info("插件引导完成，已加载插件数=" + loaded.plugins.size)
        return loaded
    }
}
