package com.durus.core.player

import com.durus.core.gate.GateDecision
import com.durus.core.gate.GatePriority
import com.durus.core.gate.GateRequest
import com.durus.core.util.Outcome
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** M1 to M9 of docs/refonte/ARCHITECTURE.md §9, on the real loop, the real gate and a small fake Media3. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayerScenarioTest {
    private val a = V("a")
    private val b = V("b")
    private val c = V("c")

    private fun scenario(initial: PlayerState = PlayerState(), test: Rig.() -> Unit) = runTest { Rig(this, initial).test() }

    private fun Rig.playing(video: V = a, queue: List<V> = listOf(a, b, c), kind: QueueKind = QueueKind.Plain) {
        send(Event.Play(video, queue, kind = kind))
        waitFor("playing") { phase is Phase.Playing }
    }

    private inline fun <reified T : Effect.Device> Rig.sent() = device.log.filterIsInstance<T>()

    @Test fun m1_oldPlaybackNeverTouchesTheNewOne() = scenario {
        playing()
        elapse(20_000)
        engine.delayMs = 5_000
        send(Event.Play(b, listOf(a, b, c)))
        val resolving = phase as Phase.Resolving
        assertEquals("a", resolving.outgoing?.video?.videoId)
        assertTrue("a goes on while b resolves", device.sounding)
        device.error = FailureClass.ExpiredLink // a's link dies during that time
        elapse(2_000)
        val now = phase as Phase.Resolving
        assertNull(now.outgoing)
        assertEquals("only its own place arrived meanwhile", resolving.play.copy(posKnown = true), now.play)
        waitFor("b") { phase is Phase.Playing }
        assertEquals("b", play.video.videoId)
        val before = state
        val old = PlayId(1)
        listOf(
            Event.PositionTick(old, 1, 999_000), Event.PlayerError(old, 9, failed(FailureClass.Gone)), Event.PlayerEnded(old, 1),
            Event.Resolved(old, 1, M()), Event.ResolveFailed(old, 1, failed(FailureClass.Refused)), Event.Toggle(old), Event.SeekTo(0, old),
            Event.TimerFired(old, TimerKind.Retry), Event.PlayerLost(old, 1), Event.PositionLoaded(old, 5, true), Event.Transitioned(old),
        ).forEach {
            val step = PlayerMachine.reduce(before, it, clock.now())
            assertTrue("$it", step.dropped && step.effects.isEmpty() && step.state === before)
            send(it)
        }
        assertEquals(before, state)
        assertEquals(11, loop.dropped)
    }

    @Test fun m2_noByteFor12SecondsStartsAgainAlone() = scenario {
        playing()
        elapse(60_000)
        device.flow = 0.0 // the connection stays open, nothing comes
        waitFor("buffering", 80_000) { phase is Phase.Buffering }
        val at = play.posMs
        val prepares = sent<Effect.Prepare>().size
        elapse(11_000)
        assertEquals("not too early", prepares, sent<Effect.Prepare>().size)
        elapse(3_000)
        assertEquals("first the same links", prepares + 1, sent<Effect.Prepare>().size)
        assertEquals(at, sent<Effect.Prepare>().last().startAtMs)
        assertEquals(1, engine.calls.size)
        elapse(14_000)
        assertEquals("then new links", ResolveMode.Fresh, engine.calls.last().mode)
        device.flow = 5.0
        waitFor("playing") { phase is Phase.Playing }
        assertEquals(at, sent<Effect.Prepare>().last().startAtMs)
    }

    @Test fun m3_tunnelOf30Minutes() = scenario {
        playing()
        elapse(120_000)
        device.cut = true
        engine.answer = { noNetwork }
        send(Event.NetChanged(NetState(validated = false)))
        waitFor("waiting", 90_000) { phase is Phase.WaitingNetwork }
        val at = play.posMs
        val asked = engine.calls.size
        repeat(30) {
            elapse(60_000)
            assertTrue("never gives up: $phase", phase is Phase.WaitingNetwork || phase is Phase.Buffering || phase is Phase.Resolving)
        }
        assertTrue("the tunnel does not eat the YouTube budget", engine.calls.size - asked <= 6)
        device.cut = false
        engine.answer = { Outcome.Ok(M()) }
        send(Event.NetChanged(NetState(validated = true)))
        waitFor("playing alone", 5_000) { phase is Phase.Playing }
        assertEquals(at, sent<Effect.Prepare>().last().startAtMs)
        assertTrue(app.none { it is Effect.ShowEmbed || it is Effect.Notify })
    }

    @Test fun m3_wrongVerdictOfAndroidStillGetsAChance() = scenario {
        playing()
        device.error = FailureClass.Network
        send(Event.NetChanged(NetState(validated = false))) // and it will never change again
        waitFor("waiting") { phase is Phase.WaitingNetwork }
        waitFor("playing", 6 * 60_000) { phase is Phase.Playing }
    }

    @Test fun m4_countersGoBackToZeroAfter30HealthySeconds() = scenario {
        val long = V("long", 4 * 3600)
        engine.answer = { Outcome.Ok(M(durationMs = 4 * 3_600_000L)) }
        playing(long, listOf(long))
        repeat(5) {
            elapse(36 * 60_000)
            device.error = FailureClass.ExpiredLink
            waitFor("new links") { phase is Phase.Resolving }
            waitFor("playing") { phase is Phase.Playing }
            elapse(31_000)
            assertEquals(emptyList<Long>(), play.recoveries)
            assertEquals(0, play.stalls)
            assertEquals(0, play.netTries)
        }
        assertTrue(phases.none { it is Phase.Blocked || it is Phase.Embed })
    }

    @Test fun m4_aLinkThatAlwaysDiesStopsQuickly() = scenario {
        send(Event.VisibilityChanged(Visibility.Background))
        engine.answer = { Outcome.Ok(M()) }
        playing()
        repeat(4) {
            waitFor("prepared") { phase is Phase.Buffering || phase is Phase.Playing || phase is Phase.Blocked }
            device.error = FailureClass.ExpiredLink
            elapse(2_500)
        }
        val blocked = phase as Phase.Blocked
        assertEquals(BlockReason.EngineBroken, blocked.reason)
        assertTrue(Exit.Embed in blocked.exits)
        assertEquals("1 + 3 new links", 4, engine.calls.size)
    }

    @Test fun m5_serviceDestroyedDuringPause() = scenario {
        progress.rows["a"] = FakeProgress.Row(48 * 60_000, false)
        playing()
        assertEquals(48 * 60_000 - 3_000L, sent<Effect.Prepare>().single().startAtMs)
        elapse(60_000)
        send(Event.Toggle())
        val saved = progress.rows.getValue("a").posMs
        assertTrue(saved > 48 * 60_000)
        device.destroy()
        elapse(20 * 60_000)
        assertTrue(phase is Phase.Paused)
        send(Event.Toggle())
        waitFor("playing") { phase is Phase.Playing }
        assertEquals(saved - 3_000, sent<Effect.Prepare>().last().startAtMs)
        assertTrue(progress.samples.none { it.posMs < 48 * 60_000 })
    }

    @Test fun m5_appKilledThenRestored() = scenario {
        progress.rows["b"] = FakeProgress.Row(600_000, false)
        send(Event.Restored(PlaybackSession(listOf(a, b, c), 1, QueueKind.Book, lastPlayId = 41, speed = 1.5f)))
        elapse(1_000)
        assertEquals(PauseBy.Restored, (phase as Phase.Paused).by)
        assertEquals(PlayId(42), play.id)
        assertEquals(600_000, play.posMs)
        assertEquals("nothing is asked before the tap", 0, engine.calls.size)
        send(Event.Toggle())
        waitFor("playing") { phase is Phase.Playing }
        assertEquals(597_000, sent<Effect.Prepare>().single().startAtMs)
    }

    @Test fun m5_repeatedLossesDoNotEatTheLesson() = scenario {
        progress.rows["a"] = FakeProgress.Row(600_000, false)
        repeat(20) {
            if (it == 0) playing() else { send(Event.Toggle()); waitFor("playing") { phase is Phase.Playing } }
            send(Event.Toggle())
            device.destroy()
            elapse(1_000)
        }
        assertEquals(600_000, progress.rows.getValue("a").posMs)
    }

    @Test fun m5_brokenDatabaseStillPlaysAndErasesNothing() = scenario {
        progress.rows["a"] = FakeProgress.Row(600_000, false)
        progress.broken = true
        playing()
        elapse(60_000)
        assertEquals(600_000, progress.rows.getValue("a").posMs)
        assertEquals("database", errors.single().message)
    }

    @Test fun m6_playOnSlowNetworkLoadsNothingAgain() = scenario {
        device.flow = 0.05 // about 50 kb/s: 20 s for the first second of video
        send(Event.Play(a))
        waitFor("buffering") { phase is Phase.Buffering }
        repeat(6) { elapse(2_500); send(Event.Toggle()) }
        assertTrue(state.wantPlay)
        waitFor("playing") { phase is Phase.Playing }
        assertEquals(1, engine.calls.size)
        assertEquals(1, sent<Effect.Prepare>().size)
    }

    @Test fun m6_menusStayFullAfterTwoHours() = scenario {
        val long = V("long", 3 * 3600)
        engine.answer = { Outcome.Ok(M(durationMs = 3 * 3_600_000L, expiresAtMs = T0 + 3_600_000)) }
        playing(long, listOf(long))
        elapse(2 * 3_600_000)
        assertEquals(listOf(144, 360, 720), loop.view.value.heights)
        assertEquals(listOf("ar", "fr"), loop.view.value.audioLangs)
        device.error = FailureClass.ExpiredLink
        waitFor("resolving") { phase is Phase.Resolving }
        assertEquals("also while new links are asked for", listOf(144, 360, 720), loop.view.value.heights)
    }

    @Test fun m7_finishedIsWrittenOnceAndStays() = scenario {
        progress.rows["a"] = FakeProgress.Row(3_500_000, false)
        playing(a, listOf(a))
        waitFor("ended", 200_000) { phase is Phase.Ended }
        elapse(10 * 60_000)
        assertEquals(1, progress.samples.count { it.cause == SaveCause.Done })
        assertEquals(SaveCause.Done, progress.samples.last().cause)
        assertEquals(FakeProgress.Row(3_600_000, true), progress.rows["a"])
        // Opened by mistake: still finished. Really watched again: started again.
        send(Event.Play(a))
        waitFor("playing") { phase is Phase.Playing }
        assertEquals(0, sent<Effect.Prepare>().last().startAtMs)
        elapse(4_000)
        send(Event.Toggle())
        assertEquals(FakeProgress.Row(3_600_000, true), progress.rows["a"])
        send(Event.Toggle())
        elapse(15_000)
        assertFalse(progress.rows.getValue("a").done)
    }

    @Test fun m8_refusalClosesTheGateAndShowsTheOfficialPlayerFirst() = scenario {
        engine.answer = { robot }
        progress.rows["a"] = FakeProgress.Row(100_000, false)
        send(Event.Play(a, listOf(a, b)))
        waitFor("embed") { phase is Phase.Embed }
        assertTrue("no message before", phases.none { it is Phase.Blocked } && app.none { it is Effect.Notify })
        assertEquals(97_000, app.filterIsInstance<Effect.ShowEmbed>().single().startAtMs)
        listOf(GatePriority.Aux, GatePriority.Preload, GatePriority.Background).forEach {
            assertTrue("$it", gate.admit(GateRequest(it)) is GateDecision.Denied)
        }
        assertEquals(T0 + 1_000 + 15 * 60_000, state.gateClosedUntil)
        // The official player fails too: now a message, with ways out.
        send(Event.PlayerError(play.id, play.epoch, failed(FailureClass.Unknown)))
        val blocked = phase as Phase.Blocked
        assertTrue(Exit.Embed !in blocked.exits && blocked.exits.any { it is Exit.Retry })
        // One attempt per tap, even with the gate closed.
        val asked = engine.calls.size
        engine.answer = { Outcome.Ok(M()) }
        send(Event.ExitChosen(blocked.exits.first { it is Exit.Retry }))
        waitFor("playing") { phase is Phase.Playing }
        assertEquals(asked + 1, engine.calls.size)
    }

    @Test fun m8_hiddenRefusalNotifiesAndDoesNotInsist() = scenario {
        send(Event.VisibilityChanged(Visibility.Background))
        engine.answer = { robot }
        send(Event.Play(a, listOf(a, b)))
        waitFor("blocked") { phase is Phase.Blocked }
        assertEquals(BlockReason.BotCheck, (phase as Phase.Blocked).reason)
        assertEquals(1, app.count { it is Effect.Notify })
        assertEquals(Exit.Retry(state.gateClosedUntil), (phase as Phase.Blocked).exits.first { it is Exit.Retry })
        elapse(3_600_000)
        assertEquals(1, engine.calls.size)
    }

    @Test fun m8_closedGateDoesNotStopLessonsOnThePhone() = scenario {
        gate.refused()
        engine.local += "b"
        send(Event.VisibilityChanged(Visibility.Background))
        progress.rows["a"] = FakeProgress.Row(3_500_000, false)
        playing()
        waitFor("b", 200_000) { phase is Phase.Playing && play.video.videoId == "b" }
        assertEquals(1, engine.calls.size)
    }

    @Test fun m9_hiddenTheNextOneFollowsInsideTheDevice() = scenario {
        progress.rows["a"] = FakeProgress.Row(3_400_000, false)
        progress.rows["b"] = FakeProgress.Row(50_000, false)
        send(Event.VisibilityChanged(Visibility.Background))
        playing(kind = QueueKind.Book)
        waitFor("prepared", 200_000) { engine.calls.any { it.videoId == "b" } }
        assertTrue("90 s before the end: ${play.posMs}", play.posMs in 3_509_000L..3_512_000L)
        assertEquals(GatePriority.Aux, engine.calls.last().request.priority)
        elapse(3_000)
        val append = sent<Effect.Append>().single()
        assertEquals("b" to 47_000L, append.videoId to append.startAtMs)
        waitFor("b", 100_000) { play.video.videoId == "b" }
        assertTrue(phase is Phase.Playing)
        assertTrue(phases.none { it is Phase.Ended })
        assertEquals("no new prepare: the sound never stops", 1, sent<Effect.Prepare>().size)
        assertTrue(progress.rows.getValue("a").done)
        val done = progress.samples.indexOfFirst { it.cause == SaveCause.Done }
        assertTrue(progress.samples.take(done).none { it.videoId == "b" })
        assertTrue(progress.samples.drop(done + 1).none { it.videoId == "a" })
        assertEquals(1, state.index)
    }

    @Test fun m9_onScreenABookCountsDown8Seconds() = scenario {
        progress.rows["a"] = FakeProgress.Row(3_500_000, false)
        playing(kind = QueueKind.Book)
        waitFor("ended", 200_000) { phase is Phase.Ended }
        assertEquals(0, sent<Effect.Append>().size)
        assertEquals(clock.now() + 8_000, (phase as Phase.Ended).countdownEndsAt!!)
        elapse(7_900)
        assertTrue(phase is Phase.Ended)
        val calls = engine.calls.size
        elapse(200)
        assertTrue("prepared before: starts at once", phase is Phase.Buffering)
        assertEquals("b", play.video.videoId)
        assertEquals(calls, engine.calls.size)
    }

    @Test fun m9_onScreenAPlainListOnlyOffersTheNext() = scenario {
        progress.rows["a"] = FakeProgress.Row(3_500_000, false)
        playing()
        waitFor("ended", 200_000) { phase is Phase.Ended }
        assertEquals(b, (phase as Phase.Ended).upNext)
        elapse(600_000)
        assertTrue(phase is Phase.Ended)
        send(Event.Next())
        waitFor("b") { phase is Phase.Playing && play.video.videoId == "b" }
    }

    @Test fun m9_screenTurnedOffDuringTheCountdown() = scenario {
        progress.rows["a"] = FakeProgress.Row(3_500_000, false)
        playing(kind = QueueKind.Book)
        waitFor("ended", 200_000) { phase is Phase.Ended }
        send(Event.VisibilityChanged(Visibility.Background))
        assertEquals("b", play.video.videoId)
        assertTrue(phase !is Phase.Ended)
    }

    @Test fun m9_screenOnAndOffInTheLast90Seconds() = scenario {
        progress.rows["a"] = FakeProgress.Row(3_550_000, false)
        playing(kind = QueueKind.Book)
        elapse(10_000)
        assertEquals(0, sent<Effect.Append>().size)
        send(Event.VisibilityChanged(Visibility.Background))
        assertEquals(1, sent<Effect.Append>().size)
        send(Event.VisibilityChanged(Visibility.Foreground))
        assertEquals(1, sent<Effect.RemoveAppended>().size)
        waitFor("ended", 100_000) { phase is Phase.Ended }
        assertNotNull((phase as Phase.Ended).countdownEndsAt)
    }

    @Test fun m9_oneHourOfBackgroundLessons() = scenario {
        val book = (1..12).map { V("l$it", 300) }
        engine.answer = { Outcome.Ok(M(durationMs = 300_000)) }
        send(Event.VisibilityChanged(Visibility.Background))
        send(Event.Play(book[0], book, kind = QueueKind.Book))
        elapse(12 * 301_000L + 60_000)
        assertEquals(12, progress.rows.values.count { it.done })
        assertTrue(phase is Phase.Ended)
        assertEquals(12, engine.calls.size)
        assertEquals(1, sent<Effect.Prepare>().size)
        val heard = progress.samples.sumOf { it.listenedMs }
        assertTrue("listened: $heard", heard in 3_550_000L..3_601_000L)
    }

    @Test fun m9_aPreparationThatNeverAnswersDoesNotBlockTheDoor() = scenario {
        progress.rows["a"] = FakeProgress.Row(3_500_000, false)
        playing()
        assertEquals(1, engine.calls.size)
        engine.delayMs = 10 * 3_600_000
        waitFor("preparation asked") { engine.calls.size == 2 }
        var others = false
        scope.backgroundScope.launch { gate.run(GatePriority.Preload) { others = true } }
        elapse(24_000)
        assertFalse(others)
        elapse(2_000)
        assertTrue("the others go on", others)
        assertTrue(phase is Phase.Playing)
        engine.delayMs = 1_000
        send(Event.NetChanged(NetState(true)))
        waitFor("asked again") { state.next?.media != null }
    }

    @Test fun lastTapWinsAndCancelsTheOthers() = scenario {
        engine.delayMs = 3_000
        listOf(a, b, c).forEach { send(Event.Play(it)); elapse(500) }
        waitFor("playing") { phase is Phase.Playing }
        assertEquals("c", play.video.videoId)
        assertEquals(listOf("c"), sent<Effect.Prepare>().map { it.videoId })
    }

    @Test fun anEngineThatNeverAnswersOrThrows() = scenario {
        engine.delayMs = 10 * 3_600_000
        send(Event.Play(a))
        elapse(25_100)
        assertTrue(phase is Phase.WaitingNetwork)
        engine.delayMs = 10
        engine.answer = { error("JSON response is too short") }
        waitFor("official player") { phase is Phase.Embed }
        assertEquals("1 timeout, 1 retry, 3 new links", 5, engine.calls.size)
    }

    @Test fun aPlayerThatRefusesOrdersIsBounded() = runTest {
        val clock = com.durus.core.util.Clock { T0 }
        val gate = com.durus.core.gate.YoutubeGate(clock)
        val engine = FakeEngine(gate)
        val errors = mutableListOf<com.durus.core.util.Failure>()
        val loop = PlayerLoop(backgroundScope, clock, engine, gate, FakeProgress(), { if (it is Effect.Prepare) error("no codec") }, {}, onError = { errors += it })
        loop.start()
        loop.send(Event.Play(a))
        testScheduler.advanceTimeBy(20_000)
        assertTrue("${loop.state.value.phase}", loop.state.value.phase is Phase.Embed)
        assertEquals(4, errors.size)
    }

    /** 300 stormy half-hours; when the storm is over, one tap at most and it plays. */
    @Test fun stormsAlwaysEndInPlayback() {
        repeat(300) { seed ->
            runTest {
                val random = Random(seed)
                val rig = Rig(this)
                val book = (1..6).map { V("s$it", 600) }
                with(rig) {
                    engine.answer = { call ->
                        when (random.nextInt(10)) {
                            0 -> robot
                            1, 2 -> noNetwork
                            3 -> error("weird")
                            else -> Outcome.Ok(M(durationMs = 600_000, expiresAtMs = if (call.request.tapped) null else clock.now() + 7_200_000))
                        }
                    }
                    send(Event.Play(book[0], book, kind = QueueKind.Book))
                    repeat(60) {
                        when (random.nextInt(12)) {
                            0 -> device.error = FailureClass.entries.random(random)
                            1 -> device.flow = 0.0
                            2, 3 -> { device.flow = 5.0; device.cut = false }
                            4 -> device.cut = true
                            5 -> send(Event.NetChanged(NetState(random.nextBoolean())))
                            6 -> send(Event.VisibilityChanged(Visibility.entries.random(random)))
                            7 -> send(Event.Toggle())
                            8 -> device.destroy()
                            9 -> send(Event.Play(book.random(random), book, kind = QueueKind.Book))
                            10 -> send(Event.SeekTo(random.nextLong(600_000)))
                            else -> send(Event.FocusChanged(random.nextBoolean()))
                        }
                        elapse(random.nextLong(60_000))
                        val p = phase
                        if (p !is Phase.Playing && p !is Phase.Buffering && p !is Phase.Resolving) {
                            assertFalse("seed $seed: sound in $p", device.sounding)
                        }
                    }
                    engine.answer = { Outcome.Ok(M(durationMs = 600_000)) }
                    device.flow = 5.0; device.cut = false; device.error = null
                    send(Event.NetChanged(NetState(true)))
                    send(Event.VisibilityChanged(Visibility.Foreground))
                    send(Event.Play(book[2], book, startAtMs = 0))
                    waitFor("seed $seed", 60_000) { phase is Phase.Playing && play.video == book[2] && device.sounding }
                }
            }
        }
    }
}
