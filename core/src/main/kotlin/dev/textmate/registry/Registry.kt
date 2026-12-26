package dev.textmate.registry

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.JoniOnigLib
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException

/**
 * Registry for loading and caching TextMate grammars with cross-grammar include resolution.
 *
 * Grammar loading is thread-safe: concurrent loads of the same scope share one result, and
 * grammars can be tokenized concurrently after preparation. User-provided [GrammarSource]
 * callbacks are invoked without holding any registry lock.
 */
public class Registry(
    private val grammarSource: GrammarSource,
    private val onigLib: IOnigLib = JoniOnigLib()
) {
    private val stateLock = Any()
    private val rawGrammars = LinkedHashMap<String, RawGrammar>()
    private val grammars = ConcurrentHashMap<String, Grammar>()
    private val rawLoads = ConcurrentHashMap<String, CompletableFuture<RawGrammar?>>()
    private val grammarLoads = ConcurrentHashMap<String, CompletableFuture<Grammar?>>()
    private val scopeVersions = mutableMapOf<String, Long>()

    public fun addGrammar(rawGrammar: RawGrammar) {
        val scopeName = rawGrammar.scopeName
        synchronized(stateLock) {
            rawGrammars[scopeName] = rawGrammar
            scopeVersions[scopeName] = (scopeVersions[scopeName] ?: 0L) + 1L
            grammars.remove(scopeName)
            rawLoads.remove(scopeName)
            grammarLoads.remove(scopeName)
        }
    }

    @Suppress("TooGenericExceptionCaught", "ReturnCount")
    public fun loadGrammar(scopeName: String): Grammar? {
        var owner = false
        lateinit var promise: CompletableFuture<Grammar?>
        var startVersion = 0L

        synchronized(stateLock) {
            grammars[scopeName]?.let { return it }
            val existing = grammarLoads[scopeName]
            if (existing != null) {
                promise = existing
            } else {
                startVersion = scopeVersions[scopeName] ?: 0L
                promise = CompletableFuture()
                grammarLoads[scopeName] = promise
                owner = true
            }
        }

        if (!owner) return await(promise)

        try {
            val raw = resolveRawGrammar(scopeName)
            val grammar = raw?.let { loadedRaw ->
                Grammar(
                    rootScopeName = loadedRaw.scopeName,
                    rawGrammar = loadedRaw,
                    onigLib = onigLib,
                    grammarLookup = { lookupScope -> resolveRawGrammar(lookupScope) },
                    injectionLookup = {
                        synchronized(stateLock) {
                            rawGrammars.values.filter { it.injectionSelector != null }
                        }
                    }
                )
            }

            if (grammar != null) {
                synchronized(stateLock) {
                    if ((scopeVersions[scopeName] ?: 0L) == startVersion) {
                        grammars[scopeName] = grammar
                    }
                }
            }
            promise.complete(grammar)
            return grammar
        } catch (t: Throwable) {
            promise.completeExceptionally(t)
            throw t
        } finally {
            grammarLoads.remove(scopeName, promise)
        }
    }

    @Suppress("TooGenericExceptionCaught", "ReturnCount")
    private fun resolveRawGrammar(scopeName: String): RawGrammar? {
        synchronized(stateLock) {
            rawGrammars[scopeName]?.let { return it }
        }

        var owner = false
        lateinit var promise: CompletableFuture<RawGrammar?>
        var startVersion = 0L

        synchronized(stateLock) {
            rawGrammars[scopeName]?.let { return it }
            val existing = rawLoads[scopeName]
            if (existing != null) {
                promise = existing
            } else {
                startVersion = scopeVersions[scopeName] ?: 0L
                promise = CompletableFuture()
                rawLoads[scopeName] = promise
                owner = true
            }
        }

        if (!owner) return await(promise)

        try {
            val loaded = grammarSource.loadRawGrammar(scopeName)
            if (loaded != null) {
                synchronized(stateLock) {
                    if ((scopeVersions[scopeName] ?: 0L) == startVersion) {
                        rawGrammars.putIfAbsent(scopeName, loaded)
                    }
                }
            }
            promise.complete(loaded)
            return loaded
        } catch (t: Throwable) {
            promise.completeExceptionally(t)
            throw t
        } finally {
            rawLoads.remove(scopeName, promise)
        }
    }

    private fun <T> await(promise: CompletableFuture<T>): T {
        try {
            return promise.get()
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw CancellationException("Interrupted while loading grammar").apply {
                initCause(e)
            }
        }
    }
}
