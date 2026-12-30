package org.pcl_je

import org.apache.logging.log4j.Level
import org.apache.logging.log4j.core.LogEvent
import org.apache.logging.log4j.core.impl.Log4jLogEvent
import org.apache.logging.log4j.core.layout.PatternLayout
import org.apache.logging.log4j.message.SimpleMessage
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 回归：仓库曾经没有任何 log4j2.xml，500+ 条日志的级别与格式全都不生效。 */
class LoggingConfigTest {

    private fun configText(): String {
        val stream = assertNotNull(
            javaClass.classLoader.getResourceAsStream("log4j2.xml"),
            "classpath 上找不到 log4j2.xml"
        )
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    @Test
    fun log4jConfigurationIsOnClasspath() {
        val text = configText()
        assertTrue(text.contains("PatternLayout"), "log4j2.xml 应配置 PatternLayout")
        assertTrue(text.contains("<Root level=\"info\">"), "log4j2.xml 应把 root level 设为 info")
    }

    @Test
    fun patternLayoutMatchesDocumentedFormat() {
        val pattern = Regex("""pattern="([^"]+)"""").find(configText())!!.groupValues[1]
        val layout = PatternLayout.newBuilder().setPattern(pattern).build()
        val event: LogEvent = Log4jLogEvent.newBuilder()
            .setLoggerName("Core")
            .setLoggerFqcn("org.pcl_je.LoggingConfigTest")
            .setLevel(Level.INFO)
            .setMessage(SimpleMessage("TEST_LOG"))
            .setTimeMillis(0L)
            .build()
        val rendered = layout.toSerializable(event)
        // 期望：@Core [Xxx.yyy:12 INFO](2026-12-26 13:52:05'214) TEST_LOG
        val format = Regex("""@Core \[.+ \w+]\(\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}'\d{3}\) TEST_LOG\r?\n""")
        assertTrue(format.matches(rendered), "日志格式与文档规范不一致：$rendered")
    }
}
