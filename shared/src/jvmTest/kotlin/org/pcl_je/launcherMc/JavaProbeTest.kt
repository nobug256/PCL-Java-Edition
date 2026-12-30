package org.pcl_je.launcherMc

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JavaProbeTest {

    @Test
    fun parsesMajorVersionOfCurrentJava() {
        val exeName = if (isWindows()) "java.exe" else "java"
        val exe = File(File(System.getProperty("java.home"), "bin"), exeName)
        assertTrue(exe.isFile, "找不到当前 JVM 的可执行文件: $exe")
        assertEquals(Runtime.version().feature(), probeJavaMajorVersion(exe.absolutePath))
    }

    /**
     * 回归：旧实现先 readText() 再 waitFor()，卡死的进程会让 readText 永远阻塞，
     * waitFor 的超时分支根本到不了。
     */
    @Test
    fun hangingExecutableTimesOutInsteadOfBlockingForever() {
        val dir = Files.createTempDirectory("pcl-java-probe").toFile()
        try {
            val script = File(dir, if (isWindows()) "hang.bat" else "hang.sh")
            // 自旋而不是 sleep：不留下占着 stdout 管道的子进程
            if (isWindows()) {
                script.writeText("@echo off\r\n:loop\r\ngoto loop\r\n", Charsets.UTF_8)
            } else {
                script.writeText("#!/bin/sh\nwhile true; do :; done\n", Charsets.UTF_8)
                script.setExecutable(true)
            }
            val startedAt = System.currentTimeMillis()
            assertNull(probeJavaMajorVersion(script.absolutePath, timeoutMillis = 300))
            val elapsed = System.currentTimeMillis() - startedAt
            assertTrue(elapsed < 10_000, "探测应在超时后立即返回，实际耗时 ${elapsed}ms")
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun missingExecutableReturnsNull() {
        assertNull(probeJavaMajorVersion(File("no-such-java-exe").absolutePath, timeoutMillis = 1_000))
    }

    private fun isWindows(): Boolean = System.getProperty("os.name").orEmpty().lowercase().contains("win")
}
