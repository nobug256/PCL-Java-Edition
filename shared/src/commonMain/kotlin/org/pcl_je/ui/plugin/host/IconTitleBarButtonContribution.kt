package org.pcl_je.ui.plugin.host

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.pcl_je.plugin.TitleBarButtonContribution
import org.pcl_je.plugin.TitleBarButtonScope
import org.pcl_je.ui.components.RippleBox
import org.pcl_je.ui.graphics.svgStringToPainter

/**
 * 标题栏图标按钮的便捷基类：统一尺寸、悬停反馈与图标渲染。
 *
 * 子类只需要提供 [iconSvg] 并实现 [onClick]；需要完全自定义外观时直接实现
 * [TitleBarButtonContribution]。
 */
abstract class IconTitleBarButtonContribution : TitleBarButtonContribution {
    override val iconSvg: String get() = ""

    /** 图标本体尺寸，按钮实际尺寸为 图标 + 15dp 的点击热区。 */
    open val iconSize: Dp get() = 13.dp

    open val tintColor: Color get() = Color.White

    protected abstract fun onClick(scope: TitleBarButtonScope)

    @Composable
    override fun Content(scope: TitleBarButtonScope) {
        val size = iconSize
        val svg = scope.descriptor.iconSvg?.takeIf { it.isNotBlank() } ?: iconSvg
        RippleBox(
            modifier = Modifier
                .size(size + 15.dp)
                .clip(RoundedCornerShape(15.dp)),
            onClick = { onClick(scope) }
        ) {
            Image(
                painter = svgStringToPainter(svg = svg, width = size.value, height = size.value),
                contentDescription = scope.descriptor.tooltip.ifBlank { scope.descriptor.id },
                colorFilter = ColorFilter.tint(tintColor),
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(20.dp))
                    .align(Alignment.Center)
            )
        }
    }
}
