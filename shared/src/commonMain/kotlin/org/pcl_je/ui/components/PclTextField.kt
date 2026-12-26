package org.pcl_je.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/**
 * PCL 风格单行文本输入框。
 *
 * @param value 输入内容
 * @param onValueChange 输入变化回调
 * @param label 可选的输入框上方标签
 * @param placeholder 占位文字
 * @param isError 是否显示错误边框
 * @param leadingIcon 可选的左侧图标
 * @param trailingIcon 可选的右侧图标
 */
@Suppress("DEPRECATION")
@Composable
fun PclTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    logger.trace("PclTextField composed label={} enabled={} readOnly={} isError={} valueLength={}", label, enabled, readOnly, isError, value.length)
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> PclControlPalette.danger
            focused -> PclControlPalette.accent
            hovered && enabled -> PclControlPalette.borderHover
            else -> PclControlPalette.border
        },
        animationSpec = tween(140),
        label = "textFieldBorder"
    )
    val backgroundColor by animateColorAsState(
        targetValue = if (focused) PclControlPalette.fieldFocused else PclControlPalette.field,
        animationSpec = tween(140),
        label = "textFieldBackground"
    )

    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                color = if (enabled) PclControlPalette.textSecondary else PclControlPalette.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp
            )
            Spacer(Modifier.height(6.dp))
        }

        BasicTextField(
            value = value,
            onValueChange = { newValue ->
                logger.debug("PclTextField value changed label={} length={}", label, newValue.length)
                onValueChange(newValue)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .hoverable(interactionSource, enabled = enabled),
            enabled = enabled,
            readOnly = readOnly,
            singleLine = true,
            textStyle = TextStyle(
                color = if (enabled) Color.White else PclControlPalette.textMuted,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            cursorBrush = SolidColor(PclControlPalette.accent),
            interactionSource = interactionSource,
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(backgroundColor, PclControlShape)
                        .border(1.dp, borderColor, PclControlShape)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                color = PclControlPalette.textMuted,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                    if (trailingIcon != null) {
                        Spacer(Modifier.width(8.dp))
                        trailingIcon()
                    }
                }
            }
        )
    }
}