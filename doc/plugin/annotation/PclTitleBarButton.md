# `@PclTitleBarButton`

向标题栏的按钮分区追加一个按钮。可以把按钮绑定到某个标题栏（`titleBarId`），也可以留空挂载到所有标题栏。

- 目标：`AnnotationTarget.CLASS`，运行期保留，标在实现接口的类上。
- 实现接口：`TitleBarButtonContribution`，或继承便捷基类 `IconTitleBarButtonContribution`（推荐）。
- 无参构造：需要（`private` 也可，加载器会 `setAccessible(true)`）。
- 所在源码：[PclAnnotations.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/PclAnnotations.kt)

## 签名

```kotlin
enum class TitleBarButtonPosition { START, CENTER, END }

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclTitleBarButton(
    val id: String,
    val titleBarId: String = "",
    val position: TitleBarButtonPosition = TitleBarButtonPosition.END,
    val order: Int = 0,
    val tooltip: String = "",
    val enabled: Boolean = true,
    val plugin: String = ""
)
```

## 参数

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `id` | 必填 | 按钮唯一 ID |
| `titleBarId` | `""` | 挂载的标题栏 ID；留空表示挂载到**所有**标题栏（通配） |
| `position` | `END` | 分区：`START` / `CENTER` / `END` |
| `order` | `0` | 同一分区内排序；内置最小化按钮为 `0`、关闭按钮为 `10` |
| `tooltip` | `""` | 无障碍描述 / 悬停提示；`IconTitleBarButtonContribution` 把它作为图标的 `contentDescription`（为空时回退为按钮 ID） |
| `enabled` | `true` | `false` 时不注册 |
| `plugin` | `""` | 所属插件 ID；留空表示核心贡献，否则必须对应已成功注册的插件 |

## 按钮分区

默认标题栏（[DefaultTitleBar](../components/DefaultTitleBar.md)）在三个位置渲染按钮：

| 分区 | 默认标题栏中的位置 |
| --- | --- |
| `START` | 左侧应用标题之后 |
| `CENTER` | 中间页面导航按钮之后 |
| `END` | 右侧末尾（内置最小化 `order = 0`、关闭 `order = 10`） |

## 写法一：图标按钮（推荐）

继承 `IconTitleBarButtonContribution`，只需提供图标和点击动作；悬停反馈、点击热区、图标着色由基类统一处理。

```kotlin
@PclTitleBarButton(
    id = "com.example:titlebar-button/maximize",
    titleBarId = "pcl:titlebar/default",
    position = TitleBarButtonPosition.END,
    order = -10,
    tooltip = "最大化 / 还原",
    plugin = "com.example:demo"
)
class MaximizeTitleBarButton : IconTitleBarButtonContribution() {
    private val squareIcon: String = """
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16">
          <rect x="3" y="3" width="10" height="10" rx="1.5" fill="none" stroke="#FFFFFF" stroke-width="1.5"/>
        </svg>
    """.trimIndent()

    override val iconSvg: String get() = squareIcon

    override fun onClick(scope: TitleBarButtonScope) {
        scope.window.toggleMaximize()
    }
}
```

基类细节（`iconSize` 默认 13dp、热区、`tintColor`、`protected onClick`）见 [IconTitleBarButtonContribution](../components/IconTitleBarButtonContribution.md)。

## 写法二：完全自定义外观

直接实现 `TitleBarButtonContribution`，自己决定绘制内容：

```kotlin
@PclTitleBarButton(
    id = "com.example:titlebar-button/custom",
    titleBarId = "pcl:titlebar/default",
    position = TitleBarButtonPosition.START,
    order = 20,
    tooltip = "最大化（文字按钮示例）",
    plugin = "com.example:demo"
)
class CustomTitleBarButton : TitleBarButtonContribution {
    override val iconSvg: String? = null

    @Composable
    override fun Content(scope: TitleBarButtonScope) {
        TextButton(onClick = { scope.window.toggleMaximize() }) {
            Text("最大化", color = Color.White)
        }
    }
}
```

## 行为说明

- 默认标题栏通过 `TitleBarButtonGroup(scope, position)` 渲染该分区的按钮，宿主已为每个按钮注入对应的 `TitleBarButtonScope`，按钮类保持无参构造即可。
- 自定义标题栏也可以调用 `TitleBarButtonGroup(scope, position)` 复用这套渲染逻辑；`titleBarId = ""` 的通配按钮会出现在所有标题栏。
- `TitleBarButtonScope` 没有 `selectPage`；需要跳转的按钮请让插件自己持有可观察状态。`scope.window` 提供 `minimize()` / `toggleMaximize()` / `close()` / `isMaximized`。
- 按钮的视觉状态（例如“是否正在下载”）应由插件自己用 Compose state 持有；点击后通过 `scope` 操作窗口。
- 归属、跳过与冲突规则见 [注解目录 · 公共规则](./README.md#公共规则)。

## 相关

- 标题栏：[`@PclTitleBar`](./PclTitleBar.md)
- 按钮基类：[IconTitleBarButtonContribution](../components/IconTitleBarButtonContribution.md)
- 按钮分区渲染：[DefaultTitleBar · TitleBarButtonGroup](../components/DefaultTitleBar.md#titlebarbuttongroup)
- 作用域与接口：[Contributions](../components/Contributions.md)
- 完整流程：[插件教程 · 5. 给默认标题栏按钮加扩展](../tutorial.md#5-给默认标题栏按钮加扩展)
- 命名：[命名规则](../../naming-conventions.md)

[← 注解目录](./README.md) · [文档索引](../../README.md)
