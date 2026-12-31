package com.durus.core.player

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** M10: 10 000 random sequences, fixed seed. What must hold after EVERY event, whatever the order. */
class PlayerFuzzTest {
    private val videos = (1..5).map { V("v$it", if (it == 5) 0 else 100 * it) }

    private class World {
        var state = PlayerState()
        var now = T0
        val db = FakeProgress()
        val timers = mutableMapOf<TimerKind, PlayId>()
        val ids = mutableSetOf<PlayId>()
        val sounding = mutableSetOf<PlayId>()
        /** Starved by a cut and left with its lesson: silent now, but it sounds by itself when the data comes. */
        var held: PlayId? = null
        val newLinks = mutableListOf<Long>()
        val seen = mutableSetOf<Pair<String, String>>()
    }

    private fun live(s: PlayerState) = listOfNotNull(s.phase.play?.id, (s.phase as? Phase.Resolving)?.outgoing?.id, s.next?.id)

    private fun event(w: World, r: Random): Event {
        val s = w.state
        val play = s.phase.play
        val out = (s.phase as? Phase.Resolving)?.outgoing
        val about = if (out != null && r.nextInt(3) == 0) out else play
        // One in eight comes from another playback.
        val stale = r.nextInt(8) == 0
        val id = if (stale || about == null) PlayId(r.nextLong(1, s.nextPlayId + 2)) else about.id
        val epoch = if (r.nextInt(8) == 0) r.nextInt(5) else about?.epoch ?: 0
        val attempt = if (r.nextInt(8) == 0) r.nextInt(4) else play?.attempt ?: 0
        val nextId = if (stale) id else s.next?.id ?: id
        val failure = Classified(FailureClass.entries.random(r), r.nextInt(4) == 0, if (r.nextInt(4) == 0) w.now + r.nextLong(100_000) else null)
        val media = M(if (r.nextInt(3) == 0) w.now + r.nextLong(2_000_000) else null, if (r.nextInt(5) == 0) 0 else 100_000L * r.nextInt(1, 5))
        val intentId = if (r.nextBoolean()) null else id
        val pos = about?.let { it.posMs + if (r.nextInt(6) == 0) r.nextLong(-50_000, 50_000) else r.nextLong(0, 12_000) } ?: r.nextLong(400_000)
        return when (r.nextInt(40)) {
            0 -> Event.Play(videos.random(r), videos.shuffled(r).take(r.nextInt(1, 6)), if (r.nextInt(4) == 0) r.nextLong(-5, 300_000) else null, QueueKind.entries.random(r))
            1, 2 -> Event.Toggle(intentId)
            3 -> Event.SeekTo(r.nextLong(-1_000, 500_000), intentId)
            4 -> Event.Next(intentId)
            5 -> Event.Prev(intentId)
            6 -> if (r.nextInt(4) == 0) Event.Stop(intentId) else Event.CancelCountdown(intentId)
            7 -> Event.ExitChosen(listOf(Exit.Embed, Exit.Downloaded, Exit.Retry(0), Exit.PlanTomorrow).random(r), intentId)
            8 -> Event.SetSpeed(listOf(0f, 0.5f, 1f, 2f, Float.NaN, -1f).random(r))
            9 -> Event.SetMaxHeight(listOf(null, 360).random(r))
            10 -> Event.SetAudioLang(listOf(null, "ar", "fr", "zz").random(r))
            11 -> if (r.nextBoolean()) Event.DownloadsChanged(r.nextBoolean()) else Event.GateClosed(w.now + r.nextLong(900_000))
            12 -> Event.NetChanged(NetState(r.nextBoolean()))
            13 -> Event.VisibilityChanged(Visibility.entries.random(r))
            14 -> Event.FocusChanged(r.nextBoolean())
            15 -> Event.Noisy
            16 -> Event.Restored(PlaybackSession(videos, r.nextInt(-1, 7), QueueKind.Book, r.nextLong(200), 1f))
            17, 18 -> Event.PositionLoaded(if (r.nextBoolean()) nextId else id, listOf(null, r.nextLong(400_000)).random(r), r.nextInt(4) == 0)
            19, 20, 21 -> Event.Resolved(play?.id ?: id, attempt, media)
            22 -> Event.ResolveFailed(play?.id ?: id, attempt, failure)
            23 -> Event.PreResolved(nextId, media)
            24 -> Event.PreResolveFailed(nextId, failure)
            25 -> (w.timers.entries.randomOrNull(r)?.let { Event.TimerFired(it.value, it.key) } ?: Event.TimerFired(id, TimerKind.entries.random(r)))
            26, 27, 28 -> Event.PlayerReady(id, epoch, if (r.nextInt(5) == 0) 200_000 else 0)
            29 -> Event.PlayerBuffering(id, epoch)
            30 -> Event.PlayerError(id, epoch, failure)
            31 -> Event.PlayerEnded(id, epoch)
            32 -> Event.PlayerLost(id, epoch)
            33 -> Event.Transitioned(nextId)
            34 -> Event.SetQueue(videos.shuffled(r).take(r.nextInt(0, 6)), QueueKind.entries.random(r))
            35 -> Event.Want(r.nextBoolean(), intentId)
            else -> Event.PositionTick(id, epoch, pos, pos, r.nextLong(3))
        }
    }

    private fun check(w: World, before: PlayerState, e: Event, step: Step) {
        val after = step.state
        val alive = live(after)
        val known = live(before) + alive
        if (step.dropped) {
            assertTrue(after === before && step.effects.isEmpty())
            return
        }
        w.seen += before.phase.javaClass.simpleName to e.javaClass.simpleName

        // Ids only grow and are never used twice.
        val fresh = alive - live(before).toSet()
        fresh.forEach { assertTrue("id $it used twice", w.ids.add(it)) }

        // What starts something is about what is wanted NOW; what closes something is about what was there.
        for (x in step.effects) when (x) {
            is Effect.Resolve, is Effect.Prepare, is Effect.ShowEmbed, is Effect.PlayerPlay, is Effect.PlayerSeek, is Effect.Schedule ->
                assertEquals("stale $x", after.phase.play?.id, x.playId)
            is Effect.PreResolve, is Effect.Append -> assertEquals("stale $x", after.next?.id, x.playId)
            is Effect.LoadPosition -> assertTrue("stale $x", x.playId in alive)
            else -> x.playId?.let { assertTrue("stale $x", it in known) }
        }

        // The place never moves back alone.
        val asked = e is Event.SeekTo || ((e is Event.Toggle || e is Event.Want) && before.phase is Phase.Ended)
        val was = before.phase.play
        val isNow = after.phase.play
        if (!asked && was != null && isNow != null && was.id == isNow.id && was.posKnown) {
            assertTrue("reached ${was.reachedMs} -> ${isNow.reachedMs} by $e", isNow.reachedMs >= was.reachedMs)
            // What the screen shows goes back only to start again a few seconds earlier.
            if (step.effects.none { it is Effect.Prepare || it is Effect.ShowEmbed }) {
                assertTrue("shown ${was.posMs} -> ${isNow.posMs} by $e", isNow.posMs >= was.posMs)
            }
            step.effects.filterIsInstance<Effect.Prepare>().forEach { assertTrue(it.startAtMs >= was.reachedMs - 2 * PlayerMachine.REWIND_MS) }
        }
        for (x in step.effects.filterIsInstance<Effect.SaveProgress>()) {
            val sample = x.sample
            val old = w.db.rows[sample.videoId]
            w.db.save(sample)
            val new = w.db.rows.getValue(sample.videoId)
            if (sample.cause != SaveCause.Restart) assertTrue("finished stays finished", new.done || old?.done != true)
            val same = listOfNotNull(was, (before.phase as? Phase.Resolving)?.outgoing).firstOrNull { it.id == x.playId }
            if (same != null && !asked && same.posKnown) assertTrue("saved back: $sample after ${same.reachedMs}", sample.posMs >= same.reachedMs.coerceAtMost(if (sample.cause == SaveCause.Done && sample.durMs > 0) sample.durMs else Long.MAX_VALUE))
            assertTrue(sample.posMs >= 0 && sample.listenedMs >= 0)
            assertTrue("a next lesson never writes before the end of the current one", same != null || x.playId == isNow?.id)
        }

        // Timers and sound, as a real phone would have them.
        if (e is Event.TimerFired) w.timers.remove(e.kind)
        if (e is Event.PlayerError || e is Event.PlayerEnded || e is Event.PlayerLost) w.sounding.remove(e.playId)
        if (e is Event.Transitioned) { w.sounding.clear(); if (before.wantPlay) w.sounding += e.playId }
        if (e is Event.PlayerError || e is Event.PlayerEnded || e is Event.PlayerLost) { if (w.held == e.playId) w.held = null }
        if (e is Event.Transitioned) w.held = null
        for (x in step.effects) when (x) {
            Effect.CancelTimers -> w.timers.clear()
            is Effect.Schedule -> { assertTrue(x.delayMs >= 0); w.timers[x.kind] = x.playId }
            is Effect.Prepare -> { w.held = null; w.sounding.clear(); if (x.play) w.sounding += x.playId }
            is Effect.ShowEmbed -> if (x.play) w.sounding += x.playId
            is Effect.PlayerPlay -> w.sounding += x.playId
            is Effect.PlayerPause -> { w.sounding -= x.playId; if (w.held == x.playId) w.held = null }
            is Effect.PlayerStop -> { w.sounding -= x.playId; if (w.held == x.playId) w.held = null }
            else -> Unit
        }
        val now = after.phase
        if (e is Event.PositionTick && before.phase is Phase.Buffering && now is Phase.WaitingNetwork && now.play.prepared) {
            w.sounding -= now.play.id; w.held = now.play.id
        }
        if (now is Phase.Playing && now.play.id == w.held) { w.sounding += now.play.id; w.held = null }
        w.held?.let { assertTrue("$it left in the player: ${after.phase} after $e", now is Phase.WaitingNetwork && now.play.id == it) }
        assertTrue("two sounds: ${w.sounding}", w.sounding.size <= 1)
        when (val p = after.phase) {
            Phase.Idle, is Phase.Paused, is Phase.Blocked, is Phase.WaitingNetwork, is Phase.Ended ->
                assertTrue("sound in $p after $e", w.sounding.isEmpty())
            is Phase.Playing, is Phase.Buffering -> assertTrue("silence in $p", after.wantPlay && p.play!!.prepared)
            is Phase.Resolving, is Phase.Embed -> if (!after.wantPlay) assertTrue("sound while paused", w.sounding.isEmpty())
        }

        // Never stuck, never mute.
        when (val p = after.phase) {
            is Phase.Resolving -> assertEquals("nobody wakes $p after $e", p.play.id, w.timers[TimerKind.ResolveTimeout])
            is Phase.WaitingNetwork -> assertTrue(after.wantPlay && w.timers[TimerKind.Retry] == p.play.id)
            is Phase.Blocked -> assertTrue(p.exits.isNotEmpty())
            is Phase.Ended -> if (p.countdownEndsAt != null) assertEquals(p.play.id, w.timers[TimerKind.Countdown])
            else -> Unit
        }
        if (after.visibility == Visibility.Foreground && after.kind != QueueKind.Extracts) assertTrue("appended on screen", after.next?.appended != true)
        assertTrue(after.phase is Phase.Idle || after.phase.play!!.recoveries.size <= PlayerMachine.MAX_RECOVERIES)
    }

    @Test fun m10_tenThousandSequences() {
        val seen = mutableSetOf<Pair<String, String>>()
        var events = 0
        repeat(10_000) { n ->
            val r = Random(20_261_224L + n)
            val w = World()
            val trace = ArrayDeque<Event>()
            try {
                repeat(r.nextInt(20, 120)) {
                    // Mostly seconds, sometimes minutes, rarely a clock set back.
                    w.now += when (r.nextInt(40)) { 0 -> r.nextLong(400_000); 1 -> -r.nextLong(5_000); else -> r.nextLong(4_000) }
                    val e = if (it == 0) Event.Play(videos[0], videos) else event(w, r)
                    trace += e
                    val before = w.state
                    val step = PlayerMachine.reduce(before, e, w.now)
                    check(w, before, e, step)
                    w.state = step.state
                    events++
                }
                // Whatever happened, a tap on a video plays it.
                fun send(e: Event) { trace += e; val b = w.state; val st = PlayerMachine.reduce(b, e, w.now); check(w, b, e, st); w.state = st.state }
                send(Event.Play(videos[1], videos))
                val id = w.state.phase.play!!.id
                send(Event.PositionLoaded(id, 1_000, false))
                send(Event.Resolved(id, w.state.phase.play!!.attempt, M()))
                send(Event.PlayerReady(id, w.state.phase.play!!.epoch))
                assertTrue("${w.state.phase}", w.state.phase is Phase.Playing)
            } catch (t: Throwable) {
                throw AssertionError("sequence $n, last events:\n" + trace.takeLast(12).joinToString("\n"), t)
            }
            seen += w.seen
        }
        println("M10: $events events, ${seen.size} (state, event) pairs")
        // The random walk really goes everywhere.
        val states = listOf("Idle", "Resolving", "Buffering", "Playing", "Paused", "WaitingNetwork", "Blocked", "Embed", "Ended")
        assertEquals(states.toSet(), seen.map { it.first }.toSet())
        assertTrue("${seen.size}", seen.size > 180)
    }

    @Test fun sameInputsSameOutput() {
        fun run(): PlayerState {
            val w = World(); val r = Random(7)
            repeat(500) { w.now += r.nextLong(3_000); w.state = PlayerMachine.reduce(w.state, event(w, r), w.now).state }
            return w.state
        }
        assertEquals(run(), run())
    }
}
