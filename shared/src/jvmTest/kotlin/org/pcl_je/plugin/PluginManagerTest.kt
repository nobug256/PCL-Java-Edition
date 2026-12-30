package org.pcl_je.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PluginManagerTest {

    @Test
    fun pluginDataDirKeepsNormalIds() {
        assertEquals("plugin-data/com.example_demo", PluginManager.pluginDataDir("plugin-data", "com.example:demo"))
        assertEquals("plugin-data/pcl_builtin", PluginManager.pluginDataDir("plugin-data", "pcl:builtin"))
        assertEquals("plugin-data/a_b", PluginManager.pluginDataDir("plugin-data", "a/b"))
        assertEquals("plugin-data/x", PluginManager.pluginDataDir("plugin-data/", "x"))
    }

    /** 插件 ID 来自插件自己，`..` 这类纯点名字不能变成路径段。 */
    @Test
    fun pluginDataDirRejectsDotOnlyIds() {
        for (id in listOf(".", "..", "...", "....", "/", "///", "")) {
            val dir = PluginManager.pluginDataDir("plugin-data", id)
            val segment = dir.substringAfterLast('/')
            assertTrue(segment.isNotEmpty(), "id=$id 产出了空目录名")
            assertFalse(segment.all { it == '.' }, "id=$id 产出了纯点路径段: $dir")
            assertFalse(segment.contains('/'), "id=$id 产出了路径分隔符: $dir")
            assertFalse(segment.contains('\\'), "id=$id 产出了路径分隔符: $dir")
            assertEquals("plugin-data", dir.substringBeforeLast('/'), "id=$id 逃出了数据根目录: $dir")
        }
    }
}
