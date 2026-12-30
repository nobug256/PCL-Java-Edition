# AGENT.md

本文件是给在本仓库工作的 AI / 自动化代理准备的「快速上手与硬约束」手册。开始改动前请先读完本文件，再按需查阅 `doc/` 下的专题文档。人类开发者同样可以把它当项目速查表。

---

## 1. 项目概览

- **项目**：PCL Java Edition（`PCL_JE`），基于 **Kotlin Multiplatform + Compose Multiplatform** 的 Minecraft Java 版启动器桌面客户端界面。
- **当前目标平台**：Desktop (JVM)，唯一可运行入口是 `desktopApp`（`mainClass = org.pcl_je.MainKt`）。
- **当前阶段**：界面搭建阶段。主窗口、标题栏导航、页面切换、侧边栏动画、插件体系已实现；`ui/pages/` 下的各页面仍以占位内容为主。
- **核心架构目标**：**插件与界面解耦**。宿主（`PclApp` 等）只读注册表；页面、侧边栏、标题栏、标题栏按钮全部以「类 + 运行期注解 + 接口」声明，由加载器在启动时扫描注册。

## 2. 技术栈与版本

| 项 | 版本 / 说明 |
| --- | --- |
| JDK | 当前开发环境 JDK 25 |
| Gradle | 仓库自带 Wrapper 9.9.3（`gradlew` / `gradlew.bat`，镜像为腾讯云 Gradle 镜像） |
| Kotlin | 2.5.0（`gradle/libs.versions.toml`） |
| Compose Multiplatform | 1.13.0；Material3 1.13.0 |
| 协程 | kotlinx-coroutines 1.11.0（`kotlinx-coroutines-swing` 仅 desktopApp） |
| 生命周期 | androidx.lifecycle 2.11.1（runtime-compose / viewmodel-compose） |
| 图片 / SVG | sketch4 4.7.0（sketch-compose / sketch-svg / sketch-compose-resources） |
| JSON | Gson 2.15.0 |
| 日志 | Apache Log4j：`log4j-api:3.0.0-beta2`、`log4j-core:3.0.0-beta3` |

> 版本统一写在 `gradle/libs.versions.toml`，不要在子模块里硬编码版本号（例外：`shared/build.gradle.kts` 里已有的 sketch4 / gson / log4j 坐标）。

## 3. 常用命令

Windows 用 `.gradlew.bat`，macOS / Linux 用 `./gradlew`。

```powershell
# 运行桌面端（工作目录通常是 desktopApp/）
.\gradlew.bat :desktopApp:run

# 热重载调试界面（推荐）
.\gradlew.bat :desktopApp:hotRun --auto

# 只编译共享模块（JVM）
.\gradlew.bat :shared:compileKotlinJvm

# 运行全部 JVM 测试
.\gradlew.bat :shared:jvmTest

# 运行单个测试类
.\gradlew.bat :shared:jvmTest --tests "org.pcl_je.plugin.loader.PluginLoaderTest"
```

已知现象：构建日志会出现 `Skiko dependencies' versions are incompatible` 警告（sketch4 的传递依赖），不影响编译与测试；除非任务本身是升级依赖，否则不要顺手改版本。

## 4. 目录结构

```text
.
├─ desktopApp/                          # 桌面端运行与打包配置（Compose Desktop application）
├─ shared/                              # 核心代码（KMP：commonMain / jvmMain / 测试）
│  └─ src/commonMain/kotlin/org/pcl_je/
│     ├─ plugin/                        # 插件核心（纯 Kotlin，不依赖 UI）
│     │  ├─ PclAnnotations.kt           # @PclPlugin / @PclPage / @PclSidebar / @PclTitleBar / @PclTitleBarButton
│     │  ├─ Contributions.kt            # 四类贡献接口、WindowController、TitleBarScope、TitleBarButtonScope
│     │  ├─ Descriptors.kt              # PageDescriptor / SidebarDescriptor / TitleBarDescriptor / TitleBarButtonDescriptor
│     │  ├─ Navigation.kt               # PageRoute / PageSession / PageScope / PageNavigator / DefaultPageNavigator
│     │  ├─ PclRegistries.kt            # ContributionRegistry<T> + PclRegistries（冻结、冲突检测、排序）
│     │  ├─ Plugin.kt                   # Plugin 生命周期、PluginContext、PluginMetadata/State/Info、RegisterConflictError
│     │  ├─ PluginManager.kt            # 生命周期管理（register / loadAll / enable / disable / shutdown）
│     │  ├─ PluginLoadConfig.kt         # 加载配置数据类
│     │  ├─ Config.kt                   # 通用 JSON 配置读写（Config / ConfigNode）
│     │  └─ Logger.kt                   # 已弃用的 PluginLogger（仅兼容保留）
│     ├─ launcherMc/Launcher.kt          # 启动器：launchMc / launchMcFromJson、getVersionList、版本设置、微软登录、Java 选择
│     └─ ui/
│        ├─ plugin/host/                # UI 宿主（只读注册表）：PclApp、DefaultTitleBar、DetailTitleBar、IconTitleBarButtonContribution
│        ├─ plugin/builtin/             # 内置插件 pcl:builtin 的注解贡献：BuiltinPages、BuiltinTitleBar
│        ├─ components/                 # 通用组件：Button、RippleBox、PclCheckBox、PclDialog、PclDropdown、PclTextField 等
│        ├─ graphics/                   # SVG → Painter（SvgPainter.kt）与内置图标（BuiltinIcons.kt，PclIcons）
│        ├─ pages/                      # 各页面 Composable（当前多为占位）
│        └─ theme/                      # 颜色常量与背景渐变
│  ├─ src/commonMain/composeResources/  # Compose 资源（drawable/*.svg）
│  ├─ src/jvmMain/kotlin/org/pcl_je/
│  │  ├─ Main.kt                        # 入口：PluginBootstrap.load() + Window + PclApp
│  │  └─ plugin/loader/
│  │     ├─ PluginBootstrap.kt          # 一行式入口
│  │     ├─ PluginLoader.kt             # 类路径 / jar 扫描、实例化、注册、LoadedPlugins
│  │     └─ PluginConfigLoader.kt       # plugins.json 查找与解析
│  └─ src/jvmTest/kotlin/               # 测试与 fixture（pcltest.fixture）
├─ doc/                                 # 文档：总引导、命名规则、贡献指南、启动器专题、插件专题
├─ gradle/                              # 版本目录（libs.versions.toml）与 Wrapper
├─ README.md                            # 用户向说明 + 插件系统概览
└─ agent.md                             # 本文件
```

## 5. 架构与核心机制

### 5.1 插件体系

- **声明方式**：注解标在**实现接口的类**上（不是 `@Composable` 函数上），类必须有可访问的**无参构造**。Compose 编译器会给 `@Composable` 生成合成参数，运行期反射无法稳定调用。
- **五类注解**：
  - `@PclPlugin`（实现 `Plugin`）：插件入口，参与生命周期与禁用控制。
  - `@PclPage`（实现 `PageContribution`）：页面，`id` 必填；`topLevel = true` 进标题栏 Tab，`false` 只能 `push` 打开。
  - `@PclSidebar`（实现 `SidebarContribution`）：侧边栏，通过 `pageId` 挂到页面；页面需 `sidebarWidthDp > 0`。
  - `@PclTitleBar`（实现 `TitleBarContribution`）：整条标题栏，`isDefault` + `order` 决定默认标题栏。
  - `@PclTitleBarButton`（实现 `TitleBarButtonContribution`）：标题栏按钮，`titleBarId = ""` 表示通配所有标题栏。
- **归属与禁用**：注解里的 `plugin` 填所属插件 ID；留空 = 核心贡献，始终注册。第三方插件的贡献点必须填 `plugin`。`disabledPlugins` / 注解 `enabled = false` 会跳过插件及其贡献点（核心贡献不受影响）。
- **注册表**：`PclRegistries` 持有 `pages` / `sidebars` / `titleBars` / `titleBarButtons` 四个 `ContributionRegistry<T>`。`all()` 按 `(order, id)` 排序；ID 重复抛 `RegisterConflictError`（**继承 `Error`**，`catch (e: Exception)` 抓不到）。
- **加载流程**（`PluginLoader.load()`）：收集外部 jar → 建共享 `URLClassLoader`（父优先）→ 扫描候选类（jar / `scanClasspath` + `scanPackages` / `explicitPlugins`）→ 第一遍注册 `@PclPlugin` → 第二遍发现贡献类 → `manager.loadAll()` → `registries.freeze()` → 统计日志 → 返回 `LoadedPlugins`。
- **生命周期**：`loadAll()` 按 `order` 升序调用 `onLoad(context)` → `onEnable()`；`shutdown()` 按 `order` 降序调用 `onDisable()`；`onLoad` 只跑一次；异常时状态 `FAILED`，默认跳过继续，`failOnError = true` 时抛出。
- **冻结后只读**：加载完成后注册表冻结，运行期不能增删贡献点；`manager.disable(id)` 只切状态，**不撤销**已注册的界面贡献点。
- **外部 jar**：`pluginDirectories`（默认 `plugins`，相对**进程工作目录**，`:desktopApp:run` 时是 `desktopApp/`）递归扫描 `.jar`；父加载器优先；不支持热重载与嵌套 jar；`LoadedPlugins.close()` 先 `shutdown()` 再关类加载器。

### 5.2 界面宿主与导航

- `PclApp(registries, windowController, appTitle, overlay, titleBarDragArea, navigator)` 只从注册表渲染：标题栏（按页面解析）+ 侧边栏 + 页面栈 + overlay。
- **标题栏解析顺序**：页面 `titleBarId` 为空 → 默认标题栏；指定且存在 → 该标题栏；指定但不存在 → `@Core` 打 `WARN` 并回退默认标题栏。默认标题栏 = `isDefault = true` 中 `(order, id)` 最小者。
- **标题栏按钮**：按钮 `titleBarId` 等于当前标题栏 ID，或为空（通配）。内置最小化 / 关闭按钮是通配按钮（`order` 0 / 10）。自定义标题栏需调用 `TitleBarButtonGroup(scope, position)` 才会渲染按钮。
- **页面栈**：`PageScope.push(pageId, args)` / `back()` / `canGoBack` / `selectRoot(pageId)`；每次 `push` 生成独立 `route.instanceId` 与 `PageSession`；页面与侧边栏共享同一个 `PageScope` 实例，可通过 `scope.session` 共享状态；`selectRoot` 替换整条栈。
- **状态提醒**：切页面时组合被销毁，`remember` 状态不跟随路由；需要跨路由保留的状态放到插件自己的状态对象里。
- **内置贡献**（`pcl:builtin` 插件，贡献点 `plugin = ""`）：
  - 页面：`pcl:page/launch`（默认页，`sidebarWidthDp = 300`）、`pcl:page/download`、`pcl:page/settings`、`pcl:page/tools`；
  - 侧边栏：`pcl:sidebar/launch`、`pcl:sidebar/download`、`pcl:sidebar/settings`、`pcl:sidebar/tools`；
  - 标题栏：`pcl:titlebar/default`（`isDefault = true`）、`pcl:titlebar/detail`；
  - 按钮：`pcl:titlebar-button/minimize`（`order = 0`）、`pcl:titlebar-button/close`（`order = 10`），均为 END 分区通配按钮。

### 5.3 配置（`plugins.json`）

查找顺序：显式 `configPath` → 系统属性 `pcl.plugins.config` → 工作目录 `plugins.json` → classpath 资源 `plugins.json` → `PluginLoadConfig.DEFAULT`。

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `scanClasspath` | `true` | 是否扫描类路径（内置贡献依赖它） |
| `scanPackages` | `["org.pcl_je"]` | 只扫描这些包及子包 |
| `pluginDirectories` | `["plugins"]` | 外部 jar 目录，相对进程工作目录 |
| `explicitPlugins` | `[]` | 强制加载的插件类全名 |
| `disabledPlugins` | `[]` | 禁用的插件 ID（不影响 `plugin = ""` 的核心贡献） |
| `discoverContributions` | `true` | 是否扫描贡献注解 |
| `pluginDataDirectory` | `"plugin-data"` | 数据根目录，单插件目录为 `<root>/<安全化插件 ID>`（如 `plugin-data/com.example_demo`） |
| `failOnError` | `false` | `true` 时加载/生命周期错误直接抛出 |

## 6. 硬约束（改代码前必须遵守）

来自 `doc/contributing.md`，违反会被 review 打回：

1. **依赖方向**：`org.pcl_je.plugin` 不依赖 `org.pcl_je.ui`；`ui.plugin.host` 只依赖 `plugin` 与通用 UI，**不得 import `ui.pages` 或 `ui.plugin.builtin`**；只有 `ui.plugin.builtin` 可以引用具体页面实现。
2. **宿主不写特判**：不要在 `PclApp` / `DefaultTitleBar` 里按页面 ID / 插件 ID 写 `if/when`；需要新能力就扩展注册表、描述符或作用域。
3. **用注解声明贡献点**：新增内置内容优先加 `@PclPage` / `@PclSidebar` / `@PclTitleBar` / `@PclTitleBarButton`，不要把贡献点硬编码进宿主。内置贡献保持 `plugin` 留空（核心贡献）。
4. **加载后只读**：动态行为放 Compose state、`PageScope.session` 或插件自己的状态对象；不要在运行期注册贡献点。
5. **加载逻辑可配置**：新加载行为优先做成 `PluginLoadConfig` 字段，并在 `PluginConfigLoader` 支持同名 JSON 字段。
6. **外部插件只依赖 API**：只用 `org.pcl_je.plugin.*` 与 `org.pcl_je.ui.plugin.host.*`；`ui.components` / `ui.theme` 属于宿主内部实现。
7. **API 变更保持同步**：改注解参数、接口、描述符或配置字段时，同步更新 `README.md`、`doc/plugin/annotation/`、`doc/plugin/components/`、教程与测试。
8. **新增扩展点的闭环**：接口 + 描述符 → 注册表 → 注解 → 加载器 → 宿主渲染 → 内置示例 → 测试与文档（流程见 `doc/contributing.md` 第 6 节）。
9. **AI 产出的代码与文档必须由人类阅读**：仓库规则写明「不允许完全由 AI 生成的代码进入仓库」；代理产出需保持可读、可验证，并在说明里写清改动点与验证方式。
10. **不要自行 `git commit` / `git push`**，除非用户明确要求。

## 7. 编码与命名规范

完整规则见 `doc/naming-conventions.md`，最常用的：

| 对象 | 规则 | 示例 |
| --- | --- | --- |
| 插件 ID | `<命名空间>:<插件名>`，全小写，插件名 kebab-case | `com.example:demo`、`pcl:builtin` |
| 贡献点 ID | `<命名空间>:<种类>/<名称>`，种类 = `page` / `sidebar` / `titlebar` / `titlebar-button` | `com.example:page/main`、`pcl:titlebar/default` |
| 命名空间 | 与所属插件 ID 冒号前部分一致 | 插件 `com.example:demo` → `com.example:page/main` |
| 注解 / 接口 / 实现类 | `@PclXxx` / `XxxContribution` / 功能 + 种类 + `Contribution` | `@PclPage`、`PageContribution`、`LaunchPageContribution` |
| 描述符 / 作用域 | `XxxDescriptor` / `XxxScope` | `PageDescriptor`、`PageScope` |
| 常量 / 枚举成员 | `UPPER_SNAKE_CASE`，同类 ID 集中放在 `object` | `BuiltinPageIds.LAUNCH`、`TitleBarButtonPosition.END` |
| 包 / 文件 | 包全小写按职责分层；文件 `PascalCase` 与主类型同名 | `org.pcl_je.plugin.loader`、`BuiltinTitleBar.kt` |
| 测试 | `<被测类型>Test`，方法名描述行为 | `PluginLoaderTest`、`externalJarPluginIsDiscoveredLoadedAndClosed` |

要点：

- `id` 表示归属与关联，`title` / `tooltip` / `name` 面向用户；**ID 发布后不要改**。
- 贡献类必须可被反射实例化：顶层类 + 无参构造；扫描时跳过类名含 `$` 的类、`module-info`、`package-info` 与 `META-INF/` 条目。
- 贡献点 ID 常量放对应 `Builtin*Ids` 对象；内置贡献 `plugin` 留空。
- Compose 资源（`composeResources/drawable/`）新增文件用小写 kebab-case；已有中文 / 大写资源名保持不动。
- 命名空间、类名不要与 API 同名（如 `Plugin`、`PageDescriptor`）。

## 8. 日志规范（Apache Log4j）——强制

详见 `doc/plugin/components/Log4jAndErrors.md`。

- **框架**：统一使用 **Apache Log4j**（`org.apache.logging.log4j.LogManager` / `Logger`，依赖已在 `shared/build.gradle.kts` 引入）。`org.pcl_je.plugin.PluginLogger`（`PluginContext.logger`）已标记 `@Deprecated`，新代码不要用；不要用 `println` 当日志。
- **格式**：

  ```text
  @$name [$class.$functionName:$line $logLevel](yyyy-mm-dd HH:MM:SS'MS) $message
  ```

  示例：

  ```text
  @SimplePlugin [Main.test:39 INFO](2026-12-26 13:52:05'214) TEST_LOG
  @Core [Main.test:90 INFO](2026-12-26 13:52:06'364) TEST_LOG
  ```

- **字段**：
  - `$name`：插件日志用**插件显示名**（如 `SimplePlugin`）；宿主 / 核心模块（loader、manager、config、registries 等）统一写 `Core`；
  - `$class` / `$functionName` / `$line`：输出日志的类名、函数名、源码行号；
  - `$logLevel`：`TRACE` / `DEBUG` / `INFO` / `WARN` / `ERROR` / `FATAL`（示例中为 `INFO`）；
  - 时间：`yyyy-MM-dd HH:mm:ss'MS`（毫秒前固定一个 `'`，如 `2026-12-26 13:52:05'214`）；
  - 分隔符固定：行首 `@` → `$name` → 空格 → `[$class.$functionName:$line $logLevel]` → 紧跟 `(时间)` → 空格 → `$message`。
- **Log4j 2 PatternLayout**（写入 `log4j2.xml`）：

  ```xml
  <PatternLayout pattern="@%c [%C{1}.%M:%L %p](%d{yyyy-MM-dd HH:mm:ss}''%d{SSS}) %m%n"/>
  ```

- **写法**：

  ```kotlin
  import org.apache.logging.log4j.LogManager
  import org.apache.logging.log4j.Logger

  private val logger: Logger = LogManager.getLogger("SimplePlugin")   // 核心模块用 "Core"
  logger.info("TEST_LOG")
  logger.error("操作失败", e)   // 异常对象直接传给 Log4j
  ```

- **不要**在 `$message` 里再拼 `[plugin]` 之类的旧前缀，也不要手写时间戳 / 级别；级别语义：`DEBUG`/`TRACE` 细节、`INFO` 正常流程、`WARN` 可恢复异常、`ERROR` 失败但可继续。

## 9. 插件开发最小流程

1. 新建独立 JVM 模块（或仓库内新增子项目），应用 Kotlin + Compose 编译器插件，用 `compileOnly` 依赖 `project(":shared")` 与 Compose（**不要把 `shared` 或 Compose 打进插件 jar**）。
2. 写入口类：`@PclPlugin(id = "com.example:demo", name = "示例插件", version = "1.0.0") class DemoPlugin : Plugin`。
3. 写贡献类：`@PclPage(id = "com.example:page/main", title = "Demo", sidebarWidthDp = 200, plugin = "com.example:demo") class DemoPage : PageContribution` 等，无参构造、实现接口。
4. 打包 jar → 复制到 `desktopApp/plugins/`（或 `pluginDirectories` 指定目录）。
5. `./gradlew :desktopApp:run`（或测试里 `PluginLoader(config).load()`）。
6. 排查：看 `@Core` 的 Log4j 日志（`skipped` / `failed` / `loaded N plugins`）；详见 `doc/plugin/tutorial.md` 第 10 节。

## 10. 测试

- 位置：`shared/src/jvmTest/kotlin/`，现有：`PageNavigatorTest`、`plugin/loader/PluginConfigLoaderTest`、`plugin/loader/PluginLoaderTest`、`ui/graphics/SvgPainterTest`，fixture 在 `pcltest.fixture`。
- 运行：`./gradlew :shared:jvmTest`（Windows `.gradlew.bat`）；单个类加 `--tests`。
- 约定：测试必须离线、可重复；文件系统相关用临时目录并清理；外部 jar 测试要验证 `LoadedPlugins.close()` 后句柄释放；fixture 用 `scanPackages = emptyList()` 或隔离类加载器避免被 classpath 扫描误加载。
- 新行为必须有测试覆盖；加载器 / 配置相关改动至少补一个断言。

## 11. 文档地图与维护

| 文档 | 内容 |
| --- | --- |
| `README.md` | 项目现状、运行方式、插件系统概览、日志规范、贡献指南 |
| `doc/README.md` | 文档总引导、doc 目录结构、文档约定 |
| `doc/naming-conventions.md` | 插件 / 贡献点 ID、包、类、成员、资源、配置、日志名命名规则 |
| `doc/contributing.md` | 开发环境、架构约束、分支与提交、PR 清单、新增扩展点流程、测试 |
| `doc/plugin/README.md` | 插件文档引导、按任务检索、模块与包、设计约束与已知限制 |
| `doc/plugin/tutorial.md` | 从零写外部 jar 插件（四类贡献点、子页面导航、配置、打包、排查） |
| `doc/plugin/annotation/*.md` | 每个注解一篇：`PclPlugin` / `PclPage` / `PclSidebar` / `PclTitleBar` / `PclTitleBarButton` |
| `doc/plugin/components/*.md` | 接口、描述符、导航、注册表、生命周期、配置、加载器、宿主 UI、内置 ID、**Log4j 日志与异常**（`Log4jAndErrors.md`） |
| `doc/launcher/README.md` | 启动器文档引导、按任务检索、启动流程、设计约束 |
| `doc/launcher/Versions.md` | `getVersionList` / 可启动判定 / 版本隔离 / `VersionSettings`（`settings.json`） |
| `doc/launcher/Launcher.md` | `launchMc` / `launchMcFromJson` / Java 选择 / 版本 JSON 合并 / 参数与常见问题 |
| `doc/launcher/MicrosoftAuth.md` | 微软设备码登录、刷新令牌、XSTS 错误码、离线账号 |

维护约定：

- 面向使用者写 `README.md` 与 `tutorial.md`；精确签名按条目拆到 `doc/plugin/annotation/`、`doc/plugin/components/` 与 `doc/launcher/`。
- 新增注解 / 组件文档要登记到对应目录的 `README.md` 与 `doc/README.md` 的索引与目录树。
- 使用 GitHub Flavored Markdown，提醒块用 `> [!NOTE]` / `[!TIP]` / `[!IMPORTANT]` / `[!WARNING]` / `[!CAUTION]`；文档间用相对链接；代码块标语言。
- 日志相关文档已经统一为 Log4j 规范，并指向 `doc/plugin/components/Log4jAndErrors.md`；改日志格式时同步更新：`README.md`、`doc/plugin/components/Log4jAndErrors.md`、`PluginManager.md`、`PluginLoader.md`、`PluginConfigLoader.md`、`tutorial.md`、`contributing.md`、`naming-conventions.md`、`Navigation.md`。

## 12. 常见坑清单

- 工作目录：`:desktopApp:run` 的工作目录通常是 `desktopApp/`，`plugins/`、`plugins.json`、`plugin-data/` 都相对它解析；`:shared:jvmTest` 则相对 `shared/`。
- `RegisterConflictError` 继承 `Error`：只 `catch (e: Exception)` 会漏。
- 插件必须在 `loadAll()` 之前 `register`；注册表 `freeze()` 之后写入抛 `IllegalStateException`。
- 不要禁用 `pcl:builtin`，否则四个内置页面、标题栏与窗口按钮全消失。
- 子页面 `topLevel = false` 不进 Tab，只能 `push`；用 `pcl:titlebar/detail` 才有返回箭头。
- 自定义标题栏不调用 `TitleBarButtonGroup` 就没有任何按钮（窗口按钮也不会显示）。
- 侧边栏可见前提是页面 `sidebarWidthDp > 0`；多个侧边栏按 `order` 纵向均分。
- 修改插件后需重新构建 jar 并覆盖 `desktopApp/plugins/` 下的旧 jar（无热重载；旧 jar 残留可能导致重复 ID）。
- 异常堆栈与日志走 Log4j（`Core` / 插件显示名），不要用 `println`。
- 跨平台：`commonMain` 不能使用 JVM API（`java.io.File`、`URLClassLoader` 等只能在 `jvmMain` 或插件侧代码里用）；宿主 `PclApp` 不依赖 `WindowScope`，拖拽通过 `titleBarDragArea` 注入。
- 构建/缓存目录（`build/`、`.gradle/`、`.kotlin/`、`.idea/`、`.obsidian/`）不要提交，也不要在其中找源码。

## 13. 关键源码索引

| 文件 | 作用 |
| --- | --- |
| `shared/src/jvmMain/kotlin/org/pcl_je/Main.kt` | 应用入口：`PluginBootstrap.load()` → `Window` → `PclApp`；两处 `loaded.close()` |
| `shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginBootstrap.kt` | `PluginBootstrap.load(configPath, config, rootClassLoader, log)` |
| `shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginLoader.kt` | 扫描、实例化、注册、`LoadedPlugins`（`registries` / `manager` / `config` / `plugins` / `close()`） |
| `shared/src/jvmMain/kotlin/org/pcl_je/plugin/loader/PluginConfigLoader.kt` | `load` / `parse` / `parseFile`、`PROPERTY_KEY = "pcl.plugins.config"`、`DEFAULT_FILE_NAME = "plugins.json"` |
| `shared/src/commonMain/kotlin/org/pcl_je/launcherMc/Launcher.kt` | `launchMc(...)` 阻塞式启动、`launchMcFromJson(...)` 读版本 JSON + 版本设置启动、`getVersionList` 扫描 `versions/`（需 `<名>.json` + `<名>.jar`）、`load/save/updateVersionSettings`（`versions/<名>/settings.json`）、`loginMicrosoft` / `refreshMicrosoftAccount` 微软设备码登录、`resolveJavaExecutable` 按 `javaVersion.majorVersion` 选 Java；文档见 `doc/launcher/` |
| `shared/src/commonMain/kotlin/org/pcl_je/plugin/PluginManager.kt` | 生命周期、`pluginDataDir` 清洗规则 |
| `shared/src/commonMain/kotlin/org/pcl_je/plugin/Config.kt` | 通用 JSON 配置：`Config` / `ConfigNode` / `json()` / `toJson()`，自动保存与 Log4j 日志 |
| `shared/src/commonMain/kotlin/org/pcl_je/plugin/PclRegistries.kt` | 注册表、`defaultPage/defaultTitleBar/titleBarFor/topLevelPages` |
| `shared/src/commonMain/kotlin/org/pcl_je/plugin/Navigation.kt` | `PageRoute` / `PageSession` / `PageScope` / `DefaultPageNavigator` |
| `shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/host/PclApp.kt` | 主界面宿主（标题栏 + 侧边栏 + 页面栈 + overlay） |
| `shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinPages.kt` | 内置页面与侧边栏贡献、`BuiltinPageIds` / `BuiltinSidebarIds` |
| `shared/src/commonMain/kotlin/org/pcl_je/ui/plugin/builtin/BuiltinTitleBar.kt` | 内置标题栏、窗口按钮贡献、`BuiltinTitleBarIds` / `BuiltinTitleBarButtonIds`、`BuiltinPlugin`（`pcl:builtin`） |

---

**改动前自查**：是否遵守依赖方向？是否用注解 + 接口 + 无参构造？是否只在加载阶段写注册表？日志是否用 Log4j 且符合 `@$name [$class.$functionName:$line $logLevel](yyyy-mm-dd HH:MM:SS'MS) $message`？测试是否通过（`./gradlew :shared:jvmTest`）？文档是否同步？
