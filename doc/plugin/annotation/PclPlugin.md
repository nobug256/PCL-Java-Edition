# `@PclPlugin`

声明一个插件入口类。加载器发现它后创建实例、注册到生命周期管理器，并让所有 `plugin = "<该插件 ID>"` 的贡献点归属到它。

- 目标：`AnnotationTarget.CLASS`，运行期保留。
- 实现接口：`org.pcl_je.plugin.Plugin`（必须）。
- 所在源码：[PclAnnotations.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/PclAnnotations.kt)

## 签名

```kotlin
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclPlugin(
    val id: String,
    val name: String = "",
    val version: String = "1.0.0",
    val description: String = "",
    val order: Int = 0,
    val enabled: Boolean = true
)
```

## 参数

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `id` | 必填 | 全局唯一插件 ID，推荐 `<命名空间>:<插件名>`（如 `com.example:demo`）；为空时按类全限定名处理 |
| `name` | `""` | 展示名；为空时回退为 `id` |
| `version` | `"1.0.0"` | 版本字符串，原样存入 `PluginMetadata` |
| `description` | `""` | 描述文本 |
| `order` | `0` | 生命周期顺序：升序执行 `onLoad` → `onEnable`，关闭时按降序执行 `onDisable` |
| `enabled` | `true` | `false` 时插件不会被注册（与 `disabledPlugins` 等效） |

## 规则

- 标在**实现 `Plugin` 的类**上；入口类没有实现 `Plugin` 时，加载器记录 `must implement org.pcl_je.plugin.Plugin` 并跳过。
- 类需要可用的无参构造；私有构造也可以（加载器会 `setAccessible(true)`）。
- `id` 为空不会报错，而是回退为类全限定名；但仍建议显式填写符合 [命名规则](../../naming-conventions.md) 的 ID。
- `enabled = false` 或在配置 `disabledPlugins` 中时，加载器记录 `skipped disabled plugin` 并跳过，其贡献点也不会注册。
- 同一个类也可以同时带贡献点注解（如 `@PclPage`），但通常建议入口类只负责生命周期、贡献点分散到独立类。

## 示例

```kotlin
@PclPlugin(
    id = "com.example:demo",
    name = "示例插件",
    version = "1.0.0",
    description = "PCL Java Edition 插件教程示例",
    order = 100
)
class DemoPlugin : Plugin {
    private lateinit var context: PluginContext

    override fun onLoad(context: PluginContext) {
        this.context = context
        context.logger.info("loaded, dataDirectory=${context.dataDirectory}")
    }

    override fun onEnable() { context.logger.info("enabled") }
    override fun onDisable() { context.logger.info("disabled") }
}
```

## 相关

- 生命周期与 `Plugin` 接口：[PluginManager](../components/PluginManager.md)
- 插件如何被发现、实例化与注册：[PluginLoader](../components/PluginLoader.md)
- 完整入门流程：[插件教程 · 2. 插件入口类](../tutorial.md#2-插件入口类)
- 命名：[命名规则](../../naming-conventions.md)

[← 注解目录](./README.md) · [文档索引](../../README.md)
