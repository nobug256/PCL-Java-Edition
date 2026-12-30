package org.pcl_je.launcherMc

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals

class VersionJsonMergeTest {

    private fun json(text: String): JsonObject = JsonParser.parseString(text).asJsonObject

    private fun libraryNames(merged: JsonObject): List<String> =
        merged.getAsJsonArray("libraries").map { it.asJsonObject.get("name").asString }

    /**
     * 回归：去重键曾经是含版本号的完整 name，父子同名库的两个版本会同时进 classpath。
     */
    @Test
    fun childVersionOfSameLibraryReplacesParentVersion() {
        val parent = json(
            """{"id":"1.21.1","libraries":[{"name":"com.example:lib:1.0"},{"name":"org.lwjgl:lwjgl:3.3.3"},{"name":"org.lwjgl:lwjgl:3.3.3:natives-windows"}]}"""
        )
        val child = json(
            """{"id":"fabric-loader-1.21.1","inheritsFrom":"1.21.1","libraries":[{"name":"com.example:lib:2.0"}]}"""
        )

        assertEquals(
            listOf(
                "com.example:lib:2.0",
                "org.lwjgl:lwjgl:3.3.3",
                "org.lwjgl:lwjgl:3.3.3:natives-windows"
            ),
            libraryNames(mergeVersionJson(parent, child))
        )
    }

    /** 不同 classifier、不同 artifact 的库不能互相覆盖。 */
    @Test
    fun classifiersAndDifferentArtifactsAreKeptSeparately() {
        val parent = json("""{"libraries":[{"name":"org.lwjgl:lwjgl:3.3.3"}]}""")
        val child = json(
            """{"libraries":[{"name":"org.lwjgl:lwjgl:3.3.3:natives-windows"},{"name":"org.lwjgl:lwjgl-glfw:3.3.3"}]}"""
        )

        assertEquals(
            listOf(
                "org.lwjgl:lwjgl:3.3.3",
                "org.lwjgl:lwjgl:3.3.3:natives-windows",
                "org.lwjgl:lwjgl-glfw:3.3.3"
            ),
            libraryNames(mergeVersionJson(parent, child))
        )
    }
}
