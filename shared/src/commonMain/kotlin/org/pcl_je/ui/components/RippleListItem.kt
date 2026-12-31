package org.pcl_je.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.ui.theme.textColor

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 以 [RippleBox] 为内容基底的双行列表项：左侧图标 + 标题 + 副标题。
 *
 * 用作 [ScrollBox] 的内容项时自带悬停扩散与按压水波纹反馈，例如：
 *
 * ```
 * ScrollBox(modifier = Modifier.fillMaxSize().width(280.dp)) {
 *     Column(Modifier.fillMaxWidth().padding(end = 12.dp)) {
 *         items.forEach { item ->
 *             RippleListItem(
 *                 title = item.title,
 *                 subtitle = item.subtitle,
 *                 onClick = { ... },
 *                 leading = { Image(painter = item.icon, contentDescription = null) }
 *             )
 *         }
 *     }
 * }
 * ```
 *
 * @param title 主标题
 * @param subtitle 副标题，为空时不占位
 * @param onClick 点击回调
 * @param modifier 作用于 [RippleBox] 外部
 * @param leading 左侧图标内容（例如 32dp 的版本图标）
 * @param selected 是否选中，选中时标题使用强调色
 * @param shape 背景形状
 * @param iconSize 左侧图标容器边长
 * @param contentPadding 列表项内部边距
 */
@Composable
fun RippleListItem(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    shape: Shape = RoundedCornerShape(6.dp),
    iconSize: Dp = 32.dp,
    titleColor: Color = textColor,
    subtitleColor: Color = PclControlPalette.textSecondary,
    titleFontSize: TextUnit = 15.sp,
    subtitleFontSize: TextUnit = 11.sp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
) {
    logger.trace("RippleListItem composed title={} subtitle={} selected={}", title, subtitle, selected)

    RippleBox(
        onClick = onClick,
        modifier = modifier,
        backgroundColor = if (selected) PclControlPalette.accent.copy(alpha = 0.18f) else Color.Transparent,
        hoverColor = Color.White.copy(alpha = 0.08f),
        pressColor = Color.White.copy(alpha = 0.16f),
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                Box(
                    modifier = Modifier.size(iconSize),
                    contentAlignment = Alignment.Center
                ) {
                    leading()
                }
                Spacer(Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (selected) PclControlPalette.accent else titleColor,
                    fontSize = titleFontSize,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = subtitleColor,
                        fontSize = subtitleFontSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
