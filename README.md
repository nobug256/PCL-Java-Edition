# PCL Java Edition

基于 Kotlin Multiplatform 与 Compose Multiplatform 的桌面客户端界面，当前目标平台为 Desktop (JVM)。

> 当前项目处于界面搭建阶段：主窗口、标题栏导航、页面切换和侧边栏动画已实现，各页面仍为占位内容。

## 当前功能

- 无边框、透明、圆角主窗口，最小尺寸 800 × 450。
- 标题栏导航：启动 / 下载 / 设置 / 工具。
- 页面切换动画，以及随当前页面变化的侧边栏宽度。
- 自定义按钮 `Button` 和带悬停扩散效果的 `RippleBox`。

## 环境要求

- JDK（当前开发环境使用 JDK 25，仓库中的 Gradle Wrapper 为 9.9.3）。
- 无需单独安装 Gradle，使用仓库自带的 Wrapper 即可。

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

## 构建与检查

```powershell
# 编译共享模块（JVM）
.\gradlew.bat :shared:compileKotlinJvm

# 运行测试任务（当前暂无测试源码）
.\gradlew.bat :shared:jvmTest
```

## 项目结构

```text
.
├─ desktopApp/                         # 桌面端运行与打包配置
├─ shared/src/commonMain/kotlin/org/pcl_je/
│  ├─ Main.kt                          # 应用入口、窗口、标题栏与主布局
│  └─ ui/
│     ├─ components/
│     │  ├─ Button.kt                  # 通用按钮组件
│     │  └─ RippleBox.kt               # 悬停/按压反馈容器
│     ├─ graphics/
│     │  └─ SvgPainter.kt              # SVG 字符串转 Painter
│     ├─ navigation/
│     │  └─ PclTab.kt                  # 页面枚举
│     ├─ pages/
│     │  ├─ DownloadPage.kt            # 下载页
│     │  ├─ LaunchPage.kt              # 启动页
│     │  ├─ SettingsPage.kt            # 设置页
│     │  └─ ToolsPage.kt               # 工具页
│     └─ theme/
│        └─ Theme.kt                   # 颜色与背景渐变
└─ gradle/                             # 版本目录与 Wrapper 配置
```

## 源码说明

- [`Main.kt`](shared/src/commonMain/kotlin/org/pcl_je/Main.kt)：应用入口 `main()`，负责窗口创建、标题栏、内容区布局和页面切换。
- [`Theme.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/theme/Theme.kt)：颜色常量与 `backgroundBrush`。
- [`SvgPainter.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/graphics/SvgPainter.kt)：把 SVG 字符串渲染为 Compose `Painter`。
- [`Button.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/Button.kt)：带可选图标、悬停与按压效果的自定义按钮。
- [`RippleBox.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/components/RippleBox.kt)：负责悬停/按压反馈和边框动画的基础容器。
- [`PclTab.kt`](shared/src/commonMain/kotlin/org/pcl_je/ui/navigation/PclTab.kt)：标题栏导航使用的页面枚举。
- `ui/pages/`：各页面的 Composable，当前均为占位实现。
