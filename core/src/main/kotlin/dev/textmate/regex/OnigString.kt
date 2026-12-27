package dev.textmate.regex

import java.util.concurrent.atomic.AtomicLong

private val nextOnigStringId = AtomicLong()

public class OnigString(public val content: String) {

    internal val id: Long = nextOnigStringId.getAndIncrement()

    public val length: Int
        get() = content.length

    public val utf8Bytes: ByteArray =
        content.toByteArray(Charsets.UTF_8)

    private val isMultiByte: Boolean =
        utf8Bytes.size != content.length

    private val offsetMaps: OffsetMaps? by lazy {
        if (isMultiByte) buildOffsetMaps() else null
    }

    public fun charToByteOffset(charOffset: Int): Int {
        if (charOffset <= 0) return 0
        if (charOffset >= content.length) return utf8Bytes.size
        if (!isMultiByte) return charOffset
        return checkNotNull(offsetMaps).charToByte[charOffset]
    }

    public fun byteToCharOffset(byteOffset: Int): Int {
        if (byteOffset <= 0) return 0
        if (byteOffset >= utf8Bytes.size) return content.length
        if (!isMultiByte) return byteOffset
        return checkNotNull(offsetMaps).byteToChar[byteOffset]
    }

    @Suppress("MagicNumber") // UTF-8 byte lengths: 3 and 4 are self-evident from context
    private fun buildOffsetMaps(): OffsetMaps {
        val charToByte = IntArray(content.length + 1)
        val byteToChar = IntArray(utf8Bytes.size + 1)
        var byteIdx = 0
        var charIdx = 0

        while (charIdx < content.length) {
            val codePoint = Character.codePointAt(content, charIdx)
            val charCount = Character.charCount(codePoint)
            val isUnpairedSurrogate = charCount == 1 && Character.isSurrogate(content[charIdx])
            val byteLength = when {
                isUnpairedSurrogate -> 1
                codePoint <= MAX_1_BYTE -> 1
                codePoint <= MAX_2_BYTES -> 2
                codePoint <= MAX_3_BYTES -> 3
                else -> 4
            }

            charToByte[charIdx] = byteIdx
            if (charCount > 1) {
                charToByte[charIdx + 1] = byteIdx
            }

            for (b in 0 until byteLength) {
                byteToChar[byteIdx + b] = charIdx
            }

            byteIdx += byteLength
            charIdx += charCount
        }

        charToByte[content.length] = byteIdx
        byteToChar[byteIdx] = content.length

        return OffsetMaps(charToByte, byteToChar)
    }

    private class OffsetMaps(
        val charToByte: IntArray,
        val byteToChar: IntArray
    )

    private companion object {
        const val MAX_1_BYTE = 0x7F
        const val MAX_2_BYTES = 0x7FF
        const val MAX_3_BYTES = 0xFFFF
    }
}
