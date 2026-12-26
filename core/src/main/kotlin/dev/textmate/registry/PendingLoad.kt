package dev.textmate.registry

import java.util.IdentityHashMap
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture

/** A synchronous load or preparation that other threads may join. */
internal class PendingLoad<T>(private val scopeName: String) {
    private val owner = Thread.currentThread()
    private val result = CompletableFuture<Result<T>?>()

    fun run(load: () -> T, release: (T?) -> Unit): T {
        val outcome = runCatching(load)
        release(outcome.getOrNull())
        val cause = outcome.exceptionOrNull()
        // The owner has released its slot. Other callers can retry after its cancellation.
        val cancelled = cause is CancellationException || cause is InterruptedException
        result.complete(if (cancelled) null else outcome)
        return outcome.getOrThrow()
    }

    /** Null means retry. A successful lookup for an unknown grammar is Result.success(null). */
    fun await(): Result<T>? {
        val current = Thread.currentThread()
        synchronized(waiting) {
            // Each thread can wait for just one load. Reject a chain that leads back to us.
            var next: PendingLoad<*>? = this
            while (next != null && !next.result.isDone) {
                check(next.owner !== current) { "Cyclic grammar dependency while loading $scopeName" }
                next = waiting[next.owner]
            }
            waiting[current] = this
        }

        try {
            return result.get()
        } catch (e: InterruptedException) {
            current.interrupt()
            throw CancellationException("Interrupted while loading $scopeName").apply { initCause(e) }
        } finally {
            synchronized(waiting) { waiting.remove(current) }
        }
    }

    private companion object {
        // Only blocked threads are tracked. Never hold this lock during a callback or a wait.
        val waiting = IdentityHashMap<Thread, PendingLoad<*>>()
    }
}
