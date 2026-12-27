package dev.textmate.grammar.raw

/**
 * Lightweight parser for the XML property list subset used by TextMate grammars.
 *
 * The parser is iterative to avoid stack overflows on deeply nested input and does not resolve external DTDs or
 * entities. It returns a tree of [LinkedHashMap], [ArrayList] and scalar values, or throws [PlistParseException].
 */
internal object PlistParser {

    private const val BOM = '\uFEFF'
    private const val MIN_SURROGATE_CODE = 0xD800
    private const val MAX_SURROGATE_CODE = 0xDFFF
    private const val COMMENT_PREFIX = "<!--"
    private const val COMMENT_SUFFIX = "-->"
    private const val PROCESSING_INSTRUCTION_PREFIX = "<?"
    private const val PROCESSING_INSTRUCTION_SUFFIX = "?>"
    private const val DECLARATION_PREFIX = "<!"
    private const val CLOSING_TAG_PREFIX = "</"
    private const val CDATA_PREFIX = "<![CDATA["
    private const val CDATA_SUFFIX = "]]>"
    private const val HEX_ENTITY_PREFIX = "#x"
    private const val HEX_ENTITY_PREFIX_UPPER = "#X"
    private const val DECIMAL_ENTITY_PREFIX = "#"
    private const val HEX_RADIX = 16
    private const val DECIMAL_RADIX = 10

    fun parse(content: String, maxDepth: Int = Int.MAX_VALUE): Any? = Parser(content, maxDepth).parse()

    private sealed interface Frame

    private class DictFrame : Frame {
        val values: LinkedHashMap<String, Any?> = LinkedHashMap()
        var pendingKey: String? = null
    }

    private class ArrayFrame : Frame {
        val values: ArrayList<Any?> = ArrayList()
    }

    private data class OpenTag(
        val name: String,
        val selfClosing: Boolean
    )

    @Suppress("TooManyFunctions")
    private class Parser(
        private val source: String,
        private val maxDepth: Int
    ) {
        private val length: Int = source.length
        private var pos: Int = 0
        private val frames: ArrayList<Frame> = ArrayList()

        private var rootSeen: Boolean = false
        private var rootValue: Any? = null
        private var plistOpen: Boolean = false
        private var plistClosed: Boolean = false

        fun parse(): Any? {
            if (length > 0 && source[0] == BOM) {
                pos = 1
            }

            while (true) {
                skipWhitespace()
                if (pos >= length) {
                    break
                }
                parseNext()
            }
            validateComplete()
            return rootValue
        }

        private fun parseNext() {
            if (source[pos] != '<') {
                fail("Expected '<'", pos)
            }
            when {
                startsWith(COMMENT_PREFIX) -> skipComment()
                startsWith(PROCESSING_INSTRUCTION_PREFIX) -> skipProcessingInstruction()
                startsWith(DECLARATION_PREFIX) -> skipDeclaration()
                startsWith(CLOSING_TAG_PREFIX) -> {
                    val closingStart = pos
                    pos += CLOSING_TAG_PREFIX.length
                    val name = readClosingTagName(closingStart)
                    handleClosingTag(name, closingStart)
                }
                else -> {
                    val tagStart = pos
                    pos++
                    val tag = readOpenTag(tagStart)
                    handleOpeningTag(tag, tagStart)
                }
            }
        }

        private fun validateComplete() {
            if (frames.isNotEmpty()) {
                val name = when (frames.last()) {
                    is DictFrame -> "dict"
                    is ArrayFrame -> "array"
                }
                fail("Unclosed <$name>", length)
            }
            if (plistOpen && !plistClosed) {
                fail("Unclosed <plist>", length)
            }
            if (!rootSeen) {
                fail("Plist contains no root value", length)
            }
        }

        private fun handleOpeningTag(tag: OpenTag, tagStart: Int) {
            if (plistClosed) {
                fail("Unexpected <${tag.name}> after </plist>", tagStart)
            }

            when (tag.name) {
                "plist" -> openPlist(tag, tagStart)
                "dict" -> openContainer(DictFrame(), tag.selfClosing, tagStart)
                "array" -> openContainer(ArrayFrame(), tag.selfClosing, tagStart)
                "key" -> readKey(tag, tagStart)
                else -> attachScalar(tag, tagStart)
            }
        }

        private fun openPlist(tag: OpenTag, tagStart: Int) {
            if (plistOpen || frames.isNotEmpty() || rootSeen) {
                fail("Unexpected <plist>", tagStart)
            }
            if (tag.selfClosing) {
                fail("Plist contains no root value", tagStart)
            }
            plistOpen = true
        }

        private fun readKey(tag: OpenTag, tagStart: Int) {
            val frame = frames.lastOrNull() as? DictFrame
                ?: fail("<key> must be inside <dict>", tagStart)
            if (frame.pendingKey != null) {
                fail("Missing value for <key>${frame.pendingKey}</key>", tagStart)
            }
            frame.pendingKey = if (tag.selfClosing) "" else readTextContent("key", tagStart)
        }

        private fun attachScalar(tag: OpenTag, tagStart: Int) {
            when (tag.name) {
                "string" -> attach(if (tag.selfClosing) "" else readTextContent("string", tagStart))
                "integer" -> {
                    val text = readRequiredTextContent("integer", tag.selfClosing, tagStart)
                    attach(parseInteger(text, tagStart))
                }
                "real" -> {
                    val text = readRequiredTextContent("real", tag.selfClosing, tagStart)
                    attach(parseReal(text, tagStart))
                }
                "date", "data" -> {
                    val text = if (tag.selfClosing) "" else readTextContent(tag.name, tagStart)
                    attach(text)
                }
                "true" -> attachBoolean(true, tag, tagStart)
                "false" -> attachBoolean(false, tag, tagStart)
                else -> fail("Unexpected <${tag.name}> tag", tagStart)
            }
        }

        private fun attachBoolean(value: Boolean, tag: OpenTag, tagStart: Int) {
            if (!tag.selfClosing) {
                readTextContent(tag.name, tagStart)
            }
            attach(value)
        }

        private fun openContainer(frame: Frame, selfClosing: Boolean, tagStart: Int) {
            if (frames.size >= maxDepth) {
                fail("Property list nesting exceeds $maxDepth containers", tagStart)
            }
            attach(
                when (frame) {
                    is DictFrame -> frame.values
                    is ArrayFrame -> frame.values
                }
            )
            if (!selfClosing) {
                frames.add(frame)
            }
        }

        private fun handleClosingTag(name: String, closingStart: Int) {
            when (name) {
                "dict" -> {
                    val frame = frames.lastOrNull() as? DictFrame
                        ?: fail("Unexpected </dict>", closingStart)
                    if (frame.pendingKey != null) {
                        fail("Missing value for <key>${frame.pendingKey}</key>", closingStart)
                    }
                    frames.removeAt(frames.lastIndex)
                }

                "array" -> {
                    if (frames.lastOrNull() !is ArrayFrame) {
                        fail("Unexpected </array>", closingStart)
                    }
                    frames.removeAt(frames.lastIndex)
                }

                "plist" -> {
                    if (!plistOpen || plistClosed || frames.isNotEmpty()) {
                        fail("Unexpected </plist>", closingStart)
                    }
                    plistOpen = false
                    plistClosed = true
                }

                else -> fail("Unexpected closing tag </$name>", closingStart)
            }
        }

        private fun attach(value: Any?) {
            val frame = frames.lastOrNull()
            if (frame != null) {
                when (frame) {
                    is DictFrame -> {
                        val key = frame.pendingKey ?: fail("Missing <key> before value", pos)
                        frame.values[key] = value
                        frame.pendingKey = null
                    }
                    is ArrayFrame -> frame.values.add(value)
                }
                return
            }

            if (rootSeen) {
                fail("Multiple root values are not allowed", pos)
            }
            rootValue = value
            rootSeen = true
        }

        private fun readRequiredTextContent(name: String, selfClosing: Boolean, tagStart: Int): String {
            if (selfClosing) {
                fail("Empty <$name> is not allowed", tagStart)
            }
            return readTextContent(name, tagStart)
        }

        private fun readTextContent(name: String, tagStart: Int): String {
            val value = StringBuilder()
            while (pos < length) {
                when {
                    startsWith(CLOSING_TAG_PREFIX) -> {
                        val closingStart = pos
                        pos += CLOSING_TAG_PREFIX.length
                        val closingName = readClosingTagName(closingStart)
                        if (closingName != name) {
                            fail("Expected </$name> but found </$closingName>", closingStart)
                        }
                        return value.toString()
                    }

                    startsWith(CDATA_PREFIX) -> {
                        val cdataStart = pos
                        pos += CDATA_PREFIX.length
                        val end = source.indexOf(CDATA_SUFFIX, pos)
                        if (end == -1) {
                            fail("Unterminated CDATA section", cdataStart)
                        }
                        value.append(source, pos, end)
                        pos = end + CDATA_SUFFIX.length
                    }

                    startsWith(COMMENT_PREFIX) -> skipComment()
                    startsWith(PROCESSING_INSTRUCTION_PREFIX) -> skipProcessingInstruction()
                    source[pos] == '<' -> fail("Unexpected '<' inside <$name>", pos)
                    source[pos] == '&' -> value.append(readEntity())
                    else -> {
                        value.append(source[pos])
                        pos++
                    }
                }
            }
            fail("Unterminated <$name>", tagStart)
        }

        private fun readEntity(): String {
            val entityStart = pos
            pos++
            val semicolon = source.indexOf(';', pos)
            if (semicolon == -1) {
                fail("Unterminated entity reference", entityStart)
            }
            val reference = source.substring(pos, semicolon)
            pos = semicolon + 1

            return when (reference) {
                "amp" -> "&"
                "lt" -> "<"
                "gt" -> ">"
                "quot" -> "\""
                "apos" -> "'"
                else -> {
                    val codePoint = when {
                        reference.startsWith(HEX_ENTITY_PREFIX) || reference.startsWith(HEX_ENTITY_PREFIX_UPPER) ->
                            reference.substring(HEX_ENTITY_PREFIX.length).toIntOrNull(HEX_RADIX)
                        reference.startsWith(DECIMAL_ENTITY_PREFIX) ->
                            reference.substring(DECIMAL_ENTITY_PREFIX.length).toIntOrNull(DECIMAL_RADIX)
                        else -> null
                    } ?: fail("Unknown entity &$reference;", entityStart)
                    codePointToString(codePoint, entityStart)
                }
            }
        }

        private fun codePointToString(codePoint: Int, offset: Int): String {
            if (codePoint < 0 || codePoint > Character.MAX_CODE_POINT ||
                codePoint in MIN_SURROGATE_CODE..MAX_SURROGATE_CODE
            ) {
                fail("Invalid character reference", offset)
            }
            return String(Character.toChars(codePoint))
        }

        private fun parseInteger(text: String, offset: Int): Long =
            text.trim().toLongOrNull() ?: fail("Invalid <integer> value '$text'", offset)

        private fun parseReal(text: String, offset: Int): Double =
            text.trim().toDoubleOrNull() ?: fail("Invalid <real> value '$text'", offset)

        private fun readOpenTag(tagStart: Int): OpenTag {
            val contentStart = pos
            var quote: Char? = null
            while (pos < length) {
                val ch = source[pos]
                if (quote == null && ch == '>') {
                    return finishOpenTag(contentStart, tagStart)
                }
                if (quote == null && (ch == '"' || ch == '\'')) {
                    quote = ch
                } else if (quote != null && ch == quote) {
                    quote = null
                }
                pos++
            }
            fail("Unterminated tag", tagStart)
        }

        private fun finishOpenTag(contentStart: Int, tagStart: Int): OpenTag {
            val raw = source.substring(contentStart, pos).trim()
            pos++
            val selfClosing = raw.endsWith("/")
            val content = if (selfClosing) raw.dropLast(1).trim() else raw
            val name = content.takeWhile { !it.isWhitespace() }
            if (name.isEmpty()) {
                fail("Missing tag name", tagStart)
            }
            return OpenTag(name, selfClosing)
        }

        private fun readClosingTagName(tagStart: Int): String {
            val nameStart = pos
            while (pos < length && !source[pos].isWhitespace() && source[pos] != '>') {
                pos++
            }
            val name = source.substring(nameStart, pos)
            if (name.isEmpty()) {
                fail("Missing closing tag name", tagStart)
            }
            skipWhitespace()
            if (pos >= length || source[pos] != '>') {
                fail("Expected '>' to close </$name>", pos)
            }
            pos++
            return name
        }

        private fun skipWhitespace() {
            while (pos < length && source[pos].isXmlWhitespace()) {
                pos++
            }
        }

        private fun skipComment() {
            val start = pos
            pos += COMMENT_PREFIX.length
            val end = source.indexOf(COMMENT_SUFFIX, pos)
            if (end == -1) {
                fail("Unterminated comment", start)
            }
            pos = end + COMMENT_SUFFIX.length
        }

        private fun skipProcessingInstruction() {
            val start = pos
            pos += PROCESSING_INSTRUCTION_PREFIX.length
            val end = source.indexOf(PROCESSING_INSTRUCTION_SUFFIX, pos)
            if (end == -1) {
                fail("Unterminated processing instruction", start)
            }
            pos = end + PROCESSING_INSTRUCTION_SUFFIX.length
        }

        private fun skipDeclaration() {
            val start = pos
            pos += DECLARATION_PREFIX.length
            var quote: Char? = null
            var bracketDepth = 0
            while (pos < length) {
                val ch = source[pos]
                pos++
                if (quote != null) {
                    if (ch == quote) {
                        quote = null
                    }
                    continue
                }
                when (ch) {
                    '"', '\'' -> quote = ch
                    '[' -> bracketDepth++
                    ']' -> if (bracketDepth > 0) bracketDepth--
                    '>' -> if (bracketDepth == 0) return
                }
            }
            fail("Unterminated declaration", start)
        }

        private fun startsWith(prefix: String): Boolean =
            source.regionMatches(pos, prefix, 0, prefix.length)

        private fun Char.isXmlWhitespace(): Boolean =
            this == ' ' || this == '\t' || this == '\r' || this == '\n'

        private fun fail(message: String, offset: Int): Nothing {
            throw PlistParseException(message, offset)
        }
    }
}
