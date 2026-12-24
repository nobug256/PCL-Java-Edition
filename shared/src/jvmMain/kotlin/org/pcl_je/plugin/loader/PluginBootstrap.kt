package org.pcl_je.plugin.loader

import org.pcl_je.plugin.PluginLoadConfig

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
        val effectiveConfig = config ?: PluginConfigLoader.load(configPath, rootClassLoader, log)
        return PluginLoader(effectiveConfig, rootClassLoader, log).load()
    }
}
