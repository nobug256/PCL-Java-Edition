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
- 页面栈导航：顶级页面用标题栏 Tab 切换，子页面（详情页）通过 `scope.push(...)` 打开并自带返回箭头；每个页面有独立的作用域与会话状态。
- 页面可指定自己的标题栏（如内置详情标题栏），默认标题栏/详情标题栏也可以被插件整体替换或复用。
- 运行期扫描 `plugins/` 目录下的外部 jar 插件，退出时关闭类加载器释放文件句柄。
- Minecraft 启动器：`getVersionList` 扫描 `versions/`（`<版本名>.json` + `<版本名>.jar` 才算可启动）、`launchMcFromJson` 按版本 JSON 启动（版本隔离、按版本收集 libraries / natives、资源索引 `assetIndex.id`、`inheritsFrom` 合并）。
- 版本设置：每个版本一份 `versions/<版本名>/settings.json`（内存、Java、窗口、`isolateGameDir` / `gameDir`、附加 JVM / 游戏参数），`loadVersionSettings` / `saveVersionSettings` / `updateVersionSettings` 读写。
- 自动选择 Java：按版本 JSON 的 `javaVersion.majorVersion` 在 `JAVA_HOME`、`jre/`、PATH 与常见 JDK 目录里挑匹配的 Java。
- 微软正版登录：设备码流程 → Xbox Live → XSTS → Minecraft 令牌 → 档案，另含离线账号（`offlineUuid`）。
- 统一日志：Apache Log4j，格式 `@$name [$class.$functionName:$line $logLevel](yyyy-mm-dd HH:MM:SS'MS) $message`（例如 `@SimplePlugin [Main.test:39 INFO](2026-12-26 13:52:05'214) TEST_LOG`）。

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
│  ├─ launcher/                             # 启动器文档：引导、版本与设置、启动入口、微软登录
│  ├─ ui/                                   # 通用 Compose UI 组件文档：引导 + 每个组件一篇
│  └─ plugin/                               # 插件文档：引导、教程、每个注解 / 组件一份文档
├─ shared/src/commonMain/kotlin/org/pcl_je/
│  ├─ launcherMc/Launcher.kt                # 启动器：launchMc / launchMcFromJson、getVersionList、版本设置、微软登录、Java 选择
│  ├─ plugin/                               # 插件核心（与 UI 解耦，纯 Kotlin）
│  │  ├─ PclAnnotations.kt                  # @PclPlugin / @PclPage / @PclSidebar / @PclTitleBar / @PclTitleBarButton
│  │  ├─ Contributions.kt                   # 贡献点接口、WindowController、TitleBarScope、TitleBarButtonScope
│  │  ├─ Descriptors.kt                     # 描述符数据类
│  │  ├─ Navigation.kt                      # PageRoute / PageSession / PageScope / PageNavigator / DefaultPageNavigator
│  │  ├─ PclRegistries.kt                   # 泛型贡献点注册表（冻结、冲突检测、排序）
│  │  ├─ Config.kt                          # 通用 JSON 配置读写（Config / ConfigNode）
│  │  ├─ Plugin.kt                          # Plugin 生命周期、PluginContext、日志
│  │  ├─ PluginManager.kt                   # 生命周期管理（加载 / 启用 / 禁用 / 卸载）
│  │  └─ PluginLoadConfig.kt                # 加载配置数据类
│  ├─ ui/
│  │  ├─ plugin/host/                       # UI 宿主（只依赖注册表）
│  │  │  ├─ PclApp.kt                       # 主界面布局：标题栏 + 侧边栏 + 页面栈 + overlay
│  │  │  ├─ DefaultTitleBar.kt              # 默认标题栏与按钮分区渲染
│  │  │  ├─ DetailTitleBar.kt               # 详情标题栏（返回箭头 + 标题 + 按钮组）
│  │  │  └─ IconTitleBarButtonContribution.kt  # 标题栏图标按钮便捷基类
│  │  ├─ plugin/builtin/                    # 内置插件：页面 / 侧边栏 / 标题栏 / 最小化关闭按钮
│  │  ├─ components/                        # 通用组件（Button、RippleBox 等）
│  │  ├─ graphics/                          # SVG 转 Painter
│  │  ├─ pages/                             # 各页面实现（占位）
│  │  └─ theme/                             # 颜色与背景渐变
├─ shared/src/jvmMain/kotlin/org/pcl_je/
│  ├─ Main.kt                               # 应用入口：PluginBootstrap.load() + Window + PclApp
│  └─ plugin/loader/
│     ├─ PluginConfigLoader.kt              # plugins.json / 系统属性读取配置
│     ├─ PluginLoader.kt                    # 类路径与插件目录扫描、实例化、注册
│     └─ PluginBootstrap.kt                 # 一行式入口
├─ shared/src/jvmTest/kotlin/               # 测试：插件系统、启动器版本扫描 / 设置 / 版本隔离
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

## 启动器（启动 Minecraft）

入口在 `shared/src/commonMain/kotlin/org/pcl_je/launcherMc/Launcher.kt`（包 `org.pcl_je.launcherMc`），完整说明见 **[doc/launcher/README.md](doc/launcher/README.md)**。最小示例：

```kotlin
import org.pcl_je.launcherMc.*

val gameRoot = File("C:/Users/me/AppData/Roaming/.minecraft")
val versionsDir = File(gameRoot, "versions")

// 1. 扫描可启动版本（versions/<名>/<名>.json + <名>.jar）
val version = getVersionList(versionsDir).firstOrNull() ?: return

// 2. 改版本设置（写到 versions/<名>/settings.json）
val settings = updateVersionSettings(versionsDir, version.id) {
    it.copy(minMemoryMb = 1024, maxMemoryMb = 6144, width = 1280, height = 720)
}

// 3. 微软正版登录（离线可省略，直接传 playerName）
val account = loginMicrosoft { code -> println(code.message) }

// 4. 启动（阻塞到游戏退出，返回退出码）
val exitCode = launchMcFromJson(
    versionsDir = versionsDir,
    libDir = File(gameRoot, "libraries"),
    jsonFile = version.jsonFile,
    account = account,
    settings = settings
)
```

| 文档 | 内容 |
| --- | --- |
| [doc/launcher/README.md](doc/launcher/README.md) | 启动器文档引导：按任务检索、启动流程、设计约束 |
| [doc/launcher/Versions.md](doc/launcher/Versions.md) | `getVersionList`、可启动判定、版本隔离、`VersionSettings` |
| [doc/launcher/Launcher.md](doc/launcher/Launcher.md) | `launchMc` / `launchMcFromJson`、Java 选择、版本 JSON 合并、常见问题 |
| [doc/launcher/MicrosoftAuth.md](doc/launcher/MicrosoftAuth.md) | 微软设备码登录、刷新令牌、XSTS 错误码、离线账号 |

> [!NOTE]
> `launchMc` / `launchMcFromJson` 和 `loginMicrosoft` 都是阻塞调用，界面里请放到后台线程或协程中执行。正版登录前需要把 `MICROSOFT_CLIENT_ID` 换成自己的 Azure 公共客户端 ID。

## 插件教程

> [!TIP]
> 完整的分步教程（含可直接复制的页面、侧边栏、标题栏、按钮、子页面导航代码，以及打包 jar 和排查清单）见 **[doc/plugin/tutorial.md](doc/plugin/tutorial.md)**；按注解查参数看 [注解目录](doc/plugin/annotation/README.md)，按接口 / 组件 / 加载器查细节看 [组件目录](doc/plugin/components/README.md)。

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
- 宿主界面只读注册表：页面注册后，`topLevel = true` 的页面会自动出现在**默认标题栏**的导航按钮中，无需改动任何宿主代码；子页面用 `topLevel = false` 声明，通过 `scope.push(...)` 打开。

> [!IMPORTANT]
> 注解标在**实现对应接口的类**上，而不是直接标在 `@Composable` 函数上。Compose 编译器会给 Composable 函数生成额外的合成参数，运行期反射无法稳定调用；用「无参构造的类 + 接口方法」才能被加载器可靠实例化。

### 2. 自定义 Page

实现 `PageContribution` 并为类加上 `@PclPage`：

| 注解参数 | 说明 |
| --- | --- |
| `id` | 页面唯一标识，侧边栏通过它关联页面 |
| `title` | 标题栏导航按钮 / 详情标题栏显示的文字；可被 `scope.setTitle(...)` 覆盖 |
| `order` | 导航排序，越小越靠前，默认 100 |
| `sidebarWidthDp` | 该页面侧边栏宽度（dp），0 表示不显示侧边栏 |
| `isDefault` | 没有顶级页面时的默认页；多个为 true 时取 `(order, id)` 最小者 |
| `titleBarId` | 这个页面使用哪条标题栏；空串表示默认标题栏，指向不存在的 ID 会警告并回退默认标题栏 |
| `topLevel` | 是否作为标题栏 Tab，默认 `true`；子页面设 `false`，只能通过 `push` 打开 |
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
    override fun Content(scope: PageScope) {
        var count by remember { mutableStateOf(0) }
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("Hello, plugin page", color = Color.White)
            Button(onClick = { count++ }) { Text("点击次数：$count") }
            Button(onClick = {
                scope.push("com.example:page/detail", mapOf("name" to "示例实例"))
            }) { Text("打开详情") }
        }
    }
}
```

要点：

- 页面内容是标准 Composable，可以使用 `remember`、`LaunchedEffect` 等，与普通页面写法完全一致。
- `iconSvg` 会传给默认标题栏的 `Button`，需要是合法的 SVG 字符串；图标渲染尺寸由标题栏统一控制。插件也可以直接在 `Content` 里调用 `scope.push(...)` / `scope.setTitle(...)` 控制导航与标题。
- 页面内部可通过 `scope.arg("key", "默认值")` 读取子页面参数、通过 `scope.session` 与同路由实例的侧边栏共享状态；页面不需要知道标题栏和侧边栏的存在。
- **子页面示例**（不出现在 Tab、自带返回箭头）：

```kotlin
@PclPage(
    id = "com.example:page/detail",
    title = "实例设置",
    topLevel = false,
    titleBarId = "pcl:titlebar/detail",
    sidebarWidthDp = 180,
    plugin = "com.example:demo"
)
class DetailPage : PageContribution {
    @Composable
    override fun Content(scope: PageScope) {
        val name = scope.arg("name", "默认实例")
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("正在编辑：$name", color = Color.White)
        }
    }
}
```

> [!NOTE]
> 切换页面或打开/关闭子页面时 `AnimatedContent` 会销毁离开页面的组合，页面内的 `remember` 状态不会跟随路由保留。需要同一路由实例内「页面 ↔ 侧边栏」共享的状态用 `scope.session`；需要跨路由保留的状态请提升到插件自己的状态对象（见 [插件教程](doc/plugin/tutorial.md) 的示例与 [Navigation 文档](doc/plugin/components/Navigation.md)）。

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
    override fun Content(scope: PageScope) {
        val count: Int = scope.session.get("count") ?: 0   // 与页面正文共享同一路由实例的状态
        Text("Demo 侧边栏内容（计数：$count）", color = Color.White)
    }
}
```

要点：

- 侧边栏显示的前提是页面的 `sidebarWidthDp > 0`；宽度由页面统一声明并带切换动画。
- 一个页面可以挂载多个侧边栏，按 `order` 从上到下排列、纵向均分剩余高度。
- 侧边栏与页面通过 `pageId` 弱关联，可以在不修改页面的情况下为已有页面挂载侧边栏（例如内置页面 `pcl:page/launch`）。
- 侧边栏内容收到的 `PageScope` 与页面正文是同一个实例（同一 `route.instanceId`），可通过 `scope.session` 共享状态；背景色和圆角由宿主提供，内容只需填充自己的 composable。
- `Content` 的 `scope` 里还有 `arg(...)` 读取路由参数、`setTitle(...)` 改标题、`push(...)` / `back()` 导航。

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
        // 在自定义标题栏里，用宿主提供的按钮组渲染扩展按钮（最小化/关闭是通配按钮，会自动出现）
        Box(Modifier.fillMaxSize()) {
            Text(scope.pageTitle.ifBlank { scope.appTitle }, color = Color.White,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 30.dp))
            TitleBarButtonGroup(scope, TitleBarButtonPosition.END)
        }
        // 想直接复用内置布局，就改为一行（二选一，不要同时写）：
        // DefaultTitleBar(scope)
    }
}
```

`TitleBarScope` 提供：

- `selectPage(pageId: String)`：切换到顶级页面（宿主校验页面是否存在，等价于 `navigator?.selectRoot`）；
- `pages(): List<PageDescriptor>`：所有 `topLevel = true` 的页面；
- `buttons(position: TitleBarButtonPosition)`：当前标题栏在该分区的按钮（含通配按钮）；
- `route: PageRoute?`、`pageTitle: String`、`appTitle: String`、`selectedPageId`、`titleBarId`；
- `navigator: PageNavigator?`：`push` / `back` / `selectRoot` / `canGoBack`；
- `canGoBack`、`back()`、`pushPage(pageId, args)`：快捷导航方法，自定义标题栏可据此显示返回箭头；
- `registries: PclRegistries`：全部注册表；
- `window: WindowController`：`minimize()` / `toggleMaximize()` / `close()` / `isMaximized`。

**标题栏如何选择**：有页面时，先看页面的 `titleBarId`——为空用默认标题栏，指定且存在用指定标题栏，指定但不存在则警告并回退默认标题栏；没有页面时用默认标题栏。默认标题栏是 `isDefault = true` 的标题栏里 `(order, id)` 最小者，没有 `isDefault` 时取全部标题栏中 `(order, id)` 最小者。把自定义标题栏的 `isDefault` 设为 `true` 并让 `order` 小于 `0` 即可替换内置标题栏；只给特定页面换标题栏时设 `isDefault = false`，在页面注解里写 `titleBarId`。子页面通常指定内置详情标题栏 `pcl:titlebar/detail`。

> [!WARNING]
> 按钮的可见规则是：按钮 `titleBarId` 等于当前标题栏 ID，**或者按钮 `titleBarId = ""`（通配）**。内置的最小化/关闭按钮就是通配按钮，所以自定义标题栏只要调用 `TitleBarButtonGroup(scope, END)` 就能拥有它们，不需要重新声明窗口按钮；不调用按钮组则任何按钮都不会显示。
>
> 宿主只渲染「当前页面解析出的那一条」标题栏；切到子页面时标题栏随页面切换，不会同时存在两个标题栏。

### 5. 子页面导航与详情标题栏

除了用标题栏 Tab 切换顶级页面，页面还可以形成**页面栈**。做法分三步：

1. 声明一个 `topLevel = false` 的页面，并给它指定标题栏（通常用内置详情标题栏 `pcl:titlebar/detail`，自带返回箭头与页面标题）：

```kotlin
@PclPage(
    id = "com.example:page/detail",
    title = "实例设置",
    topLevel = false,
    titleBarId = "pcl:titlebar/detail",
    sidebarWidthDp = 180,
    plugin = "com.example:demo"
)
class DetailPage : PageContribution {
    @Composable
    override fun Content(scope: PageScope) {
        val name = scope.arg("name", "默认实例")
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("正在编辑：$name", color = Color.White)
        }
    }
}
```

2. 从任意页面或标题栏按钮打开它，参数通过 `args` 传入：

```kotlin
scope.push(
    pageId = "com.example:page/detail",
    args = mapOf("name" to "BMTNII")
)
```

3. 返回用 `scope.back()`（在根页面什么也不做）；标题栏/按钮里用 `scope.canGoBack` 判断是否显示返回控件：

```kotlin
if (scope.canGoBack) scope.back()
```

`PageScope` 常用成员：

| 成员 | 作用 |
| --- | --- |
| `route` | 当前路由 `PageRoute(pageId, args, instanceId)` |
| `arg(key, default)` | 读取 `push` 传入的参数 |
| `session` | 当前路由实例的 `PageSession`，页面与侧边栏共享（`scope.session["count"] = 1`） |
| `setTitle(title)` | 运行时覆盖标题；传 `null` 恢复页面静态标题 |
| `push(pageId, args = emptyMap())` | 打开子页面，可以连续 push 形成栈；页面不存在返回 `false` |
| `back()` | 返回上一页；在根页面返回 `false` |
| `canGoBack` | 当前是否可返回（栈长度 > 1） |
| `selectRoot(pageId)` | 切到顶级页面并清空页面栈 |
| `navigator` | 底层 `PageNavigator` |

> [!IMPORTANT]
> 每次 `push` 都会得到一个独立的 `route.instanceId` 与 `PageSession`，所以同一个页面同时打开两份实例时状态互不干扰；`selectRoot` 会替换整条页面栈并释放旧实例的会话。**副作用**：切走再切回顶级页面，页面会用新的实例重建，若需要跨路由保留状态请放在插件自己的状态对象里。

> [!TIP]
> 子页面不会出现在默认标题栏的 Tab 里（Tab 只列 `topLevel = true` 的页面），也不能用 `selectPage` 直接切换过去。子页面也可以有自己的侧边栏，挂载方式与顶级页面完全相同（`@PclSidebar(pageId = "com.example:page/detail")`）。`PageScope`、`PageSession`、`PageNavigator` 的完整说明与示例见 [Navigation 文档](doc/plugin/components/Navigation.md)。

### 6. 自定义 TitleBar Button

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
    titleBarId = "",                       // 空 = 任何标题栏都显示；想只挂某一条标题栏就填其 ID
    position = TitleBarButtonPosition.START,
    order = 10,
    tooltip = "刷新",
    plugin = "com.example:demo"
)
class RefreshButton : IconTitleBarButtonContribution() {
    override val iconSvg: String = "<svg xmlns=\\"http://www.w3.org/2000/svg\\" viewBox=\\"0 0 24 24\\"><path fill=\\"#FFFFFF\\" d=\\"M4 4h16v16H4z\\"/></svg>"

    override fun onClick(scope: TitleBarButtonScope) {
        // scope.window.minimize() / toggleMaximize() / close()
        // scope.navigator?.push("com.example:page/detail", mapOf("name" to "BMTNII"))
        // scope.selectedPageId、scope.route、scope.registries、scope.descriptor 均可使用
    }
}
```

基类可覆写项：`iconSvg`（从注解描述符或自身覆盖提供）、`iconSize`（默认 13dp，点击热区为图标 + 15dp）、`tintColor`（默认白色）。

**完全自定义外观**时直接实现 `TitleBarButtonContribution`：

```kotlin
@PclTitleBarButton(
    id = "com.example:titlebar-button/custom",
    titleBarId = "",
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
- 按钮状态（例如“是否正在下载”）应由插件自己用 Compose state 持有；点击后通过 `scope` 操作窗口或导航（`scope.navigator?.push(...)` / `scope.navigator?.back()`）。
- `TitleBarButtonScope` 提供：`window`、`navigator`、`route`、`descriptor`、`selectedPageId`、`titleBarId`、`registries`。它与 `TitleBarScope` 一样在脱离 `PclApp` 时 `navigator` / `route` 可能为 `null`，记得用安全调用。

> [!NOTE]
> 内置最小化按钮 `order = 0`、关闭按钮 `order = 10`；想排在它们之前/之间，把 `order` 设为负数或 `0..10` 即可。`tooltip` 在图标按钮基类里用作图标的 `contentDescription`。

### 7. 配置文件与加载顺序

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
3. 启动应用（或测试中调用 `PluginLoader(config).load()`）后，加载器会扫描 jar 内所有类、按注解注册插件与贡献点并执行生命周期，过程与 classpath 内置插件完全一致，日志会输出 `@Core [PluginManager.load:59 INFO](2026-12-26 13:52:05'214) enabled ...`。
4. 退出时可调用 `loaded.close()`（`Main.kt` 已接入）：先 `shutdown()` 卸载插件，再关闭 `URLClassLoader` 释放 jar 文件句柄，避免 Windows 上插件 jar 被占用无法替换。

**类加载与隔离：** 采用父加载器优先（parent-first）：宿主已有的 API、Compose 等类型统一由宿主提供，保证插件贡献点能转换成宿主认识的接口；插件私有的类（及打包进 jar 的第三方库）由插件类加载器加载。所有外部 jar 共用一个加载器，因此插件 jar 之间可以互相依赖。插件在 jar 中声明、但 `plugin` 字段指向一个不存在或加载失败的插件时，该贡献点会被跳过并记录日志。

### 8. 生命周期与错误处理

`PluginManager.loadAll()` 按 `order` 升序执行 `onLoad(context)` → `onEnable()`；退出时 `shutdown()` 逆序调用 `onDisable()`。加载完成后注册表冻结，运行期只读。单个类失败默认记录日志并跳过（`failOnError = true` 时抛出）。

> [!WARNING]
> 运行期调用 `manager.disable(id)` 只会调用 `onDisable()` 并更新插件状态，**不会撤销该插件已注册的界面贡献点**（注册表已冻结）。想要禁用某个插件的界面，请在 `plugins.json` 的 `disabledPlugins` 中配置插件 ID（或注解 `enabled = false`）后重启。

### 9. 日志（Apache Log4j）

项目统一使用 **Apache Log4j**（`log4j-api` / `log4j-core`，依赖见 `shared/build.gradle.kts`）输出日志；`PluginLogger` 已标记 `@Deprecated`，新代码与插件一律用 `LogManager.getLogger(...)`，不要用 `println`。

统一格式：

```text
@$name [$class.$functionName:$line $logLevel](yyyy-mm-dd HH:MM:SS'MS) $message
```

```text
@SimplePlugin [Main.test:39 INFO](2026-12-26 13:52:05'214) TEST_LOG
@Core [Main.test:90 INFO](2026-12-26 13:52:06'364) TEST_LOG
```

- `$name`：插件日志写插件显示名（如 `SimplePlugin`），宿主 / 核心模块统一写 `Core`；
- `$class` / `$functionName` / `$line`：输出日志的类名、函数名与源码行号；`$logLevel`：`TRACE` / `DEBUG` / `INFO` / `WARN` / `ERROR` / `FATAL`；
- Log4j 2 的 PatternLayout 可写作 `@%c [%C{1}.%M:%L %p](%d{yyyy-MM-dd HH:mm:ss}''%d{SSS}) %m%n`。

```kotlin
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("SimplePlugin")
logger.info("TEST_LOG")
```

完整规范、来源对照与排查方法见 [doc/plugin/components/Log4jAndErrors.md](doc/plugin/components/Log4jAndErrors.md)。

## 文档

| 文档 | 内容 |
| --- | --- |
| [doc/README.md](doc/README.md) | 文档总引导与推荐阅读顺序 |
| [doc/plugin/README.md](doc/plugin/README.md) | 插件文档引导：目录结构、按任务快速检索、模块与包、设计约束与已知限制 |
| [doc/plugin/tutorial.md](doc/plugin/tutorial.md) | 插件教程：从零创建外部 jar 插件、四类贡献点、子页面与详情标题栏、自定义标题栏、打包与排查 |
| [doc/plugin/annotation/README.md](doc/plugin/annotation/README.md) | 注解目录：速查与公共规则，每个注解一篇（`PclPlugin` / `PclPage` / `PclSidebar` / `PclTitleBar` / `PclTitleBarButton`），均带示例与常见问题 |
| [doc/plugin/components/README.md](doc/plugin/components/README.md) | 组件目录：接口与作用域、描述符、导航（`PageScope` / `PageSession` / `PageNavigator`）、注册表、生命周期、配置、加载器、宿主 UI（含 `DetailTitleBar`）、内置 ID、异常与 Log4j 日志，每个接口配示例 |
| [doc/plugin/components/Config.md](doc/plugin/components/Config.md) | 通用 JSON 配置：`Config`、`ConfigNode`、`json()` / `toJson()`、嵌套读写、类型转换、持久化与 Log4j 日志 |
| [doc/ui/README.md](doc/ui/README.md) | UI 组件文档引导：全部通用 Compose 组件（按钮、水波纹、滚动、输入、选择器、弹窗等）的职责速查、参数、行为与示例 |
| [doc/launcher/README.md](doc/launcher/README.md) | 启动器文档引导：版本扫描（`getVersionList`）、版本隔离、版本设置（`settings.json`）、启动入口（`launchMc` / `launchMcFromJson`）、Java 自动选择、微软账号登录 |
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
- [`Contributions.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/Contributions.kt)：扩展接口、标题栏/按钮作用域与窗口控制抽象。
- [`Navigation.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/Navigation.kt)：页面路由、会话、页面作用域与页面栈导航器。
- [`PclRegistries.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/PclRegistries.kt)：四类贡献点注册表。
- [`PluginManager.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/PluginManager.kt)：插件生命周期。
- [`PluginLoader.kt`](shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginLoader.kt)：JVM 端注解扫描与注册。
- [`PluginConfigLoader.kt`](shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginConfigLoader.kt)：JSON 配置读取。
- [`Config.kt`](shared/src/commonMain/kotlin/org/pcl_je/plugin/Config.kt)：通用 JSON 配置文件读写（`Config`、`ConfigNode`、`json()` / `toJson()`）。
- [`Launcher.kt`](shared/src/commonMain/kotlin/org/pcl_je/launcherMc/Launcher.kt)：Minecraft 启动（`launchMc`、`launchMcFromJson`）、版本扫描与版本设置（`getVersionList`、`VersionSettings`）、微软登录（`loginMicrosoft`）、Java 选择（`resolveJavaExecutable`）。
- [`PclApp.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/PclApp.kt)：与具体页面无关的主界面宿主。
- [`DefaultTitleBar.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/DefaultTitleBar.kt)：默认标题栏与按钮分区渲染。
- [`DetailTitleBar.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/DetailTitleBar.kt)：详情标题栏（返回箭头 + 标题 + 按钮组）。
- [`BuiltinPages.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinPages.kt) / [`BuiltinTitleBar.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinTitleBar.kt)：内置贡献点。
- [`Theme.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/theme/Theme.kt)：颜色常量与 `backgroundBrush`。
- [`SvgPainter.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/graphics/SvgPainter.kt)：把 SVG 字符串渲染为 Compose `Painter`。
- [`PclControlTokens.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclControlTokens.kt)：控件配色与形状 token（`PclControlPalette`、模块内 `PclControlShape`）。详见 [PclControlTokens 文档](doc/ui/components/PclControlTokens.md)。
- [`Button.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/Button.kt)：带可选 SVG 图标、文字悬停变色与边框动画的自定义按钮。参数与示例见 [Button 文档](doc/ui/components/Button.md)。
- [`RippleBox.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/RippleBox.kt)：负责悬停/按压反馈和边框动画的基础容器。详见 [RippleBox 文档](doc/ui/components/RippleBox.md)。
- [`RippleListItem.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/RippleListItem.kt) / [`SimpleListItem.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/SimpleListItem.kt)：双行列表项（图标 + 标题 + 副标题）与带选中指示条动画的简洁列表项。详见 [RippleListItem 文档](doc/ui/components/RippleListItem.md) / [SimpleListItem 文档](doc/ui/components/SimpleListItem.md)。
- [`CollapsibleRippleBox.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/CollapsibleRippleBox.kt)：可折叠的 `RippleBox`，支持自定义标题、左右箭头位置、箭头旋转与内容展开动画。参数与示例见 [CollapsibleRippleBox 文档](doc/ui/components/CollapsibleRippleBox.md)。
- [`ScrollBox.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/ScrollBox.kt)：带自定义滚动条的垂直滚动容器，支持悬停/按压颜色反馈、自动渐显/渐隐与状态重置。参数与示例见 [ScrollBox 文档](doc/ui/components/ScrollBox.md)。
- [`PclTextField.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclTextField.kt)、[`PclCheckBox.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclCheckBox.kt)、[`PclSwitch.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclSwitch.kt)、[`PclRadioButton.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclRadioButton.kt)、[`PclSlider.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclSlider.kt)、[`PclProgressBar.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclProgressBar.kt)：输入框、复选/开关、单选按钮组、滑块与进度条。各组件文档见 [UI 组件文档索引](doc/ui/README.md)。
- [`PclDropdown.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclDropdown.kt)、[`PclPickerField.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclPickerField.kt)、[`PclDialog.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclDialog.kt)、[`PclDatePicker.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclDatePicker.kt)、[`PclTimePicker.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/PclTimePicker.kt)：下拉选择框、选择器触发器（internal）、弹窗、日历式日期选择器与时间选择器。各组件文档见 [UI 组件文档索引](doc/ui/README.md)。
- `ui/pages/`：各页面的 Composable，当前均为占位实现；现在只由内置插件引用。
