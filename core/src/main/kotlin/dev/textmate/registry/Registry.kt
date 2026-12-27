package dev.textmate.registry

import dev.textmate.grammar.Grammar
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
    private val grammars = mutableMapOf<String, Grammar>()
    private val rawLoads = mutableMapOf<String, PendingLoad<RawGrammar?>>()
    private val grammarLoads = mutableMapOf<String, PendingLoad<Grammar?>>()

    public fun addGrammar(rawGrammar: RawGrammar) {
        val scopeName = rawGrammar.scopeName
        synchronized(stateLock) {
            rawGrammars[scopeName] = rawGrammar
            grammars.remove(scopeName)
            rawLoads.remove(scopeName)
            grammarLoads.remove(scopeName)
        }
    }

    public fun loadGrammar(scopeName: String): Grammar? =
        loadOnce(scopeName, grammars, grammarLoads) {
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
                }
            )
        }

    private fun resolveRawGrammar(scopeName: String): RawGrammar? =
        loadOnce(scopeName, rawGrammars, rawLoads) {
            grammarSource.loadRawGrammar(scopeName)
        }

    @Suppress("ReturnCount")
    private fun <T : Any> loadOnce(
        scopeName: String,
        cache: MutableMap<String, T>,
        loads: MutableMap<String, PendingLoad<T?>>,
        load: () -> T?
    ): T? {
        while (true) {
            var owner = false
            val pending = synchronized(stateLock) {
                cache[scopeName]?.let { return it }
                loads.getOrPut(scopeName) {
                    owner = true
                    PendingLoad(scopeName)
                }
            }
            if (owner) {
                return pending.run(load) { value ->
                    synchronized(stateLock) {
                        // Only the active load may publish. addGrammar invalidates the pending entry.
                        if (loads[scopeName] === pending) {
                            loads.remove(scopeName)
                            if (value != null) cache[scopeName] = value
                        }
                    }
                }
            }
            pending.await()?.let { return it.getOrThrow() }
        }
    }
}
