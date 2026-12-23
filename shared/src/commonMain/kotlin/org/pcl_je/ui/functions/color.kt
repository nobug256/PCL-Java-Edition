package org.pcl_je.ui.functions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

fun Color.lighten(fraction: Float): Color {
    require(fraction in 0f..1f) { "fraction 必须在 0..1 之间，当前=$fraction" }
    return lerp(this, Color.White, fraction)
}


fun Color.darken(fraction: Float): Color {
    require(fraction in 0f..1f) { "fraction 必须在 0..1 之间，当前=$fraction" }
    return lerp(this, Color.Black, fraction)
}