package org.pcl_je.ui.functions

import java.nio.file.Path
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

operator fun Path.div(other: String): Path {
    logger.trace("path resolve: {} / {}", this, other)
    return resolve(other)
}

operator fun Path.div(other: Path): Path {
    logger.trace("path resolve: {} / {}", this, other)
    return resolve(other)
}

val p = Path.of("config") / "test" / "test.json"