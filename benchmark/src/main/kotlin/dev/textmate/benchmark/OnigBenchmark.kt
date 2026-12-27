package dev.textmate.benchmark

import dev.textmate.regex.JoniOnigLib
import dev.textmate.regex.OnigScanner
import dev.textmate.regex.OnigString
import org.openjdk.jmh.annotations.Benchmark
import org.openjdk.jmh.annotations.BenchmarkMode
import org.openjdk.jmh.annotations.Level
import org.openjdk.jmh.annotations.Mode
import org.openjdk.jmh.annotations.OutputTimeUnit
import org.openjdk.jmh.annotations.Param
import org.openjdk.jmh.annotations.Scope
import org.openjdk.jmh.annotations.Setup
import org.openjdk.jmh.annotations.State
import java.util.concurrent.TimeUnit

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
open class OnigBenchmark {

    @Param("ascii", "mixed", "long")
    lateinit var scenario: String

    private val lib = JoniOnigLib()
    private lateinit var text: String
    private lateinit var onigString: OnigString
    private lateinit var scanner: OnigScanner
    private lateinit var charOffsets: IntArray
    private lateinit var byteOffsets: IntArray

    @Setup(Level.Trial)
    fun setUp() {
        text = when (scenario) {
            "ascii" -> "val x = 42; // benchmark line\n".repeat(20)
            "long" -> "val café = 42; // 日本語 😀 x = \"text\"\n".repeat(30)
            else -> "val café = 42; // 日本語 😀 x = \"text\"\n".repeat(10)
        }
        onigString = lib.createOnigString(text)

        val validCharOffsets = validCharOffsets(text)
        charOffsets = sample(validCharOffsets, 64)
        byteOffsets = IntArray(charOffsets.size) { onigString.charToByteOffset(charOffsets[it]) }

        // Build any lazily initialized offset maps outside the measured methods.
        onigString.charToByteOffset(charOffsets[charOffsets.size / 2])
        onigString.byteToCharOffset(byteOffsets[byteOffsets.size / 2])
        scanner = lib.createOnigScanner(
            listOf(
                "\\bval\\b",
                "\\bclass\\b",
                "\\d+",
                "\"[^\"]*\"",
                "[A-Za-z_]+",
            )
        )
    }

    @Benchmark
    fun createOnigString(): OnigString = lib.createOnigString(text)

    @Benchmark
    fun createOnigStringWithOffsetMaps(): OnigString {
        val string = lib.createOnigString(text)
        string.charToByteOffset(charOffsets[charOffsets.size / 2])
        string.byteToCharOffset(byteOffsets[byteOffsets.size / 2])
        return string
    }

    @Benchmark
    fun charToByteOffsets(): Int {
        var sum = 0
        for (offset in charOffsets) {
            sum += onigString.charToByteOffset(offset)
        }
        return sum
    }

    @Benchmark
    fun byteToCharOffsets(): Int {
        var sum = 0
        for (offset in byteOffsets) {
            sum += onigString.byteToCharOffset(offset)
        }
        return sum
    }

    @Benchmark
    fun findNextMatch(): Int {
        var sum = 0
        for (start in charOffsets) {
            val match = scanner.findNextMatchSync(onigString, start)
            if (match != null) sum += match.captureIndices[0].start
        }
        return sum
    }

    @Benchmark
    fun repeatedFindNextMatch(): Int {
        var sum = 0
        repeat(64) {
            val match = scanner.findNextMatchSync(onigString, 0)
            if (match != null) sum += match.captureIndices[0].start
        }
        return sum
    }

    private fun validCharOffsets(value: String): IntArray {
        val offsets = ArrayList<Int>()
        var index = 0
        offsets.add(index)
        while (index < value.length) {
            index += Character.charCount(Character.codePointAt(value, index))
            offsets.add(index)
        }
        return offsets.toIntArray()
    }

    private fun sample(values: IntArray, count: Int): IntArray {
        if (values.size <= count) return values
        return IntArray(count) { i -> values[(i * (values.size - 1)) / (count - 1)] }
    }
}
