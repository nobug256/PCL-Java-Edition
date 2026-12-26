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
fun DownloadPage() {
    logger.trace("DownloadPage composing")
    Box(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = { logger.debug("DownloadPage button clicked: Button2") },
            text = "Button2",
            width = 100.dp,
            height = 60.dp,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun DownloadPageSideBar() {
    logger.trace("DownloadPageSideBar composing")
    Box(modifier = Modifier.fillMaxSize()) {

    }
}