package dev.textmate.grammar.tokenize

import kotlin.time.Duration

/**
 * Cooperative deadline checked between tokenization iterations.
 */
internal fun interface Deadline {
    fun isExpired(): Boolean

    /** Absolute System.nanoTime deadline, when the budget is time-based. */
    val endNanos: Long? get() = null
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

    val end = System.nanoTime() + timeLimit.inWholeNanoseconds
    return object : Deadline {
        override val endNanos: Long? = end
        override fun isExpired(): Boolean = end - System.nanoTime() <= 0L
    }
}
