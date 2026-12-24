package org.pcl_je.plugin.loader

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.pcl_je.plugin.PluginLoadConfig
import java.io.File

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
        val explicitPath = path?.takeIf { it.isNotBlank() }
        val propertyPath = System.getProperty(PROPERTY_KEY)?.takeIf { it.isNotBlank() }
        val candidates = buildList {
            explicitPath?.let { add(File(it) to "explicit") }
            propertyPath?.let { add(File(it) to "system property $PROPERTY_KEY") }
            add(File(DEFAULT_FILE_NAME) to "default file")
        }

        for ((file, origin) in candidates) {
            if (file.isFile) {
                return parseFile(file, log)
            }
            val required = origin == "explicit" || origin.startsWith("system property")
            if (required) {
                log("[plugin-config] config file not found ($origin): ${file.absolutePath}, fallback to defaults")
            }
        }

        val resource = rootClassLoader.getResourceAsStream(DEFAULT_FILE_NAME)
        if (resource != null) {
            return runCatching {
                resource.bufferedReader(Charsets.UTF_8).use { parse(json = it.readText(), log = log) }
            }.also { result ->
                if (result.isFailure) {
                    log("[plugin-config] failed to read classpath $DEFAULT_FILE_NAME: ${result.exceptionOrNull()?.message}")
                }
            }.getOrElse { PluginLoadConfig.DEFAULT }
        }
        return PluginLoadConfig.DEFAULT
    }

    fun parseFile(file: File, log: (String) -> Unit = { println(it) }): PluginLoadConfig {
        return runCatching {
            parse(file.readText(Charsets.UTF_8), log = log)
        }.getOrElse { t ->
            log("[plugin-config] failed to parse ${file.absolutePath}: ${t.message}, fallback to defaults")
            PluginLoadConfig.DEFAULT
        }
    }

    fun parse(
        json: String,
        defaults: PluginLoadConfig = PluginLoadConfig.DEFAULT,
        log: (String) -> Unit = { println(it) }
    ): PluginLoadConfig {
        val element = runCatching { JsonParser.parseString(json) }.getOrElse { t ->
            log("[plugin-config] invalid JSON: ${t.message}, fallback to defaults")
            return defaults
        }
        if (!element.isJsonObject) {
            log("[plugin-config] root JSON must be an object, fallback to defaults")
            return defaults
        }
        val obj = element.asJsonObject

        val unknown = obj.keySet() - KNOWN_FIELDS
        if (unknown.isNotEmpty()) {
            log("[plugin-config] unknown keys ignored: ${unknown.joinToString()}")
        }

        return defaults.copy(
            scanClasspath = obj.bool("scanClasspath", defaults.scanClasspath),
            scanPackages = obj.stringList("scanPackages", defaults.scanPackages),
            pluginDirectories = obj.stringList("pluginDirectories", defaults.pluginDirectories),
            explicitPlugins = obj.stringList("explicitPlugins", defaults.explicitPlugins),
            disabledPlugins = obj.stringList("disabledPlugins", defaults.disabledPlugins),
            discoverContributions = obj.bool("discoverContributions", defaults.discoverContributions),
            pluginDataDirectory = obj.string("pluginDataDirectory", defaults.pluginDataDirectory),
            failOnError = obj.bool("failOnError", defaults.failOnError)
        )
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

    private fun JsonObject.bool(key: String, def: Boolean): Boolean =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean ?: def

    private fun JsonObject.string(key: String, def: String): String =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString ?: def

    private fun JsonObject.stringList(key: String, def: List<String>): List<String> {
        val value: JsonElement = get(key)?.takeIf { it.isJsonArray } ?: return def
        val array = value as JsonArray
        return array.mapNotNull { e ->
            e.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        }
    }
}
