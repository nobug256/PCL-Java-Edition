package org.pcl_je.ui.graphics

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.skiaCanvas
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.jetbrains.skia.Data
import org.jetbrains.skia.svg.SVGDOM

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 把 SVG 字符串转换成指定尺寸的 [Painter]。
 *
 * 注意（Skia SVGDOM 的已知问题）：
 * - 不能通过 `SVGDOM.setContainerSize(...)` 缩放已有 `viewBox` 的 SVG，否则尺寸不生效，
 *   Image / Box 还会因为强制尺寸而显示错乱（例如标题栏的最小化、关闭图标只显示一角）；
 * - 也不能改写 `viewBox`，否则图标会被拉伸或裁剪；
 * - 正确做法是保留 `viewBox` 不变，只把根元素 `<svg>` 的 `width` / `height` 属性改成目标尺寸，
 *   再交给 SVGDOM 按自身逻辑等比绘制。
 */
fun svgStringToPainter(svg: String, width: Float = 24f, height: Float = 24f): Painter {
    logger.debug("svgStringToPainter creating painter, width={}, height={}, svgLength={}", width, height, svg.length)
    val sizedSvg = resizeSvgRoot(svg, width, height)
    val svgDom = SVGDOM(Data.makeFromBytes(sizedSvg.encodeToByteArray()))

    return object : Painter() {
        override val intrinsicSize: Size = Size(width, height)

        override fun DrawScope.onDraw() {
            if (logger.isTraceEnabled()) {
                logger.trace("svgStringToPainter draw, size={}x{}", size.width, size.height)
            }
            drawIntoCanvas { canvas ->
                svgDom.render(canvas.skiaCanvas)
            }
        }
    }
}

/**
 * 只修改根元素 `<svg>` 的 `width` / `height` 属性，保留 `viewBox` 与其他属性不动。
 * 根元素没有这两个属性时补上；找不到 `<svg>` 根标签时原样返回。
 */
internal fun resizeSvgRoot(svg: String, width: Float, height: Float): String {
    logger.trace("resizeSvgRoot resizing svg, width={}, height={}", width, height)
    val rootTag = Regex("""(?s)<svg\b[^>]*>""").find(svg)
    if (rootTag == null) {
        logger.warn("resizeSvgRoot no <svg> root tag found, returning original svg")
        return svg
    }
    val w = formatDimension(width)
    val h = formatDimension(height)
    var tag = rootTag.value
    val missing = mutableListOf<String>()

    for ([name, value] in listOf("width" to w, "height" to h)) {
        val pattern = Regex("""(\s$name\s*=\s*)(?:"[^"]*"|'[^']*')""")
        if (pattern.containsMatchIn(tag)) {
            tag = pattern.replace(tag) { "${it.groupValues[1]}\"$value\"" }
        } else {
            missing += "$name=\"$value\""
        }
    }

    if (missing.isNotEmpty()) {
        val close = tag.lastIndexOf('>')
        val insertAt = if (close > 0 && tag[close - 1] == '/') close - 1 else close
        tag = tag.substring(0, insertAt) + " " + missing.joinToString(" ") + tag.substring(insertAt)
    }

    return svg.replaceRange(rootTag.range, tag)
}

private fun formatDimension(value: Float): String {
    logger.trace("formatDimension value={}", value)
    return if (value % 1f == 0f) value.toInt().toString() else value.toString()
}