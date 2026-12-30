package org.pcl_je.launcherMc

import java.io.File
import java.nio.file.Files
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LauncherVersionTest {

    private fun tempRoot(): File = Files.createTempDirectory("pcl-je-launcher-test").toFile()

    private fun makeVersionDir(versionsDir: File, id: String): File =
        File(versionsDir, id).apply { mkdirs() }

    private fun writeVersionJson(dir: File, id: String, json: String = """{"id":"$id","type":"release","mainClass":"net.minecraft.client.main.Main"}""") {
        File(dir, "$id.json").writeText(json, Charsets.UTF_8)
    }

    private fun writeVersionJar(dir: File, id: String) {
        File(dir, "$id.jar").writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
    }

    @Test
    fun getVersionListOnlyReturnsFoldersWithMatchingJsonAndJar() {
        val root = tempRoot()
        try {
            val versionsDir = File(root, "versions")

            val good = makeVersionDir(versionsDir, "1.21.1")
            writeVersionJson(good, "1.21.1")
            writeVersionJar(good, "1.21.1")

            val noJar = makeVersionDir(versionsDir, "no-jar")
            writeVersionJson(noJar, "no-jar")

            val noJson = makeVersionDir(versionsDir, "no-json")
            writeVersionJar(noJson, "no-json")

            // 文件名与文件夹名不一致：不算可启动
            val mismatched = makeVersionDir(versionsDir, "mismatched")
            File(mismatched, "other.json").writeText("""{"id":"mismatched"}""")
            File(mismatched, "other.jar").writeBytes(byteArrayOf())

            // JSON 损坏：不算可启动
            val broken = makeVersionDir(versionsDir, "broken")
            File(broken, "broken.json").writeText("{not json")
            writeVersionJar(broken, "broken")

            val launchable = getVersionList(versionsDir)
            assertEquals(listOf("1.21.1"), launchable.map { it.id })
            val info = launchable.single()
            assertTrue(info.launchable)
            assertEquals("release", info.type)
            assertEquals("net.minecraft.client.main.Main", info.mainClass)
            assertTrue(isLaunchableVersionDir(good))
            assertFalse(isLaunchableVersionDir(noJar))

            val all = getVersionList(versionsDir, onlyLaunchable = false)
            assertEquals(
                listOf("1.21.1", "broken", "mismatched", "no-jar", "no-json"),
                all.map { it.id }
            )
            assertEquals(1, all.count { it.launchable })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun versionSettingsRoundTripAndUpdate() {
        val root = tempRoot()
        try {
            val versionsDir = File(root, "versions")
            val versionDir = makeVersionDir(versionsDir, "1.21.1")
            writeVersionJson(versionDir, "1.21.1")
            writeVersionJar(versionDir, "1.21.1")

            assertEquals(VersionSettings(), loadVersionSettings(versionDir))
            assertFalse(versionSettingsFile(versionDir).exists())

            val updated = updateVersionSettings(versionsDir, "1.21.1") {
                it.copy(
                    minMemoryMb = 512,
                    maxMemoryMb = 8192,
                    javaPath = " C:/jdk/bin/java.exe ",
                    width = 1280,
                    height = 720,
                    fullscreen = true,
                    gameDir = " /tmp/game ",
                    isolateGameDir = false,
                    jvmArgs = listOf(" -XX:+UseG1GC ", ""),
                    gameArgs = listOf("--demo")
                )
            }
            assertEquals(512, updated.minMemoryMb)
            assertEquals(8192, updated.maxMemoryMb)
            assertEquals("C:/jdk/bin/java.exe", updated.javaPath)
            assertEquals(listOf("-XX:+UseG1GC"), updated.jvmArgs)
            assertEquals(listOf("--demo"), updated.gameArgs)
            assertEquals(1280, updated.width)
            assertEquals(720, updated.height)
            assertTrue(updated.fullscreen)
            assertEquals("/tmp/game", updated.gameDir)
            assertEquals(false, updated.isolateGameDir)
            assertTrue(versionSettingsFile(versionDir).isFile)
            assertEquals(updated, loadVersionSettings(versionDir))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun versionSettingsAreClampedAndFallBackOnBrokenJson() {
        val root = tempRoot()
        try {
            val versionDir = File(root, "versions/1.21.1").apply { mkdirs() }

            val saved = saveVersionSettings(
                versionDir,
                VersionSettings(minMemoryMb = 9000, maxMemoryMb = 8192, width = -1, height = 0)
            )
            val loaded = loadVersionSettings(versionDir)
            assertEquals(8192, loaded.minMemoryMb)
            assertEquals(8192, loaded.maxMemoryMb)
            assertEquals(null, loaded.width)
            assertEquals(null, loaded.height)
            assertTrue(saved.isFile)

            versionSettingsFile(versionDir).writeText("{ broken")
            assertEquals(VersionSettings(), loadVersionSettings(versionDir))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun gameDirIsolateDetectionAndResolution() {
        val root = tempRoot()
        try {
            val versionsDir = File(root, "versions")
            val isolated = makeVersionDir(versionsDir, "BC-26.3")
            writeVersionJson(isolated, "BC-26.3")
            writeVersionJar(isolated, "BC-26.3")
            File(isolated, "mods").mkdirs()
            File(isolated, "options.txt").writeText("fov:0.0")

            val shared = makeVersionDir(versionsDir, "1.21.1")
            writeVersionJson(shared, "1.21.1")
            writeVersionJar(shared, "1.21.1")

            assertTrue(detectIsolatedGameDir(isolated))
            assertFalse(detectIsolatedGameDir(shared))
            assertTrue(getVersion(versionsDir, "BC-26.3")!!.isolatedGameDir)
            assertFalse(getVersion(versionsDir, "1.21.1")!!.isolatedGameDir)

            // 自动判定
            assertEquals(isolated, resolveGameDir(versionsDir, isolated))
            assertEquals(root, resolveGameDir(versionsDir, shared))

            // 版本设置覆盖：强制关闭隔离 / 强制开启 / 显式目录
            assertEquals(root, resolveGameDir(versionsDir, isolated, VersionSettings(isolateGameDir = false)))
            assertEquals(shared, resolveGameDir(versionsDir, shared, VersionSettings(isolateGameDir = true)))
            val custom = File(root, "custom-game")
            assertEquals(custom, resolveGameDir(versionsDir, isolated, VersionSettings(gameDir = custom.absolutePath)))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun parseJavaMajorVersionHandlesLegacyAndModern() {
        assertEquals(8, parseJavaMajorVersion("1.8.0_451"))
        assertEquals(17, parseJavaMajorVersion("17.0.12"))
        assertEquals(21, parseJavaMajorVersion("21.0.3"))
        assertEquals(25, parseJavaMajorVersion("25"))
        assertEquals(25, parseJavaMajorVersion("25-ea+37"))
        assertEquals(null, parseJavaMajorVersion("not-a-version"))
    }

    @Test
    fun explicitJavaPathWinsOverAutoSelection() {
        val root = tempRoot()
        try {
            val chosen = resolveJavaExecutable(
                gameRoot = root,
                requiredMajor = 25,
                settings = VersionSettings(javaPath = "C:/not/real/bin/java"),
                explicit = "java"
            )
            assertEquals("java", chosen)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun offlineUuidIsStableAndVersion3() {
        val a = offlineUuid("Steve")
        val b = offlineUuid("Steve")
        assertEquals(a, b)
        assertEquals(3, UUID.fromString(a).version())
        assertNotNull(UUID.fromString(a))
    }

    @Test
    fun inheritingVersionWithoutOwnJarIsLaunchable() {
        val root = tempRoot()
        try {
            val versionsDir = File(root, "versions")
            writeVersionJson(makeVersionDir(versionsDir, "1.21.1"), "1.21.1")
            writeVersionJar(File(versionsDir, "1.21.1"), "1.21.1")

            // Fabric / NeoForge 这类继承版本只有 json，客户端 jar 在父版本目录里
            val loader = makeVersionDir(versionsDir, "fabric-loader-0.16.14-1.21.1")
            writeVersionJson(
                loader,
                "fabric-loader-0.16.14-1.21.1",
                """{"id":"fabric-loader-0.16.14-1.21.1","type":"release","inheritsFrom":"1.21.1","mainClass":"net.fabricmc.loader.impl.launch.knot.KnotClient"}"""
            )
            assertTrue(isLaunchableVersionDir(loader))
            assertTrue(getVersion(versionsDir, "fabric-loader-0.16.14-1.21.1")!!.launchable)
            assertEquals(
                listOf("1.21.1", "fabric-loader-0.16.14-1.21.1"),
                getVersionList(versionsDir).map { it.id }
            )

            // 只有 json、没有 inheritsFrom 的目录仍然不可启动
            val standalone = makeVersionDir(versionsDir, "standalone")
            writeVersionJson(standalone, "standalone")
            assertFalse(isLaunchableVersionDir(standalone))
            assertFalse(getVersion(versionsDir, "standalone")!!.launchable)
        } finally {
            root.deleteRecursively()
        }
    }
}
