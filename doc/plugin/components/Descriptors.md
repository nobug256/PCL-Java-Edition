# 描述符（Descriptors）

注册表中保存的不可变数据类。加载器把注解与接口实例组合成描述符，描述符的 `content` 是绑定了实例的 Composable lambda。一般插件作者不需要手动构造描述符；在 `Plugin.onLoad` 中手动注册贡献点时才会用到。

- 源码：[Descriptors.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/Descriptors.kt)

## 定义

```kotlin
interface ContributionDescriptor {
    val id: String
    val order: Int
}

data class PageDescriptor(
    override val id: String,
    val title: String,
    override val order: Int = 0,
    val sidebarWidthDp: Int = 0,
    val isDefault: Boolean = false,
    val iconSvg: String? = null,
    val content: @Composable () -> Unit
) : ContributionDescriptor

data class SidebarDescriptor(
    override val id: String,
    val pageId: String,
    override val order: Int = 0,
    val content: @Composable () -> Unit
) : ContributionDescriptor

data class TitleBarDescriptor(
    override val id: String,
    override val order: Int = 0,
    val isDefault: Boolean = false,
    val content: @Composable (TitleBarScope) -> Unit
) : ContributionDescriptor

data class TitleBarButtonDescriptor(
    override val id: String,
    override val order: Int = 0,
    val position: TitleBarButtonPosition = TitleBarButtonPosition.END,
    val titleBarId: String = "",
    val tooltip: String = "",
    val iconSvg: String? = null,
    val content: @Composable (TitleBarButtonScope) -> Unit
) : ContributionDescriptor
```

> [!NOTE]
> `@PclPage.order` 默认值是 `100`，而 `PageDescriptor.order` 默认值是 `0`：通过注解注册的页面以注解为准。`PageDescriptor` 的手动构造默认值只影响代码里直接构造描述符的场景。

## 手动注册示例

在 `Plugin.onLoad(context)` 中（`discoverContributions` 可保持开启，或设为 `false` 只用手动注册）：

```kotlin
override fun onLoad(context: PluginContext) {
    context.registries.pages.register(
        PageDescriptor(
            id = "com.example:page/manual",
            title = "Manual",
            order = 50,
            sidebarWidthDp = 0
        ) {
            Text("手动注册的页面")
        }
    )
}
```

## 相关

- 注册表：[PclRegistries](PclRegistries.md)
- 作用域：[Contributions](Contributions.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
