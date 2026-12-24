# `IconTitleBarButtonContribution`

`org.pcl_je.ui.plugin.host` 中的标题栏图标按钮抽象基类：只需提供图标和点击动作，悬停/按压反馈、圆角热区与图标着色由基类统一处理。

- 源码：[IconTitleBarButtonContribution.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/IconTitleBarButtonContribution.kt)

## 签名

```kotlin
abstract class IconTitleBarButtonContribution : TitleBarButtonContribution {
    override val iconSvg: String get() = ""
    open val iconSize: Dp get() = 13.dp        // 点击热区 = 图标尺寸 + 15dp
    open val tintColor: Color get() = Color.White
    protected abstract fun onClick(scope: TitleBarButtonScope)
    @Composable override fun Content(scope: TitleBarButtonScope)
}
```

## 可覆写项

| 成员 | 默认值 | 说明 |
| --- | --- | --- |
| `iconSvg` | `""` | 必须提供非空 SVG 字符串（`override val iconSvg: String`） |
| `iconSize` | `13.dp` | 图标渲染尺寸；点击热区为图标尺寸 + 15dp |
| `tintColor` | `Color.White` | 通过 `ColorFilter.tint(tintColor)` 给图标着色 |
| `onClick(scope)` | 抽象 | 点击回调，受保护方法；可用 `scope.window`、`scope.selectedPageId`、`scope.registries`、`scope.descriptor` |
| `Content(scope)` | 已实现 | 使用 `RippleBox`（悬停/按压反馈、圆角 15dp 热区）绘制图标 |

图标来源：基类使用 `scope.descriptor.iconSvg ?: 自身 iconSvg` 取图标；`TitleBarButtonDescriptor.iconSvg` 由加载器在注册时从接口属性 `iconSvg` 读取。

> [!NOTE]
> 需要完全自定义外观（文字按钮、多图标组合、非标准热区）时，直接实现 `TitleBarButtonContribution`，在 `Content(scope)` 中自行绘制。

## 示例

```kotlin
@PclTitleBarButton(
    id = "com.example:titlebar-button/refresh",
    titleBarId = "pcl:titlebar/default",
    position = TitleBarButtonPosition.START,
    order = 10,
    tooltip = "刷新",
    plugin = "com.example:demo"
)
class RefreshButton : IconTitleBarButtonContribution() {
    override val iconSvg: String = """
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16">
          <path d="M13 8a5 5 0 1 1-1.5-3.5" fill="none" stroke="#FFFFFF" stroke-width="1.5"/>
        </svg>
    """.trimIndent()

    override fun onClick(scope: TitleBarButtonScope) {
        // 例如：scope.window.toggleMaximize()
    }
}
```

使用方式（注解、`titleBarId` 通配规则、三个分区、`order`）见 [`@PclTitleBarButton`](../annotation/PclTitleBarButton.md)。

## 相关

- 按钮分区渲染：[DefaultTitleBar · TitleBarButtonGroup](DefaultTitleBar.md#titlebarbuttongroup)
- 作用域：[Contributions](Contributions.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
