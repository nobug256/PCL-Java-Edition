package org.pcl_je.plugin

import androidx.compose.runtime.Composable
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/** 所有贡献点描述符的公共字段。 */
interface ContributionDescriptor {
    val id: String
    val order: Int
}

/** 页面描述符：由 [PclPage] 注解 + [PageContribution] 实例生成。 */
data class PageDescriptor(
    override val id: String,
    val title: String,
    override val order: Int = 0,
    val sidebarWidthDp: Int = 0,
    val isDefault: Boolean = false,
    val iconSvg: String? = null,
    /** 页面使用的标题栏 ID；空串表示默认标题栏（见 [PclRegistries.titleBarFor]）。 */
    val titleBarId: String = "",
    /** 是否作为顶级页面显示在默认标题栏导航中、并允许被 [PageNavigator.selectRoot] 选中。 */
    val topLevel: Boolean = true,
    val content: @Composable (PageScope) -> Unit
) : ContributionDescriptor {
    init {
        logger.debug("PageDescriptor created: id={} title={} order={} topLevel={}", id, title, order, topLevel)
    }
}

/** 侧边栏描述符：由 [PclSidebar] 注解 + [SidebarContribution] 实例生成。 */
data class SidebarDescriptor(
    override val id: String,
    val pageId: String,
    override val order: Int = 0,
    val content: @Composable (PageScope) -> Unit
) : ContributionDescriptor {
    init {
        logger.debug("SidebarDescriptor created: id={} pageId={} order={}", id, pageId, order)
    }
}

/** 标题栏描述符：由 [PclTitleBar] 注解 + [TitleBarContribution] 实例生成。 */
data class TitleBarDescriptor(
    override val id: String,
    override val order: Int = 0,
    val isDefault: Boolean = false,
    val content: @Composable (TitleBarScope) -> Unit
) : ContributionDescriptor {
    init {
        logger.debug("TitleBarDescriptor created: id={} order={} isDefault={}", id, order, isDefault)
    }
}

/** 标题栏按钮描述符：由 [PclTitleBarButton] 注解 + [TitleBarButtonContribution] 实例生成。 */
data class TitleBarButtonDescriptor(
    override val id: String,
    override val order: Int = 0,
    val position: TitleBarButtonPosition = TitleBarButtonPosition.END,
    /** 为空表示挂载到所有标题栏。 */
    val titleBarId: String = "",
    val tooltip: String = "",
    val iconSvg: String? = null,
    val content: @Composable (TitleBarButtonScope) -> Unit
) : ContributionDescriptor {
    init {
        logger.debug(
            "TitleBarButtonDescriptor created: id={} titleBarId={} position={} order={}", id, titleBarId, position, order)
    }
}