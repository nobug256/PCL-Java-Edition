package org.pcl_je.plugin

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val coreLogger: Logger = LogManager.getLogger("Core")

/**
 * 插件生命周期接口。
 *
 * 加载顺序：
 *  1. 加载器扫描到 [PclPlugin] 并实例化；
 *  2. 注册所有注解声明的 UI 贡献点（以及插件在 [onLoad] 里手动注册的贡献点）；
 *  3. 按 order 升序调用每个插件的 [onLoad]，紧接着调用 [onEnable]；
 *  4. 所有插件加载完毕后冻结注册表，此后不能再动态增删贡献点。
 */
interface Plugin {
    /** 插件被加载时调用，此时可以访问 [PluginContext.registries] 手动注册贡献点。 */
    fun onLoad(context: PluginContext) {
        coreLogger.trace("Plugin.onLoad default: plugin={}", context.pluginId)
    }

    /** 插件启用时调用；运行期再次启用也会调用。 */
    fun onEnable() {
        coreLogger.trace("Plugin.onEnable default")
    }

    /** 插件停用时调用；应用退出或运行期禁用时调用。 */
    fun onDisable() {
        coreLogger.trace("Plugin.onDisable default")
    }
}

data class PluginMetadata(
    val id: String,
    val name: String = id,
    val version: String = "1.0.0",
    val description: String = "",
    val order: Int = 0
) {
    init {
        coreLogger.trace("PluginMetadata created: id={} name={} version={} order={}", id, name, version, order)
    }
}

enum class PluginState {
    /** 已注册，尚未执行 onLoad / onEnable。 */
    REGISTERED,
    ENABLED,
    DISABLED,
    /** 加载或生命周期回调抛出异常。 */
    FAILED;

    companion object {
        init {
            coreLogger.trace("PluginState initialized: {}", entries.joinToString())
        }
    }
}

data class PluginInfo(
    val metadata: PluginMetadata,
    val state: PluginState,
    /** 插件类的来源（类名或 jar 路径），便于排查问题。 */
    val source: String = ""
) {
    init {
        coreLogger.trace("PluginInfo created: id={} state={} source={}", metadata.id, state, source)
    }
}

/** 插件运行期上下文。 */
@Suppress("DEPRECATION")
class PluginContext(
    val pluginId: String,
    /** 全局注册表，可在 [Plugin.onLoad] 中手动注册贡献点。 */
    val registries: PclRegistries,
    /** 该插件独占的数据目录（由加载器按配置生成），插件可自行创建。 */
    val dataDirectory: String,
    /** 当前加载配置。 */
    val config: PluginLoadConfig,
    val logger: PluginLogger = PluginLogger(pluginId)
) {
    init {
        coreLogger.trace("PluginContext created: pluginId={} dataDirectory={}", pluginId, dataDirectory)
    }
}



/** 贡献点 / 插件 ID 冲突时抛出的异常。 */
class RegisterConflictError(message: String) : Error(message) {
    init {
        coreLogger.error("RegisterConflictError: $message")
    }
}