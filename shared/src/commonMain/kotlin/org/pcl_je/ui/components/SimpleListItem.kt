package org.pcl_je.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutExpo
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.ui.theme.longMaoBlue
import org.pcl_je.ui.theme.textColor

private val logger: Logger = LogManager.getLogger("Core")

@Composable
fun SimpleListItem(onClick: () -> Unit, text: String, selected: Boolean = false, modifier: Modifier = Modifier.width(130.dp).height(30.dp), selectorHeight:Dp = 20.dp, shape: Shape = RoundedCornerShape(bottomEnd = 5.dp, topEnd = 5.dp)) {
    logger.trace("SimpleListItem composed text={} selected={}", text, selected)

    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val targetOffset =  if (selected) 0.dp else (-10).dp

    val widthAnim = remember { Animatable(0.dp, Dp.VectorConverter) }
    LaunchedEffect(targetOffset) {
        logger.debug("SimpleListItem offset animation start text={} selected={} target={}", text, selected, targetOffset)
        widthAnim.animateTo(
            targetValue = targetOffset,
            animationSpec = tween(220, easing = EaseInOutExpo)
        )
    }

    Box(modifier.onSizeChanged {sizePx = it}) {
        Box(
            modifier = Modifier
                    .padding(horizontal = 5.dp)
                    .width(5.dp)
                    .height(selectorHeight)
                    .offset(x=(-6).dp + widthAnim.value)
                    .clip(RoundedCornerShape(0.dp,4.dp,4.dp,0.dp))
                    .background(PclControlPalette.accent)
                    .align(Alignment.CenterStart)
        )
        Button(
            onClick = {
                logger.debug("SimpleListItem clicked text={} selected={}", text, selected)
                onClick()
            },
            text = text,
            width = with(density) {sizePx.width.toDp()},
            height = with(density) {sizePx.height.toDp()},
            modifier = Modifier
                .padding(vertical = 5.dp)
                .fillMaxWidth(),
            backgroundColor = Color.Transparent,
            borderColor = Color(0),
            hoverColor = longMaoBlue.copy(alpha = 0.3f),
            hoverExpandMillis = 80,
            shape = shape,
            textColor = if (selected) PclControlPalette.accent else textColor
        )
    }
}