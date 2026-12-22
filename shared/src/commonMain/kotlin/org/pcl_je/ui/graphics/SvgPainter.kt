package org.pcl_je.ui.graphics

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.skiaCanvas
import org.jetbrains.skia.Data
import org.jetbrains.skia.Rect
import org.jetbrains.skia.svg.SVGDOM

fun svgStringToPainter(svg: String, width: Float = 24f, height: Float = 24f): Painter {
    val svgDom = SVGDOM(Data.makeFromBytes(svg.encodeToByteArray()))

    svgDom.setContainerSize(width, height)

    svgDom.root?.let { root ->
        if (root.viewBox == null) {
            root.viewBox = Rect.makeXYWH(0f, 0f, width, height)
        }
    }

    return object : Painter() {
        override val intrinsicSize: Size = Size(width, height)
        override fun DrawScope.onDraw() {
            drawIntoCanvas { canvas ->
                svgDom.render(canvas.skiaCanvas)
            }
        }
    }
}
