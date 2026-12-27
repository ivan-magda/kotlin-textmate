package dev.textmate.registry

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CancellationException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class RegistryLoadCycleTest {
    private val host = RawGrammar("source.host", patterns = listOf(RawRule(include = "source.embedded")))
    private val embedded = RawGrammar("source.embedded", patterns = listOf(RawRule(match = "x", name = "keyword")))

    @Test
    fun `loader cannot wait on its own include and can retry after failure`() {
        lateinit var grammar: Grammar
        var retry = false
        val source = GrammarSource {
            if (!retry) grammar.tokenizeLine("x")
            embedded
        }
        val registry = Registry(source)
        registry.addGrammar(host)
        grammar = requireNotNull(registry.loadGrammar(host.scopeName))

        val load = FutureTask { registry.loadGrammar(embedded.scopeName) }
        thread(isDaemon = true) { load.run() }
        assertCycle(load)

        retry = true
        assertEquals("keyword", grammar.tokenizeLine("x").tokens.single().scopes.last())
    }

    @Test
    fun `loader and host preparation cannot wait for one another`() {
        lateinit var grammar: Grammar
        val entered = CountDownLatch(1)
        val resume = CountDownLatch(1)
        val source = GrammarSource {
            entered.countDown()
            check(resume.await(5, TimeUnit.SECONDS))
            grammar.tokenizeLine("x")
            embedded
        }
        val registry = Registry(source)
        registry.addGrammar(host)
        grammar = requireNotNull(registry.loadGrammar(host.scopeName))

        val load = FutureTask { registry.loadGrammar(embedded.scopeName) }
        thread(isDaemon = true) { load.run() }
        assertTrue(entered.await(5, TimeUnit.SECONDS))
        val prepare = FutureTask { grammar.tokenizeLine("x") }
        val worker = thread(isDaemon = true) { prepare.run() }
        // Let the host reach the in-flight include before the loader calls back.
        awaitBlocked(worker)
        resume.countDown()
        assertCycle(load)
        assertCycle(prepare)
    }

    @Test
    fun `interrupting a waiting load does not cancel the owner`() {
        val entered = CountDownLatch(1)
        val resume = CountDownLatch(1)
        val source = GrammarSource {
            entered.countDown()
            check(resume.await(5, TimeUnit.SECONDS))
            embedded
        }
        val registry = Registry(source)
        registry.addGrammar(host)

        val owner = FutureTask { registry.loadGrammar(embedded.scopeName) }
        thread(isDaemon = true) { owner.run() }
        assertTrue(entered.await(5, TimeUnit.SECONDS))

        val waiter = FutureTask { registry.loadGrammar(embedded.scopeName) }
        val waiterThread = thread(isDaemon = true) { waiter.run() }
        awaitBlocked(waiterThread)
        waiterThread.interrupt()
        val failure = assertThrows(ExecutionException::class.java) { waiter.get(3, TimeUnit.SECONDS) }
        assertTrue(failure.cause is CancellationException)

        resume.countDown()
        assertTrue(owner.get(3, TimeUnit.SECONDS) != null)
    }

    @Test
    fun `interrupting preparation does not cancel another caller waiting on it`() {
        val entered = CountDownLatch(1)
        val resume = CountDownLatch(1)
        val source = GrammarSource {
            entered.countDown()
            check(resume.await(5, TimeUnit.SECONDS))
            embedded
        }
        val registry = Registry(source)
        registry.addGrammar(host)
        val grammar = requireNotNull(registry.loadGrammar(host.scopeName))
        val load = FutureTask { registry.loadGrammar(embedded.scopeName) }
        thread(isDaemon = true) { load.run() }
        assertTrue(entered.await(5, TimeUnit.SECONDS))

        val first = FutureTask { grammar.tokenizeLine("x") }
        val owner = thread(isDaemon = true) { first.run() }
        awaitBlocked(owner)
        val second = FutureTask { grammar.tokenizeLine("x") }
        val waiter = thread(isDaemon = true) { second.run() }
        awaitBlocked(waiter)

        owner.interrupt()
        val failure = assertThrows(ExecutionException::class.java) { first.get(3, TimeUnit.SECONDS) }
        resume.countDown()
        assertTrue(failure.cause is CancellationException)
        assertEquals("keyword", second.get(3, TimeUnit.SECONDS).tokens.single().scopes.last())
    }

    private fun awaitBlocked(worker: Thread) {
        val start = System.nanoTime()
        while (worker.state != Thread.State.WAITING && worker.isAlive &&
            System.nanoTime() - start < TimeUnit.SECONDS.toNanos(3)
        ) {
            Thread.sleep(1)
        }
        assertEquals(Thread.State.WAITING, worker.state)
    }

    private fun assertCycle(task: FutureTask<*>) {
        val error = assertThrows(ExecutionException::class.java) { task.get(3, TimeUnit.SECONDS) }
        assertTrue(error.cause is IllegalStateException)
        assertTrue(error.cause?.message.orEmpty().contains("Cyclic grammar"))
    }
}
