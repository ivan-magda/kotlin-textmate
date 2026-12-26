package dev.textmate.registry

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.raw.GrammarReader
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.regex.JoniOnigLib
import dev.textmate.runConcurrently
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

class RegistryConcurrencyTest {

    private fun wordGrammar(scope: String, version: String): RawGrammar = RawGrammar(
        scopeName = scope,
        patterns = listOf(RawRule(match = "\\bword\\b", name = "keyword.$version"))
    )

    private fun loadRaw(resourcePath: String): RawGrammar {
        val stream = javaClass.classLoader.getResourceAsStream(resourcePath)
            ?: error("Resource not found: $resourcePath")
        return stream.use { GrammarReader.readGrammar(it) }
    }

    @Test
    fun `concurrent loadGrammar returns one instance and loads source once`() {
        val raw = wordGrammar("source.test", "test")
        val sourceLoads = AtomicInteger(0)
        val registry = Registry(
            grammarSource = { scope ->
                if (scope == "source.test") {
                    sourceLoads.incrementAndGet()
                    Thread.yield()
                    raw
                } else {
                    null
                }
            },
            onigLib = JoniOnigLib()
        )

        val grammars = runConcurrently(threads = 8) {
            val grammar = requireNotNull(registry.loadGrammar("source.test"))
            val token = grammar.tokenizeLine("word").tokens.single()
            assertEquals("keyword.test", token.scopes.last())
            grammar
        }

        assertEquals(1, sourceLoads.get())
        grammars.forEach { grammar -> assertSame(grammars.first(), grammar) }
    }

    @Test
    fun `addGrammar concurrent with loadGrammar leaves registry usable`() {
        val firstRaw = wordGrammar("source.test", "v1")
        val replacementRaw = wordGrammar("source.test", "v2")
        val registry = Registry(
            grammarSource = { scope -> if (scope == "source.test") firstRaw else null },
            onigLib = JoniOnigLib()
        )
        val oldGrammar = requireNotNull(registry.loadGrammar("source.test"))
        assertEquals("keyword.v1", oldGrammar.tokenizeLine("word").tokens.single().scopes.last())

        val observedScopes = runConcurrently(threads = 8) { index ->
            if (index == 0) {
                registry.addGrammar(replacementRaw)
                emptyList()
            } else {
                val grammar = requireNotNull(registry.loadGrammar("source.test"))
                val scope = grammar.tokenizeLine("word").tokens.single().scopes.last()
                assertTrue(scope == "keyword.v1" || scope == "keyword.v2")
                listOf(scope)
            }
        }

        assertTrue(observedScopes.flatten().all { it == "keyword.v1" || it == "keyword.v2" })
        val reloaded = requireNotNull(registry.loadGrammar("source.test"))
        assertNotSame(oldGrammar, reloaded)
        assertEquals("keyword.v2", reloaded.tokenizeLine("word").tokens.single().scopes.last())
    }

    @Test
    fun `finishing a stale load cannot overwrite a replacement`() {
        val entered = CountDownLatch(1)
        val resume = CountDownLatch(1)
        val source = GrammarSource { scope ->
            entered.countDown()
            check(resume.await(5, TimeUnit.SECONDS))
            wordGrammar(scope, "old")
        }
        val registry = Registry(source)
        val stale = FutureTask { registry.loadGrammar("source.test") }
        thread(isDaemon = true) { stale.run() }
        assertTrue(entered.await(5, TimeUnit.SECONDS))

        registry.addGrammar(wordGrammar("source.test", "new"))
        resume.countDown()
        stale.get(5, TimeUnit.SECONDS)

        val current = requireNotNull(registry.loadGrammar("source.test"))
        assertEquals("keyword.new", current.tokenizeLine("word").tokens.single().scopes.last())
    }

    @Test
    fun `concurrent cross grammar loading and tokenization succeeds`() {
        val scopeToResource = mapOf(
            "source.json" to "grammars/JSON.tmLanguage.json",
            "text.html.markdown" to "grammars/markdown.tmLanguage.json"
        )
        val registry = Registry(
            grammarSource = { scope -> scopeToResource[scope]?.let(::loadRaw) },
            onigLib = JoniOnigLib()
        )

        val results = runConcurrently(threads = 8) { index ->
            if (index % 2 == 0) {
                val grammar = requireNotNull(registry.loadGrammar("source.json"))
                val token = grammar.tokenizeLine("true").tokens.single()
                assertTrue("constant.language.json" in token.scopes)
                grammar
            } else {
                val grammar = requireNotNull(registry.loadGrammar("text.html.markdown"))
                val state = grammar.tokenizeLine("```json").ruleStack
                val token = grammar.tokenizeLine("{\"key\": true}", state)
                    .tokens
                    .first { it.scopes.any { scope -> "constant.language.json" in scope } }
                assertNotNull(token)
                grammar
            }
        }

        assertFalse(results.isEmpty())

        val markdown = requireNotNull(registry.loadGrammar("text.html.markdown"))
        val json = requireNotNull(registry.loadGrammar("source.json"))
        assertNotSame(markdown, json)
    }

    @Test(timeout = 10_000)
    fun `loader tokenizing an already loaded grammar does not deadlock preparation`() {
        lateinit var grammarA: Grammar
        val loaderEntered = CountDownLatch(1)
        val resumeLoader = CountDownLatch(1)
        val registry = Registry(
            grammarSource = { scope ->
                if (scope == "source.b") {
                    loaderEntered.countDown()
                    assertTrue(resumeLoader.await(5, TimeUnit.SECONDS))
                    grammarA.tokenizeLine("x")
                    wordGrammar("source.b", "b")
                } else {
                    null
                }
            },
            onigLib = JoniOnigLib()
        )
        registry.addGrammar(RawGrammar(scopeName = "source.a", patterns = emptyList()))
        grammarA = requireNotNull(registry.loadGrammar("source.a"))

        val loader = thread(name = "loadB", isDaemon = true) {
            requireNotNull(registry.loadGrammar("source.b"))
        }
        assertTrue(loaderEntered.await(5, TimeUnit.SECONDS))

        val preparer = thread(name = "prepareA", isDaemon = true) {
            grammarA.tokenizeLine("text")
        }
        val waitStart = System.nanoTime()
        while (preparer.isAlive && preparer.state != Thread.State.BLOCKED &&
            System.nanoTime() - waitStart < 1_000_000_000L
        ) {
            Thread.sleep(1)
        }
        resumeLoader.countDown()

        loader.join(3_000)
        preparer.join(3_000)
        assertFalse("loader should not remain blocked", loader.isAlive)
        assertFalse("grammar preparation should not remain blocked", preparer.isAlive)
    }

    @Test
    fun `injection order follows addGrammar registration order`() {
        val hostRaw = RawGrammar(scopeName = "source.host", patterns = emptyList())
        val firstInjector = RawGrammar(
            scopeName = "source.injector.first",
            injectionSelector = "source.host",
            patterns = listOf(RawRule(match = "word", name = "keyword.first"))
        )
        val secondInjector = RawGrammar(
            scopeName = "source.injector.second",
            injectionSelector = "source.host",
            patterns = listOf(RawRule(match = "word", name = "keyword.second"))
        )
        val registry = Registry(
            grammarSource = { null },
            onigLib = JoniOnigLib()
        )
        registry.addGrammar(hostRaw)
        registry.addGrammar(secondInjector)
        registry.addGrammar(firstInjector)

        val grammar = requireNotNull(registry.loadGrammar("source.host"))
        val token = grammar.tokenizeLine("word").tokens.single()

        assertTrue("keyword.second" in token.scopes)
        assertFalse("keyword.first" in token.scopes)
    }
}
