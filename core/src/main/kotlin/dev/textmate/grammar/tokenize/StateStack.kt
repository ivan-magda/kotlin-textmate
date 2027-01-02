package dev.textmate.grammar.tokenize

import dev.textmate.grammar.rule.IRuleRegistry
import dev.textmate.grammar.rule.Rule
import dev.textmate.grammar.rule.RuleId

/**
 * Public interface for the tokenizer state stack.
 * Returned by tokenizeLine, passed back to tokenize the next line.
 */
public interface StateStack {
    public val depth: Int
    public fun clone(): StateStack
}

/**
 * Implementation of [StateStack] as an immutable linked list.
 * Port of `StateStackImpl` from vscode-textmate `grammar.ts`.
 *
 * Each element represents a "pushed" state during tokenization —
 * a rule that was entered (begin matched) and not yet exited (end not yet matched).
 */
@Suppress("LongParameterList")
public class StateStackImpl(
    public val parent: StateStackImpl?,
    private val ruleId: RuleId,
    private val enterPos: Int,
    private val anchorPos: Int,
    public val beginRuleCapturedEOL: Boolean,
    public val endRule: String?,
    public val nameScopesList: AttributedScopeStack?,
    public val contentNameScopesList: AttributedScopeStack?
) : StateStack {

    override val depth: Int =
        if (parent != null) parent.depth + 1 else 1

    public companion object {
        public val NULL: StateStackImpl = StateStackImpl(
            parent = null,
            ruleId = RuleId.NO_RULE,
            enterPos = 0,
            anchorPos = 0,
            beginRuleCapturedEOL = false,
            endRule = null,
            nameScopesList = null,
            contentNameScopesList = null
        )
    }

    private fun sameFrame(other: StateStackImpl): Boolean {
        // End rules restore name scopes. Popping a child restores its parent's content scopes.
        // Compare just the additions at each boundary to avoid revisiting every parent scope.
        return ruleId == other.ruleId &&
            endRule == other.endRule &&
            // This flag controls whether \G can match at the start of the next line.
            beginRuleCapturedEOL == other.beginRuleCapturedEOL &&
            AttributedScopeStack.equalExtensions(
                leftScope = nameScopesList,
                rightScope = other.nameScopesList,
                leftBase = parent?.contentNameScopesList,
                rightBase = other.parent?.contentNameScopesList
            ) &&
            AttributedScopeStack.equalExtensions(
                leftScope = contentNameScopesList,
                rightScope = other.contentNameScopesList,
                leftBase = nameScopesList,
                rightBase = other.nameScopesList
            )
    }

    public fun push(
        ruleId: RuleId,
        enterPos: Int,
        anchorPos: Int,
        beginRuleCapturedEOL: Boolean,
        endRule: String?,
        nameScopesList: AttributedScopeStack?,
        contentNameScopesList: AttributedScopeStack?
    ): StateStackImpl =
        StateStackImpl(
            parent = this,
            ruleId = ruleId,
            enterPos = enterPos,
            anchorPos = anchorPos,
            beginRuleCapturedEOL = beginRuleCapturedEOL,
            endRule = endRule,
            nameScopesList = nameScopesList,
            contentNameScopesList = contentNameScopesList
        )

    public fun pop(): StateStackImpl? = parent

    public fun safePop(): StateStackImpl = parent ?: this

    internal fun resetForLine(): StateStackImpl {
        if (this === NULL) return this

        val frames = ArrayList<StateStackImpl>()
        var current: StateStackImpl? = this
        while (current != null) {
            frames.add(current)
            current = current.parent
        }

        var rebuilt: StateStackImpl? = null
        for (index in frames.lastIndex downTo 0) {
            val frame = frames[index]
            if (frame === NULL) {
                rebuilt = NULL
            } else {
                val targetParent = rebuilt
                rebuilt = if (frame.parent === targetParent && frame.enterPos == -1 && frame.anchorPos == -1) {
                    frame
                } else {
                    StateStackImpl(
                        parent = targetParent,
                        ruleId = frame.ruleId,
                        enterPos = -1,
                        anchorPos = -1,
                        beginRuleCapturedEOL = frame.beginRuleCapturedEOL,
                        endRule = frame.endRule,
                        nameScopesList = frame.nameScopesList,
                        contentNameScopesList = frame.contentNameScopesList
                    )
                }
            }
        }
        return requireNotNull(rebuilt)
    }

    public fun getEnterPos(): Int = enterPos

    public fun getAnchorPos(): Int = anchorPos

    public fun getRule(grammar: IRuleRegistry): Rule? {
        return grammar.getRule(ruleId)
    }

    public fun withContentNameScopesList(contentNameScopeStack: AttributedScopeStack?): StateStackImpl {
        if (this.contentNameScopesList === contentNameScopeStack) return this
        val p = parent ?: return StateStackImpl(
            parent = null,
            ruleId = ruleId,
            enterPos = enterPos,
            anchorPos = anchorPos,
            beginRuleCapturedEOL = beginRuleCapturedEOL,
            endRule = endRule,
            nameScopesList = nameScopesList,
            contentNameScopesList = contentNameScopeStack
        )
        return p.push(
            ruleId = ruleId,
            enterPos = enterPos,
            anchorPos = anchorPos,
            beginRuleCapturedEOL = beginRuleCapturedEOL,
            endRule = endRule,
            nameScopesList = nameScopesList,
            contentNameScopesList = contentNameScopeStack
        )
    }

    public fun withEndRule(endRule: String): StateStackImpl {
        if (this.endRule == endRule) return this
        return StateStackImpl(
            parent = parent,
            ruleId = ruleId,
            enterPos = enterPos,
            anchorPos = anchorPos,
            beginRuleCapturedEOL = beginRuleCapturedEOL,
            endRule = endRule,
            nameScopesList = nameScopesList,
            contentNameScopesList = contentNameScopesList
        )
    }

    /** Used to detect endless loops during tokenization. */
    public fun hasSameRuleAs(other: StateStackImpl): Boolean {
        var el: StateStackImpl? = this
        while (el != null && el.enterPos == other.enterPos) {
            if (el.ruleId == other.ruleId) return true
            el = el.parent
        }
        return false
    }

    override fun clone(): StateStackImpl = this

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StateStackImpl || depth != other.depth) return false
        var left: StateStackImpl? = this
        var right: StateStackImpl? = other
        while (left !== right) {
            if (left == null || right == null || !left.sameFrame(right)) return false
            left = left.parent
            right = right.parent
        }
        return true
    }

    override fun hashCode(): Int {
        var hash = 0
        var el: StateStackImpl? = this
        while (el != null) {
            hash = 31 * hash + el.depth
            hash = 31 * hash + el.ruleId.hashCode()
            hash = 31 * hash + (el.endRule?.hashCode() ?: 0)
            hash = 31 * hash + el.beginRuleCapturedEOL.hashCode()
            // Hash boundary names without rehashing the entire path at each frame.
            hash = 31 * hash + el.nameScopesList?.scopeName.hashCode()
            hash = 31 * hash + el.contentNameScopesList?.scopeName.hashCode()
            el = el.parent
        }
        return hash
    }

    override fun toString(): String {
        val parts = mutableListOf<String>()
        writeString(parts)
        return "[${parts.joinToString(",")}]"
    }

    private fun writeString(res: MutableList<String>) {
        parent?.writeString(res)
        res.add("(${ruleId.id}, $nameScopesList, $contentNameScopesList)")
    }
}

/** The initial tokenizer state: an empty stack. */
public val INITIAL: StateStack = StateStackImpl.NULL
