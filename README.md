# PCL Java Edition

基于 Kotlin Multiplatform 与 Compose Multiplatform 的桌面客户端界面，当前目标平台为 Desktop (JVM)。

> [!NOTE]
> 当前项目处于界面搭建阶段：主窗口、标题栏导航、页面切换和侧边栏动画已实现，各页面仍为占位内容。

## 当前功能

- 无边框、透明、圆角主窗口，最小尺寸 800 × 450。
- 标题栏导航：启动 / 下载 / 设置 / 工具（由内置插件以注解声明）。
- 页面切换动画，以及随当前页面变化的侧边栏宽度。
- 自定义按钮 `Button` 和带悬停扩散效果的 `RippleBox`。
- 可扩展的插件体系：自定义页面、标题栏、侧边栏、标题栏按钮，注解声明 + 配置化加载。
- 运行期扫描 `plugins/` 目录下的外部 jar 插件，退出时关闭类加载器释放文件句柄。

## 环境要求

- JDK（当前开发环境使用 JDK 25，仓库中的 Gradle Wrapper 为 9.9.3）。
- 无需单独安装 Gradle，使用仓库自带的 Wrapper 即可。
- Kotlin 2.5.0、Compose Multiplatform 1.13.0（由 `gradle/libs.versions.toml` 统一管理）。

## 运行

Windows:

```powershell
.\gradlew.bat :desktopApp:run
```

macOS / Linux:

```bash
./gradlew :desktopApp:run
```

热重载:

```powershell
.\gradlew.bat :desktopApp:hotRun --auto
```

> [!TIP]
> 先用 `:desktopApp:hotRun --auto` 调试界面会很方便。通过 `:desktopApp:run` 启动时，进程工作目录通常是 `desktopApp/`，因此默认的 `plugins/`、`plugins.json`、`plugin-data/` 都相对该目录解析。

## 构建与检查

```powershell
# 编译共享模块（JVM）
.\gradlew.bat :shared:compileKotlinJvm

# 运行全部测试
.\gradlew.bat :shared:jvmTest
```

> [!NOTE]
> 构建日志里可能出现 `Skiko dependencies' versions are incompatible` 警告（来自 `sketch4` 的传递依赖），不影响编译与测试结果；详见 [贡献指南](doc/contributing.md#2-开发环境)。

## 项目结构

```text
.
├─ desktopApp/                              # 桌面端运行与打包配置
├─ doc/                                     # 文档：总引导、命名规则、贡献指南
│  └─ plugin/                               # 插件文档：引导、教程、每个注解 / 组件一份文档
├─ shared/src/commonMain/kotlin/org/pcl_je/
│  ├─ plugin/                               # 插件核心（与 UI 解耦，纯 Kotlin）
│  │  ├─ PclAnnotations.kt                  # @PclPlugin / @PclPage / @PclSidebar / @PclTitleBar / @PclTitleBarButton
│  │  ├─ Contributions.kt                   # 贡献点接口、WindowController、TitleBarScope
│  │  ├─ Descriptors.kt                     # 描述符数据类
│  │  ├─ PclRegistries.kt                   # 泛型贡献点注册表（冻结、冲突检测、排序）
│  │  ├─ Plugin.kt                          # Plugin 生命周期、PluginContext、日志
│  │  ├─ PluginManager.kt                   # 生命周期管理（加载 / 启用 / 禁用 / 卸载）
│  │  └─ PluginLoadConfig.kt                # 加载配置数据类
│  ├─ ui/
│  │  ├─ plugin/host/                       # UI 宿主（只依赖注册表）
│  │  │  ├─ PclApp.kt                       # 主界面布局：标题栏 + 侧边栏 + 页面 + overlay
│  │  │  ├─ DefaultTitleBar.kt              # 默认标题栏与按钮分区渲染
│  │  │  └─ IconTitleBarButtonContribution.kt  # 标题栏图标按钮便捷基类
│  │  ├─ plugin/builtin/                    # 内置插件：页面 / 侧边栏 / 标题栏 / 最小化关闭按钮
│  │  ├─ components/                        # 通用组件（Button、RippleBox 等）
│  │  ├─ graphics/                          # SVG 转 Painter
│  │  ├─ pages/                             # 各页面实现（占位）
│  │  └─ theme/                             # 颜色与背景渐变
├─ shared/src/jvmMain/kotlin/org/pcl_je/
│  ├─ Main.kt                               # 应用入口：PluginBootstrap.load() + Window + PclApp
│  ├─ launcherMc/                           # 启动器相关逻辑
│  └─ plugin/loader/
│     ├─ PluginConfigLoader.kt              # plugins.json / 系统属性读取配置
│     ├─ PluginLoader.kt                    # 类路径与插件目录扫描、实例化、注册
│     └─ PluginBootstrap.kt                 # 一行式入口
├─ shared/src/jvmTest/kotlin/               # 插件系统测试
└─ gradle/                                  # 版本目录与 Wrapper 配置
```

## 命名规则

写插件时最常用的几条约定如下，完整规则与反例见 [doc/naming-conventions.md](doc/naming-conventions.md)。

| 对象 | 规则 | 示例 |
| --- | --- | --- |
| 插件 ID | `<命名空间>:<插件名>`，全小写 | `com.example:demo`、`pcl:builtin` |
| 贡献点 ID | `<命名空间>:<种类>/<名称>`，种类为 `page` / `sidebar` / `titlebar` / `titlebar-button` | `com.example:page/main`、`pcl:titlebar/default` |
| 命名空间 | 与所属插件 ID 冒号前的部分一致 | 插件 `com.example:demo` → 页面 `com.example:page/main` |
| 注解与接口 | 注解 `@PclXxx`；接口 `XxxContribution`；实现类 `功能 + 种类 + Contribution` | `@PclPage`、`PageContribution`、`DemoPageContribution` |
| 包与文件 | 包全小写、按职责分层；文件 `PascalCase` 与主类型同名 | `org.pcl_je.plugin.loader`、`BuiltinTitleBar.kt` |
| 常量与枚举 | `UPPER_SNAKE_CASE`，同类 ID 集中放在 `object` 中 | `BuiltinPageIds.LAUNCH`、`TitleBarButtonPosition.END` |
| 插件数据目录 | 由 `pluginDataDirectory` + 清理后的插件 ID 自动生成，不手拼路径 | `plugin-data/com.example_demo` |

> [!TIP]
> 用 `id` 标识归属与关联，用 `title` / `tooltip` / `name` 展示给用户。ID 一经发布不要修改；第三方插件的贡献点必须填写 `plugin = "<插件 ID>"`。

## 插件教程

> [!TIP]
> 完整的分步教程（含可直接复制的页面、侧边栏、标题栏、按钮代码，以及打包 jar 和排查清单）见 **[doc/plugin/tutorial.md](doc/plugin/tutorial.md)**；按注解查参数看 [注解目录](doc/plugin/annotation/README.md)，按接口 / 组件 / 加载器查细节看 [组件目录](doc/plugin/components/README.md)。

一分钟版本：

1. 新建独立 JVM 模块（仓库内可加一个 `demoPlugin` 子项目），应用 Kotlin 与 Compose 编译器插件，用 `compileOnly` 依赖 `project(":shared")` 与 Compose。
2. 写入口类 `@PclPlugin(id = "com.example:demo", name = "示例插件") class DemoPlugin : Plugin`，再写带 `@PclPage` / `@PclSidebar` / `@PclTitleBar` / `@PclTitleBarButton` 的类：实现对应接口、提供无参构造、`plugin` 填插件 ID。
3. 执行 `:demoPlugin:jar`，把 jar 放到工作目录的 `plugins/` 下（默认 `desktopApp/plugins/`），运行应用即可；无需改动宿主代码。
4. 需要更多配置项、异常与内置 ID 说明时查 [插件文档引导](doc/plugin/README.md)。

## 插件系统

### 1. 插件骨架

所有扩展点都是「类 + 运行期注解 + 实现接口」，类需要提供无参构造。示例中用到的导入：

```kotlin
import androidx.compose.material3.Text
import org.pcl_je.plugin.*
import org.pcl_je.ui.plugin.host.DefaultTitleBar
import org.pcl_je.ui.plugin.host.IconTitleBarButtonContribution
```

一个插件入口类（贡献点类可以分散在多个文件中）：

```kotlin
@PclPlugin(id = "com.example:demo", name = "示例插件", version = "1.0.0")
class DemoPlugin : Plugin {
    override fun onLoad(context: PluginContext) { /* 可手动向 context.registries 注册贡献点 */ }
    override fun onEnable() {}
    override fun onDisable() {}
}
```

通用规则：

- 贡献点注解里的 `plugin` 写所属插件 ID；不写（`plugin = ""`）表示核心贡献，始终注册。所属插件被禁用时该贡献点不会注册。
- 所有页面、侧边栏、标题栏、标题栏按钮的 `id` 全局唯一，重复会抛 `RegisterConflictError` 并跳过该项；ID 命名遵循上方「命名规则」。
- `order` 越小越靠前；`enabled = false` 可临时关闭单个贡献点。
- 宿主界面只读注册表：页面注册后会自动出现在**默认标题栏**的导航按钮中，无需改动任何宿主代码。

> [!IMPORTANT]
> 注解标在**实现对应接口的类**上，而不是直接标在 `@Composable` 函数上。Compose 编译器会给 Composable 函数生成额外的合成参数，运行期反射无法稳定调用；用「无参构造的类 + 接口方法」才能被加载器可靠实例化。

### 2. 自定义 Page

实现 `PageContribution` 并为类加上 `@PclPage`：

| 注解参数 | 说明 |
| --- | --- |
| `id` | 页面唯一标识，侧边栏通过它关联页面 |
| `title` | 标题栏导航按钮文字 |
| `order` | 导航排序，越小越靠前，默认 100 |
| `sidebarWidthDp` | 该页面侧边栏宽度（dp），0 表示不显示侧边栏 |
| `isDefault` | 启动时默认选中；多个为 true 时取 `order` 最小者 |
| `enabled` / `plugin` | 是否启用 / 所属插件 ID |

```kotlin
@PclPage(
    id = "com.example:page/main",
    title = "Demo",
    order = 10,
    sidebarWidthDp = 200,          // 需要侧边栏时填宽度；纯内容页填 0
    isDefault = false,
    plugin = "com.example:demo"
)
class DemoPage : PageContribution {
    // 标题栏导航按钮图标：SVG 字符串，null 表示纯文字
    override val iconSvg: String? = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 24 24\"><path fill=\"#FFFFFF\" d=\"M4 4h16v16H4z\"/></svg>"

    @Composable
    override fun Content() {
        Text("Hello, plugin page")
    }
}
```

要点：

- 页面内容是标准 Composable，可以使用 `remember`、`LaunchedEffect` 等，与普通页面写法完全一致。
- `iconSvg` 会传给默认标题栏的 `Button`，需要是合法的 SVG 字符串；图标渲染尺寸由标题栏统一控制。
- 页面内部可通过 `LocalWindowInfo` 或参数获取状态；页面不需要知道标题栏和侧边栏的存在。

> [!NOTE]
> 切换页面时 `AnimatedContent` 会销毁离开页面的组合，页面内的 `remember` 状态不会自动保留；需要跨页面保留的状态请提升到插件自己的状态对象（见 [插件教程](doc/plugin/tutorial.md) 的 `DemoState` 示例）。

### 3. 自定义 Sidebar

实现 `SidebarContribution` 并加上 `@PclSidebar`，通过 `pageId` 挂载到页面：

| 注解参数 | 说明 |
| --- | --- |
| `id` | 侧边栏唯一标识；留空时使用类的全限定名 |
| `pageId` | 挂载到哪个页面（`@PclPage.id`） |
| `order` | 同一页面多个侧边栏时的纵向顺序 |
| `enabled` / `plugin` | 是否启用 / 所属插件 ID |

```kotlin
@PclSidebar(
    id = "com.example:sidebar/main",
    pageId = "com.example:page/main",   // 对应 DemoPage 的 id
    order = 0,
    plugin = "com.example:demo"
)
class DemoSidebar : SidebarContribution {
    @Composable
    override fun Content() {
        Text("Demo 侧边栏内容")
    }
}
```

要点：

- 侧边栏显示的前提是页面的 `sidebarWidthDp > 0`；宽度由页面统一声明并带切换动画。
- 一个页面可以挂载多个侧边栏，按 `order` 从上到下排列、纵向均分剩余高度。
- 侧边栏与页面通过 `pageId` 弱关联，可以在不修改页面的情况下为已有页面挂载侧边栏（例如内置页面 `pcl:page/launch`）。
- 侧边栏背景色和圆角由宿主提供，内容只需填充自己的 composable。

### 4. 自定义 TitleBar（可选）

实现 `TitleBarContribution` 并加上 `@PclTitleBar`：

| 注解参数 | 说明 |
| --- | --- |
| `id` | 标题栏唯一标识；留空时使用 `titlebar:<全限定类名>` |
| `order` | 排序 |
| `isDefault` | 未指定页面专属标题栏时使用的默认标题栏；多个为 true 取 `order` 最小者 |
| `enabled` / `plugin` | 是否启用 / 所属插件 ID |

```kotlin
@PclTitleBar(id = "com.example:titlebar/main", order = 10, isDefault = false, plugin = "com.example:demo")
class DemoTitleBar : TitleBarContribution {
    @Composable
    override fun Content(scope: TitleBarScope) {
        // 方式一：复用默认布局（标题 + 页面导航 + 三区扩展按钮）
        DefaultTitleBar(scope)

        // 方式二：完全自定义，例如只用宿主提供的按钮渲染函数
        // Box(Modifier.fillMaxSize()) { TitleBarButtonGroup(scope, TitleBarButtonPosition.END) }
    }
}
```

`TitleBarScope` 提供：

- `selectPage(pageId: String)`：切换页面（宿主会校验页面是否存在）；
- `pages(): List<PageDescriptor>`：所有页面；
- `buttons(position: TitleBarButtonPosition)`：当前标题栏在该分区的按钮；
- `registries: PclRegistries`：全部注册表；
- `window: WindowController`：`minimize()` / `toggleMaximize()` / `close()` / `isMaximized`；
- `selectedPageId`、`titleBarId`、`appTitle`。

当前宿主始终使用 `registries.defaultTitleBar()`；把自定义标题栏的 `isDefault` 设为 `true` 并让 `order` 小于 `0` 即可替换内置标题栏。

> [!WARNING]
> 按钮只渲染 `titleBarId` 等于当前标题栏 ID 的贡献点。替换默认标题栏后，绑定在 `pcl:titlebar/default` 上的内置最小化/关闭按钮**不会自动出现**，需要在新标题栏 ID 下重新声明窗口按钮，或使用 `titleBarId = ""` 的通配按钮；否则窗口将无法最小化或关闭。

### 5. 自定义 TitleBar Button

实现 `TitleBarButtonContribution` 并加上 `@PclTitleBarButton`，即可向标题栏按钮分区追加按钮：

| 注解参数 | 说明 |
| --- | --- |
| `id` | 按钮唯一标识 |
| `titleBarId` | 挂载到哪个标题栏（`@PclTitleBar.id`）；留空表示挂载到所有标题栏 |
| `position` | `START` / `CENTER` / `END` 三个分区 |
| `order` | 同一分区内的排序，越小越靠前 |
| `tooltip` | 无障碍描述 / 提示文本 |
| `enabled` / `plugin` | 是否启用 / 所属插件 ID |

**推荐**：继承便捷基类 `IconTitleBarButtonContribution`，只需提供图标和点击动作（尺寸、悬停反馈、点击热区由基类统一处理）：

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
    override val iconSvg: String = "<svg .../>"

    override fun onClick(scope: TitleBarButtonScope) {
        // scope.window.minimize() / toggleMaximize() / close()
        // scope.selectedPageId、scope.registries、scope.descriptor 均可使用
    }
}
```

基类可覆写项：`iconSvg`（必须提供）、`iconSize`（默认 13dp，点击热区为图标 + 15dp）、`tintColor`（默认白色）。

**完全自定义外观**时直接实现 `TitleBarButtonContribution`：

```kotlin
@PclTitleBarButton(
    id = "com.example:titlebar-button/custom",
    titleBarId = "pcl:titlebar/default",
    position = TitleBarButtonPosition.END,
    order = 20,
    plugin = "com.example:demo"
)
class CustomButton : TitleBarButtonContribution {
    override val iconSvg: String? = null

    @Composable
    override fun Content(scope: TitleBarButtonScope) {
        Text("自定义按钮", color = androidx.compose.ui.graphics.Color.White)
    }
}
```

要点：

- 默认标题栏在 `START` 区域渲染扩展按钮（应用标题右侧）、`CENTER` 区域渲染页面导航后的按钮、`END` 区域渲染窗口控制按钮左侧的按钮；`TitleBarButtonGroup` 已在渲染时完成 `key` 与 scope 注入，插件类构造函数保持无参即可。
- 自定义标题栏也可以调用 `TitleBarButtonGroup(scope, position)` 复用这套按钮渲染，通配按钮（`titleBarId = ""`）会自动出现在所有标题栏。
- 按钮状态（例如“是否正在下载”）应由插件自己用 Compose state 持有；点击后通过 `scope` 操作窗口。

> [!NOTE]
> 内置最小化按钮 `order = 0`、关闭按钮 `order = 10`；想排在它们之前/之间，把 `order` 设为负数或 `0..10` 即可。`tooltip` 在图标按钮基类里用作图标的 `contentDescription`。

### 6. 配置文件与加载顺序

`PluginBootstrap.load()` 按以下顺序查找配置：

1. 传入的 `configPath`；
2. 系统属性 `-Dpcl.plugins.config=<path>`；
3. 工作目录的 `plugins.json`；
4. 类路径资源 `plugins.json`；
5. 默认配置 `PluginLoadConfig.DEFAULT`。

`plugins.json` 只需写要覆盖的字段：

```json
{
  "scanClasspath": true,
  "scanPackages": ["org.pcl_je"],
  "pluginDirectories": ["plugins"],
  "explicitPlugins": ["com.example.demo.DemoPlugin"],
  "disabledPlugins": ["com.example:noisy"],
  "discoverContributions": true,
  "pluginDataDirectory": "plugin-data",
  "failOnError": false
}
```

> [!IMPORTANT]
> 相对路径基于**进程工作目录**解析，而不是仓库根目录或 jar 所在目录；`:desktopApp:run` 的工作目录通常是 `desktopApp/`。另外不要随意关闭 `scanClasspath`：内置页面、侧边栏、默认标题栏与窗口按钮都是 classpath 上的注解贡献点（`scanPackages` 默认 `org.pcl_je`）。

外部插件把 jar 放到 `pluginDirectories` 指定的目录（默认 `plugins`），加载器会在起始目录下**递归**查找所有 `.jar`（支持 `plugins/foo.jar` 与 `plugins/<插件名>/foo.jar` 两种布局），并用一个共享的 `URLClassLoader` 扫描 jar 内全部类与注解。`disabledPlugins` 或注解 `enabled = false` 的插件及其贡献点不会注册。

**外部 jar 插件的打包方式：**

1. 新建独立 Gradle（或 Kotlin）模块，依赖宿主提供的插件 API（`org.pcl_je.plugin.*` 与 `org.pcl_je.ui.plugin.host.*`），编译目标与宿主一致（JVM）；**不要把宿主 API / Compose 一起打进插件 jar**，这些类型由父加载器共享，重复打包会导致类型不一致。
2. 把带 `@PclPlugin` 的入口类和所有 `@PclPage` / `@PclSidebar` / `@PclTitleBar` / `@PclTitleBarButton` 类（含它们的依赖库）一起打进 jar；第三方依赖可以直接放进同一个 jar，也可以作为同目录下的独立 jar。
3. 启动应用（或测试中调用 `PluginLoader(config).load()`）后，加载器会扫描 jar 内所有类、按注解注册插件与贡献点并执行生命周期，过程与 classpath 内置插件完全一致，日志会输出 `[plugin] enabled ...`。
4. 退出时可调用 `loaded.close()`（`Main.kt` 已接入）：先 `shutdown()` 卸载插件，再关闭 `URLClassLoader` 释放 jar 文件句柄，避免 Windows 上插件 jar 被占用无法替换。

**类加载与隔离：** 采用父加载器优先（parent-first）：宿主已有的 API、Compose 等类型统一由宿主提供，保证插件贡献点能转换成宿主认识的接口；插件私有的类（及打包进 jar 的第三方库）由插件类加载器加载。所有外部 jar 共用一个加载器，因此插件 jar 之间可以互相依赖。插件在 jar 中声明、但 `plugin` 字段指向一个不存在或加载失败的插件时，该贡献点会被跳过并记录日志。

### 7. 生命周期与错误处理

`PluginManager.loadAll()` 按 `order` 升序执行 `onLoad(context)` → `onEnable()`；退出时 `shutdown()` 逆序调用 `onDisable()`。加载完成后注册表冻结，运行期只读。单个类失败默认记录日志并跳过（`failOnError = true` 时抛出）。

> [!WARNING]
> 运行期调用 `manager.disable(id)` 只会调用 `onDisable()` 并更新插件状态，**不会撤销该插件已注册的界面贡献点**（注册表已冻结）。想要禁用某个插件的界面，请在 `plugins.json` 的 `disabledPlugins` 中配置插件 ID（或注解 `enabled = false`）后重启。

## 文档

| 文档 | 内容 |
| --- | --- |
| [doc/README.md](doc/README.md) | 文档总引导与推荐阅读顺序 |
| [doc/plugin/README.md](doc/plugin/README.md) | 插件文档引导：目录结构、按任务快速检索、模块与包、设计约束与已知限制 |
| [doc/plugin/tutorial.md](doc/plugin/tutorial.md) | 插件教程：从零创建外部 jar 插件、四类贡献点、自定义标题栏、打包与排查 |
| [doc/plugin/annotation/README.md](doc/plugin/annotation/README.md) | 注解目录：速查与公共规则，每个注解一篇（`PclPlugin` / `PclPage` / `PclSidebar` / `PclTitleBar` / `PclTitleBarButton`） |
| [doc/plugin/components/README.md](doc/plugin/components/README.md) | 组件目录：接口与作用域、描述符、注册表、生命周期、配置、加载器、宿主 UI、内置 ID、异常与日志 |
| [doc/naming-conventions.md](doc/naming-conventions.md) | 命名规则：插件与贡献点 ID、包/类/文件、成员、资源、配置与数据目录 |
| [doc/contributing.md](doc/contributing.md) | 贡献指南：开发环境、架构约束、分支与提交、PR 检查清单、新增扩展点流程 |

## 贡献指南

> [!IMPORTANT]
> 提交 PR 前请先阅读 **[doc/contributing.md](doc/contributing.md)**，并确认 `./gradlew :shared:jvmTest` 全部通过。

- **分支**：`feat/<简短描述>`、`fix/<简短描述>`、`docs/<简短描述>`、`refactor/<简短描述>`、`test/<简短描述>`。
- **提交信息**：Conventional Commits，例如 `feat(plugin): 支持插件数据目录配置`、`fix(loader): 关闭外部 jar 类加载器释放文件句柄`、`docs: 新增插件教程与文档目录`。
- **架构约束**：插件核心 `org.pcl_je.plugin` 不依赖 UI；宿主 `PclApp` / `DefaultTitleBar` 只读注册表，不引用具体页面或内置插件，也不按页面 ID 写分支；新增内置内容优先用注解声明。
- **扩展点闭环**：新增扩展点按「接口 + 描述符 → 注册表 → 注解 → 加载器 → 宿主渲染 → 内置示例 → 测试与文档」推进，详见贡献指南第 6 节。
- **同步文档**：修改注解、配置字段、接口或用户可见行为时，同步更新 README 与 `doc/` 下对应文档；新行为在 `shared/src/jvmTest/` 中补充测试（fixture 放 `pcltest.fixture` 包）。

## 源码说明

- [`PclAnnotations.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/PclAnnotations.kt)：全部注解与 `TitleBarButtonPosition`。
- [`Contributions.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/Contributions.kt)：扩展接口、标题栏作用域与窗口控制抽象。
- [`PclRegistries.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/PclRegistries.kt)：四类贡献点注册表。
- [`PluginManager.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/PluginManager.kt)：插件生命周期。
- [`PluginLoader.kt`](shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginLoader.kt)：JVM 端注解扫描与注册。
- [`PluginConfigLoader.kt`](shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginConfigLoader.kt)：JSON 配置读取。
- [`PclApp.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/PclApp.kt)：与具体页面无关的主界面宿主。
- [`DefaultTitleBar.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/DefaultTitleBar.kt)：默认标题栏与按钮分区渲染。
- [`BuiltinPages.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinPages.kt) / [`BuiltinTitleBar.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinTitleBar.kt)：内置贡献点。
- [`Theme.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/theme/Theme.kt)：颜色常量与 `backgroundBrush`。
- [`SvgPainter.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/graphics/SvgPainter.kt)：把 SVG 字符串渲染为 Compose `Painter`。
- [`Button.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/Button.kt)：带可选图标、悬停与按压效果的自定义按钮。
- [`RippleBox.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/RippleBox.kt)：负责悬停/按压反馈和边框动画的基础容器。
- `ui/pages/`：各页面的 Composable，当前均为占位实现；现在只由内置插件引用。
