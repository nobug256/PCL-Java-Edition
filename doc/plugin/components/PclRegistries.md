# `PclRegistries` 与 `ContributionRegistry`

`org.pcl_je.plugin` 中的贡献点注册表。加载器在加载阶段向注册表写入贡献点，加载完成后冻结；宿主界面只读注册表。

- 源码：[PclRegistries.kt](../../../shared/src/commonMain/kotlin/org/pcl_je/plugin/PclRegistries.kt)

## `ContributionRegistry<T : ContributionDescriptor>`

```kotlin
class ContributionRegistry<T : ContributionDescriptor>(kind: String) {
    val isFrozen: Boolean
    fun register(contribution: T)          // 空 id 抛 IllegalArgumentException；重复抛 RegisterConflictError；冻结后抛 IllegalStateException
    fun registerAll(contributions: Iterable<T>)
    fun unregister(id: String): Boolean     // 未冻结时可用
    operator fun get(id: String): T?
    fun contains(id: String): Boolean
    fun all(): List<T>                      // 按 (order, id) 排序
    fun size(): Int
    fun clear()                             // 仅未冻结时可用（测试/重新加载）
}
```

- 内部使用 `LinkedHashMap` 保存注册顺序，`all()` 每次排序返回 `(order 升序, id 字典序)`；
- `freeze()` 是 `internal`，只能通过 `PclRegistries.freeze()` 调用；
- 冻结后 `register` / `registerAll` / `unregister` / `clear` 抛出 `IllegalStateException: ... registry is frozen: contributions can only be registered during plugin loading`。

## `PclRegistries`

```kotlin
class PclRegistries {
    val pages: ContributionRegistry<PageDescriptor>
    val sidebars: ContributionRegistry<SidebarDescriptor>
    val titleBars: ContributionRegistry<TitleBarDescriptor>
    val titleBarButtons: ContributionRegistry<TitleBarButtonDescriptor>

    fun sidebarsForPage(pageId: String): List<SidebarDescriptor>
    fun titleBarButtonsFor(titleBarId: String): List<TitleBarButtonDescriptor> // 含 titleBarId == "" 的通配按钮
    fun defaultPage(): PageDescriptor?       // 第一个 isDefault，否则排序后的第一个
    fun defaultTitleBar(): TitleBarDescriptor? // 同上
    fun freeze()
    val isFrozen: Boolean
}
```

- 查询方法均基于 `all()`，因此返回顺序稳定（`(order, id)`）。
- `defaultPage()` / `defaultTitleBar()` 在没有任何项时返回 `null`；选择规则是先取第一个 `isDefault = true` 的项，找不到再取排序后的第一项。
- `sidebarsForPage(pageId)` 返回 `pageId` 匹配的侧边栏，按 `(order, id)` 排序。
- `titleBarButtonsFor(titleBarId)` 返回 `titleBarId` 匹配的按钮，外加 `titleBarId = ""` 的通配按钮。

> [!WARNING]
> 注册表在加载完成后冻结，运行期不可增删贡献点。运行期 `PluginManager.disable()` 也不会撤销已注册的界面贡献；界面贡献的去留由加载阶段的 `disabledPlugins` / `enabled = false` 决定。

## 相关

- 描述符：[Descriptors](Descriptors.md)
- 生命周期：[PluginManager](PluginManager.md)
- 加载器：[PluginLoader](PluginLoader.md)
- 返回 [组件目录](README.md) · [插件文档引导](../README.md) · [文档索引](../../README.md)
