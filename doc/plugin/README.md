# 插件文档引导

本目录集中存放插件体系文档。按「想做什么」选择入口即可，不必从头读到尾。

## 目录结构

```text
doc/plugin/
├─ README.md                  # 本文件：引导与导航
├─ tutorial.md                # 教程：从零写一个外部 jar 插件
├─ annotation/                # 每个注解一份文档
│  ├─ README.md               # 注解速查与公共规则
│  ├─ PclPlugin.md
│  ├─ PclPage.md
│  ├─ PclSidebar.md
│  ├─ PclTitleBar.md
│  └─ PclTitleBarButton.md
└─ components/                # 组件、接口、注册表、加载器、宿主 UI
   ├─ README.md               # 组件速查表
   ├─ Contributions.md
   ├─ Descriptors.md
   ├─ PclRegistries.md
   ├─ PluginManager.md
   ├─ PluginConfigLoader.md
   ├─ PluginLoader.md
   ├─ PclApp.md
   ├─ DefaultTitleBar.md
   ├─ IconTitleBarButtonContribution.md
   ├─ BuiltinContributions.md
   └─ LoggingAndErrors.md
```

目录引导：[annotation/README.md](annotation/README.md) · [components/README.md](components/README.md)

## 按任务快速检索

| 我想…… | 先看 |
| --- | --- |
| 第一次写插件，从零跑通一个外部 jar 插件 | [tutorial.md](tutorial.md) |
| 让应用发现我的插件 → 入口类与元数据 | [`@PclPlugin`](annotation/PclPlugin.md) |
| 新增一个页面 / 标题栏导航按钮 | [`@PclPage`](annotation/PclPage.md) → [PclApp](components/PclApp.md) |
| 给页面挂侧边栏 | [`@PclSidebar`](annotation/PclSidebar.md) |
| 换掉整个标题栏 | [`@PclTitleBar`](annotation/PclTitleBar.md) → [DefaultTitleBar](components/DefaultTitleBar.md) |
| 给标题栏加最小化 / 关闭 / 自定义按钮 | [`@PclTitleBarButton`](annotation/PclTitleBarButton.md) → [IconTitleBarButtonContribution](components/IconTitleBarButtonContribution.md) |
| 在标题栏里切换页面或操作窗口 | [Contributions](components/Contributions.md) |
| 在 `onLoad` 里手动注册贡献点 | [Descriptors](components/Descriptors.md) |
| 配置插件目录、禁用插件、数据目录 | [PluginConfigLoader](components/PluginConfigLoader.md) |
| 了解加载流程、类加载隔离与关闭 | [PluginLoader](components/PluginLoader.md) |
| 查内置页面 / 侧边栏 / 标题栏 / 按钮的 ID | [BuiltinContributions](components/BuiltinContributions.md) |
| 插件没生效、贡献点没出现 | [LoggingAndErrors](components/LoggingAndErrors.md) → [教程 · 常见问题排查](tutorial.md#8-常见问题排查) |
| 命名约定 / 贡献代码 | [命名规则](../naming-conventions.md) · [贡献指南](../contributing.md) |

## 模块与包

| 包 / 位置 | 职责 | 是否可被外部插件依赖 |
| --- | --- | --- |
| `org.pcl_je.plugin`（`shared/src/commonMain/kotlin/org/pcl_je/plugin/`） | 注解、贡献接口、作用域、描述符、注册表、生命周期、加载配置 | ✅ 核心 API |
| `org.pcl_je.ui.plugin.host`（`.../ui/plugin/host/`） | `PclApp` 宿主、`DefaultTitleBar`、`TitleBarButtonGroup`、`IconTitleBarButtonContribution` | ✅ 推荐 |
| `org.pcl_je.ui.plugin.builtin`（`.../ui/plugin/builtin/`） | 内置页面、侧边栏、标题栏与窗口按钮的注解贡献 | ⚠️ 仅供宿主内部与了解 ID；插件通常不需要依赖 |
| `org.pcl_je.ui.pages` / `components` / `theme` | 具体页面实现、通用组件、主题颜色 | ⚠️ 内部实现，可能变动 |
| `org.pcl_je.plugin.loader`（`shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/`） | JVM 端配置读取、注解扫描、实例化与注册 | 仅供应用入口与测试使用 |

依赖方向：`plugin` 不依赖任何 UI 组合；`ui.plugin.host` 只读 `PclRegistries`；`ui.plugin.builtin` 通过注解引用页面实现；`plugin.loader` 依赖核心模型并调用其注册 API。

> [!NOTE]
> 当前 API 属于项目内部扩展接口，尚未发布独立制品。插件需与宿主使用相同版本的 Kotlin（2.5.0）与 Compose 编译器（2.5.0）编译；升级宿主后请重新编译插件。

## 设计约束与已知限制

- 贡献点声明用「注解类 + 接口」而不是「注解 Composable 函数」，因为 Compose 编译器为 Composable 生成额外合成参数，运行期反射无法稳定调用。
- 只渲染 `defaultTitleBar()`，没有按页面选择标题栏；`TitleBarDescriptor` 本身也没有 `pageId`。
- 运行期 `enable` / `disable` 只切换生命周期状态，不动态增删界面贡献点。
- 注册表在加载完成后冻结，所有界面装配都是静态的；动态数据放插件自己的 Compose state。
- 扫描时忽略类名含 `$` 的类、`module-info`、`package-info` 与 `META-INF/` 下的条目；贡献类请声明为顶层类。
- 外部 jar 共用同一个类加载器（父加载器优先），插件之间可以互相依赖；同名类按 jar 路径排序先到先得。加载器不支持嵌套 jar 解压与热重载。
- `plugin = ""` 的核心贡献不参与 `disabledPlugins` 的禁用逻辑（因为不存在归属插件）。
- 切换页面时页面组合会被销毁，页面内的 `remember` 状态不会保留。

## 阅读路径

- **第一次写插件**：[tutorial.md](tutorial.md) 走一遍 → [annotation/README.md](annotation/README.md) 查注解 → [components/README.md](components/README.md) 查接口与组件。
- **只想改一处**：用上面的「按任务快速检索」表直接跳到对应文件。
- **给宿主贡献代码**：读 [contributing.md](../contributing.md) 与 [naming-conventions.md](../naming-conventions.md)，再回到 [components/README.md](components/README.md) 了解现有扩展点。

## 相关入口

- [插件教程](tutorial.md)
- [注解目录](annotation/README.md)
- [组件目录](components/README.md)
- [命名规则](../naming-conventions.md)
- [贡献指南](../contributing.md)
- [文档索引](../README.md)
- [仓库根 README](../../README.md)
