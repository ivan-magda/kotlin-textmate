package dev.textmate.grammar.raw

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PlistParserTest {

    @Test
    fun `parses a plist dictionary with every supported value type`() {
        val content = """<?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://unreachable.invalid/PropertyList-1.0.dtd">
            <!-- a comment -->
            <plist version="1.0">
            <dict>
                <key>string</key>
                <string>hello world</string>
                <key>integer</key>
                <integer>42</integer>
                <key>negative</key>
                <integer>-7</integer>
                <key>real</key>
                <real>1.5</real>
                <key>yes</key>
                <true/>
                <key>no</key>
                <false/>
                <key>array</key>
                <array>
                    <string>first</string>
                    <integer>2</integer>
                </array>
                <key>empty</key>
                <dict/>
                <key>date</key>
                <date>2007-10-25T12:36:35Z</date>
                <key>data</key>
                <data>YWJj</data>
            </dict>
            </plist>"""

        val parsed = PlistParser.parse(content) as Map<*, *>
        assertEquals(
            listOf("string", "integer", "negative", "real", "yes", "no", "array", "empty", "date", "data"),
            parsed.keys.toList()
        )
        assertEquals("hello world", parsed["string"])
        assertEquals(42L, parsed["integer"])
        assertEquals(-7L, parsed["negative"])
        assertEquals(1.5, parsed["real"] as Double, 0.0)
        assertEquals(true, parsed["yes"])
        assertEquals(false, parsed["no"])
        assertEquals(listOf("first", 2L), parsed["array"])
        assertTrue((parsed["empty"] as Map<*, *>).isEmpty())
        assertEquals("2007-10-25T12:36:35Z", parsed["date"])
        assertEquals("YWJj", parsed["data"])
    }

    @Test
    fun `decodes named and numeric entities and preserves string whitespace`() {
        val content = """<plist><dict><key>text</key>
            <string>  &lt;a &amp; &#66; &#x43; &quot;d&quot; &apos;e&apos;&gt;  </string>
            </dict></plist>"""

        val parsed = PlistParser.parse(content) as Map<*, *>
        assertEquals("  <a & B C \"d\" 'e'>  ", parsed["text"])
    }

    @Test
    fun `supports CDATA sections without entity decoding`() {
        val content = """<plist><dict><key>text</key><string><![CDATA[^#!.*<test> &amp;]]></string></dict></plist>"""

        val parsed = PlistParser.parse(content) as Map<*, *>
        assertEquals("^#!.*<test> &amp;", parsed["text"])
    }

    @Test
    fun `supports self-closing tags and empty strings`() {
        val content = """<plist><dict><key>empty</key><string/><key>items</key><array/>""" +
            """<key>map</key><dict/></dict></plist>"""

        val parsed = PlistParser.parse(content) as Map<*, *>
        assertEquals("", parsed["empty"])
        assertEquals(emptyList<Any?>(), parsed["items"])
        assertTrue((parsed["map"] as Map<*, *>).isEmpty())
    }

    @Test
    fun `skips leading BOM, whitespace, comments and processing instructions`() {
        val content = "\uFEFF \n<?xml version=\"1.0\"?><!-- comment -->\n" +
            "<plist version=\"1.0\"><dict><key>scopeName</key><string>source.test</string></dict></plist>"

        val parsed = PlistParser.parse(content) as Map<*, *>
        assertEquals("source.test", parsed["scopeName"])
    }

    @Test
    fun `accepts a dictionary root without a plist wrapper`() {
        val content = "<dict><key>scopeName</key><string>source.test</string></dict>"

        val parsed = PlistParser.parse(content) as Map<*, *>
        assertEquals("source.test", parsed["scopeName"])
    }

    @Test
    fun `parses deeply nested arrays without stack overflow`() {
        val depth = 5_000
        val content = buildString {
            append("<plist>")
            repeat(depth) { append("<array>") }
            append("<string>x</string>")
            repeat(depth) { append("</array>") }
            append("</plist>")
        }

        val parsed = PlistParser.parse(content)
        assertTrue(parsed is List<*>)
    }

    @Test
    fun `rejects empty plists and missing root values`() {
        assertPlistFails("")
        assertPlistFails("  \n\t ")
        assertPlistFails("<plist version=\"1.0\"/>")
        assertPlistFails("<plist version=\"1.0\"></plist>")
    }

    @Test
    fun `rejects malformed and mismatched tags`() {
        assertPlistFails("<plist><dict><key>scopeName</key><string>source.test</dict></plist>")
        assertPlistFails("<plist><dict><key>scopeName</key></dict></plist>")
        assertPlistFails("<plist><dict><key>scopeName</key><string>source.test</string></dict>")
        assertPlistFails("<plist><dict><key>scopeName</key><unknown/></dict></plist>")
        assertPlistFails("<plist><dict><string>no key</string></dict></plist>")
    }

    @Test
    fun `rejects multiple root values`() {
        assertPlistFails(
            "<plist><dict><key>a</key><string>1</string></dict><dict><key>b</key><string>2</string></dict></plist>"
        )
        assertPlistFails("<dict><key>a</key><string>1</string></dict><dict><key>b</key><string>2</string></dict>")
    }

    @Test
    fun `rejects invalid entities and numeric values`() {
        assertPlistFails("<plist><dict><key>a</key><string>&unknown;</string></dict></plist>")
        assertPlistFails("<plist><dict><key>a</key><string>&#x110000;</string></dict></plist>")
        assertPlistFails("<plist><dict><key>a</key><integer>not-a-number</integer></dict></plist>")
        assertPlistFails("<plist><dict><key>a</key><real>not-a-number</real></dict></plist>")
    }

    @Test
    fun `error contains the offset of the malformed input`() {
        val content = "<plist><dict><key>scopeName</key><string>source.test</dict></plist>"
        val error = assertThrows(PlistParseException::class.java) { PlistParser.parse(content) }
        assertEquals(content.indexOf("</dict>"), error.offset)
        assertTrue(error.message!!.contains("offset"))
    }

    @Test
    fun `ignores attributes on the plist wrapper`() {
        val content = "<plist version=\"1.0\" custom=\"x\"><dict><key>a</key><string>b</string></dict></plist>"
        val parsed = PlistParser.parse(content) as Map<*, *>
        assertEquals("b", parsed["a"])
        assertFalse(parsed.containsKey("version"))
    }

    private fun assertPlistFails(content: String) {
        assertThrows(PlistParseException::class.java) { PlistParser.parse(content) }
    }
}
