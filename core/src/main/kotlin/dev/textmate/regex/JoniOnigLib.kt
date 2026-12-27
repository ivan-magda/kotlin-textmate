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

public class JoniOnigLib : IOnigLib {

    private val _sentinelPatterns: MutableSet<String> =
        Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    /** Number of unique regex patterns that fell back to the never-matching sentinel. */
    internal val sentinelPatternCount: Int get() = _sentinelPatterns.size

    override fun createOnigScanner(patterns: List<String>): OnigScanner {
        return JoniOnigScanner(patterns) { pattern -> _sentinelPatterns.add(pattern) }
    }

    override fun createOnigString(str: String): OnigString {
        return OnigString(str)
    }
}

/** Distinct from a failed search, which may close a while frame. */
internal class SearchTimeoutException(cause: Throwable? = null) : RuntimeException(cause)

internal class JoniOnigScanner(
    patterns: List<String>,
    private val onSentinel: ((String) -> Unit)? = null
) : OnigScanner {

    private val regexes: List<Regex> = patterns.map { compilePattern(it) }
    private val hasGAnchor: BooleanArray = BooleanArray(patterns.size) { patterns[it].contains("\\G") }
    private val caches: ThreadLocal<Array<PatternSearchCache>> =
        object : ThreadLocal<Array<PatternSearchCache>>() {
            override fun initialValue(): Array<PatternSearchCache> =
                Array(regexes.size) { PatternSearchCache() }
        }

    override fun findNextMatchSync(string: OnigString, startPosition: Int): MatchResult? =
        findNextMatchSync(string, startPosition, null)

    fun findNextMatchSync(string: OnigString, startPosition: Int, endNanos: Long?): MatchResult? {
        val bytes = string.utf8Bytes
        val byteStart = string.charToByteOffset(startPosition)
        val threadCaches = caches.get()

        var bestPatternIndex = -1
        var bestRegion: Region? = null
        var bestStartByte = Int.MAX_VALUE
        var patternIndex = 0
        while (patternIndex < regexes.size && bestStartByte != byteStart) {
            val cache = if (!hasGAnchor[patternIndex]) {
                threadCaches[patternIndex]
            } else {
                null
            }
            val region = findPatternRegion(patternIndex, cache, string, byteStart, endNanos)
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
        patternIndex: Int,
        cache: PatternSearchCache?,
        string: OnigString,
        byteStart: Int,
        endNanos: Long?
    ): Region? {
        val stringId = string.id
        return if (cache != null && cache.canReuse(stringId, byteStart)) {
            if (cache.matched) checkNotNull(cache.region) else null
        } else {
            val bytes = string.utf8Bytes
            val matcher = regexes[patternIndex].matcher(bytes)
            val status = if (endNanos == null) {
                matcher.search(byteStart, bytes.size, Option.DEFAULT)
            } else {
                matcher.searchUntil(byteStart, bytes.size, endNanos)
            }
            if (status == Matcher.FAILED) {
                cache?.recordMiss(stringId, byteStart)
                null
            } else {
                matcher.eagerRegion.also { region -> cache?.recordMatch(stringId, byteStart, region) }
            }
        }
    }

    private class PatternSearchCache {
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

    private fun Matcher.searchUntil(start: Int, end: Int, endNanos: Long): Int {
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

    private fun compilePattern(pattern: String): Regex {
        val patternBytes = pattern.toByteArray(Charsets.UTF_8)
        return try {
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
            onSentinel?.invoke(pattern)
            NEVER_MATCH_REGEX
        }
    }

    companion object {
        private val NEVER_MATCH_REGEX: Regex by lazy {
            val bytes = "(?!)".toByteArray(Charsets.UTF_8)
            Regex(bytes, 0, bytes.size, Option.CAPTURE_GROUP, UTF8Encoding.INSTANCE, Syntax.DEFAULT, WarnCallback.NONE)
        }
    }
}
