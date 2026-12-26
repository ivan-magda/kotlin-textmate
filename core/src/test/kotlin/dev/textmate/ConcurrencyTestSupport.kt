package dev.textmate

import org.junit.Assert.assertTrue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

internal fun <T> runConcurrently(
    threads: Int,
    timeoutSeconds: Long = 30,
    task: (threadIndex: Int) -> T
): List<T> {
    val workerIds = AtomicInteger()
    val pool = Executors.newFixedThreadPool(threads) { runnable ->
        Thread(runnable, "test-worker-${workerIds.incrementAndGet()}").apply { isDaemon = true }
    }
    val ready = CountDownLatch(threads)
    val start = CountDownLatch(1)

    try {
        val futures = (0 until threads).map { index ->
            pool.submit<T> {
                ready.countDown()
                check(start.await(timeoutSeconds, TimeUnit.SECONDS)) {
                    "Timed out waiting for concurrent start"
                }
                task(index)
            }
        }

        assertTrue(ready.await(timeoutSeconds, TimeUnit.SECONDS))
        start.countDown()
        return futures.map { it.get(timeoutSeconds, TimeUnit.SECONDS) }
    } finally {
        pool.shutdownNow()
    }
}
