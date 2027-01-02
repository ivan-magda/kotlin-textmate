package comparison

import com.google.gson.Gson
import dev.textmate.grammar.Grammar
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.raw.GrammarReader
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.rule.RegExpSource
import dev.textmate.grammar.rule.RuleId
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.regex.GrammarPatterns
import dev.textmate.regex.JoniOnigLib
import java.io.File

private data class Inputs(
    val cacheDir: String,
    val grammars: List<Source>,
    val documents: List<Document>,
    val fields: List<Field>
)

private data class Source(val path: String, val scope: String)
private data class Document(val scope: String, val lines: List<String>, val injections: List<String>?)
private data class Field(val scope: String, val file: String, val pointer: String, val source: String)

private fun tokenize(doc: Document, byScope: Map<String, RawGrammar>): Map<String, Any> {
    val lib = JoniOnigLib()
    val missing = sortedSetOf<String>()
    fun lookup(scope: String): RawGrammar? {
        val raw = byScope[scope]
        if (raw == null) missing.add(scope)
        return raw
    }

    val injections = doc.injections.orEmpty().map(byScope::getValue)
    val grammar = Grammar(
        doc.scope,
        byScope.getValue(doc.scope),
        lib,
        grammarLookup = ::lookup,
        injectionLookup = { injections }
    )
    val metadata = TokenMetadataConfig(initialLanguageId = 7)
    var textStack: StateStack? = null
    var binaryStack: StateStack? = null
    val rows = doc.lines.map { line ->
        val text = grammar.tokenizeLine(line, textStack)
        val binary = grammar.tokenizeLine2(line, binaryStack, metadata)
        textStack = text.ruleStack
        binaryStack = binary.ruleStack
        mapOf(
            "text" to text.tokens,
            "binary" to binary.tokens,
            "depth" to listOf(text.ruleStack.depth, binary.ruleStack.depth),
            "stoppedEarly" to listOf(text.stoppedEarly, binary.stoppedEarly)
        )
    }
    return mapOf("rows" to rows, "failed" to lib.failedPatterns.sorted(), "missing" to missing)
}

private fun scan(fields: List<Field>): List<Map<String, Any>> {
    val candidates = mutableMapOf<Field, Set<String>>()
    for (field in fields) {
        val regex = RegExpSource(field.source, RuleId.NO_RULE)
        val delimiter = field.pointer.endsWith("/end") || field.pointer.endsWith("/while")
        if (delimiter && regex.hasBackReferences) continue
        candidates[field] = if (regex.hasAnchor) {
            setOf(
                regex.resolveAnchors(allowA = true, allowG = true),
                regex.resolveAnchors(allowA = false, allowG = true),
                regex.resolveAnchors(allowA = true, allowG = false),
                regex.resolveAnchors(allowA = false, allowG = false)
            )
        } else {
            setOf(regex.source)
        }
    }
    val lib = JoniOnigLib()
    val variants = candidates.values.flatten().distinct()
    lib.createOnigScanner(GrammarPatterns(variants, BooleanArray(variants.size)))
    val failed = lib.failedPatterns
    return candidates.mapNotNull { (field, patterns) ->
        val rejected = patterns.filter { it in failed }
        if (rejected.isEmpty()) null else mapOf("field" to field, "rejected" to rejected)
    }
}

fun main(args: Array<String>) {
    val output = File(args.single())
    val gson = Gson()
    val inputs = output.resolve("inputs.json").reader().use { gson.fromJson(it, Inputs::class.java) }
    val byScope = inputs.grammars.associate { (path, scope) ->
        val source = File(inputs.cacheDir, path).readText()
        val raw = if (path.endsWith(".json")) {
            GrammarReader.readGrammar(source)
        } else {
            GrammarReader.readGrammarFromPlist(source)
        }
        check(raw.scopeName == scope) { "Unexpected scope in $path" }
        scope to raw
    }
    check(byScope.size == inputs.grammars.size) { "Duplicate grammar scope" }
    val result = mapOf(
        "java" to System.getProperty("java.version"),
        "documents" to inputs.documents.map { tokenize(it, byScope) },
        "staticFailures" to scan(inputs.fields)
    )
    output.resolve("kotlin.json").bufferedWriter().use { gson.toJson(result, it) }
}
