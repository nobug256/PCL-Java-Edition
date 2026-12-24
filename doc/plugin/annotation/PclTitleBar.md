# `@PclTitleBar`

声明一个标题栏贡献点。默认标题栏渲染函数是 `DefaultTitleBar(scope)`，自定义标题栏可以完全接管标题栏布局。

- 目标：`AnnotationTarget.CLASS`，运行期保留，标在实现接口的类上。
- 实现接口：`TitleBarContribution`（`org.pcl_je.plugin`）。
- 无参构造：需要（`private` 也可，加载器会 `setAccessible(true)`）。
- 所在源码：[PclAnnotations.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/PclAnnotations.kt)

## 签名

```kotlin
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PclTitleBar(
    val id: String = "",
    val order: Int = 0,
    val isDefault: Boolean = false,
    val enabled: Boolean = true,
    val plugin: String = ""
)
```

## 参数

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `id` | `""` | 标题栏唯一 ID；留空时为 `titlebar:<类的全限定名>` |
| `order` | `0` | 排序；也是多个 `isDefault = true` 时的优先级（越小越优先） |
| `isDefault` | `false` | 是否参与默认标题栏选择；`defaultTitleBar()` 先取第一个 `isDefault = true` 的项，找不到再取排序后的第一个 |
| `enabled` | `true` | `false` 时不注册 |
| `plugin` | `""` | 所属插件 ID；留空表示核心贡献，否则必须对应已成功注册的插件 |

## 实现接口

```kotlin
interface TitleBarContribution {
    @Composable fun Content(scope: TitleBarScope)
}
```

`TitleBarScope` 提供 `selectPage`、`pages()`、`buttons(position)`、`registries`、`window`、`selectedPageId`、`titleBarId`、`appTitle`，完整说明见 [Contributions](../components/Contributions.md)。

## 示例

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
        Row(modifier = Modifier.fillMaxSize().background(Color(0xFF102A63))) {
            Text(scope.appTitle, color = Color.White)
            TitleBarButtonGroup(scope, TitleBarButtonPosition.START)
            scope.pages().forEach { page ->
                TextButton(onClick = { scope.selectPage(page.id) }) { Text(page.title) }
            }
            Spacer(Modifier.weight(1f))
            TitleBarButtonGroup(scope, TitleBarButtonPosition.END)
        }
    }
}
```

## 行为说明

> [!IMPORTANT]
> 宿主 `PclApp` 当前**只使用 `registries.defaultTitleBar()`**，尚未实现「按页面选择专属标题栏」。内置默认标题栏是 `pcl:titlebar/default`（`order = 0`，`isDefault = true`）；替换它需要自定义标题栏同时设置 `isDefault = true` 且 `order < 0`。

> [!WARNING]
> 标题栏按钮只渲染 `titleBarId` 等于当前标题栏 ID 的贡献点（以及 `titleBarId = ""` 的通配按钮）。替换默认标题栏后，绑定在 `pcl:titlebar/default` 上的内置最小化 / 关闭按钮不会自动出现，需要在新标题栏 ID 下重新声明，或使用通配按钮。

- 复用默认布局：在 `Content(scope)` 里调用 `DefaultTitleBar(scope)`；只借用按钮分区时调用 `TitleBarButtonGroup(scope, position)`。见 [DefaultTitleBar](../components/DefaultTitleBar.md)。
- 归属、跳过与冲突规则见 [注解目录 · 公共规则](./README.md#公共规则)。

## 相关

- 标题栏按钮：[`@PclTitleBarButton`](./PclTitleBarButton.md)
- 宿主渲染规则：[PclApp](../components/PclApp.md)、[DefaultTitleBar](../components/DefaultTitleBar.md)
- 贡献接口一览：[Contributions](../components/Contributions.md)
- 完整示例：[插件教程 · 6. 替换整个标题栏](../tutorial.md#6-替换整个标题栏可选)
- 命名：[命名规则](../../naming-conventions.md)

[← 注解目录](./README.md) · [文档索引](../../README.md)
