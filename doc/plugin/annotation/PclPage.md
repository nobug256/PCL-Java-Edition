# `@PclPage`

声明一个页面贡献点。注册后页面会自动出现在默认标题栏的导航按钮中，并可按页面 ID 挂载侧边栏。

- 目标：`AnnotationTarget.CLASS`，运行期保留，标在实现接口的类上（不要标在 `@Composable` 函数上）。
- 实现接口：`PageContribution`（`org.pcl_je.plugin`）。
- 无参构造：需要（`private` 也可，加载器会 `setAccessible(true)`）。
- 所在源码：[PclAnnotations.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/PclAnnotations.kt)

## 签名

```kotlin
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclPage(
    val id: String,
    val title: String,
    val order: Int = 100,
    val sidebarWidthDp: Int = 0,
    val isDefault: Boolean = false,
    val enabled: Boolean = true,
    val plugin: String = ""
)
```

## 参数

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `id` | 必填 | 页面唯一 ID；侧边栏的 `pageId` 引用它 |
| `title` | 必填 | 默认标题栏导航按钮文字 |
| `order` | `100` | 导航排序，越小越靠前（内置页面为 0..3） |
| `sidebarWidthDp` | `0` | 侧边栏宽度（dp），`0` 表示不显示侧边栏 |
| `isDefault` | `false` | 启动默认页面；多个为 `true` 时取 `order` 最小者（同 `order` 按 `id` 升序） |
| `enabled` | `true` | `false` 时不注册 |
| `plugin` | `""` | 所属插件 ID；留空表示核心贡献，否则必须对应已成功注册的插件 |

## 实现接口

```kotlin
interface PageContribution {
    val iconSvg: String? get() = null
    @Composable fun Content()
}
```

- `iconSvg`：传给默认标题栏页面按钮的 SVG 字符串，默认标题栏按 18dp 渲染并随选中态着色；`null` / 空串为纯文字按钮。
- `Content()`：页面主体，标准 Composable，可以使用 `remember`、`LaunchedEffect` 等。

## 示例

```kotlin
@PclPage(
    id = "com.example:page/main",
    title = "Demo",
    order = 10,
    sidebarWidthDp = 200,          // 需要侧边栏时填宽度；纯内容页填 0
    isDefault = false,
    plugin = "com.example:demo"
)
class MainPageContribution : PageContribution {
    override val iconSvg: String? = null   // null 表示纯文字导航按钮

    @Composable
    override fun Content() {
        var count by remember { mutableStateOf(0) }

        Column(modifier = Modifier.padding(24.dp)) {
            Text("这是来自外部 jar 插件的页面", color = Color.White)
            Text("计数器：$count", color = Color.White)
            Button(onClick = { count++ }) { Text("点击 +1") }
        }
    }
}
```

## 行为说明

- 页面注册后自动出现在默认标题栏，无需改动宿主代码。
- 切换页面时宿主用 `AnimatedContent` 销毁离开页面的组合，页面内的 `remember` 状态不会自动保留；需要跨页面保留的状态请放到插件自己的可观察状态对象中（见[教程的 `DemoState` 示例](../tutorial.md#4-自定义侧边栏)）。
- 为页面挂载侧边栏：在侧边栏注解里把 `pageId` 设为该页面的 `id`；一个页面可以挂载多个侧边栏。
- 归属、跳过与冲突规则见 [注解目录 · 公共规则](./README.md#公共规则)。

## 相关

- 侧边栏：[`@PclSidebar`](./PclSidebar.md)
- 宿主如何渲染页面与侧边栏：[PclApp](../components/PclApp.md)
- 贡献接口一览：[Contributions](../components/Contributions.md)
- 完整入门流程：[插件教程 · 3. 自定义页面](../tutorial.md#3-自定义页面)
- 命名：[命名规则](../../naming-conventions.md)

[← 注解目录](./README.md) · [文档索引](../../README.md)
