package dev.textmate.registry

import java.util.IdentityHashMap
import java.util.concurrent.CancellationException
import java.util.concurrent.CountDownLatch

/**
 * A synchronous load or preparation that other threads may join.
 *
 * Uses [CountDownLatch] so the core library stays usable on Android API 23.
 */
internal class PendingLoad<T>(private val scopeName: String) {
    private val owner = Thread.currentThread()
    private val done = CountDownLatch(1)

    @Volatile
    private var completion: Completion<T>? = null

    fun run(load: () -> T, release: (T?) -> Unit): T {
        val outcome = runCatching(load)
        release(outcome.getOrNull())
        val cause = outcome.exceptionOrNull()
        // The owner has released its slot. Other callers can retry after its cancellation.
        val cancelled = cause is CancellationException || cause is InterruptedException
        completion = Completion(if (cancelled) null else outcome)
        done.countDown()
        return outcome.getOrThrow()
    }

    /** Null means retry. A successful lookup for an unknown grammar is Result.success(null). */
    fun await(): Result<T>? {
        val current = Thread.currentThread()
        synchronized(waiting) {
            // Each thread can wait for just one load. Reject a chain that leads back to us.
            var next: PendingLoad<*>? = this
            while (next != null && next.completion == null) {
                check(next.owner !== current) { "Cyclic grammar dependency while loading $scopeName" }
                next = waiting[next.owner]
            }
            waiting[current] = this
        }

        try {
            done.await()
            return completion?.result
        } catch (e: InterruptedException) {
            current.interrupt()
            throw CancellationException("Interrupted while loading $scopeName").apply { initCause(e) }
        } finally {
            synchronized(waiting) { waiting.remove(current) }
        }
    }

    private class Completion<T>(val result: Result<T>?)

    private companion object {
        // Only blocked threads are tracked. Never hold this lock during a callback or a wait.
        val waiting = IdentityHashMap<Thread, PendingLoad<*>>()
    }
}
