package org.pcl_je.plugin

import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConfigTest {

    private inline fun withTempDir(block: (Path) -> Unit) {
        val dir = createTempDirectory("pcl-config-test")
        try {
            block(dir)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun nestedAssignmentAndTypedAccess() = withTempDir { dir ->
        val file = dir.resolve("config.json")
        val config = Config(file)

        config["test"]["a1"] = json(
            "a" to 1,
            "b" to 2.1f,
            "c" to 2.55,
            "d" to "str",
            "e" to 12355346745L
        )

        assertEquals(1, config["test"]["a1"]["a"].toInt)
        assertEquals(12355346745L, config["test"]["a1"]["e"].toLong)
        assertEquals(2.1f, config["test"]["a1"]["b"].toFloat)
        assertEquals(2.55, config["test"]["a1"]["c"].toDouble)
        assertEquals("str", config["test"]["a1"]["d"].toStr)
        assertEquals(1, config["test"]["a1"]["missing"].toInt(1))
        assertNull(config["test"]["a1"]["missing"].toIntOrNull())
        assertTrue(config["test"]["a1"]["a"].exists)
        assertTrue(config["test"]["a1"]["a"].isPrimitive)
        assertFalse(config["test"]["none"].exists)
        assertTrue(config.toJsonObject().getAsJsonObject("test").getAsJsonObject("a1").has("a"))

        // 写操作自动落盘，重新构造可读回
        val reloaded = Config(file)
        assertEquals(1, reloaded["test"]["a1"]["a"].toInt)

        // 小数 / 越界 / 非数字不能转 Int -> TypeError
        assertFailsWith<TypeError> { config["test"]["a1"]["b"].toInt }
        assertFailsWith<TypeError> { config["test"]["a1"]["c"].toInt }
        assertFailsWith<TypeError> { config["test"]["a1"]["d"].toInt }
        assertFailsWith<TypeError> { config["test"]["a1"]["b"].toLong }
    }

    @Test
    fun arrayAssignmentAndRemoval() = withTempDir { dir ->
        val config = Config(dir.resolve("config.json"))

        config["list"][0] = "a"
        config["list"][2] = "c"

        assertEquals("a", config["list"][0].toStr)
        assertTrue(config["list"][1].isNull)
        assertEquals("c", config["list"][2].toStr)
        assertEquals(3, config["list"].size)
        assertTrue(0 in config["list"])
        assertFalse(3 in config["list"])

        assertTrue(config["list"].remove(0))
        assertEquals(2, config["list"].size)
        assertEquals("c", config["list"][1].toStr)

        assertTrue(config.remove("list"))
        assertFalse("list" in config)
        assertFalse(config["list"].exists)
    }

    @Test
    fun replaceRootReloadAndClear() = withTempDir { dir ->
        val file = dir.resolve("config.json")
        val config = Config(file)

        config.set(json("a" to 1, "b" to 2.4))
        assertEquals("{\"a\":1,\"b\":2.4}", config.toString())

        file.writeText("""{"a": 7, "nested": {"flag": true}}""")
        config.reload()
        assertEquals(7, config["a"].toInt)
        assertTrue(config["nested"]["flag"].toBoolean)

        config.clear()
        assertEquals(0, config.size)
        assertFalse("a" in config)
    }

    @Test
    fun pathTypeMismatchThrowsTypeError() = withTempDir { dir ->
        val config = Config(dir.resolve("config.json"))
        config["x"] = 1

        assertFailsWith<TypeError> { config["x"]["y"] = 2 }
        assertFailsWith<TypeError> { config["x"]["y"].toInt }
    }

    @Test
    fun invalidRootJsonFails() = withTempDir { dir ->
        val file = dir.resolve("broken.json")
        file.writeText("{not json")
        assertFailsWith<ConfigException> { Config(file) }

        val arrayFile = dir.resolve("array.json")
        arrayFile.writeText("[1, 2, 3]")
        assertFailsWith<ConfigException> { Config(arrayFile) }
    }

    @Test
    fun jsonHelperKeepsTypes() {
        val text = json(
            "a1" to json("a" to "1"),
            "a2" to 1.4f,
            "a3" to 124236457L,
            "a4" to 12345,
            "a5" to json("1" to json("1" to 1))
        ).toString()

        assertTrue(text.contains("\"a2\":1.4"))
        assertTrue(text.contains("\"a3\":124236457"))
        assertTrue(text.contains("\"a4\":12345"))
        assertTrue(text.contains("\"a5\":{\"1\":{\"1\":1}}"))
    }
    /**
     * 回归：临时文件名曾经固定为 <config.json>.tmp，两个 Config 实例（或并发写）会互相踩到：
     * 后写者覆盖前者的内容，先 mover 的那一方还会让另一方 Files.move 抛 NoSuchFileException。
     */
    @Test
    fun concurrentWritesFromSeparateInstancesDoNotThrowOrLeaveTempFiles() = withTempDir { dir ->
        val file = dir.resolve("config.json")
        val threads = 4
        val writesPerThread = 25
        val errors = java.util.concurrent.ConcurrentLinkedQueue<Throwable>()
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val start = CountDownLatch(1)
            val tasks = (0 until threads).map { t ->
                pool.submit {
                    start.await()
                    try {
                        val config = Config(file)
                        repeat(writesPerThread) { i -> config["w$t"]["i$i"] = i }
                    } catch (e: Throwable) {
                        errors += e
                    }
                }
            }
            start.countDown()
            tasks.forEach { it.get(30, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }

        assertTrue(errors.isEmpty(), "并发写配置时抛异常: " + errors.joinToString { it.toString() })
        // 落盘结果必须始终是合法 JSON
        val parsed = JsonParser.parseString(file.toFile().readText(Charsets.UTF_8))
        assertTrue(parsed.isJsonObject)
        // 写完后不能留下 .tmp 残骸
        val leftovers = Files.list(dir).use { s -> s.filter { it.fileName.toString().endsWith(".tmp") }.count() }
        assertEquals(0L, leftovers, "残留临时文件")
    }
}
