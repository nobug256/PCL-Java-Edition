package org.pcl_je.plugin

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
        check(!loadAllCalled) { "Plugins are already loaded, cannot register '${metadata.id}'" }
        if (metadata.id.isBlank()) throw IllegalArgumentException("Plugin id must not be blank")
        if (entries.containsKey(metadata.id)) {
            throw RegisterConflictError("Plugin '${metadata.id}' is already registered!")
        }
        entries[metadata.id] = Entry(plugin, metadata, source)
    }

    /** 按 order 升序调用 onLoad + onEnable。重复调用无副作用。 */
    fun loadAll() {
        if (loadAllCalled) return
        loadAllCalled = true
        val ordered = entries.values.sortedWith(compareBy({ it.metadata.order }, { it.metadata.id }))
        for (entry in ordered) {
            load(entry)
        }
    }

    private fun load(entry: Entry) {
        val metadata = entry.metadata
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
            log("[plugin] enabled ${metadata.id} (${metadata.name} ${metadata.version}) <- ${entry.source.ifBlank { "unknown" }}")
        } catch (t: Throwable) {
            entry.state = PluginState.FAILED
            log("[plugin] failed to enable ${metadata.id}: ${t.message}")
            if (config.failOnError) throw t
        }
    }

    /** 运行期启用插件；仅对已注册成功的插件有效。 */
    fun enable(id: String): Boolean {
        val entry = entries[id] ?: return false
        if (entry.state == PluginState.ENABLED) return true
        if (entry.state == PluginState.FAILED) return false
        return try {
            entry.plugin.onEnable()
            entry.state = PluginState.ENABLED
            log("[plugin] enabled $id")
            true
        } catch (t: Throwable) {
            entry.state = PluginState.FAILED
            log("[plugin] failed to enable $id: ${t.message}")
            if (config.failOnError) throw t
            false
        }
    }

    /** 运行期禁用插件（不撤销其已注册的贡献点，贡献点集合在加载后已冻结）。 */
    fun disable(id: String): Boolean {
        val entry = entries[id] ?: return false
        if (entry.state == PluginState.DISABLED) return true
        if (entry.state != PluginState.ENABLED) return false
        return try {
            entry.plugin.onDisable()
            entry.state = PluginState.DISABLED
            log("[plugin] disabled $id")
            true
        } catch (t: Throwable) {
            entry.state = PluginState.FAILED
            log("[plugin] failed to disable $id: ${t.message}")
            if (config.failOnError) throw t
            false
        }
    }

    /** 退出时按 order 降序禁用所有已启用插件。 */
    fun shutdown() {
        entries.values
            .filter { it.state == PluginState.ENABLED }
            .sortedByDescending { it.metadata.order }
            .forEach { disable(it.metadata.id) }
    }

    fun get(id: String): PluginInfo? = entries[id]?.toInfo()

    fun plugins(): List<PluginInfo> =
        entries.values
            .sortedWith(compareBy({ it.metadata.order }, { it.metadata.id }))
            .map { it.toInfo() }

    private fun Entry.toInfo() = PluginInfo(metadata, state, source)

    companion object {
        /** 把插件 ID 转成安全的目录名。 */
        fun pluginDataDir(root: String, pluginId: String): String {
            val safe = pluginId.map { if (it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') it else '_' }
                .joinToString("")
            return root.trimEnd('/', '\\') + "/" + safe
        }
    }
}
