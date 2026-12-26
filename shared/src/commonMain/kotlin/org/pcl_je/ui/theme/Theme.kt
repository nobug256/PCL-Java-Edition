package org.pcl_je.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

val longMaoBlue = Color(0xFF_2A_80_E3)
val longMaoGray = Color(0xFF_27282E)
val white = Color(0xFF_FFFFFF)

val backgroundColor: Array<Color> = arrayOf(Color(0xFF_021127),Color(0xFF_0C1422),Color(0xFF_050832)).also {
    logger.trace("theme backgroundColor initialized, stops={}", it.size)
}
val titleColor = longMaoBlue
val boxColor = longMaoGray
val textColor = white

val backgroundBrush : Brush =  Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to backgroundColor[0],   // 右上
        0.5f to backgroundColor[1],     // 中间
        1.0f to backgroundColor[2]  // 左下
    ),
    start = Offset(Float.POSITIVE_INFINITY, 0f),   // 右上角
    end   = Offset(0f, Float.POSITIVE_INFINITY)    // 左下角
).also {
    logger.debug("theme backgroundBrush built, stops={}", backgroundColor.size)
}