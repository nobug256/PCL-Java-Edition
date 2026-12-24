# 注解（annotation）

本目录按注解拆分插件 API 文档，每个文件对应一个运行期注解（含配套的枚举与接口说明）。

## 速查表

| 注解 | 用途 | 实现接口 | 文档 |
| --- | --- | --- | --- |
| `@PclPlugin` | 声明插件入口与元数据 | `Plugin` | [PclPlugin.md](PclPlugin.md) |
| `@PclPage` | 声明页面（自动进入导航） | `PageContribution` | [PclPage.md](PclPage.md) |
| `@PclSidebar` | 声明侧边栏，按 `pageId` 挂载 | `SidebarContribution` | [PclSidebar.md](PclSidebar.md) |
| `@PclTitleBar` | 声明标题栏 | `TitleBarContribution` | [PclTitleBar.md](PclTitleBar.md) |
| `@PclTitleBarButton` | 声明标题栏按钮（含 `TitleBarButtonPosition`） | `TitleBarButtonContribution` / `IconTitleBarButtonContribution` | [PclTitleBarButton.md](PclTitleBarButton.md) |

按任务找：

- 我要让应用发现我的插件 → [`@PclPlugin`](PclPlugin.md)
- 我要新增一个页面 / 导航按钮 → [`@PclPage`](PclPage.md)
- 我要给页面加侧边栏 → [`@PclSidebar`](PclSidebar.md)
- 我要换掉整个标题栏 → [`@PclTitleBar`](PclTitleBar.md)
- 我要在标题栏加最小化 / 关闭 / 自定义按钮 → [`@PclTitleBarButton`](PclTitleBarButton.md)

## 公共规则

所有注解都是 `@Target(AnnotationTarget.CLASS)`、`@Retention(AnnotationRetention.RUNTIME)`：

1. **标在类上，不标在 `@Composable` 函数上。** 类需要实现对应接口并提供可用的无参构造（`private` 也可，加载器会 `setAccessible(true)`）。Compose 编译器会给 Composable 函数生成额外合成参数，运行期反射无法稳定调用。
2. **`plugin` 字段表示归属。** 填插件 ID 时，贡献点只在该插件成功注册后才会注册；留空（`""`）表示核心贡献，不依赖任何插件。`enabled = false` 或插件在 `disabledPlugins` 中时不会注册。
3. **ID 全局唯一，重复会抛 `RegisterConflictError`。** 加载器在类级别捕获并记录该冲突（`failOnError = true` 时抛出）；后注册的那个贡献点被跳过。ID 命名遵循 [命名规则](../../naming-conventions.md)。
4. **空 ID 的默认规则：** `@PclSidebar.id` 为空时使用类全限定名；`@PclTitleBar.id` 为空时为 `titlebar:<类全限定名>`；`@PclPage.id` / `@PclTitleBarButton.id` 必填；`@PclPlugin.id` 为空时回退为类全限定名。
5. **`order` 越小越靠前。** 页面、侧边栏、标题栏默认 `isDefault` 选择与排序都基于 `(order, id)`。
6. **贡献类需要是顶层类。** 加载器跳过类名含 `$` 的类（内部类、匿名类、lambda），请把贡献类声明在顶层。

## 归属与跳过规则

加载器对每个注解贡献点依次检查：

1. 注解 `enabled == false` → 跳过；
2. 注解 `plugin` 出现在配置 `disabledPlugins` 中 → 跳过；
3. `plugin` 非空且不在「已成功注册的插件 ID 集合」中 → 跳过并记录 `owning plugin '...' is not loaded`；
4. 类未实现对应接口或无法实例化 → 记录日志并跳过（`failOnError = true` 时抛出）；
5. 注册表重复 ID → `RegisterConflictError`，被该类的注册流程捕获并记录（`failOnError = true` 时抛出）。

`plugin = ""` 表示核心贡献（内置页面等），不依赖任何插件注册结果。

## 下一步

- 不知道怎么写完整插件：先看 [插件教程](../tutorial.md)。
- 需要查宿主组件、接口、注册表、加载器：看 [组件目录](../components/README.md)。
- 返回 [插件文档引导](../README.md) 或 [文档索引](../../README.md)。
