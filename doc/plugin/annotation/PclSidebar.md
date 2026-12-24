# `@PclSidebar`

声明一个侧边栏贡献点，通过 `pageId` 挂载到页面。侧边栏与页面只按 ID 关联，彼此不需要知道对方的类。

- 目标：`AnnotationTarget.CLASS`，运行期保留，标在实现接口的类上。
- 实现接口：`SidebarContribution`（`org.pcl_je.plugin`）。
- 无参构造：需要（`private` 也可，加载器会 `setAccessible(true)`）。
- 所在源码：[PclAnnotations.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/PclAnnotations.kt)

## 签名

```kotlin
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclSidebar(
    val id: String = "",
    val pageId: String,
    val order: Int = 0,
    val enabled: Boolean = true,
    val plugin: String = ""
)
```

## 参数

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `id` | `""` | 侧边栏唯一 ID；留空时使用类的全限定名 |
| `pageId` | 必填 | 挂载的页面 ID（`@PclPage.id`，也可以是内置页面 ID） |
| `order` | `0` | 同一页面挂载多个侧边栏时的纵向排列顺序，越小越靠上 |
| `enabled` | `true` | `false` 时不注册 |
| `plugin` | `""` | 所属插件 ID；留空表示核心贡献，否则必须对应已成功注册的插件 |

## 实现接口

```kotlin
interface SidebarContribution {
    @Composable fun Content()
}
```

## 示例

```kotlin
@PclSidebar(
    id = "com.example:sidebar/main",
    pageId = "com.example:page/main",   // 对应 @PclPage 的 id
    order = 0,
    plugin = "com.example:demo"
)
class MainSidebarContribution : SidebarContribution {
    @Composable
    override fun Content() {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Demo 侧边栏", color = Color.White)
            Text("可以放筛选项、列表或导航。", color = Color(0xFFC9D6F2))
        }
    }
}
```

## 行为说明

- 侧边栏显示的前提是所属页面的 `sidebarWidthDp > 0`；宽度由页面统一声明，宿主切换页面时带 220ms 动画。
- 一个页面可以挂载多个侧边栏，按 `order` 从上到下排列，并在侧边栏区域内纵向均分高度。
- 可以为已有页面（包括内置页面，如 `pcl:page/launch`）挂载侧边栏，而不需要修改页面实现。
- 侧边栏容器的背景色（`boxColor`）和圆角由宿主提供，`Content()` 只需绘制自己的内容。
- 归属、跳过与冲突规则见 [注解目录 · 公共规则](./README.md#公共规则)。

## 相关

- 页面：[`@PclPage`](./PclPage.md)
- 宿主如何渲染侧边栏：[PclApp](../components/PclApp.md)
- 贡献接口一览：[Contributions](../components/Contributions.md)
- 完整入门流程：[插件教程 · 4. 自定义侧边栏](../tutorial.md#4-自定义侧边栏)
- 命名：[命名规则](../../naming-conventions.md)

[← 注解目录](./README.md) · [文档索引](../../README.md)
