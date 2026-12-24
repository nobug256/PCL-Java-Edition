# 贡献接口、作用域与 WindowController

`org.pcl_je.plugin` 中供插件实现或接收的接口与作用域。注解文档关注「怎么声明」，这里给出「接口长什么样」。

- 源码：[Contributions.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/Contributions.kt)

## 贡献接口

```kotlin
interface PageContribution {
    val iconSvg: String? get() = null
    @Composable fun Content()
}

interface SidebarContribution {
    @Composable fun Content()
}

interface TitleBarContribution {
    @Composable fun Content(scope: TitleBarScope)
}

interface TitleBarButtonContribution {
    val iconSvg: String? get() = null
    @Composable fun Content(scope: TitleBarButtonScope)
}
```

- 页面 `iconSvg`：SVG 图标字符串，默认标题栏导航按钮用它渲染 18dp 图标；`null` / 空串为纯文字；
- 侧边栏与页面通过 `pageId` 关联，彼此不需要知道对方的类；
- 标题栏 / 按钮的 `Content` 接收对应作用域。

对应注解：[`@PclPage`](../annotation/PclPage.md)、[`@PclSidebar`](../annotation/PclSidebar.md)、[`@PclTitleBar`](../annotation/PclTitleBar.md)、[`@PclTitleBarButton`](../annotation/PclTitleBarButton.md)。

## `WindowController`

```kotlin
interface WindowController {
    fun minimize()
    fun toggleMaximize() {}
    fun close()
    val isMaximized: Boolean get() = false
}
```

桌面端 `Main.kt` 的实现：`minimize()` 设 `window.isMinimized = true`；`toggleMaximize()` 在 `Frame.NORMAL` 与 `Frame.MAXIMIZED_BOTH` 间切换；`close()` 调用 `loaded.close()` 并 `exitApplication()`；`isMaximized` 读取窗口扩展状态。测试桩可以只实现 `minimize()` / `close()`。

## `TitleBarScope`

```kotlin
class TitleBarScope(
    val titleBarId: String,
    val selectedPageId: String,
    val window: WindowController,
    val registries: PclRegistries,
    val appTitle: String = "PCL Java Edition",
    private val navigate: (String) -> Unit
) {
    fun selectPage(pageId: String)
    fun pages(): List<PageDescriptor>
    fun buttons(position: TitleBarButtonPosition): List<TitleBarButtonDescriptor>
}
```

| 成员 | 说明 |
| --- | --- |
| `titleBarId` | 当前标题栏 ID（决定哪些按钮可见） |
| `selectedPageId` | 当前选中页面 ID |
| `window` | 窗口控制 |
| `registries` | 全部注册表（已冻结） |
| `appTitle` | 应用标题，默认 `"PCL Java Edition"`（由宿主传入） |
| `selectPage(pageId)` | 请求切换页面；宿主 `PclApp` 会校验页面是否存在，不存在则忽略 |
| `pages()` | 按 `(order, id)` 排序的全部页面 |
| `buttons(position)` | 挂载到当前标题栏该分区的按钮，已排序（含通配按钮） |

## `TitleBarButtonScope`

```kotlin
class TitleBarButtonScope(
    val titleBarId: String,
    val selectedPageId: String,
    val window: WindowController,
    val descriptor: TitleBarButtonDescriptor,
    val registries: PclRegistries
)
```

没有 `selectPage`；按钮需要跳转时，可让插件自己持有可观察状态并通过宿主标题栏的导航实现，或改为提供标题栏级按钮逻辑。

## 相关

- 描述符：[Descriptors](Descriptors.md)
- 按钮便捷基类：[IconTitleBarButtonContribution](IconTitleBarButtonContribution.md)
- 注册表：[PclRegistries](PclRegistries.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
