package dev.textmate.regex

import org.jcodings.specific.UTF8Encoding
import org.joni.Matcher
import org.joni.Option
import org.joni.Regex
import org.joni.Region
import org.joni.Syntax
import org.joni.WarnCallback
import org.joni.exception.JOniException
import org.joni.exception.TimeoutException
import java.util.Collections
import java.util.concurrent.CancellationException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

public class JoniOnigLib : IOnigLib {

    private val _sentinelPatterns: MutableSet<String> =
        Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    private val patternDefinitions: ConcurrentHashMap<String, PatternDefinition> = ConcurrentHashMap()
    private val nextPatternId: AtomicInteger = AtomicInteger()
    private val patternCaches: PatternCacheStore = PatternCacheStore()

    /** Number of unique static grammar patterns that fell back to the never-matching sentinel. */
    internal val sentinelPatternCount: Int get() = _sentinelPatterns.size

    internal val cachedPatternCount: Int get() = patternDefinitions.size

    internal val currentThreadCacheSlotCount: Int get() = patternCaches.slotCountForCurrentThread()

    override fun createOnigScanner(patterns: List<String>): OnigScanner {
        if (patterns !is GrammarPatterns) {
            // External callers and decorators that copy the list may supply document-derived patterns.
            // Keep both the compiled regexes and their search slots local to this scanner.
            val definitions = patterns.mapIndexed { index, pattern ->
                compilePattern(pattern, id = index, trackSentinel = false)
            }
            return JoniOnigScanner(definitions, PatternCacheStore())
        }
        val definitions = patterns.mapIndexed { index, pattern ->
            if (patterns.isDynamic(index)) {
                compilePattern(pattern, id = -1, trackSentinel = false)
            } else {
                sharedPattern(pattern)
            }
        }
        return JoniOnigScanner(definitions, patternCaches)
    }

    override fun createOnigString(str: String): OnigString {
        return OnigString(str)
    }

    private fun sharedPattern(pattern: String): PatternDefinition {
        return patternDefinitions[pattern] ?: run {
            val definition = compilePattern(pattern, id = nextPatternId.getAndIncrement(), trackSentinel = true)
            patternDefinitions.putIfAbsent(pattern, definition) ?: definition
        }
    }

    private fun compilePattern(pattern: String, id: Int, trackSentinel: Boolean): PatternDefinition {
        // Joni handles the boundaries and capture. Check the variable-width
        // lookbehind at each match without consuming the prefix.
        val excludeAfterDot = isWordWithDotLookbehind(pattern)
        val source = if (excludeAfterDot) pattern.substring(DOT_LOOKBEHIND.length) else pattern
        val patternBytes = source.toByteArray(Charsets.UTF_8)
        val regex = try {
            Regex(
                patternBytes,
                0,
                patternBytes.size,
                Option.CAPTURE_GROUP,
                UTF8Encoding.INSTANCE,
                Syntax.DEFAULT,
                WarnCallback.NONE
            )
        } catch (_: JOniException) {
            if (trackSentinel) _sentinelPatterns.add(pattern)
            NEVER_MATCH_REGEX
        }
        return PatternDefinition(
            id = id,
            regex = regex,
            excludeAfterDot = excludeAfterDot,
            useSearchCache = id >= 0 && !pattern.contains("\\G") && !pattern.contains("\\K")
        )
    }

    private fun isWordWithDotLookbehind(pattern: String): Boolean {
        if (!pattern.startsWith(WORD_PREFIX) || !pattern.endsWith(WORD_SUFFIX)) return false
        val word = pattern.substring(WORD_PREFIX.length, pattern.length - WORD_SUFFIX.length)
        return word.isNotEmpty() && word.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_' }
    }

    private companion object {
        private const val DOT_LOOKBEHIND = """(?<!\.\s*)"""
        private const val WORD_PREFIX = """$DOT_LOOKBEHIND\b("""
        private const val WORD_SUFFIX = """)\b"""

        val NEVER_MATCH_REGEX: Regex by lazy {
            val bytes = "(?!)".toByteArray(Charsets.UTF_8)
            Regex(bytes, 0, bytes.size, Option.CAPTURE_GROUP, UTF8Encoding.INSTANCE, Syntax.DEFAULT, WarnCallback.NONE)
        }
    }
}

/** Distinct from a failed search, which may close a while frame. */
internal class SearchTimeoutException(cause: Throwable? = null) : RuntimeException(cause)

internal class PatternDefinition(
    val id: Int,
    val regex: Regex,
    val excludeAfterDot: Boolean,
    val useSearchCache: Boolean
)

internal class PatternCacheStore {
    private val threadCaches: ThreadLocal<MutableList<PatternSearchCache?>> = ThreadLocal()

    fun forThread(): MutableList<PatternSearchCache?> {
        val existing = threadCaches.get()
        if (existing != null) return existing
        return ArrayList<PatternSearchCache?>().also { threadCaches.set(it) }
    }

    fun cacheFor(caches: MutableList<PatternSearchCache?>, id: Int): PatternSearchCache {
        while (caches.size <= id) caches.add(null)
        val existing = caches[id]
        if (existing != null) return existing
        return PatternSearchCache().also { caches[id] = it }
    }

    fun slotCountForCurrentThread(): Int = threadCaches.get()?.size ?: 0
}

internal class JoniOnigScanner(
    private val patterns: List<PatternDefinition>,
    private val cacheStore: PatternCacheStore
) : OnigScanner {

    override fun findNextMatchSync(string: OnigString, startPosition: Int): MatchResult? =
        findNextMatchSync(string, startPosition, null)

    fun findNextMatchSync(string: OnigString, startPosition: Int, endNanos: Long?): MatchResult? {
        val byteStart = string.charToByteOffset(startPosition)
        val threadCaches = cacheStore.forThread()

        var bestPatternIndex = -1
        var bestRegion: Region? = null
        var bestStartByte = Int.MAX_VALUE
        var patternIndex = 0
        while (patternIndex < patterns.size && bestStartByte != byteStart) {
            val pattern = patterns[patternIndex]
            val cache = if (pattern.useSearchCache) {
                cacheStore.cacheFor(threadCaches, pattern.id)
            } else {
                null
            }
            val region = findPatternRegion(pattern, cache, string, byteStart, endNanos)
            if (region != null) {
                val matchStartByte = region.getBeg(0)
                if (matchStartByte < bestStartByte) {
                    bestStartByte = matchStartByte
                    bestPatternIndex = patternIndex
                    bestRegion = region
                }
            }
            patternIndex++
        }

        // Joni can finish a scan of many short attempts without polling its timeout.
        if (endNanos != null) checkBudget(endNanos)
        return bestRegion?.let { buildMatchResult(bestPatternIndex, it, string) }
    }

    private fun findPatternRegion(
        pattern: PatternDefinition,
        cache: PatternSearchCache?,
        string: OnigString,
        byteStart: Int,
        endNanos: Long?
    ): Region? {
        val stringId = string.id
        val bytes = string.utf8Bytes
        return if (cache != null && cache.canReuse(stringId, byteStart)) {
            if (cache.matched) checkNotNull(cache.region) else null
        } else {
            val matcher = pattern.regex.matcher(bytes)
            var matchStartByte = matcher.searchUntil(byteStart, bytes.size, endNanos)
            // Nonempty whole words cannot overlap, so retry at the end of a rejected word.
            while (pattern.excludeAfterDot && matchStartByte >= 0 && string.followsDot(matchStartByte, endNanos)) {
                matchStartByte = matcher.searchUntil(matcher.end, bytes.size, endNanos)
            }
            if (matchStartByte == Matcher.FAILED) {
                if (cache != null) cache.recordMiss(stringId, byteStart)
                null
            } else {
                val region = matcher.eagerRegion
                if (cache != null) cache.recordMatch(stringId, byteStart, region)
                region
            }
        }
    }

    private fun OnigString.followsDot(byteOffset: Int, endNanos: Long?): Boolean {
        // Look behind the actual match even when the search started inside the whitespace.
        var index = byteToCharOffset(byteOffset) - 1
        while (index >= 0 && UTF8Encoding.INSTANCE.isSpace(content[index].code)) {
            if (endNanos != null) checkBudget(endNanos)
            index--
        }
        return index >= 0 && content[index] == '.'
    }

    private fun Matcher.searchUntil(start: Int, end: Int, endNanos: Long?): Int {
        if (endNanos == null) return search(start, end, Option.DEFAULT)
        // Joni starts its own clock on each search and checks it during backtracking.
        setTimeout(checkBudget(endNanos))
        return try {
            searchInterruptible(start, end, Option.DEFAULT)
        } catch (e: TimeoutException) {
            // Joni's timeout is a subtype of InterruptedException.
            throw SearchTimeoutException(e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw CancellationException("Interrupted during regex search").apply { initCause(e) }
        }
    }

    private fun checkBudget(endNanos: Long): Long {
        if (Thread.currentThread().isInterrupted) throw CancellationException("Interrupted during regex search")
        val remaining = endNanos - System.nanoTime()
        if (remaining <= 0L) throw SearchTimeoutException()
        return remaining
    }

    private fun buildMatchResult(
        patternIndex: Int,
        region: Region,
        string: OnigString
    ): MatchResult {
        val captureIndices = ArrayList<CaptureIndex>(region.numRegs)
        for (i in 0 until region.numRegs) {
            val begByte = region.getBeg(i)
            val endByte = region.getEnd(i)
            if (begByte < 0) {
                captureIndices.add(CaptureIndex(start = 0, end = 0, length = 0))
            } else {
                val startChar = string.byteToCharOffset(begByte)
                val endChar = string.byteToCharOffset(endByte)
                captureIndices.add(CaptureIndex(start = startChar, end = endChar, length = endChar - startChar))
            }
        }
        return MatchResult(index = patternIndex, captureIndices = captureIndices)
    }
}

internal class PatternSearchCache {
    private var stringId: Long = Long.MIN_VALUE
    private var lastSearchPosition: Int = 0
    var matched: Boolean = false
        private set
    var region: Region? = null
        private set

    fun canReuse(stringId: Long, startByte: Int): Boolean {
        if (this.stringId != stringId || lastSearchPosition > startByte) return false
        return !matched || (region?.getBeg(0) ?: -1) >= startByte
    }

    fun recordMatch(stringId: Long, position: Int, region: Region) {
        this.stringId = stringId
        lastSearchPosition = position
        matched = true
        this.region = region
    }

    fun recordMiss(stringId: Long, position: Int) {
        this.stringId = stringId
        lastSearchPosition = position
        matched = false
        region = null
    }
}
