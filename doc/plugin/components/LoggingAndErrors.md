# 异常与日志

插件加载与运行过程中可能出现的异常、日志前缀与排查入口。

## 异常

| 异常 | 触发时机 |
| --- | --- |
| `RegisterConflictError`（继承 `Error`） | 注册表注册重复 ID；`PluginManager.register` 重复插件 ID |
| `IllegalArgumentException` | 注册表 / 插件 ID 为空白 |
| `IllegalStateException` | 注册表冻结后调用 `register` / `unregister` / `clear`；`PluginManager.register` 在 `loadAll()` 之后调用；`check` 失败（`"Plugins are already loaded..."`） |

> [!NOTE]
> `RegisterConflictError` 继承的是 `Error` 而不是 `Exception`。插件若在 `onLoad` 中手动注册贡献点，不要用 `catch (e: Exception)` 期望捕获它；默认行为下加载器会捕获并记录日志，`failOnError = true` 时才会抛出。

## 日志前缀

| 前缀 | 来源 | 内容 |
| --- | --- | --- |
| `[plugin-config]` | `PluginConfigLoader` | 配置加载、回退、未知字段 |
| `[plugin-loader]` | `PluginLoader` | 类加载 / 实例化 / 注册失败、扫描目录失败等 |
| `[plugin]` | `PluginManager` / 加载统计 | 生命周期与统计（如 `[plugin] enabled com.example:demo (示例插件 1.0.0) <- com.example.demo.DemoPlugin`、`[plugin] skipped disabled plugin ...`、`[plugin] disabled ...`） |
| `[plugin:<插件 ID>]` | `PluginLogger` | 插件自己通过 `context.logger` 输出的内容 |

## 排查入口

- 插件未被发现：确认 jar 位于 `pluginDirectories`（默认 `plugins`，相对进程工作目录）且入口类带 `@PclPlugin`、实现了 `Plugin`、有无参构造。
- 贡献点没出现：检查 `enabled`、`plugin` 归属、`disabledPlugins`、接口实现与 ID 冲突日志；类名不能含 `$`。
- 参数含义：查 [注解目录](../annotation/README.md) 与 [配置](PluginConfigLoader.md)。
- 开发期流程：看 [插件教程 · 常见问题排查](../tutorial.md#8-常见问题排查)。

## 相关

- 加载流程：[PluginLoader](PluginLoader.md)
- 生命周期：[PluginManager](PluginManager.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
