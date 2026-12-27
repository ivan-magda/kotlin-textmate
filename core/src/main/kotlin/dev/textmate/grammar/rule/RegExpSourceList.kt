package dev.textmate.grammar.rule

import dev.textmate.regex.GrammarPatterns
import dev.textmate.regex.IOnigLib

internal class RegExpSourceList(
    private val isDynamic: Boolean = false
) {

    private val _items = mutableListOf<RegExpSource>()
    private var _hasAnchors = false
    private val compiler: Compiler by lazy { Compiler(_items, _hasAnchors) }

    fun push(item: RegExpSource) {
        _items.add(item)
        _hasAnchors = _hasAnchors || item.hasAnchor
    }

    fun unshift(item: RegExpSource) {
        _items.add(0, item)
        _hasAnchors = _hasAnchors || item.hasAnchor
    }

    fun length(): Int = _items.size

    fun setSource(index: Int, newSource: String) {
        synchronized(this) {
            setSourceInternal(index, newSource)
        }
    }

    fun compile(onigLib: IOnigLib): CompiledRule =
        if (isDynamic) {
            synchronized(this) { compiler.compileLocked(onigLib) }
        } else {
            compiler.compileStatic(onigLib)
        }

    fun compileAG(onigLib: IOnigLib, allowA: Boolean, allowG: Boolean): CompiledRule =
        if (isDynamic) {
            synchronized(this) { compiler.compileAGLocked(onigLib, allowA, allowG) }
        } else {
            compiler.compileAGStatic(onigLib, allowA, allowG)
        }

    fun compileWithSource(
        onigLib: IOnigLib,
        index: Int,
        newSource: String
    ): CompiledRule = synchronized(this) {
        setSourceInternal(index, newSource)
        compiler.compileLocked(onigLib)
    }

    fun compileAGWithSource(
        onigLib: IOnigLib,
        index: Int,
        newSource: String,
        allowA: Boolean,
        allowG: Boolean
    ): CompiledRule = synchronized(this) {
        setSourceInternal(index, newSource)
        compiler.compileAGLocked(onigLib, allowA, allowG)
    }

    private fun setSourceInternal(index: Int, newSource: String) {
        if (_items[index].source != newSource) {
            compiler.dispose()
            _items[index].setSource(newSource)
        }
    }

    private class Compiler(
        private val items: List<RegExpSource>,
        private val hasAnchors: Boolean
    ) {
        @Volatile
        private var cached: CompiledRule? = null

        @Volatile
        private var anchorCacheA0G0: CompiledRule? = null

        @Volatile
        private var anchorCacheA0G1: CompiledRule? = null

        @Volatile
        private var anchorCacheA1G0: CompiledRule? = null

        @Volatile
        private var anchorCacheA1G1: CompiledRule? = null

        fun compileStatic(onigLib: IOnigLib): CompiledRule {
            val current = cached
            if (current != null) return current
            return synchronized(this) {
                val doubleChecked = cached
                if (doubleChecked != null) {
                    doubleChecked
                } else {
                    buildCompiledRule(onigLib).also { cached = it }
                }
            }
        }

        fun compileLocked(onigLib: IOnigLib): CompiledRule {
            val current = cached
            return current ?: buildCompiledRule(onigLib).also { cached = it }
        }

        fun compileAGStatic(onigLib: IOnigLib, allowA: Boolean, allowG: Boolean): CompiledRule {
            if (!hasAnchors) return compileStatic(onigLib)
            val current = getAnchorCache(allowA, allowG)
            return current ?: synchronized(this) {
                val doubleChecked = getAnchorCache(allowA, allowG)
                doubleChecked ?: resolveAnchors(onigLib, allowA, allowG).also {
                    setAnchorCache(allowA, allowG, it)
                }
            }
        }

        fun compileAGLocked(onigLib: IOnigLib, allowA: Boolean, allowG: Boolean): CompiledRule {
            if (!hasAnchors) return compileLocked(onigLib)
            return getAnchorCache(allowA, allowG) ?: resolveAnchors(onigLib, allowA, allowG).also {
                setAnchorCache(allowA, allowG, it)
            }
        }

        fun dispose() {
            cached = null
            anchorCacheA0G0 = null
            anchorCacheA0G1 = null
            anchorCacheA1G0 = null
            anchorCacheA1G1 = null
        }

        private val dynamic = BooleanArray(items.size) { items[it].isDynamic }

        private fun buildCompiledRule(onigLib: IOnigLib): CompiledRule =
            CompiledRule(onigLib, GrammarPatterns(items.map { it.source }, dynamic), items.map { it.ruleId })

        private fun resolveAnchors(onigLib: IOnigLib, allowA: Boolean, allowG: Boolean): CompiledRule =
            CompiledRule(
                onigLib,
                GrammarPatterns(items.map { it.resolveAnchors(allowA, allowG) }, dynamic),
                items.map { it.ruleId }
            )

        private fun getAnchorCache(allowA: Boolean, allowG: Boolean): CompiledRule? = when {
            allowA && allowG -> anchorCacheA1G1
            allowA -> anchorCacheA1G0
            allowG -> anchorCacheA0G1
            else -> anchorCacheA0G0
        }

        private fun setAnchorCache(allowA: Boolean, allowG: Boolean, result: CompiledRule) {
            when {
                allowA && allowG -> anchorCacheA1G1 = result
                allowA -> anchorCacheA1G0 = result
                allowG -> anchorCacheA0G1 = result
                else -> anchorCacheA0G0 = result
            }
        }
    }
}
