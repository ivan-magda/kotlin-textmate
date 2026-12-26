package dev.textmate.grammar.tokenize

import kotlin.time.Duration

/**
 * Cooperative deadline checked between tokenization iterations.
 */
internal fun interface Deadline {
    fun isExpired(): Boolean
}

internal fun validateTimeLimit(timeLimit: Duration) {
    require(!timeLimit.isNegative()) { "timeLimit must not be negative: $timeLimit" }
}

/**
 * Creates a monotonic deadline for a validated, non-negative [timeLimit].
 *
 * Returns null for [Duration.INFINITE], meaning no deadline checks are needed.
 * A [Duration.ZERO] limit expires immediately.
 */
internal fun deadlineFor(timeLimit: Duration): Deadline? {
    if (timeLimit.isInfinite()) {
        return null
    }

    val startNanos = System.nanoTime()
    val limitNanos = timeLimit.inWholeNanoseconds
    return Deadline {
        System.nanoTime() - startNanos >= limitNanos
    }
}
