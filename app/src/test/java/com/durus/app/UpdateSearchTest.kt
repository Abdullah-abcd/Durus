package com.durus.app

import com.durus.app.ui2.data.AppUpdates
import com.durus.app.ui2.data.UpdateUi
import com.durus.app.update.Openings
import com.durus.app.update.UpdateSearch
import com.durus.app.update.Updater
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateSearchTest {
    private val new = Updater.Update(999, "1.0.999", "https://example.org/a.apk")
    private val off = Outcome.Fail(Failure("update_check", "no network", java.io.IOException("no network")))
    private val returns = MutableStateFlow(0)

    @Test fun `the network is not ready at the first opening - found a few seconds later`() = runTest {
        var asked = 0
        assertEquals(new, UpdateSearch.find({ if (++asked < 2) off else Outcome.Ok(new) }, returns)); assertEquals(2, asked); assertEquals(5_000, currentTime)
    }

    @Test fun `the network that comes back does not wait`() = runTest {
        var asked = 0
        val found = async { UpdateSearch.find({ if (++asked < 2) off else Outcome.Ok(new) }, returns) }
        runCurrent(); returns.value++; assertEquals(new, found.await()); assertEquals(0, currentTime)
    }

    @Test fun `nothing new is an answer - asked once`() = runTest {
        var asked = 0; assertNull(UpdateSearch.find({ asked++; Outcome.Ok(null) }, returns)); assertEquals(1, asked)
    }

    @Test fun `the server is left alone - a few tries, then only when the network comes back`() = runTest {
        var asked = 0
        val search = async { UpdateSearch.find({ asked++; off }, returns) }
        testScheduler.advanceTimeBy(24 * 3_600_000L); runCurrent(); assertEquals(4, asked)
        repeat(20) { returns.value++; runCurrent() }
        assertNull(search.await()); assertEquals(UpdateSearch.TRIES, asked)
    }

    @Test fun `the window - found and downloaded, a slow download does not hide it`() = runTest {
        val prepared = ArrayList<Updater.Update>()
        val quick = AppUpdates(this, MutableStateFlow(false), { true }, {}, { _, _ -> }, { prepared += it }, { new })
        assertEquals(new, quick.look()); assertEquals(listOf(new), prepared); assertEquals(UpdateUi("1.0.999"), quick.state.value); assertEquals(0, currentTime)
        val end = CompletableDeferred<Unit>()
        val slow = AppUpdates(this, MutableStateFlow(false), { true }, {}, { _, _ -> }, { end.await() }, { new })
        assertEquals(new, slow.look()); assertEquals(10_000, currentTime); end.complete(Unit)
    }

    @Test fun `the window - at each opening, « later » holds a few minutes`() {
        val o = Openings(away = 1000)
        o.back(0); assertFalse(o.closed)
        o.close(); o.left(10); o.back(500); assertTrue(o.closed)
        o.left(600); o.back(1600); assertFalse(o.closed)
    }

    @Test fun `the new interface - shown, one install at a time, and the button comes back`() = runTest {
        val end = CompletableDeferred<Unit>(); var installs = 0; var allowed = false; var opened = 0; val asked = MutableStateFlow(false); val prepared = ArrayList<Updater.Update>()
        val u = AppUpdates(this, asked, { allowed }, { opened++ }, { _, p -> installs++; p(0.5f); end.await() }, { prepared += it }, { new })
        val follow = launch { u.follow() }; runCurrent()
        assertEquals(UpdateUi("1.0.999"), u.state.value); assertEquals(listOf(new), prepared)
        u.install(); assertEquals(UpdateUi.Problem.NOT_ALLOWED, u.state.value!!.problem); assertEquals(1, opened)
        allowed = true; asked.value = true; runCurrent(); assertFalse(asked.value); u.install(); runCurrent()
        assertEquals(1, installs); assertEquals(0.5f, u.state.value!!.progress)
        end.completeExceptionally(java.io.IOException("cut")); runCurrent()
        assertEquals(UpdateUi("1.0.999", problem = UpdateUi.Problem.FAILED), u.state.value)
        assertTrue(follow.isActive); follow.cancel()
    }
}
