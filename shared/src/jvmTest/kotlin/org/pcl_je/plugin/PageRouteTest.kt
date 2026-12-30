package org.pcl_je.plugin

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageRouteTest {

    /**
     * 回归：计数器曾是无同步的 `counter += 1`，并发构造路由会拿到重复的 instanceId，
     * 而 instanceId 是 DefaultPageNavigator.scopes 的键——撞号即两个页面共享同一个 PageScope。
     */
    @Test
    fun concurrentRoutesGetUniqueInstanceIds() {
        val threads = 8
        val perThread = 500
        val ids = ConcurrentHashMap.newKeySet<String>()
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val start = CountDownLatch(1)
            val tasks = (0 until threads).map {
                pool.submit {
                    start.await()
                    repeat(perThread) { ids += PageRoute("pcl:page/launch").instanceId }
                }
            }
            start.countDown()
            tasks.forEach { it.get(30, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
        assertEquals(threads * perThread, ids.size, "instanceId 出现重复")
    }

    @Test
    fun instanceIdKeepsFormatAndArgsWork() {
        val route = PageRoute("pcl:page/properties", mapOf("instance" to "1.21.1-Fabric"))
        assertTrue(route.instanceId.startsWith("page-"), "instanceId 格式变了: ${route.instanceId}")
        assertEquals("1.21.1-Fabric", route.arg("instance"))
        assertEquals("fallback", route.arg("missing", "fallback"))
    }
}
