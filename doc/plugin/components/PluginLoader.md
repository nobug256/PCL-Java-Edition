# `PluginBootstrap`、`PluginLoader` 与 `LoadedPlugins`

JVM 端负责「读配置 → 发现类 → 注册插件与贡献点 → 执行生命周期 → 冻结注册表」的组件。一般插件作者不需要调用它们；宿主入口、测试或嵌入式使用场景会用到。

- 源码：[PluginBootstrap.kt](../../../shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginBootstrap.kt)、[PluginLoader.kt](../../../shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginLoader.kt)

## PluginBootstrap

```kotlin
object PluginBootstrap {
    fun load(
        configPath: String? = null,
        config: PluginLoadConfig? = null,
        rootClassLoader: ClassLoader = PluginBootstrap::class.java.classLoader,
        log: (String) -> Unit = { println(it) }
    ): LoadedPlugins
}
```

- 传入 `config` 时直接使用，不读取任何配置文件；
- 否则用 `PluginConfigLoader.load(configPath, rootClassLoader, log)` 解析配置，再交给 `PluginLoader(effectiveConfig, rootClassLoader, log).load()`。

`Main.kt` 在应用启动前调用 `PluginBootstrap.load()`，并使用返回的 `registries` 渲染 `PclApp`；退出时调用 `loaded.close()`。

## `PluginLoader` 加载流程

构造：`PluginLoader(config, rootClassLoader = PluginLoader::class.java.classLoader, log = { println(it) })`；入口：`fun load(): LoadedPlugins`。

1. **收集候选类（按来源优先级去重）**
   - 外部 jar：`collectPluginJars()` 递归收集 `pluginDirectories` 下所有 `.jar`（按规范路径排序）；用**一个**共享的 `URLClassLoader(urls, rootClassLoader)`（父加载器优先）加载；扫描 jar 中所有 `.class`（跳过 `META-INF/`、`module-info`、`package-info` 与含 `$` 的嵌套 / 内部类名）。多个 jar 出现同名类时，路径排序靠前的 jar 生效。
   - classpath：当 `scanClasspath = true`，枚举 `java.class.path` 与父 `URLClassLoader` 的 URL，扫描目录 / jar 中的 `.class`，按 `scanPackages` 过滤。与 jar 中同名类冲突时，**外部 jar 优先**（`putIfAbsent`）。
   - `explicitPlugins`：作为额外候选类加入（使用外部 jar 加载器或根加载器）；若不在候选集还会兜底 `Class.forName` 并检查 `@PclPlugin`。
2. **第一遍：插件**：对每个候选类读取 `@PclPlugin`；`id` 为空回退类名；`enabled = false` 或 `id ∈ disabledPlugins` → 记录 `skipped disabled plugin` 并跳过；未实现 `Plugin` → 记录并跳过；实例化后 `manager.register(plugin, metadata, source = className)`；注册异常按 `failOnError` 处理。
3. **第二遍：贡献点**（`discoverContributions = true`）：对每个候选类依次读取 `@PclPage`、`@PclSidebar`、`@PclTitleBar`、`@PclTitleBarButton`，执行归属 / 跳过规则，校验接口、实例化并 `registries.*.register(...)`；空 ID 规则：sidebar → 类全限定名，titlebar → `titlebar:<类全限定名>`；`page` / `titlebar-button` 的 ID 必填。一个类上的多类注解都会被处理；某个类注册过程中出现的异常在该类级别捕获并报告。
4. **生命周期**：`manager.loadAll()` 依次执行 `onLoad` / `onEnable`（按 `order` 升序、id 升序）。
5. **冻结**：`registries.freeze()`，打印统计日志：
   `[plugin] loaded N plugins, pages=… sidebars=… titlebars=… titlebarButtons=…`

说明：

- 内部类 / 匿名类 / lambda 生成的类名含 `$`，不会被扫描——请在顶层（或 `object` 外）声明贡献类。
- jar 扫描只针对 `pluginDirectories` 中物理文件；jar 内嵌 jar 不会被解压加载。
- `plugin` 归属校验发生在插件注册全部完成之后、生命周期之前。
- 加载器不缓存加载结果；再次 `load()` 得到全新的 `PclRegistries` 与 `PluginManager`。

## `LoadedPlugins`

```kotlin
data class LoadedPlugins(
    val registries: PclRegistries,
    val manager: PluginManager,
    val config: PluginLoadConfig,
    internal val classLoader: URLClassLoader? = null
) {
    val plugins: List<PluginInfo> get() = manager.plugins()
    fun close()   // manager.shutdown() + 关闭 classLoader；可重复调用
}
```

`Main.kt` 在窗口 `onCloseRequest` 与 `DisposableEffect.onDispose` 里都调用 `loaded.close()`；`manager.shutdown()` 对已是 `DISABLED` 的插件无操作，因此重复调用安全。

> [!IMPORTANT]
> **务必关闭**外部 jar 的类加载器，否则 Windows 上会占用 jar 文件导致无法替换。`loaded.close()` 会先卸载插件再关闭 `URLClassLoader`。

## 相关

- 配置查找与字段：[PluginConfigLoader](PluginConfigLoader.md)
- 生命周期与 `PluginManager`：[PluginManager](PluginManager.md)
- 注解公共规则：[注解目录](../annotation/README.md)
- 外部 jar 插件打包与排查：[插件教程](../tutorial.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
