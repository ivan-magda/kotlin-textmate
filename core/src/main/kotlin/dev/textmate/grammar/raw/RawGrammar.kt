package dev.textmate.grammar.raw

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.TypeAdapter
import com.google.gson.TypeAdapterFactory
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter

/**
 * Top-level TextMate grammar, as loaded from a JSON or XML property list grammar file.
 */
public data class RawGrammar(
    @JsonAdapter(ScopeNameAdapter::class)
    public val scopeName: String,
    public val name: String? = null,
    public val patterns: List<RawRule>? = null,
    public val repository: Map<String, RawRule>? = null,
    public val injections: Map<String, RawRule>? = null,
    public val injectionSelector: String? = null,
    public val fileTypes: List<String>? = null,
    public val firstLineMatch: String? = null
)

/**
 * A single grammar rule. All fields are optional because a rule can be
 * a match rule, a begin/end rule, a begin/while rule, an include-only rule,
 * or just a patterns container.
 */
public data class RawRule(
    public val include: String? = null,
    public val name: String? = null,
    public val contentName: String? = null,
    public val match: String? = null,
    @JsonAdapter(CapturesAdapterFactory::class)
    public val captures: Map<String, RawRule>? = null,
    public val begin: String? = null,
    @JsonAdapter(CapturesAdapterFactory::class)
    public val beginCaptures: Map<String, RawRule>? = null,
    public val end: String? = null,
    @JsonAdapter(CapturesAdapterFactory::class)
    public val endCaptures: Map<String, RawRule>? = null,
    @SerializedName("while")
    public val whilePattern: String? = null,
    @JsonAdapter(CapturesAdapterFactory::class)
    public val whileCaptures: Map<String, RawRule>? = null,
    public val patterns: List<RawRule>? = null,
    public val repository: Map<String, RawRule>? = null,
    @JsonAdapter(BooleanOrIntAdapter::class)
    public val applyEndPatternLast: Int? = null,
    public val comment: String? = null
)

/** Prevents Gson from coercing numbers and booleans into scope names. */
internal class ScopeNameAdapter : TypeAdapter<String>() {
    override fun write(out: JsonWriter, value: String) {
        out.value(value)
    }

    override fun read(input: JsonReader): String {
        if (input.peek() != JsonToken.STRING) throw JsonSyntaxException("Grammar scopeName must be a string")
        return input.nextString()
    }
}

/** Deserializes both JSON booleans (`true`/`false`) and integers (`1`/`0`) to `Int?`. */
internal class BooleanOrIntAdapter : TypeAdapter<Int?>() {
    override fun write(out: JsonWriter, value: Int?) {
        if (value == null) {
            out.nullValue()
        } else {
            out.value(value)
        }
    }

    override fun read(input: JsonReader): Int? =
        when (input.peek()) {
            JsonToken.NULL -> {
                input.nextNull()
                null
            }

            JsonToken.BOOLEAN -> if (input.nextBoolean()) 1 else 0
            JsonToken.NUMBER -> input.nextInt()
            else -> {
                input.skipValue()
                null
            }
        }
}

/**
 * Deserializes a captures map, skipping entries whose value is not an object, such as the `"comment"` notes
 * VS Code's YAML grammars keep next to the numbered captures. vscode-textmate never uses them either:
 * `RuleFactory._compileCaptures` parses a non-numeric key such as `comment` to `NaN`, and tokenization
 * only reads numeric capture indices.
 */
internal class CapturesAdapterFactory : TypeAdapterFactory {
    override fun <T> create(gson: Gson, type: TypeToken<T>): TypeAdapter<T> {
        val rule = gson.getAdapter(RawRule::class.java)
        val adapter = object : TypeAdapter<Map<String, RawRule>?>() {
            override fun write(out: JsonWriter, value: Map<String, RawRule>?) {
                if (value == null) {
                    out.nullValue()
                    return
                }
                out.beginObject()
                for ((key, captureRule) in value) {
                    out.name(key)
                    rule.write(out, captureRule)
                }
                out.endObject()
            }

            override fun read(input: JsonReader): Map<String, RawRule>? {
                if (input.peek() == JsonToken.NULL) {
                    input.nextNull()
                    return null
                }
                val captures = LinkedHashMap<String, RawRule>()
                input.beginObject()
                while (input.hasNext()) {
                    val key = input.nextName()
                    if (input.peek() == JsonToken.BEGIN_OBJECT) captures[key] = rule.read(input) else input.skipValue()
                }
                input.endObject()
                return captures
            }
        }
        @Suppress("UNCHECKED_CAST")
        return adapter as TypeAdapter<T>
    }
}
