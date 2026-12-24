# `PluginConfigLoader` 与 `PluginLoadConfig`

JVM 端配置文件解析与加载配置数据类。`PluginBootstrap` 在未传入显式 `config` 时使用它确定实际生效的配置。

- 源码：[PluginConfigLoader.kt](../../../shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginConfigLoader.kt)、[PluginLoadConfig.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/PluginLoadConfig.kt)

## `PluginLoadConfig`

```kotlin
data class PluginLoadConfig(
    val scanClasspath: Boolean = true,
    val scanPackages: List<String> = listOf("org.pcl_je"),
    val pluginDirectories: List<String> = listOf("plugins"),
    val explicitPlugins: List<String> = emptyList(),
    val disabledPlugins: List<String> = emptyList(),
    val discoverContributions: Boolean = true,
    val pluginDataDirectory: String = "plugin-data",
    val failOnError: Boolean = false
)
```

| 字段 | 说明 |
| --- | --- |
| `scanClasspath` | 是否扫描应用 classpath；内置页面 / 标题栏 / 窗口按钮依赖它，通常保持 `true` |
| `scanPackages` | classpath 扫描的包前缀过滤；类名等于某项或以 `"$项."` 开头才纳入。内置贡献位于 `org.pcl_je` 下 |
| `pluginDirectories` | 外部插件目录列表；每个目录递归扫描 `.jar`（相对路径基于进程工作目录） |
| `explicitPlugins` | 额外显式加载的插件类全限定名（不依赖扫描） |
| `disabledPlugins` | 按插件 ID 禁用的插件；其所属贡献点（`plugin = id`）不注册，生命周期不执行。不影响 `plugin = ""` 的核心贡献 |
| `discoverContributions` | 是否开启第二遍注解贡献扫描；`false` 时只有插件在 `onLoad` 中手动注册的贡献点会存在 |
| `pluginDataDirectory` | 插件数据目录根；每插件得到 `<root>/<sanitized-id>` |
| `failOnError` | `true` 时加载 / 注册 / 实例化 / 生命周期中的任何异常直接抛出；`false`（默认）记录日志并跳过 |

## 查找顺序

`PluginConfigLoader.load(path, rootClassLoader, log)` 依次查找：

1. 显式参数 `path`（非空白字符串）对应的文件；
2. 系统属性 `-Dpcl.plugins.config=<path>`；
3. 进程工作目录下的 `plugins.json`；
4. 类路径资源 `plugins.json`；
5. `PluginLoadConfig.DEFAULT`。

只有上述文件存在（`File.isFile`）才读取。显式路径 / 系统属性路径不存在时会记录 `[plugin-config] config file not found (...), fallback to defaults` 并继续查找；JSON 非法、根不是对象、或读取失败时记录警告并回退默认配置。未知字段会被忽略并打印 `unknown keys ignored: ...`。各字段按类型读取，类型不符时沿用默认值。

## `plugins.json` 示例

只需写要覆盖的字段：

```json
{
  "scanClasspath": true,
  "scanPackages": ["org.pcl_je"],
  "pluginDirectories": ["plugins"],
  "explicitPlugins": ["com.example.demo.DemoPlugin"],
  "disabledPlugins": ["com.example:noisy"],
  "discoverContributions": true,
  "pluginDataDirectory": "plugin-data",
  "failOnError": false
}
```

> [!IMPORTANT]
> 相对路径基于**进程工作目录**解析，而不是仓库根目录或 jar 所在目录；通过 `:desktopApp:run` 启动时工作目录通常是 `desktopApp/`。

## 相关

- 配置如何被消费：[PluginLoader](PluginLoader.md)
- 入口级 API：[PluginLoader · PluginBootstrap](PluginLoader.md#pluginbootstrap)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
