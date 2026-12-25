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
        return readTheme(listOf(inputStream))
    }

    /**
     * Reads and merges multiple themes (base + overlays) in order.
     * Earlier streams have lower priority; later streams override.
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
                allRules.add(rule.copy(index = globalIndex++))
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
        is String -> {
            val trimmed = scope.trim(',')
            trimmed.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("") }
        }
        is List<*> -> scope.filterIsInstance<String>()
        else -> listOf("")
    }
}

private const val HEX_RGB_LEN = 6
private const val HEX_RGBA_LEN = 8
private const val BYTE_MASK = 0xFFL
private const val SHIFT_RED = 24
private const val SHIFT_GREEN = 16
private const val SHIFT_BLUE = 8
private const val OPAQUE_ALPHA = 0xFF000000L

internal fun isValidHexColor(hex: String): Boolean = parseHexColor(hex) != null

@Suppress("MagicNumber") // 16 = hex radix
internal fun parseHexColor(hex: String): Long? {
    if (!hex.startsWith("#")) return null
    val digits = hex.substring(1)
    return when (digits.length) {
        HEX_RGB_LEN -> digits.toLongOrNull(16)?.let { rgb -> OPAQUE_ALPHA or rgb }

        HEX_RGBA_LEN -> digits.toLongOrNull(16)?.let { rrggbbaa ->
            val rr = (rrggbbaa shr SHIFT_RED) and BYTE_MASK
            val gg = (rrggbbaa shr SHIFT_GREEN) and BYTE_MASK
            val bb = (rrggbbaa shr SHIFT_BLUE) and BYTE_MASK
            val aa = rrggbbaa and BYTE_MASK
            (aa shl SHIFT_RED) or (rr shl SHIFT_GREEN) or (gg shl SHIFT_BLUE) or bb
        }

        else -> null
    }
}

internal fun parseFontStyleMask(fontStyle: String?): FontStyleMask? {
    if (fontStyle == null) return null
    var bits = 0
    for (segment in fontStyle.split(" ")) {
        when (segment) {
            "italic" -> bits = bits or FontStyleMask.ITALIC.bits
            "bold" -> bits = bits or FontStyleMask.BOLD.bits
            "underline" -> bits = bits or FontStyleMask.UNDERLINE.bits
            "strikethrough" -> bits = bits or FontStyleMask.STRIKETHROUGH.bits
        }
    }
    return FontStyleMask(bits)
}

internal fun parseFontStyle(fontStyle: String?): Set<FontStyle>? =
    parseFontStyleMask(fontStyle)?.toSet()
