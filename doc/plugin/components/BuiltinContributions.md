# 内置贡献点（Builtin）

宿主内置的页面、侧边栏、默认标题栏与窗口按钮本身也是注解贡献点，位于 `org.pcl_je.ui.plugin.builtin`。了解这些 ID 有助于挂载侧边栏、绑定标题栏按钮或替换默认标题栏。

- 源码：[BuiltinPages.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinPages.kt)、[BuiltinTitleBar.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinTitleBar.kt)、[BuiltinIcons.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinIcons.kt)

## 内置插件入口

```kotlin
@PclPlugin(id = "pcl:builtin", name = "PCL 内置插件", version = "1.0.0", description = "PCL Java Edition 内置界面")
class BuiltinPlugin : Plugin
```

内置页面、侧边栏、标题栏、按钮都是**核心贡献**（注解的 `plugin` 留空），因此即使把 `pcl:builtin` 加入 `disabledPlugins`，这些界面贡献仍会注册（只是不会出现该插件条目）。`disabledPlugins` 只影响 `plugin = "<该 ID>"` 的贡献。

## ID 清单

| 种类 | 常量对象 | ID | 标题 / 说明 | order | 其他 |
| --- | --- | --- | --- | --- | --- |
| 页面 | `BuiltinPageIds` | `pcl:page/launch` | 启动 | 0 | `sidebarWidthDp = 300`，`isDefault = true` |
| 页面 | `BuiltinPageIds` | `pcl:page/download` | 下载 | 1 | `sidebarWidthDp = 170` |
| 页面 | `BuiltinPageIds` | `pcl:page/settings` | 设置 | 2 | `sidebarWidthDp = 135` |
| 页面 | `BuiltinPageIds` | `pcl:page/tools` | 工具 | 3 | `sidebarWidthDp = 120` |
| 侧边栏 | `BuiltinSidebarIds` | `pcl:sidebar/launch` | 挂载到启动页 | 0 | 页面同 ID 名称 |
| 侧边栏 | `BuiltinSidebarIds` | `pcl:sidebar/download` | 挂载到下载页 | 0 | — |
| 侧边栏 | `BuiltinSidebarIds` | `pcl:sidebar/settings` | 挂载到设置页 | 0 | — |
| 侧边栏 | `BuiltinSidebarIds` | `pcl:sidebar/tools` | 挂载到工具页 | 0 | — |
| 标题栏 | `BuiltinTitleBarIds` | `pcl:titlebar/default` | 默认标题栏（调用 `DefaultTitleBar`） | 0 | `isDefault = true` |
| 按钮 | `BuiltinTitleBarButtonIds` | `pcl:titlebar-button/minimize` | 最小化 | 0 | `END`，`titleBarId = pcl:titlebar/default`，点击 `window.minimize()` |
| 按钮 | `BuiltinTitleBarButtonIds` | `pcl:titlebar-button/close` | 关闭 | 10 | `END`，`titleBarId = pcl:titlebar/default`，点击 `window.close()` |

页面与侧边栏实现类位于 `BuiltinPages.kt`，标题栏与窗口按钮位于 `BuiltinTitleBar.kt`，图标常量在 `BuiltinIcons.kt`（`PclIcons`）。

## 给内置页面挂侧边栏

不需要修改页面实现，只要在 `@PclSidebar` 的 `pageId` 填上对应的 `BuiltinPageIds` 常量值即可：

```kotlin
@PclSidebar(id = "com.example:sidebar/launch-extra", pageId = "pcl:page/launch", plugin = "com.example:demo")
class LaunchExtraSidebar : SidebarContribution {
    @Composable override fun Content() { Text("启动页附加侧边栏") }
}
```

页面宽度由页面注解决定（启动页为 300dp），新增侧边栏按 `order` 排列并均分高度。

## 替换默认标题栏

内置默认标题栏是 `pcl:titlebar/default`（`order = 0`，`isDefault = true`）。自定义标题栏需要 `isDefault = true` 且 `order < 0` 才能被 `defaultTitleBar()` 选中；同时记得为新标题栏 ID 重新声明最小化 / 关闭按钮，或使用通配按钮。详见 [`@PclTitleBar`](../annotation/PclTitleBar.md#行为说明) 与 [DefaultTitleBar](DefaultTitleBar.md)。

## 相关

- 注解文档：[`@PclPage`](../annotation/PclPage.md)、[`@PclTitleBar`](../annotation/PclTitleBar.md)、[`@PclTitleBarButton`](../annotation/PclTitleBarButton.md)
- 宿主渲染：[PclApp](PclApp.md)、[DefaultTitleBar](DefaultTitleBar.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
