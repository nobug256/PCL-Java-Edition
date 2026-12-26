package org.pcl_je.plugin.loader

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.PluginLoadConfig
import java.io.File

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 从 JSON 读取 [PluginLoadConfig]。
 *
 * 查找顺序：
 *  1. 显式传入的 [path]；
 *  2. 系统属性 `pcl.plugins.config`；
 *  3. 工作目录下的 `plugins.json`；
 *  4. 类路径资源 `plugins.json`；
 *  5. 以上都不存在时使用 [PluginLoadConfig.DEFAULT]。
 *
 * 文件只需写需要覆盖的字段，其余字段沿用默认值；JSON 非法时打印警告并回退默认配置。
 *
 * 示例：
 * ```json
 * {
 *   "scanClasspath": true,
 *   "scanPackages": ["org.pcl_je"],
 *   "pluginDirectories": ["plugins"],
 *   "explicitPlugins": ["com.example.MyPlugin"],
 *   "disabledPlugins": ["com.example.NoisyPlugin"],
 *   "discoverContributions": true,
 *   "pluginDataDirectory": "plugin-data",
 *   "failOnError": false
 * }
 * ```
 */
object PluginConfigLoader {
    const val PROPERTY_KEY = "pcl.plugins.config"
    const val DEFAULT_FILE_NAME = "plugins.json"

    fun load(
        path: String? = null,
        rootClassLoader: ClassLoader = PluginConfigLoader::class.java.classLoader,
        log: (String) -> Unit = { println(it) }
    ): PluginLoadConfig {
        logger.info(
            "开始加载插件配置 path=" + (path ?: "<null>") +
                "，systemProperty=" + (System.getProperty(PROPERTY_KEY) ?: "<null>")
        )
        val explicitPath = path?.takeIf { it.isNotBlank() }
        val propertyPath = System.getProperty(PROPERTY_KEY)?.takeIf { it.isNotBlank() }
        val candidates = buildList {
            explicitPath?.let { add(File(it) to "explicit") }
            propertyPath?.let { add(File(it) to "system property $PROPERTY_KEY") }
            add(File(DEFAULT_FILE_NAME) to "default file")
        }
        logger.trace("插件配置候选文件：{}", candidates.joinToString { "${it.second}=${it.first.absolutePath}" })

        for ([file, origin] in candidates) {
            if (file.isFile) {
                logger.debug("命中插件配置文件 origin={} path={}", origin, file.absolutePath)
                return parseFile(file, log)
            }
            val required = origin == "explicit" || origin.startsWith("system property")
            if (required) {
                logger.warn("必需插件配置文件不存在 origin=$origin path=${file.absolutePath}，回退默认配置")
                log("[plugin-config] config file not found ($origin): ${file.absolutePath}, fallback to defaults")
            } else {
                logger.trace("插件配置文件不存在 origin={} path={}", origin, file.absolutePath)
            }
        }

        val resource = rootClassLoader.getResourceAsStream(DEFAULT_FILE_NAME)
        if (resource != null) {
            logger.debug("从类路径读取插件配置 resource={}", DEFAULT_FILE_NAME)
            return runCatching {
                resource.bufferedReader(Charsets.UTF_8).use { parse(json = it.readText(), log = log) }
            }.also { result ->
                if (result.isFailure) {
                    logger.warn(
                        "读取类路径插件配置失败 resource=$DEFAULT_FILE_NAME: ${result.exceptionOrNull()?.message}，回退默认配置"
                    )
                    log("[plugin-config] failed to read classpath $DEFAULT_FILE_NAME: ${result.exceptionOrNull()?.message}")
                }
            }.getOrElse { PluginLoadConfig.DEFAULT }
        }
        logger.info("未找到任何插件配置文件，使用 PluginLoadConfig.DEFAULT")
        return PluginLoadConfig.DEFAULT
    }

    fun parseFile(file: File, log: (String) -> Unit = { println(it) }): PluginLoadConfig {
        logger.debug("解析插件配置文件 path={}", file.absolutePath)
        return runCatching {
            parse(file.readText(Charsets.UTF_8), log = log)
        }.also { result ->
            if (result.isSuccess) {
                logger.info("插件配置文件解析成功 path=${file.absolutePath}")
            }
        }.getOrElse { t ->
            logger.error(
                "插件配置文件解析失败 path=${file.absolutePath}: ${t.message}，回退默认配置",
                t
            )
            log("[plugin-config] failed to parse ${file.absolutePath}: ${t.message}, fallback to defaults")
            PluginLoadConfig.DEFAULT
        }
    }

    fun parse(
        json: String,
        defaults: PluginLoadConfig = PluginLoadConfig.DEFAULT,
        log: (String) -> Unit = { println(it) }
    ): PluginLoadConfig {
        logger.trace("解析插件配置 JSON 文本，长度={}", json.length)
        val element = runCatching { JsonParser.parseString(json) }.getOrElse { t ->
            logger.warn("插件配置 JSON 非法: ${t.message}，回退默认配置")
            log("[plugin-config] invalid JSON: ${t.message}, fallback to defaults")
            return defaults
        }
        if (!element.isJsonObject) {
            logger.warn("插件配置 JSON 根节点不是对象，回退默认配置")
            log("[plugin-config] root JSON must be an object, fallback to defaults")
            return defaults
        }
        val obj = element.asJsonObject
        logger.trace("插件配置 JSON 字段：" + obj.keySet().joinToString())

        val unknown = obj.keySet() - KNOWN_FIELDS
        if (unknown.isNotEmpty()) {
            logger.warn("插件配置包含未知字段，已忽略：" + unknown.joinToString())
            log("[plugin-config] unknown keys ignored: ${unknown.joinToString()}")
        }

        val parsed = defaults.copy(
            scanClasspath = obj.bool("scanClasspath", defaults.scanClasspath),
            scanPackages = obj.stringList("scanPackages", defaults.scanPackages),
            pluginDirectories = obj.stringList("pluginDirectories", defaults.pluginDirectories),
            explicitPlugins = obj.stringList("explicitPlugins", defaults.explicitPlugins),
            disabledPlugins = obj.stringList("disabledPlugins", defaults.disabledPlugins),
            discoverContributions = obj.bool("discoverContributions", defaults.discoverContributions),
            pluginDataDirectory = obj.string("pluginDataDirectory", defaults.pluginDataDirectory),
            failOnError = obj.bool("failOnError", defaults.failOnError)
        )
        logger.debug(
            "插件配置解析完成 scanClasspath=" + parsed.scanClasspath +
                "，scanPackages=" + parsed.scanPackages +
                "，pluginDirectories=" + parsed.pluginDirectories +
                "，explicitPlugins=" + parsed.explicitPlugins +
                "，disabledPlugins=" + parsed.disabledPlugins +
                "，discoverContributions=" + parsed.discoverContributions +
                "，pluginDataDirectory=" + parsed.pluginDataDirectory +
                "，failOnError=" + parsed.failOnError
        )
        return parsed
    }

    private val KNOWN_FIELDS = setOf(
        "scanClasspath",
        "scanPackages",
        "pluginDirectories",
        "explicitPlugins",
        "disabledPlugins",
        "discoverContributions",
        "pluginDataDirectory",
        "failOnError"
    )

    private fun JsonObject.bool(key: String, def: Boolean): Boolean {
        val value = get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean ?: def
        logger.trace("读取布尔配置项 key={} value={}", key, value)
        return value
    }

    private fun JsonObject.string(key: String, def: String): String {
        val value = get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString ?: def
        logger.trace("读取字符串配置项 key={} value={}", key, value)
        return value
    }

    private fun JsonObject.stringList(key: String, def: List<String>): List<String> {
        val value: JsonElement = get(key)?.takeIf { it.isJsonArray } ?: run {
            logger.trace("配置项 key={} 缺失或不是数组，使用默认值 {}", key, def)
            return def
        }
        val array = value as JsonArray
        val list = array.mapNotNull { e ->
            e.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        }
        logger.trace("读取字符串列表配置项 key={} value={}", key, list)
        return list
    }
}