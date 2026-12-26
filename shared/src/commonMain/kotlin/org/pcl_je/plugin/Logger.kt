package org.pcl_je.plugin

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

/** 已弃用 替换为项目日志库。 */
@Deprecated(message = "Please Using Apache.logging.log4j")
class PluginLogger(private val pluginId: String) {
    fun info(message: String) {
        println("[plugin:$pluginId] $message")
        logger.trace("PluginLogger.info[{}]: {}", pluginId, message)
    }

    fun warn(message: String) {
        println("[plugin:$pluginId][WARN] $message")
        logger.warn("PluginLogger.warn[$pluginId]: $message")
    }

    fun error(message: String, cause: Throwable? = null) {
        println("[plugin:$pluginId][ERROR] $message")
        if (cause != null) {
            logger.error("PluginLogger.error[$pluginId]: $message", cause)
            cause.printStackTrace()
        } else {
            logger.error("PluginLogger.error[$pluginId]: $message")
        }
    }
}