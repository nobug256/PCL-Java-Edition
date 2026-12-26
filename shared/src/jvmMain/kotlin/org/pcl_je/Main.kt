package org.pcl_je

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import java.awt.Dimension
import java.awt.Frame
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.plugin.WindowController
import org.pcl_je.plugin.loader.PluginBootstrap
import org.pcl_je.ui.pages.SettingsDialogHost
import org.pcl_je.ui.plugin.host.PclApp

private val logger: Logger = LogManager.getLogger("Core")

fun main() {
    logger.info("PCL Java Edition 启动中，开始加载配置与插件")
    // 启动前加载配置与插件：注册所有注解贡献点并执行插件生命周期。
    val loaded = PluginBootstrap.load()
    logger.info(
        "配置与插件加载完成，页面数=" + loaded.registries.pages.size() +
            "，已加载插件数=" + loaded.plugins.size
    )

    application {
        logger.info("创建主窗口 window=Main")
        Window(
            onCloseRequest = {
                logger.debug("收到主窗口关闭请求，开始卸载插件并退出应用")
                loaded.close()
                exitApplication()
            },
            title = "PCL Java Edition",
            undecorated = true,
            transparent = true
        ) {
            logger.trace("主窗口内容渲染 window=Main")
            window.minimumSize = Dimension(800, 450)

            val controller = remember(window) {
                object : WindowController {
                    override fun minimize() {
                        logger.debug("窗口控制：最小化 window=Main")
                        window.isMinimized = true
                    }

                    override fun toggleMaximize() {
                        val target = if (isMaximized) Frame.NORMAL else Frame.MAXIMIZED_BOTH
                        logger.debug("窗口控制：切换最大化 window=Main，目标状态={}", target)
                        window.extendedState = target
                    }

                    override fun close() {
                        logger.debug("窗口控制：关闭 window=Main，开始卸载插件并退出应用")
                        loaded.close()
                        exitApplication()
                    }

                    override val isMaximized: Boolean
                        get() {
                            val maximized =
                                (window.extendedState and Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH
                            logger.trace("窗口控制：读取最大化状态 window=Main，isMaximized={}", maximized)
                            return maximized
                        }
                }
            }

            // 窗口销毁时兜底卸载（shutdown 是幂等的）。
            DisposableEffect(Unit) {
                onDispose {
                    logger.debug("主窗口销毁，兜底卸载插件 window=Main")
                    loaded.close()
                }
            }

            logger.trace("渲染 PclApp window=Main")
            PclApp(
                registries = loaded.registries,
                windowController = controller,
                overlay = { SettingsDialogHost() },
                titleBarDragArea = { content -> WindowDraggableArea { content() } }
            )
        }
    }
}