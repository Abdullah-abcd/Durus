package com.durus.core.gate

import com.durus.core.util.Clock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GateTest {
    private val minute = 60_000L
    private var now = 1_000_000_000L
    private val store = GateStore.InMemory()
    private val gate = YoutubeGate(Clock { now }, store)

    private fun ask(p: GatePriority, ticket: GateTicket? = null, tapped: Boolean = false) = gate.admit(GateRequest(p, ticket, tapped))
    private fun granted(p: GatePriority, times: Int) = (1..times).count { ask(p) == GateDecision.Granted }
    private fun why(d: GateDecision) = (d as? GateDecision.Denied)?.why

    // G1, the part that needs no phone: the budgets of §3.6.
    @Test fun budgets() {
        assertEquals(6, granted(GatePriority.Aux, 20))
        assertEquals(10, granted(GatePriority.Preload, 20))
        assertEquals(30, granted(GatePriority.Background, 50))
        assertEquals(DenyReason.Budget, why(ask(GatePriority.Aux)))
        now += minute
        assertEquals(6, granted(GatePriority.Aux, 20))
        now += 9 * minute
        assertEquals("global: 60 in the hour", 60 - 52, granted(GatePriority.Preload, 20))
    }

    @Test fun globalCapNeverStopsATap() {
        repeat(20) { granted(GatePriority.Aux, 6); granted(GatePriority.Preload, 10); granted(GatePriority.Background, 30); now += minute }
        assertEquals(DenyReason.Budget, why(ask(GatePriority.Aux)))
        assertEquals("background work never starves the player", GateDecision.Granted, ask(GatePriority.Play))
        repeat(200) { assertEquals(GateDecision.Granted, ask(GatePriority.Play, GateTicket(it + 1L, 1), tapped = true)) }
        assertEquals("a retry loop cannot run away", DenyReason.Budget, why(ask(GatePriority.Play)))
    }

    @Test fun retryAtIsWhenItReallyOpens() {
        granted(GatePriority.Aux, 3); now += 10_000; granted(GatePriority.Aux, 3)
        val denied = ask(GatePriority.Aux) as GateDecision.Denied
        assertEquals(now + 50_000, denied.retryAt)
        now = denied.retryAt - 1
        assertTrue(ask(GatePriority.Aux) is GateDecision.Denied)
        now++
        assertEquals(GateDecision.Granted, ask(GatePriority.Aux))
    }

    @Test fun refusalCloses15Then30Then60() {
        for (pause in listOf(15, 30, 60, 60)) {
            assertEquals(now + pause * minute, gate.refused())
            listOf(GatePriority.Aux, GatePriority.Preload, GatePriority.Background, GatePriority.Play)
                .forEach { assertEquals(DenyReason.Closed, why(ask(it))) }
            now += pause * minute - 1
            assertEquals(DenyReason.Closed, why(ask(GatePriority.Aux)))
            now++
            assertEquals(GateDecision.Granted, ask(GatePriority.Aux))
            assertNull(gate.closedUntil)
        }
    }

    @Test fun oneAttemptPerTapWhileClosed() {
        gate.refused()
        val first = GateTicket(1, 1)
        repeat(3) { assertEquals(GateDecision.Granted, ask(GatePriority.Play, first, tapped = true)) }
        now += minute
        assertEquals("same step, new 15 min", now + 15 * minute, gate.refused(first))
        assertEquals(DenyReason.Closed, why(ask(GatePriority.Play, first, tapped = true)))
        assertEquals(GateDecision.Granted, ask(GatePriority.Play, GateTicket(2, 1), tapped = true))
        assertEquals("the person moved on", DenyReason.Superseded, why(ask(GatePriority.Play, first, tapped = true)))
    }

    @Test fun successGoesBackTo15Minutes() {
        val t = GateTicket(1, 1)
        gate.refused(); now += 15 * minute; gate.refused(); now += 30 * minute
        gate.succeeded(t) // it came from the phone: proves nothing
        assertEquals(1, store.load()!!.step)
        ask(GatePriority.Play, t, tapped = true)
        gate.succeeded(t)
        assertEquals(now + 15 * minute, gate.refused())
        ask(GatePriority.Play, GateTicket(2, 1), tapped = true)
        val end = gate.closedUntil
        gate.succeeded(GateTicket(2, 1))
        assertEquals("the pause runs to its end", end, gate.closedUntil)
        now = end!!
        assertEquals("then a new refusal is the second step", now + 30 * minute, gate.refused())
    }

    @Test fun survivesARestartAndABadClock() {
        gate.refused(GateTicket(900, 1))
        granted(GatePriority.Play, 1)
        val saved = Json.decodeFromString<GateState>(Json.encodeToString(store.load()!!))
        val again = YoutubeGate(Clock { now }, GateStore.InMemory(saved))
        assertEquals(gate.closedUntil, again.closedUntil)
        assertEquals("small ids after a restart", GateDecision.Granted, again.admit(GateRequest(GatePriority.Play, GateTicket(1, 1), true)))
        val wrong = GateState(List(60) { Grant(now + 86_400_000, GatePriority.Aux) }, closedUntil = now + 10 * 86_400_000, step = 9)
        val fixed = GateRules.normalize(wrong, now)
        assertEquals(GateState(emptyList(), now + 60 * minute, 2), fixed)
    }

    @Test fun checkThrows() {
        gate.refused()
        assertThrows(GateDeniedException::class.java) { gate.check(GateRequest(GatePriority.Aux)) }
    }

    @Test fun aNewTapCancelsTheOldWork() = runTest {
        var cancelled = false
        var first: GateResult<String>? = null
        var second: GateResult<String>? = null
        launch { first = gate.run(GatePriority.Play) { try { awaitCancellation() } finally { cancelled = true } } }
        testScheduler.runCurrent()
        launch { second = gate.run(GatePriority.Play) { delay(10); "b" } }
        testScheduler.advanceUntilIdle()
        assertTrue(cancelled)
        assertEquals(GateResult.Superseded, first)
        assertEquals(GateResult.Done("b"), second)
    }

    @Test fun aTapNeverWaitsLongForDeafWork() = runTest {
        launch { gate.run(GatePriority.Play) { kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { delay(25_000) } } }
        testScheduler.runCurrent()
        var at = 0L
        launch { gate.run(GatePriority.Play) { at = currentTime } }
        testScheduler.advanceUntilIdle()
        assertEquals(500, at)
    }

    @Test fun othersWaitForTheVideoThenGoByImportance() = runTest {
        val order = mutableListOf<String>()
        val video = CompletableDeferred<Unit>()
        launch { gate.run(GatePriority.Play) { video.await(); order += "play" } }
        testScheduler.runCurrent()
        val left = launch { gate.run(GatePriority.Aux) { order += "cancelled" } }
        for (p in listOf(GatePriority.Background, GatePriority.Preload, GatePriority.Aux)) {
            launch { gate.run(p) { order += "$p"; delay(100); order += "/$p" } }
        }
        testScheduler.runCurrent()
        assertEquals(emptyList<String>(), order)
        left.cancel()
        video.complete(Unit)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("play", "Aux", "/Aux", "Preload", "/Preload", "Background", "/Background"), order)
    }

    @Test fun aFailureOrACancellationFreesTheDoor() = runTest {
        launch { runCatching { gate.run(GatePriority.Aux) { error("x") } } }
        val job = launch { gate.run(GatePriority.Aux) { awaitCancellation() } }
        launch { runCatching { gate.run(GatePriority.Play) { error("y") } } }
        testScheduler.runCurrent()
        job.cancel()
        testScheduler.advanceUntilIdle()
        assertEquals(GateResult.Done(1), gate.run(GatePriority.Background) { 1 })
    }
}
