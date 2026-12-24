# 插件教程：从零写一个外部 jar 插件

本教程带你从零实现一个可加载的插件 **Demo 插件**，它包含：

- 一个自定义页面（带计数按钮与图标）；
- 一个挂载在页面上的侧边栏；
- 一个加到默认标题栏上的图标按钮；
- 一个可选的自定义标题栏（替换默认标题栏）；
- 最终打包成 jar，放到 `plugins/` 目录由运行期自动发现。

> [!TIP]
> 不想先看长教程？仓库根目录 [README](../../README.md) 的「插件教程」一节有一分钟版本；需要查某个参数的含义时直接查 [注解目录](annotation/README.md) 与 [组件目录](components/README.md)。

## 0. 它是怎么工作的

```text
你的插件 jar
  ├─ @PclPlugin 类 ──────────────► PluginManager（生命周期 onLoad / onEnable / onDisable）
  ├─ @PclPage 类      ─┐
  ├─ @PclSidebar 类    ├─ 加载器扫描注解 ─► PclRegistries（四张注册表，加载后冻结）
  ├─ @PclTitleBar 类   │                         │
  └─ @PclTitleBarButton┘                         ▼
                                    PclApp / DefaultTitleBar（只读注册表渲染）
```

关键点：

- 每个扩展点都是「**一个类 + 一个运行期注解 + 实现一个接口**」，类必须有**无参构造**；
- 加载器在启动时扫描类路径和 `plugins/` 下的 jar，注册所有带注解的类，然后执行插件生命周期，最后冻结注册表；
- 宿主界面**不认识**你的页面或按钮，只从注册表读取贡献点——所以你不需要修改任何宿主代码。

## 1. 创建插件模块

推荐把插件做成仓库里的独立 Gradle 模块（目录 `demoPlugin/`），与宿主共用版本目录，打包也方便。

### 1.1 注册模块

在仓库根目录的 [`settings.gradle.kts`](../../settings.gradle.kts) 末尾增加：

```kotlin
include(":demoPlugin")
```

### 1.2 模块构建脚本

新建 `demoPlugin/build.gradle.kts`：

```kotlin
plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeCompiler)   // Content() 是 @Composable，必须启用 Compose 编译器插件
}

dependencies {
    // 只编译期依赖宿主 API 与 Compose：不打进插件 jar，运行时由宿主提供
    compileOnly(project(":shared"))
    compileOnly(libs.compose.runtime)
    compileOnly(libs.compose.foundation)
    compileOnly(libs.compose.material3)
    compileOnly(libs.compose.ui)
}

tasks.jar {
    archiveFileName.set("demo-plugin.jar")
}
```

> [!IMPORTANT]
> **不要**把宿主 API（`org.pcl_je.*`）和 Compose 打进插件 jar。外部 jar 由父加载器优先的类加载器加载，宿主已有这些类；重复打包会造成包体积膨胀，并可能让同名类来自不同 classpath 导致类型不一致。`compileOnly` 只用于编译，不会进入 jar。
>
> 如果是仓库外的独立项目：把 `compileOnly(project(":shared"))` 换成 `compileOnly(files("libs/pcl-je-jvm.jar"))`（先运行 `./gradlew :shared:jvmJar`，从 `shared/build/libs/` 复制 jvm jar），并保持 Kotlin 与 Compose 编译器插件版本与宿主一致（见 `gradle/libs.versions.toml`）。Compose 依赖同样使用 `compileOnly`。

### 1.3 源码目录

```text
demoPlugin/
├─ build.gradle.kts
└─ src/main/kotlin/com/example/demo/
   ├─ DemoPlugin.kt       # @PclPlugin 入口
   ├─ MainPage.kt         # @PclPage 页面
   ├─ MainSidebar.kt      # @PclSidebar 侧边栏（以及可选的共享状态）
   ├─ DefaultTitleBarButtons.kt  # 挂在默认标题栏上的按钮
   └─ DemoTitleBar.kt     # 可选：完全自定义标题栏
```

命名规则（`com.example:demo` 插件、`com.example:page/main` 贡献点）见 [命名规则](../naming-conventions.md)。

## 2. 插件入口类

`demoPlugin/src/main/kotlin/com/example/demo/DemoPlugin.kt`：

```kotlin
package com.example.demo

import org.pcl_je.plugin.PclPlugin
import org.pcl_je.plugin.Plugin
import org.pcl_je.plugin.PluginContext

@PclPlugin(
    id = "com.example:demo",
    name = "示例插件",
    version = "1.0.0",
    description = "PCL Java Edition 插件教程示例",
    order = 100
)
class DemoPlugin : Plugin {
    private lateinit var context: PluginContext

    override fun onLoad(context: PluginContext) {
        this.context = context
        // 插件专属数据目录，已按插件 ID 生成；不要自己拼接路径
        context.logger.info("loaded, dataDirectory=${context.dataDirectory}")
    }

    override fun onEnable() {
        context.logger.info("enabled")
    }

    override fun onDisable() {
        context.logger.info("disabled")
    }
}
```

要点：

- 必须实现 `org.pcl_je.plugin.Plugin`，并有**无参构造**（Kotlin 默认构造即可）。
- `order` 影响生命周期顺序：越小越早 `onLoad` / `onEnable`，退出时越晚 `onDisable`（降序卸载）；同 `order` 按插件 ID 排序。
- `onLoad` 里可以读取 `context.dataDirectory`（用于保存配置/缓存）和 `context.logger`；也可以在这里通过 `context.registries` **手动**注册贡献点——这是唯一的手动注册窗口，因为加载器随后会冻结注册表。
- 生命周期回调抛异常时：`failOnError = false`（默认）记录日志并把插件标记为 `FAILED`；`failOnError = true` 会中断启动。
- 注解贡献点（下一页开始）由加载器在你写的类上自动发现，**不需要**在 `DemoPlugin` 里手动注册。

## 3. 自定义页面

`demoPlugin/src/main/kotlin/com/example/demo/MainPage.kt`：

```kotlin
package com.example.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.pcl_je.plugin.PageContribution
import org.pcl_je.plugin.PclPage

@PclPage(
    id = "com.example:page/main",
    title = "Demo",
    order = 10,          // 内置页面 order 为 0..3，这里排在内置页面之后
    sidebarWidthDp = 200, // > 0 才会显示侧边栏；纯内容页填 0
    plugin = "com.example:demo"
)
class MainPageContribution : PageContribution {
    // 标题栏导航按钮图标（合法 SVG 字符串）；null 表示纯文字
    override val iconSvg: String = """
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
          <path fill="#FFFFFF" d="M12 2l2.9 6.26L22 9.27l-5 4.87L18.18 22 12 18.56 5.82 22 7 14.14 2 9.27l7.1-1.01z"/>
        </svg>
    """.trimIndent()

    @Composable
    override fun Content() {
        var count by remember { mutableStateOf(0) }

        Column(modifier = Modifier.padding(24.dp)) {
            Text("这是来自外部 jar 插件的页面", color = Color.White)
            Text("计数器：$count", color = Color.White)
            Button(onClick = { count++ }) {
                Text("点击 +1")
            }
        }
    }
}
```

这是最普通不过的 Composable：`remember`、`LaunchedEffect`、任何 Compose 组件都可以用。

> [!NOTE]
> 页面 ID 一经发布不要修改（侧边栏通过 `pageId` 关联它）。`panel(title)` 显示在默认标题栏的导航按钮中；本页只要被加载器注册，就会自动出现在导航里，**无需改宿主代码**。`title` 是导航上的文字，`iconSvg` 会渲染成 18dp 的图标。
>
> 切换页面时 `AnimatedContent` 会销毁离开页面的组合，页面内的 `remember` 状态不会自动保留。需要跨页面保留状态时，把它提升到插件自己的状态对象（见下一节的 `DemoState` 示例）。

## 4. 自定义侧边栏

侧边栏通过 `pageId` 弱关联到页面，同一页面可以挂多个（按 `order` 排序，纵向等分）。

`demoPlugin/src/main/kotlin/com/example/demo/MainSidebar.kt`：

```kotlin
package com.example.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.pcl_je.plugin.PclSidebar
import org.pcl_je.plugin.SidebarContribution

@PclSidebar(
    id = "com.example:sidebar/main",
    pageId = "com.example:page/main",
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

规则与提示：

- 只有页面 `sidebarWidthDp > 0` 时，侧边栏区域才有宽度；宽度变化由宿主做动画；
- 侧边栏的背景（`boxColor`）和位置由宿主统一提供，内容只需填充自己的 Composable；
- 想给内置页面加侧边栏？把 `pageId` 换成 `pcl:page/launch` 等内置 ID 即可（`plugin` 仍然填你自己的插件 ID）；
- 可以给已有页面（包括内置页面）挂侧边栏，无需修改页面实现。

**页面与侧边栏共享状态**：Contributions 类的实例由加载器创建，页面和侧边栏各自是独立类，`remember` 不共享。可以在插件里放一个持有 Compose state 的单例对象，两边的 Composable 都读取它即可：

```kotlin
package com.example.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 插件级状态：Compose 可观察的 Snapshot State，生命周期与进程一致。 */
object DemoState {
    var count by mutableStateOf(0)
}
```

页面里改为 `var count = DemoState.count`（读取）与 `DemoState.count++`（修改），侧边栏同样读写 `DemoState.count` 即可联动。注意：这是进程级单例状态，不要在 `onDisable` 之外假设它会被重置。

## 5. 给默认标题栏按钮加扩展

默认标题栏有三个按钮分区：`START`（应用标题右侧）、`CENTER`（页面导航后面）、`END`（最小化/关闭按钮左侧，按 `order` 排列）。内置窗口按钮的 `titleBarId` 是 `pcl:titlebar/default`。

### 5.1 图标按钮（推荐写法）

`demoPlugin/src/main/kotlin/com/example/demo/DefaultTitleBarButtons.kt`：

```kotlin
package com.example.demo

import org.pcl_je.plugin.PclTitleBarButton
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarButtonScope
import org.pcl_je.ui.plugin.host.IconTitleBarButtonContribution

@PclTitleBarButton(
    id = "com.example:titlebar-button/maximize",
    titleBarId = "pcl:titlebar/default",   // 留空 "" 表示挂载到所有标题栏（通配）
    position = TitleBarButtonPosition.END,
    order = -10,                           // 内置最小化 order=0，关闭 order=10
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

继承 `IconTitleBarButtonContribution` 即可获得统一的点击热区与悬停反馈，只需提供：

- `iconSvg: String`（必须提供合法的 SVG 字符串）；
- `onClick(scope: TitleBarButtonScope)`（窗口控制、读取 `scope.selectedPageId` / `scope.registries` 等）；
- 可选覆写 `iconSize`（默认 13dp）与 `tintColor`（默认白色）。

### 5.2 完全自定义外观

不继承基类，直接实现 `TitleBarButtonContribution`：

```kotlin
package com.example.demo

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.pcl_je.plugin.PclTitleBarButton
import org.pcl_je.plugin.TitleBarButtonContribution
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarButtonScope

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

按钮分区、排序与作用域：

- 同一分区按 `order` 升序渲染；`START` 在标题文字后，`CENTER` 在默认页面导航后，`END` 在窗口控制按钮区（最小化 order=0、关闭 order=10）；
- `titleBarId` 必须匹配当前渲染的标题栏 ID；留空 `""` 时是**通配按钮**，会出现在所有标题栏中；
- `scope.window` 提供 `minimize()` / `toggleMaximize()` / `close()` 与 `isMaximized`；`scope.descriptor` 是当前按钮描述符；
- 按钮状态（例如下载进度）放在插件自己的 Compose state 中，不要试图改注册表（加载后已冻结）。

## 6. 替换整个标题栏（可选）

宿主当前只使用 `registries.defaultTitleBar()`：在所有 `isDefault = true` 的标题栏中取 `(order, id)` 最小者。内置默认标题栏的 `order = 0`，所以自己的默认标题栏写 `order = -1` 即可替换。

`demoPlugin/src/main/kotlin/com/example/demo/DemoTitleBar.kt`：

```kotlin
package com.example.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.pcl_je.plugin.PclTitleBar
import org.pcl_je.plugin.PclTitleBarButton
import org.pcl_je.plugin.TitleBarButtonPosition
import org.pcl_je.plugin.TitleBarButtonScope
import org.pcl_je.plugin.TitleBarContribution
import org.pcl_je.plugin.TitleBarScope
import org.pcl_je.ui.plugin.host.IconTitleBarButtonContribution
import org.pcl_je.ui.plugin.host.TitleBarButtonGroup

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
            Text(
                text = scope.appTitle,
                color = Color.White,
                modifier = Modifier.padding(start = 30.dp, end = 8.dp)
            )
            TitleBarButtonGroup(scope, TitleBarButtonPosition.START)

            // 自己渲染页面导航；scope.selectPage 会校验页面是否存在
            scope.pages().forEach { page ->
                TextButton(onClick = { scope.selectPage(page.id) }) {
                    Text(
                        text = page.title,
                        color = if (page.id == scope.selectedPageId) Color.White else Color(0xFFB8C7E8)
                    )
                }
            }
            TitleBarButtonGroup(scope, TitleBarButtonPosition.CENTER)

            Spacer(Modifier.weight(1f))
            TitleBarButtonGroup(scope, TitleBarButtonPosition.END)
        }
    }
}
```

> [!WARNING]
> **替换默认标题栏会同时失去内置窗口按钮。** 按钮只渲染 `titleBarId` 等于当前标题栏 ID 的贡献点；内置的最小化/关闭按钮绑定在 `pcl:titlebar/default` 下，新标题栏必须自己声明窗口按钮（或使用 `titleBarId = ""` 的通配按钮），否则用户无法最小化/关闭窗口。

因此还需要为 `com.example:titlebar/main` 声明窗口按钮（同样放在 `DemoTitleBar.kt` 或单独文件）：

```kotlin
@PclTitleBarButton(
    id = "com.example:titlebar-button/minimize",
    titleBarId = "com.example:titlebar/main",
    position = TitleBarButtonPosition.END,
    order = 0,
    tooltip = "最小化",
    plugin = "com.example:demo"
)
class DemoMinimizeButton : IconTitleBarButtonContribution() {
    override val iconSvg: String get() =
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16"><path d="M3 12h10" stroke="#FFFFFF" stroke-width="1.5" stroke-linecap="round"/></svg>"""

    override fun onClick(scope: TitleBarButtonScope) = scope.window.minimize()
}

@PclTitleBarButton(
    id = "com.example:titlebar-button/close",
    titleBarId = "com.example:titlebar/main",
    position = TitleBarButtonPosition.END,
    order = 10,
    tooltip = "关闭",
    plugin = "com.example:demo"
)
class DemoCloseButton : IconTitleBarButtonContribution() {
    override val iconSvg: String get() =
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16"><path d="M4 4l8 8M12 4l-8 8" stroke="#FFFFFF" stroke-width="1.5" stroke-linecap="round"/></svg>"""

    override fun onClick(scope: TitleBarButtonScope) = scope.window.close()
}
```

`TitleBarScope` 提供的成员：`titleBarId`、`selectedPageId`、`appTitle`、`window`、`registries`、`selectPage(pageId)`、`pages()`、`buttons(position)`。标题栏区域由宿主包在拖拽区（`WindowDraggableArea`）内，自己不需要处理窗口拖动。

## 7. 配置与运行

### 7.1 放置配置

`PluginBootstrap.load()` 按以下顺序找配置：显式传入路径 → 系统属性 `pcl.plugins.config` → 工作目录的 `plugins.json` → classpath 资源 `plugins.json` → 默认配置。开发时最简单的是在工作目录放一个 `plugins.json`：

```json
{
  "pluginDirectories": ["plugins"],
  "disabledPlugins": ["com.example:noisy"],
  "failOnError": false
}
```

> [!IMPORTANT]
> 通过 `:desktopApp:run` 启动时，进程工作目录是 `desktopApp/`（可用 `System.getProperty("user.dir")` 确认），因此默认读取的是 `desktopApp/plugins.json`，扫描的是 `desktopApp/plugins/`。`PluginLoadConfig` 里的相对路径都相对**进程工作目录**，不是仓库根目录，也不是 jar 所在目录。
>
> 不要随意关闭 `scanClasspath`：内置页面、内置侧边栏、默认标题栏和窗口按钮都是 classpath 上的注解贡献点（`scanPackages` 默认 `org.pcl_je`）。关掉它需要你提供完整的页面与标题栏，否则界面会只剩空壳。

### 7.2 先把模块编译成 jar

在仓库根目录执行：

```powershell
.\gradlew.bat :demoPlugin:jar
```

产物为 `demoPlugin/build/libs/demo-plugin.jar`（只包含你自己模块的类）。把它复制到工作目录的插件目录：

```powershell
New-Item -ItemType Directory -Force desktopApp\plugins | Out-Null
Copy-Item demoPlugin\build\libs\demo-plugin.jar desktopApp\plugins\demo-plugin.jar
```

如果你的程序入口不是从 `desktopApp` 启动，把 jar 放到你实际工作目录的 `plugins/`，或者在 `plugins.json` 中把 `pluginDirectories` 写成绝对路径。

### 7.3 启动

```powershell
.\gradlew.bat :desktopApp:run
```

预期结果：

- 日志出现 `[plugin] loaded N plugins, pages=5 sidebars=5 titlebars=2 titlebarButtons=6` 类似统计（数字取决于你启用的贡献点），以及 `[plugin] enabled com.example:demo (示例插件 1.0.0) <- com.example.demo.DemoPlugin`；
- 标题栏出现 "Demo" 导航按钮，点击后页面显示计数器，左侧是 200dp 宽的 Demo 侧边栏；
- 默认标题栏的 END 区多出方形图标按钮（最大化/还原）和 START 区的「最大化」文字按钮。

> [!NOTE]
> 加载器会递归扫描 `pluginDirectories` 下的**所有** `.jar`（支持 `plugins/foo.jar` 与 `plugins/<插件名>/foo.jar`）。多个 jar 共用一个 `URLClassLoader`，所以插件的第三方依赖可以放在同目录的独立 jar 里，也可以直接打进插件 jar（但不要包含宿主 API 与 Compose）。**同一插件不要同时放多个版本 jar**，否则会出现类重复或插件 ID 冲突（重复注册的插件会被跳过并记日志）。

## 8. 常见问题排查

| 现象 | 可能原因 | 处理 |
| --- | --- | --- |
| 日志没有 `enabled com.example:demo` | 入口类没实现 `Plugin`、缺少无参构造、`@PclPlugin(enabled = false)`、在 `disabledPlugins` 中；jar 不在工作目录的 `plugins/` 下 | 看 `[plugin-loader]` 日志；确认 jar 路径与工作目录 |
| `@PclPlugin class ... must implement org.pcl_je.plugin.Plugin` | 入口类只加了注解没有实现接口 | 加上 `: Plugin` |
| 贡献点被跳过并提示 owning plugin is not loaded | 注解里的 `plugin` 与 `@PclPlugin.id` 不一致，或插件本身加载失败 | 让 `plugin` 完全等于插件 ID（如 `com.example:demo`） |
| 页面出现但侧边栏不显示 | `sidebarWidthDp = 0`、`pageId` 写错、侧边栏 `plugin` 填错 | 核对 `pageId` 与页面 ID、宽度是否大于 0 |
| 标题栏按钮不出现 | `titleBarId` 与当前标题栏 ID 不匹配、`position`/`order` 写错 | 默认标题栏填 `pcl:titlebar/default`，或留空通配 |
| `Duplicate ... is already registered` 日志 | 两个贡献点 ID 相同（或保留了旧版本 jar） | ID 全局唯一；删除旧 jar |
| 编译报 `@Composable invocations can only happen from the context of a @Composable function` | 插件模块没启用 Compose 编译器插件 | 应用 `org.jetbrains.kotlin.plugin.compose` |
| `NoClassDefFoundError` | 缺少第三方依赖，或把宿主 API/Compose 打进了插件 jar 造成版本冲突 | 把缺失依赖作为独立 jar 放到插件目录；插件 jar 中剔除宿主 API 与 Compose |
| 更新了 jar 但运行结果没变 | 旧 jar 仍被之前的进程占用（Windows 上尤其明显） | 完全退出应用（`LoadedPlugins.close()` 会关闭类加载器），再替换 jar |
| 运行期手动注册报注册表已冻结 | 在 `onLoad` 之后（例如按钮点击回调里）调用 `registries.register` | 注册表加载后只读；动态内容用 Compose state 实现 |

调试时关注三类日志前缀：`[plugin-config]`（配置读取与回退）、`[plugin-loader]`（扫描、类加载、注解注册）、`[plugin]`（生命周期）。设置 `"failOnError": true` 可以让任何加载/注册/生命周期异常直接抛出并中断启动，适合排查问题。

## 9. 下一步

- 查注解与参数默认值：[注解目录](annotation/README.md)
- 查接口、作用域、注册表、加载器与宿主组件：[组件目录](components/README.md)
- 命名细节与反例：[命名规则](../naming-conventions.md)
- 给宿主贡献代码：[贡献指南](../contributing.md)
- 返回插件文档引导：[doc/plugin/README.md](README.md)
- 返回文档索引：[doc/README.md](../README.md)
