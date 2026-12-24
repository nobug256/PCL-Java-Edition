# DefaultTitleBar 与 TitleBarButtonGroup

`org.pcl_je.ui.plugin.host` 中的默认标题栏 Composable 及其按钮分区渲染函数。自定义标题栏既可以整体复用 `DefaultTitleBar`，也可以只用 `TitleBarButtonGroup` 嵌入自己的布局。

- 源码：[DefaultTitleBar.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/DefaultTitleBar.kt)

## 签名

```kotlin
@Composable fun DefaultTitleBar(scope: TitleBarScope)
@Composable fun TitleBarButtonGroup(scope: TitleBarScope, position: TitleBarButtonPosition)
```

## `DefaultTitleBar` 布局

内部是 48dp 标题栏区域里的一个 `Box`：

| 区域 | 内容 |
| --- | --- |
| 左（`CenterStart`，起始内边距 30dp，上移 2dp） | `scope.appTitle`（20sp、白色），其后 `TitleBarButtonGroup(scope, START)`（间距 8dp） |
| 中（`Center`） | 遍历 `scope.pages()` 渲染页面按钮（选中态白底蓝字加粗，未选中透明底白字；`minWidth 64dp`，高 30dp，圆角胶囊），其后 `TitleBarButtonGroup(scope, CENTER)` |
| 右（`CenterEnd`，末尾内边距 12dp，间距 4dp） | `TitleBarButtonGroup(scope, END)`，默认是内置的最小化 / 关闭按钮 |

- 页面按钮的图标取自 `page.iconSvg`：有图标时按 18dp 渲染并随选中态着色（未选中白色、选中 `titleColor`）；无图标时纯文字。
- 点击页面按钮调用 `scope.selectPage(page.id)`，由宿主校验页面是否存在。
- 当前标题栏 ID 决定哪些按钮可见：**替换默认标题栏后**，绑定在 `pcl:titlebar/default` 上的按钮（包括内置最小化 / 关闭）不会出现，需要在新 ID 下重新声明或使用通配按钮（`titleBarId = ""`）。

## `TitleBarButtonGroup`

`@Composable fun TitleBarButtonGroup(scope: TitleBarScope, position: TitleBarButtonPosition)`：

- 遍历 `scope.buttons(position)`，用 `key(descriptor.id)` 渲染 `descriptor.content(buttonScope)`；
- 注入的 `TitleBarButtonScope` 中 `titleBarId` / `selectedPageId` / `window` / `registries` 来自标题栏作用域，`descriptor` 是当前按钮；
- 通配按钮（`titleBarId = ""`）由 `PclRegistries.titleBarButtonsFor` 包含，会出现在所有标题栏的 `buttons()` 中。

`scope.buttons(position)` 的结果已经按 `(order, id)` 排序：内置最小化按钮 `order = 0`、关闭按钮 `order = 10`，都位于 `END` 分区，绑定 `pcl:titlebar/default`。

## 使用示例

```kotlin
@PclTitleBar(
    id = "com.example:titlebar/main",
    order = -1,
    isDefault = true,
    plugin = "com.example:demo"
)
class DemoTitleBarContribution : TitleBarContribution {
    @Composable
    override fun Content(scope: TitleBarScope) {
        Row(
            modifier = Modifier.fillMaxSize().background(Color(0xFF102A63)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(scope.appTitle, color = Color.White)
            TitleBarButtonGroup(scope, TitleBarButtonPosition.START)

            scope.pages().forEach { page ->
                TextButton(onClick = { scope.selectPage(page.id) }) { Text(page.title) }
            }
            TitleBarButtonGroup(scope, TitleBarButtonPosition.CENTER)

            Spacer(Modifier.weight(1f))
            TitleBarButtonGroup(scope, TitleBarButtonPosition.END)
        }
    }
}
```

想保留默认布局但换背景 / 调顺序，可以在 `Content(scope)` 里直接调用 `DefaultTitleBar(scope)`。

## 相关

- 标题栏注解：[`@PclTitleBar`](../annotation/PclTitleBar.md)
- 按钮注解：[`@PclTitleBarButton`](../annotation/PclTitleBarButton.md)
- 按钮便捷基类：[IconTitleBarButtonContribution](IconTitleBarButtonContribution.md)
- 宿主主界面：[PclApp](PclApp.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
