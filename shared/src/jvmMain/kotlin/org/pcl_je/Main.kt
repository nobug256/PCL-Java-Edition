package org.pcl_je

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import java.awt.Dimension
import java.awt.Frame
import org.pcl_je.plugin.WindowController
import org.pcl_je.plugin.loader.PluginBootstrap
import org.pcl_je.ui.pages.SettingsDialogHost
import org.pcl_je.ui.plugin.host.PclApp

fun main() {
    // 启动前加载配置与插件：注册所有注解贡献点并执行插件生命周期。
    val loaded = PluginBootstrap.load()

    application {
        Window(
            onCloseRequest = {
                loaded.close()
                exitApplication()
            },
            title = "PCL Java Edition",
            undecorated = true,
            transparent = true
        ) {
            window.minimumSize = Dimension(800, 450)

            val controller = remember(window) {
                object : WindowController {
                    override fun minimize() {
                        window.isMinimized = true
                    }

                    override fun toggleMaximize() {
                        window.extendedState =
                            if (isMaximized) Frame.NORMAL else Frame.MAXIMIZED_BOTH
                    }

                    override fun close() {
                        loaded.close()
                        exitApplication()
                    }

                    override val isMaximized: Boolean
                        get() = (window.extendedState and Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH
                }
            }

            // 窗口销毁时兜底卸载（shutdown 是幂等的）。
            DisposableEffect(Unit) {
                onDispose { loaded.close() }
            }

            PclApp(
                registries = loaded.registries,
                windowController = controller,
                overlay = { SettingsDialogHost() },
                titleBarDragArea = { content -> WindowDraggableArea { content() } }
            )
        }
    }
}
