package org.pcl_je.ui.functions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

fun Color.lighten(fraction: Float): Color {
    if (fraction !in 0f..1f) {
        logger.warn("color lighten called with invalid fraction: $fraction")
    }
    logger.trace("color lighten, fraction={}, base={}", fraction, this)
    require(fraction in 0f..1f) { "fraction 必须在 0..1 之间，当前=$fraction" }
    return lerp(this, Color.White, fraction)
}


fun Color.darken(fraction: Float): Color {
    if (fraction !in 0f..1f) {
        logger.warn("color darken called with invalid fraction: $fraction")
    }
    logger.trace("color darken, fraction={}, base={}", fraction, this)
    require(fraction in 0f..1f) { "fraction 必须在 0..1 之间，当前=$fraction" }
    return lerp(this, Color.Black, fraction)
}