package dev.textmate.registry

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.JoniOnigLib

/**
 * Registry for loading and caching TextMate grammars with cross-grammar include resolution.
 *
 * Concurrent loads of the same scope share one result. [GrammarSource] callbacks run outside
 * registry locks. A callback that creates a cyclic wait during loading or preparation
 * causes an [IllegalStateException].
 */
public class Registry @JvmOverloads constructor(
    private val grammarSource: GrammarSource,
    private val onigLib: IOnigLib = JoniOnigLib()
) {
    private val stateLock = Any()
    private val rawGrammars = LinkedHashMap<String, RawGrammar>()
    private val grammars = mutableMapOf<GrammarCacheKey, Grammar>()
    private val rawLoads = mutableMapOf<String, PendingLoad<RawGrammar?>>()
    private val grammarLoads = mutableMapOf<GrammarCacheKey, PendingLoad<Grammar?>>()

    public fun addGrammar(rawGrammar: RawGrammar) {
        val scopeName = rawGrammar.scopeName
        synchronized(stateLock) {
            rawGrammars[scopeName] = rawGrammar
            grammars.keys.removeAll { it.scopeName == scopeName }
            rawLoads.remove(scopeName)
            grammarLoads.keys.removeAll { it.scopeName == scopeName }
        }
    }

    @JvmOverloads
    public fun loadGrammar(
        scopeName: String,
        metadataConfig: TokenMetadataConfig = TokenMetadataConfig()
    ): Grammar? {
        val cacheKey = GrammarCacheKey(scopeName, metadataConfig)
        return loadOnce(cacheKey, scopeName, grammars, grammarLoads) {
            val raw = resolveRawGrammar(scopeName) ?: return@loadOnce null
            Grammar(
                rootScopeName = raw.scopeName,
                rawGrammar = raw,
                onigLib = onigLib,
                grammarLookup = ::resolveRawGrammar,
                injectionLookup = {
                    synchronized(stateLock) {
                        rawGrammars.values.filter { it.injectionSelector != null }
                    }
                },
                metadataConfig = metadataConfig
            )
        }
    }

    private fun resolveRawGrammar(scopeName: String): RawGrammar? =
        loadOnce(scopeName, scopeName, rawGrammars, rawLoads) {
            grammarSource.loadRawGrammar(scopeName)
        }

    @Suppress("ReturnCount")
    private fun <K, T : Any> loadOnce(
        key: K,
        scopeName: String,
        cache: MutableMap<K, T>,
        loads: MutableMap<K, PendingLoad<T?>>,
        load: () -> T?
    ): T? {
        while (true) {
            var owner = false
            val pending = synchronized(stateLock) {
                cache[key]?.let { return it }
                loads.getOrPut(key) {
                    owner = true
                    PendingLoad(scopeName)
                }
            }
            if (owner) {
                return pending.run(load) { value ->
                    synchronized(stateLock) {
                        // Only the active load may publish. addGrammar invalidates the pending entry.
                        if (loads.remove(key, pending) && value != null) cache[key] = value
                    }
                }
            }
            pending.await()?.let { return it.getOrThrow() }
        }
    }

    private data class GrammarCacheKey(
        val scopeName: String,
        val metadataConfig: TokenMetadataConfig
    )
}
