# 组件（components）

本目录按组件拆分插件 API 与宿主 UI 的文档：接口与作用域、描述符、注册表、生命周期、加载器、宿主界面与内置贡献点。注解本身的文档在 [../annotation/README.md](../annotation/README.md)。

## 速查表

| 组件 | 职责 | 什么时候看 | 文档 |
| --- | --- | --- | --- |
| 贡献接口 / 作用域 / `WindowController` | `PageContribution`、`SidebarContribution`、`TitleBarContribution`、`TitleBarButtonContribution`、`TitleBarScope`、`TitleBarButtonScope` | 写贡献类、在标题栏里操作窗口或切换页面 | [Contributions.md](Contributions.md) |
| 描述符 | `PageDescriptor`、`SidebarDescriptor`、`TitleBarDescriptor`、`TitleBarButtonDescriptor` | 在 `onLoad` 中手动注册贡献点 | [Descriptors.md](Descriptors.md) |
| 注册表 | `ContributionRegistry`、`PclRegistries`、冻结与查询 | 了解贡献点如何存放、排序与查询 | [PclRegistries.md](PclRegistries.md) |
| 插件生命周期 | `Plugin`、`PluginContext`、`PluginLogger`、`PluginManager` | 实现 `onLoad` / `onEnable` / `onDisable`、查询插件状态 | [PluginManager.md](PluginManager.md) |
| 配置 | `PluginConfigLoader`、`PluginLoadConfig`、`plugins.json` 查找顺序 | 配置插件目录、禁用插件、数据目录、`failOnError` | [PluginConfigLoader.md](PluginConfigLoader.md) |
| 加载器 | `PluginBootstrap`、`PluginLoader`、`LoadedPlugins.close()` | 了解扫描流程、类加载隔离、嵌入或测试加载逻辑 | [PluginLoader.md](PluginLoader.md) |
| 宿主主界面 | `PclApp`：标题栏 + 侧边栏 + 页面 + overlay | 改宿主布局或了解渲染规则 | [PclApp.md](PclApp.md) |
| 默认标题栏 | `DefaultTitleBar`、`TitleBarButtonGroup` | 复用默认标题栏或自定义标题栏 | [DefaultTitleBar.md](DefaultTitleBar.md) |
| 图标按钮基类 | `IconTitleBarButtonContribution` | 快速写一个标题栏图标按钮 | [IconTitleBarButtonContribution.md](IconTitleBarButtonContribution.md) |
| 内置贡献点 | 内置页面 / 侧边栏 / 默认标题栏 / 窗口按钮的 ID | 挂载侧边栏到内置页面、替换默认标题栏 | [BuiltinContributions.md](BuiltinContributions.md) |
| 异常与日志 | `RegisterConflictError` 等异常、日志前缀 | 插件没生效、查日志 | [LoggingAndErrors.md](LoggingAndErrors.md) |

## 按任务找

- 写一个页面 / 侧边栏 / 标题栏 / 按钮 → 先看 [注解目录](../annotation/README.md)，再看 [Contributions](Contributions.md)
- 想换掉整个标题栏 → [`@PclTitleBar`](../annotation/PclTitleBar.md) + [DefaultTitleBar](DefaultTitleBar.md) + [BuiltinContributions](BuiltinContributions.md)
- 想在标题栏加图标按钮 → [`@PclTitleBarButton`](../annotation/PclTitleBarButton.md) + [IconTitleBarButtonContribution](IconTitleBarButtonContribution.md)
- 插件没出现 / 贡献点没注册 → [LoggingAndErrors](LoggingAndErrors.md) + [PluginLoader](PluginLoader.md)
- 想改配置或禁用插件 → [PluginConfigLoader](PluginConfigLoader.md)
- 想了解宿主如何渲染 → [PclApp](PclApp.md) + [DefaultTitleBar](DefaultTitleBar.md)

## 推荐阅读顺序

1. [Contributions](Contributions.md) —— 接口与作用域。
2. [Descriptors](Descriptors.md) → [PclRegistries](PclRegistries.md) —— 贡献点怎样被保存与查询。
3. [PluginManager](PluginManager.md) → [PluginConfigLoader](PluginConfigLoader.md) → [PluginLoader](PluginLoader.md) —— 插件怎样被加载。
4. [PclApp](PclApp.md) → [DefaultTitleBar](DefaultTitleBar.md) → [IconTitleBarButtonContribution](IconTitleBarButtonContribution.md) —— 界面怎样渲染。
5. [BuiltinContributions](BuiltinContributions.md) + [LoggingAndErrors](LoggingAndErrors.md) —— 内置 ID 与排查。

## 相关入口

- [插件文档引导](../README.md)
- [注解目录](../annotation/README.md)
- [插件教程](../tutorial.md)
- [文档索引](../../README.md)
