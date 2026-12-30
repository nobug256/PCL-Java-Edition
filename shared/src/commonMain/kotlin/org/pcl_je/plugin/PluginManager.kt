package org.pcl_je.plugin

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 插件生命周期管理器：负责注册插件、按 order 加载、启用/禁用以及退出时卸载。
 *
 * 加载器（jvmMain）只负责「发现类 → 实例化 → 调 register / register contribution」，
 * 生命周期语义集中在这里，便于在测试中直接构造 PluginManager 验证。
 */
class PluginManager(
    val registries: PclRegistries,
    val config: PluginLoadConfig = PluginLoadConfig.DEFAULT,
    private val log: (String) -> Unit = { println(it) }
) {
    private class Entry(
        val plugin: Plugin,
        val metadata: PluginMetadata,
        val source: String,
        var state: PluginState = PluginState.REGISTERED,
        var context: PluginContext? = null
    )

    private val entries = LinkedHashMap<String, Entry>()
    private var loadAllCalled = false

    /** 注册插件实例；必须在 [loadAll] 之前调用。 */
    fun register(plugin: Plugin, metadata: PluginMetadata, source: String = "") {
        logger.debug("PluginManager.register: id={} name={} source={}", metadata.id, metadata.name, source)
        check(!loadAllCalled) { "Plugins are already loaded, cannot register '${metadata.id}'" }
        if (metadata.id.isBlank()) {
            logger.warn("PluginManager.register: blank plugin id rejected")
            throw IllegalArgumentException("Plugin id must not be blank")
        }
        if (entries.containsKey(metadata.id)) {
            logger.warn("PluginManager.register: duplicate plugin id=${metadata.id}")
            throw RegisterConflictError("Plugin '${metadata.id}' is already registered!")
        }
        entries[metadata.id] = Entry(plugin, metadata, source)
        logger.trace("PluginManager.register: registered id={} total={}", metadata.id, entries.size)
    }

    /** 按 order 升序调用 onLoad + onEnable。重复调用无副作用。 */
    fun loadAll() {
        if (loadAllCalled) {
            logger.trace("PluginManager.loadAll: already called, skip")
            return
        }
        loadAllCalled = true
        val ordered = entries.values.sortedWith(compareBy({ it.metadata.order }, { it.metadata.id }))
        logger.info("PluginManager.loadAll: start count=${ordered.size}")
        for (entry in ordered) {
            load(entry)
        }
        logger.info("PluginManager.loadAll: done count=${ordered.size}")
    }

    @Suppress("DEPRECATION")
    private fun load(entry: Entry) {
        val metadata = entry.metadata
        logger.debug("PluginManager.load: id={} order={}", metadata.id, metadata.order)
        val context = PluginContext(
            pluginId = metadata.id,
            registries = registries,
            dataDirectory = pluginDataDir(config.pluginDataDirectory, metadata.id),
            config = config,
            logger = PluginLogger(metadata.id)
        )
        entry.context = context
        try {
            entry.plugin.onLoad(context)
            entry.plugin.onEnable()
            entry.state = PluginState.ENABLED
            logger.info("PluginManager.load: enabled ${metadata.id} (${metadata.name} ${metadata.version})")
            log("[plugin] enabled ${metadata.id} (${metadata.name} ${metadata.version}) <- ${entry.source.ifBlank { "unknown" }}")
        } catch (t: Throwable) {
            entry.state = PluginState.FAILED
            logger.error("PluginManager.load: failed to enable ${metadata.id}: ${t.message}", t)
            log("[plugin] failed to enable ${metadata.id}: ${t.message}")
            if (config.failOnError) throw t
        }
    }

    /** 运行期启用插件；仅对已注册成功的插件有效。 */
    @Suppress("unused")
    fun enable(id: String): Boolean {
        logger.debug("PluginManager.enable: id={}", id)
        val entry = entries[id] ?: run {
            logger.warn("PluginManager.enable: unknown plugin id=$id")
            return false
        }
        if (entry.state == PluginState.ENABLED) {
            logger.trace("PluginManager.enable: already enabled id={}", id)
            return true
        }
        if (entry.state == PluginState.FAILED) {
            logger.warn("PluginManager.enable: plugin failed id=$id")
            return false
        }
        return try {
            entry.plugin.onEnable()
            entry.state = PluginState.ENABLED
            logger.info("PluginManager.enable: enabled id=$id")
            log("[plugin] enabled $id")
            true
        } catch (t: Throwable) {
            entry.state = PluginState.FAILED
            logger.error("PluginManager.enable: failed to enable $id: ${t.message}", t)
            log("[plugin] failed to enable $id: ${t.message}")
            if (config.failOnError) throw t
            false
        }
    }

    /** 运行期禁用插件（不撤销其已注册的贡献点，贡献点集合在加载后已冻结）。 */
    fun disable(id: String): Boolean {
        logger.debug("PluginManager.disable: id={}", id)
        val entry = entries[id] ?: run {
            logger.warn("PluginManager.disable: unknown plugin id=$id")
            return false
        }
        if (entry.state == PluginState.DISABLED) {
            logger.trace("PluginManager.disable: already disabled id={}", id)
            return true
        }
        if (entry.state != PluginState.ENABLED) {
            logger.trace("PluginManager.disable: skip id={} state={}", id, entry.state)
            return false
        }
        return try {
            entry.plugin.onDisable()
            entry.state = PluginState.DISABLED
            logger.info("PluginManager.disable: disabled id=$id")
            log("[plugin] disabled $id")
            true
        } catch (t: Throwable) {
            entry.state = PluginState.FAILED
            logger.error("PluginManager.disable: failed to disable $id: ${t.message}", t)
            log("[plugin] failed to disable $id: ${t.message}")
            if (config.failOnError) throw t
            false
        }
    }

    /** 退出时按 order 降序禁用所有已启用插件。 */
    fun shutdown() {
        val enabled = entries.values.filter { it.state == PluginState.ENABLED }
        logger.info("PluginManager.shutdown: start count=${enabled.size}")
        enabled
            .sortedByDescending { it.metadata.order }
            .forEach { disable(it.metadata.id) }
        logger.info("PluginManager.shutdown: done")
    }

    fun get(id: String): PluginInfo? {
        val info = entries[id]?.toInfo()
        logger.trace("PluginManager.get: id={} found={}", id, info != null)
        return info
    }

    fun plugins(): List<PluginInfo> {
        val result = entries.values
            .sortedWith(compareBy({ it.metadata.order }, { it.metadata.id }))
            .map { it.toInfo() }
        logger.trace("PluginManager.plugins: count={}", result.size)
        return result
    }

    private fun Entry.toInfo(): PluginInfo {
        logger.trace("PluginManager.toInfo: id={} state={}", metadata.id, state)
        return PluginInfo(metadata, state, source)
    }

    companion object {
        /** 把插件 ID 转成安全的目录名；`.` / `..` 这类纯点名字换成下划线，避免穿越出数据目录。 */
        fun pluginDataDir(root: String, pluginId: String): String {
            val sanitized = pluginId.map { if (it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') it else '_' }
                .joinToString("")
            val safe = when {
                sanitized.isEmpty() -> "_"
                sanitized.all { it == '.' } -> "_".repeat(sanitized.length)
                else -> sanitized
            }
            val result = root.trimEnd('/', '\\') + "/" + safe
            logger.trace("PluginManager.pluginDataDir: id={} -> {}", pluginId, result)
            return result
        }
    }
}