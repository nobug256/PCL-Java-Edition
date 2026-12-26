package org.pcl_je.plugin

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 插件加载配置。可以完全在代码里构造，也可以由 jvmMain 的 `PluginConfigLoader` 从 JSON 文件读取。
 *
 * JSON 文件字段名与本类属性名一致；未出现的字段沿用这里的默认值。
 */
data class PluginLoadConfig(
    /** 是否扫描应用类路径中的注解（内置页面、内置标题栏按钮等核心贡献点依赖它）。 */
    val scanClasspath: Boolean = true,
    /** classpath 扫描时只加载这些包前缀下的类，避免加载第三方库。 */
    val scanPackages: List<String> = listOf("org.pcl_je"),
    /** 外部插件 jar 所在目录，目录下所有 .jar 都会被加载并扫描。相对路径基于进程工作目录。 */
    val pluginDirectories: List<String> = listOf("plugins"),
    /** 额外显式加载的插件类全限定名（不依赖扫描）。 */
    val explicitPlugins: List<String> = emptyList(),
    /** 被禁用的插件 ID；其注解贡献点不会注册，生命周期也不会执行。 */
    val disabledPlugins: List<String> = emptyList(),
    /** 是否自动发现注解声明的 UI 贡献点。 */
    val discoverContributions: Boolean = true,
    /** 每个插件的数据目录根路径，插件会拿到 `<root>/<sanitized-plugin-id>`。 */
    val pluginDataDirectory: String = "plugin-data",
    /** true 时，任何插件加载/注册异常都会直接中断启动；false 时记录日志并跳过该插件。 */
    val failOnError: Boolean = false
) {
    init {
        logger.debug(
            "PluginLoadConfig created: scanClasspath={} scanPackages={} pluginDirectories={} disabledPlugins={} failOnError={}",
            scanClasspath, scanPackages, pluginDirectories, disabledPlugins, failOnError
        )
    }

    companion object {
        val DEFAULT = PluginLoadConfig()
    }
}