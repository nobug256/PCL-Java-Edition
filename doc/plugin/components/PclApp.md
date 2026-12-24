# `PclApp`

`org.pcl_je.ui.plugin.host` 中的宿主主界面 Composable。它只读 `PclRegistries`，不引用任何具体页面或内置插件，负责把标题栏、侧边栏、页面内容与全局 overlay 组装成最终窗口界面。

- 源码：[PclApp.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/PclApp.kt)

## 签名

```kotlin
@Composable
fun PclApp(
    registries: PclRegistries,
    windowController: WindowController,
    appTitle: String = "PCL Java Edition",
    overlay: @Composable () -> Unit = {},
    titleBarDragArea: (@Composable () -> Unit) -> Unit = { content -> content() }
)
```

| 参数 | 说明 |
| --- | --- |
| `registries` | 已注册（通常已冻结）的全部贡献点注册表 |
| `windowController` | 窗口控制抽象，传给标题栏作用域 |
| `appTitle` | 应用标题，进入 `TitleBarScope.appTitle`；没有可用标题栏时也会用作文本显示 |
| `overlay` | 渲染在容器根层的全局内容（例如 `SettingsDialogHost`），覆盖标题栏、内容区与侧边栏 |
| `titleBarDragArea` | 包裹标题栏区域的容器；桌面端传入 `WindowDraggableArea { content -> content() }`，让标题栏空白处可拖动窗口 |

## 渲染规则

- 外层 8dp 内边距；主容器圆角 8dp，背景 `backgroundBrush`。
- 标题栏区域固定高度 48dp、背景 `titleColor`，由 `titleBarDragArea` 包裹；内部渲染 `registries.defaultTitleBar()` 的 `content(TitleBarScope)`；没有可用标题栏时只显示 `appTitle` 文本。
- 标题栏的 `navigate` 回调（即 `scope.selectPage(id)`）只有在 `registries.pages.contains(id)` 时才切换页面。
- 初始选中页为 `registries.defaultPage()?.id.orEmpty()`，随后以 `remember` 保存；若当前 ID 已不存在（例如插件配置变化），回退到第一个页面。
- 内容区距顶部 48dp；侧边栏宽度取选中页的 `sidebarWidthDp`，用 `Animatable` + `tween(220, EaseInOutExpo)` 动画。
- 页面内容通过 `AnimatedContent` 切换（垂直位移 + 淡入淡出）；没有任何页面时显示 `"没有可用的页面，请检查插件配置。"`。
- 侧边栏容器宽度随页面动画变化、背景 `boxColor`；`sidebarsForPage(pageId)` 为空则不渲染；多个侧边栏放进 `Column`，每个 `Box(Modifier.fillMaxSize().weight(1f))`，纵向等分高度。
- `overlay()` 渲染在容器根层，覆盖标题栏、内容区与侧边栏。

> [!NOTE]
> 宿主不包含按页面选择标题栏的逻辑（只使用 `defaultTitleBar()`），也不包含任何具体页面或插件的分支判断。

## 使用示例

`shared/src/jvmMain/kotlin/org/pcl_je/Main.kt`（节选）：

```kotlin
PclApp(
    registries = loaded.registries,
    windowController = controller,
    overlay = { SettingsDialogHost() },
    titleBarDragArea = { content -> WindowDraggableArea { content() } }
)
```

`controller` 是 `Main.kt` 里实现的 `WindowController`：

```kotlin
val controller = remember(window) {
    object : WindowController {
        override fun minimize() { window.isMinimized = true }
        override fun toggleMaximize() {
            window.extendedState = if (isMaximized) Frame.NORMAL else Frame.MAXIMIZED_BOTH
        }
        override fun close() {
            loaded.close()
            exitApplication()
        }
        override val isMaximized: Boolean
            get() = (window.extendedState and Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH
    }
}
```

## 相关

- 默认标题栏布局：[DefaultTitleBar](DefaultTitleBar.md)
- 作用域与接口：[Contributions](Contributions.md)
- 注册表：[PclRegistries](PclRegistries.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
