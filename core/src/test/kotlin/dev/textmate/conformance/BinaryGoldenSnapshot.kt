package dev.textmate.conformance

import com.google.gson.Gson
import dev.textmate.grammar.Grammar
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.theme.Theme
import dev.textmate.theme.ThemeReader
import org.junit.Assert.assertEquals
import java.io.InputStream

/** Binary rows use the exact same source lines as the scope snapshots. */
internal class BinaryGoldenSnapshot(
    private val generatedWith: String,
    val languageId: Int,
    val colorMap: List<String>,
    private val files: Map<String, List<IntArray>>
) {
    fun checkLines(
        variant: String,
        createGrammar: (RawGrammar) -> Grammar,
        checkLine: (Grammar, String, StateStack?, IntArray, String) -> StateStack
    ) {
        val sources = mutableSetOf<String>()
        for ((_, resource, snapshotPath) in GoldenSnapshotTest.grammars()) {
            val snapshot = ConformanceTestSupport.loadGoldenSnapshot(snapshotPath)
            assertEquals(snapshotPath, snapshot.generatedWith, generatedWith)
            val grammar = createGrammar(ConformanceTestSupport.loadRawGrammar(resource))
            for (file in snapshot.files) {
                sources.add(file.source)
                val rows = files.getValue(file.source)
                assertEquals(file.source, file.lines.size, rows.size)
                var state: StateStack? = null
                for ((index, line) in file.lines.withIndex()) {
                    val location = "$variant ${file.source}:${index + 1} ${line.line}"
                    state = checkLine(grammar, line.line, state, rows[index], location)
                }
            }
        }
        assertEquals(variant, sources, files.keys)
    }
}

internal fun binarySnapshot(variant: String): BinaryGoldenSnapshot =
    resource("conformance/golden/binary-$variant.json").bufferedReader().use {
        Gson().fromJson(it, BinaryGoldenSnapshot::class.java)
    }

internal fun plusTheme(variant: String): Theme = resource("themes/${variant}_vs.json").use { base ->
    resource("themes/${variant}_plus.json").use { overlay ->
        ThemeReader.readTheme(base, overlay)
    }
}

private fun resource(path: String): InputStream =
    BinaryGoldenSnapshot::class.java.classLoader.getResourceAsStream(path) ?: error("Missing resource: $path")
