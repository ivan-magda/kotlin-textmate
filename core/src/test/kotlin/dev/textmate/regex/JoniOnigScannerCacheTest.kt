package dev.textmate.regex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class JoniOnigScannerCacheTest {

    private val lib = JoniOnigLib()

    @Test
    fun `reuses match for later start positions`() {
        val scanner = lib.createOnigScanner(listOf("target"))
        val string = lib.createOnigString("a ".repeat(600) + "target")

        val first = scanner.findNextMatchSync(string, 0)
        assertNotNull(first)
        assertEquals(1200, first!!.captureIndices[0].start)
        assertEquals(1206, first.captureIndices[0].end)

        val second = scanner.findNextMatchSync(string, 600)
        assertNotNull(second)
        assertEquals(1200, second!!.captureIndices[0].start)
        assertEquals(1206, second.captureIndices[0].end)

        val third = scanner.findNextMatchSync(string, 1100)
        assertNotNull(third)
        assertEquals(1200, third!!.captureIndices[0].start)
    }

    @Test
    fun `reuses match on short lines`() {
        val scanner = lib.createOnigScanner(listOf("target"))
        val string = lib.createOnigString("a target")

        val first = scanner.findNextMatchSync(string, 0)
        assertNotNull(first)
        assertEquals(2, first!!.captureIndices[0].start)
        assertEquals(8, first.captureIndices[0].end)

        val second = scanner.findNextMatchSync(string, 1)
        assertNotNull(second)
        assertEquals(2, second!!.captureIndices[0].start)
        assertEquals(8, second.captureIndices[0].end)
    }

    @Test
    fun `reuses no match on short lines`() {
        val scanner = lib.createOnigScanner(listOf("missing"))
        val string = lib.createOnigString("a target")

        assertNull(scanner.findNextMatchSync(string, 0))
        assertNull(scanner.findNextMatchSync(string, 1))
    }

    @Test
    fun `does not reuse match starting before new search position`() {
        val scanner = lib.createOnigScanner(listOf("target"))
        val string = lib.createOnigString("a ".repeat(600) + "target")

        assertNotNull(scanner.findNextMatchSync(string, 0))
        assertNull(scanner.findNextMatchSync(string, 1201))
        assertNotNull(scanner.findNextMatchSync(string, 0))
    }

    @Test
    fun `reuses no match for later start positions`() {
        val scanner = lib.createOnigScanner(listOf("missing"))
        val string = lib.createOnigString("a ".repeat(600) + "target")

        assertNull(scanner.findNextMatchSync(string, 0))
        assertNull(scanner.findNextMatchSync(string, 600))
    }

    @Test
    fun `does not reuse cache for another OnigString instance`() {
        val scanner = lib.createOnigScanner(listOf("target"))
        val first = lib.createOnigString("a ".repeat(600) + "target")
        val second = lib.createOnigString("a ".repeat(600) + "other")

        assertNotNull(scanner.findNextMatchSync(first, 0))
        assertNull(scanner.findNextMatchSync(second, 0))
    }

    @Test
    fun `does not cache patterns with G anchor`() {
        val scanner = lib.createOnigScanner(listOf("\\Gtarget"))
        val string = lib.createOnigString("a ".repeat(600) + "target")

        assertNull(scanner.findNextMatchSync(string, 0))

        val result = scanner.findNextMatchSync(string, 1200)
        assertNotNull(result)
        assertEquals(1200, result!!.captureIndices[0].start)
        assertEquals(1206, result.captureIndices[0].end)
    }

    @Test
    fun `shares scanner across threads without leaking cache state`() {
        val scanner = lib.createOnigScanner(listOf("target"))
        val string = lib.createOnigString("a ".repeat(600) + "target")
        val executor = Executors.newFixedThreadPool(4)
        try {
            val tasks = (0 until 32).map {
                Callable {
                    val result = scanner.findNextMatchSync(string, 0)
                    assertNotNull(result)
                    assertEquals(1200, result!!.captureIndices[0].start)
                    assertEquals(1206, result.captureIndices[0].end)
                }
            }
            executor.invokeAll(tasks).forEach { it.get() }
        } finally {
            executor.shutdown()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }
}
