package dev.textmate.grammar.raw

import com.google.gson.Gson
import com.google.gson.JsonIOException
import com.google.gson.JsonSyntaxException
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.Reader

/**
 * Reads TextMate grammars from JSON and XML property list files.
 *
 * Rule IDs are not assigned during parsing — they are assigned later
 * during rule compilation by [dev.textmate.grammar.rule.RuleFactory].
 */
public object GrammarReader {

    private val gson: Gson = Gson()

    /**
     * Parses a TextMate grammar from a JSON string.
     *
     * @throws JsonSyntaxException if the JSON is malformed or does not match the expected structure
     */
    public fun readGrammar(json: String): RawGrammar =
        gson.fromJson(json, RawGrammar::class.java)

    /**
     * Parses a TextMate grammar from a JSON [InputStream], decoded as UTF-8.
     *
     * The caller is responsible for closing the [inputStream] after this method returns.
     *
     * @throws JsonSyntaxException if the JSON is malformed or does not match the expected structure
     * @throws JsonIOException if reading from the stream fails
     */
    public fun readGrammar(inputStream: InputStream): RawGrammar =
        readGrammar(InputStreamReader(inputStream, Charsets.UTF_8))

    /**
     * Parses a TextMate grammar from a JSON [Reader].
     *
     * The caller is responsible for closing the [reader] after this method returns.
     *
     * @throws JsonSyntaxException if the JSON is malformed or does not match the expected structure
     * @throws JsonIOException if reading from the reader fails
     */
    public fun readGrammar(reader: Reader): RawGrammar =
        gson.fromJson(reader, RawGrammar::class.java)

    /**
     * Parses a TextMate grammar from an XML property list string.
     *
     * @throws PlistParseException if the property list is malformed or its root is not a dictionary
     * @throws JsonSyntaxException if the parsed property list does not match the expected grammar structure
     */
    public fun readGrammarFromPlist(content: String): RawGrammar =
        PlistGrammarDecoder.decode(gson, content)

    /**
     * Parses a TextMate grammar from an XML property list [InputStream], decoded as UTF-8.
     *
     * The caller is responsible for closing the [inputStream] after this method returns.
     *
     * @throws PlistParseException if the property list is malformed or its root is not a dictionary
     * @throws JsonSyntaxException if the parsed property list does not match the expected grammar structure
     * @throws JsonIOException if reading from the stream fails
     */
    public fun readGrammarFromPlist(inputStream: InputStream): RawGrammar =
        readGrammarFromPlist(InputStreamReader(inputStream, Charsets.UTF_8))

    /**
     * Parses a TextMate grammar from an XML property list [Reader].
     *
     * The caller is responsible for closing the [reader] after this method returns.
     *
     * @throws PlistParseException if the property list is malformed or its root is not a dictionary
     * @throws JsonSyntaxException if the parsed property list does not match the expected grammar structure
     * @throws JsonIOException if reading from the reader fails
     */
    public fun readGrammarFromPlist(reader: Reader): RawGrammar {
        val content = try {
            reader.readText()
        } catch (e: IOException) {
            throw JsonIOException(e)
        }
        return PlistGrammarDecoder.decode(gson, content)
    }
}
