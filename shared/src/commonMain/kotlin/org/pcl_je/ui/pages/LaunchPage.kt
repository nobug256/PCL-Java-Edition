package org.pcl_je.ui.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.pcl_je.ui.components.Button
import org.pcl_je.ui.components.PclControlPalette
import org.pcl_je.ui.functions.darken
import org.pcl_je.ui.functions.lighten

@Composable
fun LaunchPage() {
    Box(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = {},
            text = "Button1",
            width = 100.dp,
            height = 60.dp,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun LaunchPageSideBar() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().height(120.dp).align(Alignment.BottomCenter)) {
            Button(text="启动游戏",
                width = 260.dp,
                height = 50.dp,
                onClick = {},
                modifier = Modifier.align(Alignment.TopCenter),
                shape= RoundedCornerShape(5.dp),
                borderColor = PclControlPalette.accent.lighten(0.4f),
                textColor = PclControlPalette.accent.lighten(0.4f),
                hoverColor = PclControlPalette.accent.darken(0.8f).copy(alpha = 0.5f),
                borderHoverColor = PclControlPalette.accent.darken(0.2f),
                textHoverColor = PclControlPalette.accent.darken(0.2f)
            )
            Row(
                modifier = Modifier.padding(5.dp).align(Alignment.BottomCenter)
            ) {
                Button(text="实例选择",
                    width = 260.dp / 2 - 5.dp,
                    height = 36.dp,
                    onClick = {},
                    modifier = Modifier
                        .padding(bottom = 20.dp, end = 5.dp)
                    ,
                    shape= RoundedCornerShape(5.dp),
                    hoverColor = PclControlPalette.accent.darken(0.8f).copy(alpha = 0.5f),
                    borderHoverColor = PclControlPalette.accent.darken(0.2f),
                    textHoverColor = PclControlPalette.accent.darken(0.2f)
                )
                Button(text="实例设置",
                    width = 260.dp / 2 - 5.dp,
                    height = 36.dp,
                    onClick = {},
                    modifier = Modifier
                        .padding(bottom = 20.dp, start = 5.dp, end = 5.dp)
                    ,
                    shape= RoundedCornerShape(5.dp),
                    hoverColor = PclControlPalette.accent.darken(0.8f).copy(alpha = 0.5f),
                    borderHoverColor = PclControlPalette.accent.darken(0.2f),
                    textHoverColor = PclControlPalette.accent.darken(0.2f)
                )
            }

        }
    }
}