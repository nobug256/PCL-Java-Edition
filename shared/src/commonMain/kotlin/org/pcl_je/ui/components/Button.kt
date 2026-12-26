package org.pcl_je.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.ui.graphics.svgStringToPainter

private val logger: Logger = LogManager.getLogger("Core")

/**
 * @param modifier   width 和 height  modifier 在此没有实际作用，定义宽高请使用 width 和 height
 * @param height    高
 * @param width     宽
 **/
@Composable
fun Button(
    onClick: () -> Unit,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    text: String,
    textColor: Color = Color(0xffffffff),
    textHoverColor: Color? = null,
    textFontSize: TextUnit = TextUnit.Unspecified,
    autoSize: TextAutoSize? = null,
    textFontStyle: FontStyle? = null,
    textFontWeight: FontWeight? = null,
    textFontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,

    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = Color.White.copy(alpha = 0.12f),
    pressColor: Color = Color.White.copy(alpha = 0.24f),

    borderColor: Color = Color.White.copy(alpha = 0.9f),
    borderHoverColor: Color = borderColor,
    borderWidth: Dp = 1.dp,

    shape: Shape = RoundedCornerShape(10.dp),
    hoverExpandMillis: Int = 100,

    svgStr: String? = null,
    svgWidth: Float? = null,
    svgHeight: Float? = null,
    svgTintColor: Color = Color(0xffffffff),
    svgPadding: Dp = 5.dp
) {
    var hoverProgress by remember { mutableFloatStateOf(0f) }
    logger.trace("Button composed text={} width={} height={} hasSvg={}", text, width, height, svgWidth != null)
    RippleBox(
        modifier = modifier.width(if (svgWidth != null) svgWidth.dp+svgPadding+width else width).height(height),
        onClick = {
            logger.debug("Button clicked text={}", text)
            onClick()
        },
        backgroundColor = backgroundColor,
        hoverColor = hoverColor,
        pressColor = pressColor,
        borderColor = borderColor,
        borderHoverColor = borderHoverColor,
        borderWidth = borderWidth,
        shape = shape,
        hoverExpandMillis = hoverExpandMillis,
        onHover = {
            hover ->
            logger.trace("Button hover text={} progress={}", text, hover)
            hoverProgress = hover
        }
    ) {

        val currentTextColor = if (textHoverColor != null) {
            lerp(textColor, textHoverColor, hoverProgress.coerceIn(0f, 1f))
        } else {
            textColor
        }

        Text(text = text,
            color = currentTextColor,
            fontSize = textFontSize,
            fontWeight = textFontWeight,
            fontFamily = textFontFamily,
            autoSize = autoSize,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            style = style,
            letterSpacing = letterSpacing,
            fontStyle = textFontStyle,
            onTextLayout = onTextLayout,
            modifier = Modifier.align(if(svgWidth==null) Alignment.Center else Alignment.CenterEnd).padding(end = if(svgWidth!=null) svgPadding*3 else 0.dp)
        )

        if (svgWidth != null && svgHeight != null && svgStr != null) {
            Image(
                painter = svgStringToPainter(
                    svg = svgStr,
                    width = svgWidth,
                    height = svgHeight
                ),
                contentDescription = "",
                colorFilter = ColorFilter.tint(
                    svgTintColor
                ),
                modifier = Modifier
                    .padding(start = svgPadding*2)
                    .size(svgWidth.dp, svgHeight.dp)
                    .align(Alignment.CenterStart)
            )
        }
    }
}