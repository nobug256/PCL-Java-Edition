package org.pcl_je.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.ui.theme.longMaoBlue

private val logger: Logger = LogManager.getLogger("Core")

/**
 * 自定义控件库统一使用的配色与尺寸。
 *
 * 这里只放控件自身的表面色、边框色等派生色，基础主题色仍以 [org.pcl_je.ui.theme] 为准。
 */
object PclControlPalette {
    init {
        logger.debug("PclControlPalette initialized, control tokens loaded")
    }

    val accent: Color = longMaoBlue
    @Suppress("unused")
    val surface: Color = Color(0xFF_20_23_2B)
    val surfaceRaised: Color = Color(0xFF_2A_2D_37)
    val field: Color = Color(0xFF_1A_1D_25)
    val fieldFocused: Color = Color(0xFF_1F_23_2D)
    val dialogSurface: Color = Color(0xFF_2E2E2E)

    val border: Color = Color(0x24_FF_FF_FF)
    val borderHover: Color = Color(0x52_FF_FF_FF)
    val textSecondary: Color = Color(0xB0_FF_FF_FF)
    val textMuted: Color = Color(0x70_FF_FF_FF)
    val danger: Color = Color(0xFF_E2_5C_5C)
}

internal val PclControlShape = RoundedCornerShape(8.dp)