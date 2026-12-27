package dev.textmate.grammar.raw

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive

internal object PlistGrammarDecoder {

    // Bound the recursive conversion and Gson decoding at Gson 2.14.0's JSON nesting limit.
    private const val MAX_DEPTH = 255

    fun decode(gson: Gson, content: String): RawGrammar? {
        val parsed = PlistParser.parse(content, maxDepth = MAX_DEPTH)
        if (parsed !is Map<*, *>) {
            throw PlistParseException("Grammar root must be a <dict>", 0)
        }
        return gson.fromJson(parsed.toJsonElement(), RawGrammar::class.java)
    }

    private fun Any?.toJsonElement(): JsonElement =
        when (this) {
            null -> JsonNull.INSTANCE
            is Map<*, *> -> JsonObject().also { jsonObject ->
                for ((key, value) in this) {
                    jsonObject.add(key as String, value.toJsonElement())
                }
            }
            is List<*> -> JsonArray().also { jsonArray ->
                for (value in this) {
                    jsonArray.add(value.toJsonElement())
                }
            }
            is String -> JsonPrimitive(this)
            is Boolean -> JsonPrimitive(this)
            is Number -> JsonPrimitive(this)
            else -> throw PlistParseException("Unsupported property list value: $this", 0)
        }
}
