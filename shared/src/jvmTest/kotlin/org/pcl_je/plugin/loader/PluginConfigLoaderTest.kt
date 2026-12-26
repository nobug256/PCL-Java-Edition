package org.pcl_je.plugin.loader

import org.pcl_je.plugin.PluginLoadConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PluginConfigLoaderTest {

    @Test
    fun fullConfigIsParsed() {
        val json = """
            {
              "scanClasspath": false,
              "scanPackages": ["com.example", "org.other"],
              "pluginDirectories": ["mods", "extensions"],
              "explicitPlugins": ["com.example.PluginA"],
              "disabledPlugins": ["com.example.Noisy"],
              "discoverContributions": false,
              "pluginDataDirectory": "data/plugins",
              "failOnError": true
            }
        """.trimIndent()
        val config = PluginConfigLoader.parse(json, log = {})
        assertEquals(false, config.scanClasspath)
        assertEquals(listOf("com.example", "org.other"), config.scanPackages)
        assertEquals(listOf("mods", "extensions"), config.pluginDirectories)
        assertEquals(listOf("com.example.PluginA"), config.explicitPlugins)
        assertEquals(listOf("com.example.Noisy"), config.disabledPlugins)
        assertEquals(false, config.discoverContributions)
        assertEquals("data/plugins", config.pluginDataDirectory)
        assertTrue(config.failOnError)
    }

    @Test
    fun partialConfigKeepsDefaults() {
        val config = PluginConfigLoader.parse("""{ "failOnError": true }""", log = {})
        val defaults = PluginLoadConfig.DEFAULT
        assertTrue(config.failOnError)
        assertEquals(defaults.scanClasspath, config.scanClasspath)
        assertEquals(defaults.scanPackages, config.scanPackages)
        assertEquals(defaults.pluginDirectories, config.pluginDirectories)
        assertEquals(defaults.discoverContributions, config.discoverContributions)
        assertEquals(defaults.pluginDataDirectory, config.pluginDataDirectory)
    }

    @Test
    fun invalidJsonFallsBackToDefaults() {
        val config = PluginConfigLoader.parse("{ not valid json", log = {})
        assertEquals(PluginLoadConfig.DEFAULT, config)
    }

    @Test
    fun nonObjectRootFallsBackToDefaults() {
        val config = PluginConfigLoader.parse("[1, 2, 3]", log = {})
        assertEquals(PluginLoadConfig.DEFAULT, config)
    }

    @Test
    fun unknownKeysAreIgnored() {
        val config = PluginConfigLoader.parse("""{ "unknownField": 1, "failOnError": true }""", log = {})
        assertTrue(config.failOnError)
        assertFalse(config == PluginLoadConfig.DEFAULT)
    }
}
