package dev.textmate.grammar

internal data class TokenTypeMatcher(
    val matcher: ScopeMatcher,
    val type: StandardTokenType
)
