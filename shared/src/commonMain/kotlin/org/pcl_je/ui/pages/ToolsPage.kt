package org.pcl_je.ui.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.pcl_je.ui.components.Button

private val logger: Logger = LogManager.getLogger("Core")

@Composable
fun ToolsPage() {
    logger.trace("ToolsPage composing")
    Box(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = { logger.debug("ToolsPage button clicked: Button4") },
            text = "Button4",
            width = 100.dp,
            height = 60.dp,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun ToolsPageSideBar() {
    logger.trace("ToolsPageSideBar composing")
    Box(modifier = Modifier.fillMaxSize()) {

    }
}