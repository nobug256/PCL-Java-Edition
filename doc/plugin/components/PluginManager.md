# `PluginManager` 与插件生命周期

`org.pcl_je.plugin` 中负责插件注册、生命周期与状态查询的管理器，以及 `Plugin` 接口、`PluginContext` 等相关类型。

- 源码：[PluginManager.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/PluginManager.kt)、[Plugin.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/Plugin.kt)

## 接口与数据

```kotlin
interface Plugin {
    fun onLoad(context: PluginContext) {}
    fun onEnable() {}
    fun onDisable() {}
}

data class PluginMetadata(
    val id: String, val name: String = id, val version: String = "1.0.0",
    val description: String = "", val order: Int = 0
)

enum class PluginState { REGISTERED, ENABLED, DISABLED, FAILED }

data class PluginInfo(val metadata: PluginMetadata, val state: PluginState, val source: String = "")

class PluginContext(
    val pluginId: String,
    val registries: PclRegistries,
    val dataDirectory: String,
    val config: PluginLoadConfig,
    val logger: PluginLogger = PluginLogger(pluginId)
)

class PluginLogger(pluginId: String) {
    fun info(message: String)    // println("[plugin:$pluginId] $message")
    fun warn(message: String)    // println("[plugin:$pluginId][WARN] $message")
    fun error(message: String, cause: Throwable? = null)
}

class RegisterConflictError(message: String) : Error(message)  // 注意继承 Error
```

- `dataDirectory` = `pluginDataDir(config.pluginDataDirectory, pluginId)`：把插件 ID 中除字母、数字、`.`、`-`、`_` 外的字符替换为 `_`，再拼到根目录后（`root.trimEnd('/', '\\') + "/" + safe`）。加载器不保证目录已存在，插件需要时自行创建。
- `source` 在扫描注册时为类全限定名，便于日志定位。

## `PluginManager`

构造：

```kotlin
PluginManager(
    registries: PclRegistries,
    config: PluginLoadConfig = PluginLoadConfig.DEFAULT,
    log: (String) -> Unit = { println(it) }
)
```

| 方法 | 行为 |
| --- | --- |
| `register(plugin, metadata, source = "")` | 只能在 `loadAll()` 之前调用；空 ID 抛 `IllegalArgumentException`；重复 ID 抛 `RegisterConflictError` |
| `loadAll()` | 幂等；按 `(order, id)` 升序对每个插件依次调用 `onLoad(context)` 然后 `onEnable()`；成功 → `ENABLED`；异常 → `FAILED` 并记录日志（`failOnError = true` 时重抛） |
| `enable(id): Boolean` | 对 `ENABLED` 返回 `true`；对 `DISABLED` / `REGISTERED` 调用 `onEnable()`（**不会**再次调用 `onLoad`）；`FAILED` 返回 `false` |
| `disable(id): Boolean` | 仅 `ENABLED` 可禁用：调用 `onDisable()` → `DISABLED`；**不会撤销已注册的贡献点**（注册表已冻结） |
| `shutdown()` | 按 `order` 降序对所有 `ENABLED` 插件调用 `disable` |
| `get(id): PluginInfo?` / `plugins()` | 查询状态，列表按 `(order, id)` 排序 |

> [!WARNING]
> 运行期 `disable(id)` 只触发 `onDisable()` 并更新状态，不会从界面移除该插件的贡献点；界面贡献的去留由加载阶段的 `disabledPlugins` / `enabled = false` 决定。注册表也禁止运行期增删。

## 加载顺序与状态

- 插件按 `order` 升序（同 order 按 id 升序）执行 `onLoad(context)` → `onEnable()`；退出时按降序调用 `onDisable()`。
- 初始状态 `REGISTERED`；`loadAll()` 成功后 `ENABLED`，任一阶段抛异常则 `FAILED`。
- `loadAll()` 之后不能再调用 `register`（`IllegalStateException`）。

## 相关

- `@PclPlugin` 注解：[`@PclPlugin`](../annotation/PclPlugin.md)
- 加载器与配置：[PluginLoader](PluginLoader.md)、[PluginConfigLoader](PluginConfigLoader.md)
- 注册表：[PclRegistries](PclRegistries.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
