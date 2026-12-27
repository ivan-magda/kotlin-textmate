package dev.textmate.grammar.raw

import com.google.gson.JsonIOException
import dev.textmate.grammar.Grammar
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.Reader
import java.io.StringReader

class GrammarReaderPlistTest {

    private val plistGrammar = """<?xml version="1.0" encoding="UTF-8"?>
        <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://unreachable.invalid/PropertyList-1.0.dtd">
        <!-- grammar comment -->
        <plist version="1.0">
        <dict>
            <key>name</key>
            <string>  Test Grammar  </string>
            <key>scopeName</key>
            <string>source.test</string>
            <key>fileTypes</key>
            <array>
                <string>tst</string>
                <string>test</string>
            </array>
            <key>firstLineMatch</key>
            <string><![CDATA[^#!.*<test>]]></string>
            <key>unknownRootField</key>
            <string>ignored</string>
            <key>patterns</key>
            <array>
                <dict>
                    <key>include</key>
                    <string>#keyword</string>
                </dict>
                <dict>
                    <key>include</key>
                    <string>#comment</string>
                </dict>
                <dict>
                    <key>begin</key>
                    <string>"</string>
                    <key>end</key>
                    <string>"</string>
                    <key>name</key>
                    <string>string.quoted.double.test</string>
                    <key>beginCaptures</key>
                    <dict>
                        <key>0</key>
                        <dict>
                            <key>name</key>
                            <string>punctuation.definition.string.begin.test</string>
                        </dict>
                        <key>comment</key>
                        <string>a capture note</string>
                    </dict>
                    <key>applyEndPatternLast</key>
                    <true/>
                    <key>patterns</key>
                    <array>
                        <dict>
                            <key>match</key>
                            <string>\\.</string>
                            <key>name</key>
                            <string>constant.character.escape.test</string>
                        </dict>
                    </array>
                </dict>
                <dict>
                    <key>begin</key>
                    <string>\(</string>
                    <key>end</key>
                    <string>\)</string>
                    <key>while</key>
                    <string>true</string>
                    <key>whileCaptures</key>
                    <dict>
                        <key>0</key>
                        <dict>
                            <key>name</key>
                            <string>meta.while.test</string>
                        </dict>
                    </dict>
                    <key>applyEndPatternLast</key>
                    <integer>1</integer>
                    <key>patterns</key>
                    <array/>
                </dict>
            </array>
            <key>repository</key>
            <dict>
                <key>keyword</key>
                <dict>
                    <key>match</key>
                    <string>\b(if|else)\b</string>
                    <key>name</key>
                    <string>keyword.control.test</string>
                    <key>applyEndPatternLast</key>
                    <integer>0</integer>
                </dict>
                <key>comment</key>
                <dict>
                    <key>match</key>
                    <string>//.*$</string>
                    <key>name</key>
                    <string>comment.line.test</string>
                    <key>applyEndPatternLast</key>
                    <false/>
                </dict>
            </dict>
        </dict>
        </plist>"""

    private val jsonGrammar = """{
        "name": "  Test Grammar  ",
        "scopeName": "source.test",
        "fileTypes": ["tst", "test"],
        "firstLineMatch": "^#!.*<test>",
        "unknownRootField": "ignored",
        "patterns": [
            { "include": "#keyword" },
            { "include": "#comment" },
            {
                "begin": "\"",
                "end": "\"",
                "name": "string.quoted.double.test",
                "beginCaptures": {
                    "0": { "name": "punctuation.definition.string.begin.test" },
                    "comment": "a capture note"
                },
                "applyEndPatternLast": true,
                "patterns": [
                    { "match": "\\\\.", "name": "constant.character.escape.test" }
                ]
            },
            {
                "begin": "\\(",
                "end": "\\)",
                "while": "true",
                "whileCaptures": {
                    "0": { "name": "meta.while.test" }
                },
                "applyEndPatternLast": 1,
                "patterns": []
            }
        ],
        "repository": {
            "keyword": {
                "match": "\\b(if|else)\\b",
                "name": "keyword.control.test",
                "applyEndPatternLast": 0
            },
            "comment": {
                "match": "//.*$",
                "name": "comment.line.test",
                "applyEndPatternLast": false
            }
        }
    }"""

    @Test
    fun `parses a full plist grammar with the same raw model as JSON`() {
        val fromPlist = GrammarReader.readGrammarFromPlist(plistGrammar)
        val fromJson = GrammarReader.readGrammar(jsonGrammar)

        assertEquals(fromJson, fromPlist)
        assertEquals("  Test Grammar  ", fromPlist.name)
        assertEquals("source.test", fromPlist.scopeName)
        assertEquals(listOf("tst", "test"), fromPlist.fileTypes)
        assertEquals("^#!.*<test>", fromPlist.firstLineMatch)
        assertEquals("meta.while.test", fromPlist.patterns!![3].whileCaptures!!.getValue("0").name)
    }

    @Test
    fun `applies boolean and integer applyEndPatternLast values`() {
        val grammar = GrammarReader.readGrammarFromPlist(plistGrammar)

        assertEquals(1, grammar.patterns!![2].applyEndPatternLast)
        assertEquals(1, grammar.patterns[3].applyEndPatternLast)
        assertEquals(0, grammar.repository!!.getValue("keyword").applyEndPatternLast)
        assertEquals(0, grammar.repository.getValue("comment").applyEndPatternLast)
    }

    @Test
    fun `plist and JSON grammars produce identical tokens`() {
        val fromPlist = GrammarReader.readGrammarFromPlist(plistGrammar)
        val fromJson = GrammarReader.readGrammar(jsonGrammar)
        val line = """if "a\"b" // done"""
        val plistTokens = tokenize(fromPlist, line)
        val jsonTokens = tokenize(fromJson, line)

        assertEquals(jsonTokens, plistTokens)
        assertTrue(plistTokens.any { "constant.character.escape.test" in it.scopes })
        assertTrue(plistTokens.any { "comment.line.test" in it.scopes })
    }

    @Test
    fun `explicit plist readers support string input stream and reader`() {
        val expected = GrammarReader.readGrammarFromPlist(plistGrammar)
        val fromStream = ByteArrayInputStream(plistGrammar.toByteArray(Charsets.UTF_8)).use {
            GrammarReader.readGrammarFromPlist(it)
        }
        val fromReader = StringReader(plistGrammar).use { GrammarReader.readGrammarFromPlist(it) }

        assertEquals(expected, fromStream)
        assertEquals(expected, fromReader)
    }

    @Test
    fun `stream plist readers accept a UTF-8 BOM`() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + plistGrammar.toByteArray(Charsets.UTF_8)
        val grammar = ByteArrayInputStream(bytes).use { GrammarReader.readGrammarFromPlist(it) }

        assertEquals("source.test", grammar.scopeName)
    }

    @Test
    fun `wraps reader IO failures in JsonIOException`() {
        val failure = IOException("reader failed")
        val reader = object : Reader() {
            override fun read(cbuf: CharArray, off: Int, len: Int): Int = throw failure
            override fun close() = Unit
        }

        val error = assertThrows(JsonIOException::class.java) {
            GrammarReader.readGrammarFromPlist(reader)
        }
        assertSame(failure, error.cause)
    }

    @Test
    fun `wraps input stream IO failures in JsonIOException`() {
        val failure = IOException("stream failed")
        val inputStream = object : InputStream() {
            override fun read(): Int = throw failure
        }

        val error = assertThrows(JsonIOException::class.java) {
            GrammarReader.readGrammarFromPlist(inputStream)
        }
        assertSame(failure, error.cause)
    }

    @Test
    fun `does not fetch a system DTD from the network`() {
        val content = """<?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE plist SYSTEM "http://unreachable.invalid/PropertyList-1.0.dtd">
            <plist version="1.0"><dict>
                <key>scopeName</key><string>source.test</string>
            </dict></plist>"""

        val grammar = GrammarReader.readGrammarFromPlist(content)

        assertEquals("source.test", grammar.scopeName)
    }

    @Test
    fun `rejects empty and non-dictionary plist roots`() {
        assertPlistFails("<plist version=\"1.0\"/>")
        assertPlistFails("<plist version=\"1.0\"></plist>")
        assertPlistFails("")
        assertPlistFails("  \r\n")
        assertPlistFails("<plist><array><dict/></array></plist>")
        assertPlistFails("<plist><string>source.test</string></plist>")
        assertPlistFails("<plist><true/></plist>")
        assertPlistFails("<plist><dict><key>a</key><string>1</string></dict><dict/></plist>")
        assertPlistFails("<plist><dict><key>scopeName</key><string>source.test</dict></plist>")
    }

    @Test
    fun `counts the root dictionary and nested patterns toward the plist depth limit`() {
        // The root dictionary plus 127 array-dictionary pairs reaches 255 containers.
        val levels = 127
        val prefix = "<plist><dict><key>scopeName</key><string>source.test</string>" +
            "<key>patterns</key><array><dict>".repeat(levels)
        val suffix = "</dict></array>".repeat(levels) + "</dict></plist>"
        val grammar = GrammarReader.readGrammarFromPlist(prefix + "<key>name</key><string>leaf</string>" + suffix)
        var patterns = grammar.patterns
        repeat(levels - 1) { patterns = patterns?.single()?.patterns }
        assertEquals("leaf", patterns?.single()?.name)

        val beforeOverflow = prefix + "<key>patterns</key>"
        for (extra in listOf("<array/>", "<array><dict/></array>")) {
            val error = assertThrows(PlistParseException::class.java) {
                GrammarReader.readGrammarFromPlist(beforeOverflow + extra + suffix)
            }
            assertEquals(beforeOverflow.length, error.offset)
        }
    }

    @Test
    fun `ignores unknown plist keys just like JSON`() {
        val plist = """<plist><dict>
            <key>scopeName</key><string>source.test</string>
            <key>unknown</key><string>ignored</string>
            <key>dateValue</key><date>2007-10-25T12:36:35Z</date>
            <key>dataValue</key><data>YWJj</data>
            </dict></plist>"""
        val grammar = GrammarReader.readGrammarFromPlist(plist)

        assertEquals("source.test", grammar.scopeName)
        assertEquals(RawGrammar(scopeName = "source.test"), grammar)
    }

    private fun tokenize(grammar: RawGrammar, line: String): List<TokenView> {
        val tokenGrammar = Grammar(grammar.scopeName, grammar, JoniOnigLib())
        return tokenGrammar.tokenizeLine(line).tokens.map { TokenView(it.startIndex, it.endIndex, it.scopes) }
    }

    private data class TokenView(
        val startIndex: Int,
        val endIndex: Int,
        val scopes: List<String>
    )

    private fun assertPlistFails(content: String) {
        assertThrows(PlistParseException::class.java) { GrammarReader.readGrammarFromPlist(content) }
    }
}
