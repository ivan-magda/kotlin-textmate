package dev.textmate.regex

public interface IOnigLib {
    public fun createOnigScanner(patterns: List<String>): OnigScanner
    public fun createOnigString(str: String): OnigString
}

public interface OnigScanner {
    public fun findNextMatchSync(string: OnigString, startPosition: Int): MatchResult?
}

/** Carries rule metadata through IOnigLib decorators without changing the public List contract. */
internal class GrammarPatterns(
    private val sources: List<String>,
    private val dynamic: BooleanArray
) : AbstractList<String>(), RandomAccess {
    override val size: Int get() = sources.size
    override fun get(index: Int): String = sources[index]
    fun isDynamic(index: Int): Boolean = dynamic[index]
}
