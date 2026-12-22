package org.pcl_je.ui.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.pcl_je.ui.components.Button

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

    }
}