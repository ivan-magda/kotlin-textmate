package dev.textmate.theme

import com.google.gson.Gson
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Reads VS Code color themes from JSON files and constructs [Theme] instances.
 */
public object ThemeReader {

    private val gson: Gson = Gson()

    /**
     * Reads a single theme from an [InputStream].
     * Supports both modern (`tokenColors`) and legacy (`settings`) formats.
     *
     * The caller is responsible for closing the [inputStream] after this method returns.
     */
    public fun readTheme(inputStream: InputStream): Theme {
        return Theme.createFromRawTheme(parseRawTheme(inputStream))
    }

    /**
     * Reads and merges multiple themes (base + overlays) in order.
     * Later streams override earlier settings. Unscoped token rules take
     * precedence over editor colors across the merged theme.
     *
     * The caller is responsible for closing the streams after this method returns.
     */
    public fun readTheme(vararg inputStreams: InputStream): Theme {
        require(inputStreams.isNotEmpty()) { "At least one theme InputStream is required" }
        return readTheme(inputStreams.toList())
    }

    private fun readTheme(inputStreams: List<InputStream>): Theme {
        var globalIndex = 0
        val allRules = mutableListOf<ParsedThemeRule>()
        var themeName = ""

        for (stream in inputStreams) {
            val raw = parseRawTheme(stream)
            if (raw.name != null) themeName = raw.name

            for (rule in parseTheme(raw)) {
                // Editor defaults sort before all unscoped token rules, even across files.
                allRules.add(if (rule.index == DEFAULT_THEME_RULE_INDEX) rule else rule.copy(index = globalIndex++))
            }
        }

        return Theme.createFromParsedTheme(allRules, name = themeName)
    }

    private fun parseRawTheme(inputStream: InputStream): RawTheme {
        return gson.fromJson(InputStreamReader(inputStream, Charsets.UTF_8), RawTheme::class.java)
            ?: throw IllegalArgumentException("Failed to parse theme: empty or invalid JSON")
    }
}

internal fun parseScopeField(scope: Any?): List<String> {
    return when (scope) {
        null -> listOf("")
        is String -> scope.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("") }
        is List<*> -> scope.filterIsInstance<String>()
        else -> listOf("")
    }
}

private val HEX_COLOR = Regex("#(?:[0-9a-fA-F]{3,4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})")
private const val HEX_RGB_LEN = 6
private const val OPAQUE_ALPHA = 0xFF000000L
private const val BYTE_MASK = 0xFFL
private const val ALPHA_SHIFT = 24
private const val BYTE_BITS = 8

internal fun isValidHexColor(hex: String): Boolean = HEX_COLOR.matches(hex)

@Suppress("MagicNumber") // 16 = hex radix
internal fun parseHexColor(hex: String): Long? {
    if (!isValidHexColor(hex)) return null
    val digits = hex.substring(1)
    val expanded = if (digits.length < HEX_RGB_LEN) {
        buildString { for (digit in digits) append(digit).append(digit) }
    } else {
        digits
    }
    val value = expanded.toLong(16)
    return if (expanded.length == HEX_RGB_LEN) {
        OPAQUE_ALPHA or value
    } else {
        ((value and BYTE_MASK) shl ALPHA_SHIFT) or (value ushr BYTE_BITS)
    }
}

internal fun parseFontStyleMask(fontStyle: String?): FontStyleMask? {
    if (fontStyle == null) return null
    var bits = 0
    for (segment in fontStyle.split(" ")) {
        when (segment.lowercase()) {
            "italic" -> bits = bits or FontStyleMask.ITALIC.bits
            "bold" -> bits = bits or FontStyleMask.BOLD.bits
            "underline" -> bits = bits or FontStyleMask.UNDERLINE.bits
            "strikethrough" -> bits = bits or FontStyleMask.STRIKETHROUGH.bits
        }
    }
    return FontStyleMask(bits)
}
