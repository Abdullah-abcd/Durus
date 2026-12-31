package com.durus.core.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every line of the table of docs/refonte/ARCHITECTURE.md §3.3, then the cases the table does not name. */
class PlayerTransitionsTest {
    private val a = V("a")
    private val b = V("b")
    private val media = M()

    /** One playback driven by hand. */
    private inner class Hand(var s: PlayerState = PlayerState()) {
        var now = T0
        var out: List<Effect> = emptyList()
        val p get() = s.phase.play!!
        val id get() = p.id

        fun send(e: Event): List<Effect> {
            val step = PlayerMachine.reduce(s, e, now)
            assertFalse("dropped $e", step.dropped)
            s = step.state; out = step.effects
            return out
        }
        fun dropped(e: Event) = PlayerMachine.reduce(s, e, now).dropped
        fun fail(cls: FailureClass, gate: Boolean = false, at: Long? = null) = send(Event.ResolveFailed(id, p.attempt, failed(cls, gate, at)))
        fun error(cls: FailureClass) = send(Event.PlayerError(id, p.epoch, failed(cls)))
        fun resolved(m: PlayableMedia = media) = send(Event.Resolved(id, p.attempt, m))
        fun ready() = send(Event.PlayerReady(id, p.epoch))
        fun tick(pos: Long, bytes: Long = pos) = send(Event.PositionTick(id, p.epoch, pos, pos, bytes))
        fun timer(kind: TimerKind) = send(Event.TimerFired(id, kind))
        fun position(ms: Long?, done: Boolean = false) = send(Event.PositionLoaded(id, ms, done))

        fun resolving(queue: List<PlayableVideo> = listOf(a, b), kind: QueueKind = QueueKind.Plain) = apply {
            send(Event.Play(a, queue, kind = kind)); position(60_000)
        }
        fun buffering(queue: List<PlayableVideo> = listOf(a, b), kind: QueueKind = QueueKind.Plain) = apply { resolving(queue, kind); resolved() }
        fun playing(queue: List<PlayableVideo> = listOf(a, b), kind: QueueKind = QueueKind.Plain) = apply { buffering(queue, kind); ready() }
        fun hidden() = apply { send(Event.VisibilityChanged(Visibility.Background)) }
        inline fun <reified T : Effect> one(): T = out.filterIsInstance<T>().single()
        inline fun <reified T : Effect> none() = assertTrue("$out", out.none { it is T })
    }

    private fun hand(test: Hand.() -> Unit) = Hand().test()
    private inline fun <reified T : Phase> Hand.at(): T = (s.phase as? T) ?: throw AssertionError("in ${s.phase}")

    // ---- The table ----

    @Test fun play() = hand {
        send(Event.Play(a, listOf(a, b)))
        at<Phase.Resolving>()
        val work = out.filter { it is Effect.LoadPosition || it is Effect.Resolve }
        assertEquals(listOf(Effect.LoadPosition(id, "a"), Effect.Resolve(id, 1, "a", ResolveMode.Normal, tapped = true, skipLocal = false)), work)
        playing()
        val old = id
        send(Event.Play(b, listOf(a, b)))
        assertEquals(old, at<Phase.Resolving>().outgoing?.id)
        assertTrue(id.value > old.value)
        none<Effect.PlayerStop>(); none<Effect.PlayerPause>()
    }

    @Test fun resolved() = hand {
        playing()
        val old = id
        send(Event.Play(b, listOf(a, b)))
        position(100_000)
        resolved()
        at<Phase.Buffering>()
        val device = out.filterIsInstance<Effect.Device>()
        assertEquals(listOf(Effect.PlayerStop(old), Effect.Prepare(id, 1, "b", media, 97_000, true, null)), device)
        val short = Hand()
        short.send(Event.Play(a)); short.position(2_000); short.resolved()
        assertEquals("never below zero", 0, short.one<Effect.Prepare>().startAtMs)
    }

    @Test fun streamsWaitForThePlace() = hand {
        send(Event.Play(a))
        resolved()
        at<Phase.Resolving>(); none<Effect.Prepare>()
        position(50_000)
        assertEquals(47_000, one<Effect.Prepare>().startAtMs)
    }

    @Test fun resolveFailedNetwork() = hand {
        resolving(); fail(FailureClass.Network)
        assertEquals(now + 1_000, at<Phase.WaitingNetwork>().retryAt)
        assertEquals(Effect.Schedule(id, TimerKind.Retry, 1_000), one<Effect.Schedule>())
    }

    @Test fun resolveFailedRefused() = hand {
        resolving(); fail(FailureClass.Refused)
        at<Phase.Embed>()
        assertEquals(Effect.GatePenalty(id, 1), one<Effect.GatePenalty>())
        assertEquals(57_000, one<Effect.ShowEmbed>().startAtMs)
        for (v in listOf(Visibility.Background, Visibility.Pip)) hand {
            resolving(); send(Event.VisibilityChanged(v)); fail(FailureClass.Refused)
            assertEquals(BlockReason.BotCheck, at<Phase.Blocked>().reason)
            one<Effect.GatePenalty>(); one<Effect.Notify>()
        }
        hand {
            resolving(); fail(FailureClass.Refused, gate = true)
            at<Phase.Embed>(); none<Effect.GatePenalty>() // YouTube was not asked
        }
    }

    /** Virtual phone, 24 December: YouTube refused, its own player failed too, and the screen said "EngineBroken". */
    @Test fun officialPlayerFailsAfterARefusal() {
        for ((cls, reason) in listOf(FailureClass.Unknown to BlockReason.BotCheck, FailureClass.Network to BlockReason.BotCheck, FailureClass.Gone to BlockReason.Gone)) hand {
            resolving(); fail(FailureClass.Refused); at<Phase.Embed>()
            error(cls)
            assertEquals("$cls", reason, at<Phase.Blocked>().reason)
        }
        hand {
            // Opened by hand from the message.
            resolving(); hidden(); fail(FailureClass.Refused); send(Event.VisibilityChanged(Visibility.Foreground))
            send(Event.ExitChosen(Exit.Embed)); error(FailureClass.Unknown)
            assertEquals(BlockReason.BotCheck, at<Phase.Blocked>().reason)
        }
    }

    /** What the message promises: on another network, the lesson starts again by itself, once. */
    @Test fun refusedThenAnotherNetwork() {
        fun Hand.refused() { resolving(); fail(FailureClass.Refused); error(FailureClass.Unknown); at<Phase.Blocked>() }
        hand {
            refused()
            send(Event.NetChanged(NetState(metered = true))); none<Effect.Resolve>() // the same network
            send(Event.NetChanged(NetState(validated = false, link = 1))); none<Effect.Resolve>()
            send(Event.NetChanged(NetState(link = 1)))
            assertTrue(one<Effect.Resolve>().tapped)
            fail(FailureClass.Refused); error(FailureClass.Unknown)
            send(Event.NetChanged(NetState(link = 1))); none<Effect.Resolve>()
        }
        hand { refused(); send(Event.Want(false)); send(Event.NetChanged(NetState(link = 1))); none<Effect.Resolve>() }
        hand { resolving(); fail(FailureClass.Gone); send(Event.NetChanged(NetState(link = 1))); none<Effect.Resolve>() }
    }

    @Test fun resolveFailedGoneOrNoStream() {
        for ((cls, reason) in listOf(FailureClass.Gone to BlockReason.Gone, FailureClass.NoStream to BlockReason.NoStream)) hand {
            resolving(); fail(cls)
            assertEquals(reason, at<Phase.Blocked>().reason)
            assertEquals("a", one<Effect.MarkUnplayable>().videoId)
            assertEquals(4_000, one<Effect.Schedule>().delayMs)
            timer(TimerKind.SkipBlocked)
            assertEquals("b", p.video.videoId)
            fail(cls)
            none<Effect.Schedule>() // end of the queue
        }
    }

    @Test fun bufferingReady() = hand {
        buffering(); now += 700; ready()
        assertEquals(now, at<Phase.Playing>().healthySince)
        assertTrue(out.isEmpty())
    }

    @Test fun bufferingWithoutBytes() = hand {
        buffering()
        tick(57_000, 10); now += 11_999; tick(57_000, 10)
        none<Effect.Prepare>()
        now += 1; tick(57_000, 10)
        assertEquals(57_000, one<Effect.Prepare>().startAtMs)
        at<Phase.Buffering>()
        tick(57_000, 0); now += 12_000; tick(57_000, 0)
        assertEquals(ResolveMode.Fresh, one<Effect.Resolve>().mode)
        resolved()
        assertEquals("same place", 57_000, one<Effect.Prepare>().startAtMs)
    }

    @Test fun bufferingSlowlyIsLeftAlone() = hand {
        buffering()
        repeat(100) { now += 5_000; tick(57_000, it.toLong()); assertTrue(out.isEmpty()) }
        at<Phase.Buffering>()
    }

    @Test fun bufferingWithoutBytesNorNetwork() = hand {
        buffering(); send(Event.NetChanged(NetState(false)))
        tick(57_000, 1); now += 12_000; tick(57_000, 1)
        // The player keeps the lesson: the lock screen and the headset still have it.
        at<Phase.WaitingNetwork>(); none<Effect.PlayerStop>(); assertTrue(p.prepared)
        send(Event.NetChanged(NetState(true)))
        assertEquals(57_000, one<Effect.Prepare>().startAtMs)
    }

    private fun Hand.cutShort() = apply {
        buffering(); send(Event.NetChanged(NetState(false)))
        tick(57_000, 1); now += 12_000; tick(57_000, 1)
    }

    @Test fun aVeryLongCutEmptiesThePlayer() = hand {
        cutShort(); val old = id
        now += PlayerMachine.HOLD_MS - 1; timer(TimerKind.Retry)
        // The five minutes without a try are over: one more try, the player keeps waiting.
        at<Phase.Buffering>()
        tick(57_000, 1); now += 12_000; tick(57_000, 1)
        now += 1; timer(TimerKind.Retry)
        assertEquals(Effect.PlayerStop(old), one<Effect.PlayerStop>()); assertFalse(p.prepared); at<Phase.WaitingNetwork>()
    }

    @Test fun thePlayerGetsThroughBeforeAndroidSaysSo() = hand {
        cutShort(); ready()
        at<Phase.Playing>(); one<Effect.CancelTimers>()
    }

    @Test fun pausedDuringACutThenResumed() = hand {
        cutShort(); val old = id
        send(Event.Want(false))
        assertEquals(Effect.PlayerPause(old), one<Effect.PlayerPause>()); at<Phase.Paused>()
        send(Event.Want(true))
        assertEquals(Effect.PlayerPlay(old), one<Effect.PlayerPlay>())
    }

    @Test fun anotherLessonDuringACutSilencesTheWaitingOne() = hand {
        cutShort(); val old = id
        send(Event.Play(b, listOf(a, b)))
        assertEquals(Effect.PlayerStop(old), one<Effect.PlayerStop>())
    }

    @Test fun oldLinksDoNotPlayWhileNewOnesAreAsked() = hand {
        buffering(); send(Event.NetChanged(NetState(false)))
        tick(57_000, 1); now += 12_000; tick(57_000, 1)
        error(FailureClass.ExpiredLink)
        at<Phase.WaitingNetwork>(); assertFalse(p.prepared)
        send(Event.NetChanged(NetState(true)))
        at<Phase.Resolving>()
    }

    @Test fun serviceLostDuringACut() = hand {
        cutShort(); send(Event.PlayerLost(id, p.epoch))
        send(Event.Want(false)); send(Event.Want(true))
        one<Effect.Prepare>()
    }

    @Test fun bufferingThatMovesIsPlaying() = hand {
        buffering()
        listOf(57_000L, 58_000, 59_000).forEach { now += 1_000; tick(it, 5) }
        at<Phase.Playing>()
    }

    @Test fun playingTick() = hand {
        playing(); error(FailureClass.Network); timer(TimerKind.Retry); ready()
        assertEquals(1, p.netTries)
        var pos = p.posMs
        repeat(9) { now += 1_000; pos += 1_000; tick(pos); none<Effect.SaveProgress>() }
        now += 1_000; tick(pos + 1_000)
        val sample = one<Effect.SaveProgress>().sample
        assertEquals(SaveCause.Tick, sample.cause)
        assertEquals("the first tick only sets the mark", 9_000, sample.listenedMs)
        now += 20_000; tick(pos + 21_000)
        assertEquals(0, p.netTries)
        // 90 s before the end.
        now += 1; tick(3_509_999); none<Effect.PreResolve>()
        now += 1; tick(3_510_000)
        val next = one<Effect.PreResolve>()
        assertEquals("b", next.videoId)
        send(Event.PositionLoaded(next.playId, 20_000, false))
        send(Event.PreResolved(next.playId, media))
        none<Effect.Append>() // on screen: the countdown decides
        hidden()
        assertEquals(Effect.Append(next.playId, "b", media, 17_000), one<Effect.Append>())
        now += 1; tick(3_511_000); none<Effect.Append>(); none<Effect.PreResolve>()
    }

    @Test fun playerErrorNetwork() {
        for (start in listOf<Hand.() -> Unit>({ playing() }, { buffering() })) hand {
            start(); tick(70_000); error(FailureClass.Network)
            assertEquals(70_000, at<Phase.WaitingNetwork>().play.posMs)
            assertEquals(70_000, one<Effect.SaveProgress>().sample.posMs)
            assertEquals(TimerKind.Retry, one<Effect.Schedule>().kind)
        }
    }

    @Test fun playerErrorExpiredLink() {
        for (cls in listOf(FailureClass.ExpiredLink, FailureClass.Unknown)) for (screen in listOf(true, false)) hand {
            playing(); tick(70_000)
            if (!screen) hidden()
            repeat(3) {
                error(cls)
                assertEquals(ResolveMode.Fresh, one<Effect.Resolve>().mode)
                resolved()
                assertEquals("same place", 70_000, one<Effect.Prepare>().startAtMs)
                ready(); now += 15_000
            }
            error(cls)
            if (screen) at<Phase.Embed>() else assertEquals(BlockReason.EngineBroken, at<Phase.Blocked>().reason)
        }
        hand {
            playing()
            repeat(10) { error(FailureClass.ExpiredLink); resolved(); ready(); now += 21_000 } // 3 a minute, no more
            at<Phase.Playing>()
        }
    }

    @Test fun playerErrorFormat() {
        for (screen in listOf(true, false)) hand {
            playing()
            if (!screen) hidden()
            for (mode in listOf(ResolveMode.Safe, ResolveMode.AudioOnly)) {
                error(FailureClass.Format)
                assertEquals(mode, one<Effect.Resolve>().mode)
                resolved(); ready()
            }
            assertTrue(s.view().audioOnly)
            error(FailureClass.Format)
            if (screen) at<Phase.Embed>() else assertEquals(BlockReason.NoStream, at<Phase.Blocked>().reason)
        }
        hand {
            playing(); error(FailureClass.Format); resolved(); ready(); error(FailureClass.ExpiredLink)
            assertEquals("a phone that needs simple formats keeps them", ResolveMode.Safe, one<Effect.Resolve>().mode)
        }
    }

    @Test fun playerErrorStuck() = hand {
        playing(); tick(70_000); error(FailureClass.Stuck)
        at<Phase.Buffering>()
        assertEquals(70_000, one<Effect.Prepare>().startAtMs)
        error(FailureClass.Stuck)
        assertEquals("not for ever", ResolveMode.Fresh, one<Effect.Resolve>().mode)
    }

    @Test fun waitingNetwork() {
        for (back in listOf<Hand.() -> Unit>({ send(Event.NetChanged(NetState(true))) }, { timer(TimerKind.Retry) })) {
            hand { resolving(); fail(FailureClass.Network); back(); at<Phase.Resolving>() }
            hand { playing(); error(FailureClass.Network); back(); at<Phase.Buffering>(); one<Effect.Prepare>() }
        }
        hand { // the links died while waiting
            resolving(); resolved(M(expiresAtMs = now + 700_000)); ready(); error(FailureClass.Network); now += 200_000
            timer(TimerKind.Retry); at<Phase.Resolving>()
        }
        hand {
            resolving()
            val waits = (1..8).map { fail(FailureClass.Network); val d = one<Effect.Schedule>().delayMs; timer(TimerKind.Retry); d }
            assertEquals(listOf<Long>(1, 2, 4, 8, 16, 30, 30, 30).map { it * 1_000 }, waits)
        }
        hand { // our own budget: not before the hour it gives
            resolving(); fail(FailureClass.Network, gate = true, at = now + 100_000)
            assertEquals(100_000, one<Effect.Schedule>().delayMs)
        }
    }

    @Test fun playingInterrupted() {
        for ((e, by) in listOf(Event.Toggle() to PauseBy.User, Event.FocusChanged(false) to PauseBy.Focus, Event.Noisy to PauseBy.Noisy)) hand {
            playing(); tick(70_000); send(e)
            assertEquals(by, at<Phase.Paused>().by)
            one<Effect.PlayerPause>()
            assertEquals(SaveCause.Pause to 70_000L, one<Effect.SaveProgress>().sample.let { it.cause to it.posMs })
            send(Event.FocusChanged(true))
            if (by == PauseBy.Focus) at<Phase.Buffering>() else at<Phase.Paused>()
        }
    }

    @Test fun pausedToggle() {
        hand {
            playing(); send(Event.Toggle()); send(Event.Toggle())
            at<Phase.Buffering>(); assertEquals(listOf<Effect>(Effect.PlayerPlay(id)), out)
        }
        hand {
            playing(); tick(70_000); send(Event.Toggle()); send(Event.PlayerLost(id, p.epoch)); send(Event.Toggle())
            at<Phase.Resolving>(); resolved()
            assertEquals(67_000, one<Effect.Prepare>().startAtMs)
        }
    }

    private fun Hand.appendB() {
        hidden(); tick(3_520_000)
        val id = one<Effect.PreResolve>().playId
        send(Event.PositionLoaded(id, null, false)); send(Event.PreResolved(id, media)); one<Effect.Append>()
    }

    @Test fun transitioned() = hand {
        playing(); appendB()
        val old = id
        send(Event.Transitioned(s.next!!.id))
        assertEquals(now, at<Phase.Playing>().healthySince)
        assertEquals("b", p.video.videoId)
        val first = out.first() as Effect.SaveProgress
        assertEquals(old to SaveCause.Done, first.playId to first.sample.cause)
        assertEquals(1, out.size)
        assertTrue("its ticks are heard", !dropped(Event.PositionTick(id, 1, 1_000)))
        assertTrue(dropped(Event.PlayerEnded(old, 1)))
    }

    @Test fun ended() {
        hand {
            playing(kind = QueueKind.Book); send(Event.PlayerEnded(id, p.epoch))
            assertEquals(now + 8_000, at<Phase.Ended>().countdownEndsAt)
            assertEquals(SaveCause.Done to 3_600_000L, one<Effect.SaveProgress>().sample.let { it.cause to it.posMs })
            timer(TimerKind.Countdown)
            assertEquals("b", at<Phase.Resolving>().play.video.videoId)
            assertFalse("nobody tapped", one<Effect.Resolve>().tapped)
        }
        hand {
            playing(); send(Event.PlayerEnded(id, p.epoch))
            assertNull(at<Phase.Ended>().countdownEndsAt); none<Effect.Schedule>()
        }
        hand { playing(); hidden(); send(Event.PlayerEnded(id, p.epoch)); assertEquals("b", at<Phase.Resolving>().play.video.videoId) }
        hand { playing(listOf(a), QueueKind.Book); send(Event.PlayerEnded(id, p.epoch)); assertNull(at<Phase.Ended>().upNext) }
    }

    @Test fun exits() {
        fun blocked() = Hand().apply { send(Event.DownloadsChanged(true)); resolving(); hidden(); fail(FailureClass.Refused) }
        blocked().apply {
            assertEquals(listOf(Exit.Embed, Exit.Downloaded, Exit.Retry(now), Exit.PlanTomorrow), at<Phase.Blocked>().exits)
            send(Event.GateClosed(now + 900_000))
            assertTrue(Exit.Retry(now + 900_000) in at<Phase.Blocked>().exits)
        }
        blocked().apply { send(Event.ExitChosen(Exit.Embed)); at<Phase.Embed>(); one<Effect.ShowEmbed>() }
        blocked().apply { send(Event.ExitChosen(Exit.Retry(0))); at<Phase.Resolving>(); assertTrue(one<Effect.Resolve>().tapped) }
        blocked().apply { send(Event.Toggle()); at<Phase.Resolving>(); assertTrue(one<Effect.Resolve>().tapped) }
        blocked().apply { send(Event.ExitChosen(Exit.Downloaded)); at<Phase.Idle>(); one<Effect.OpenDownloads>() }
        blocked().apply { send(Event.ExitChosen(Exit.PlanTomorrow)); at<Phase.Idle>(); assertEquals("a", one<Effect.PlanForTomorrow>().videoId) }
        hand {
            resolving(); fail(FailureClass.Refused); tick(80_000)
            send(Event.ExitChosen(Exit.Retry(0)))
            at<Phase.Resolving>(); one<Effect.PlayerStop>()
            assertEquals(80_000, one<Effect.SaveProgress>().sample.posMs)
        }
        hand { resolving(); fail(FailureClass.Gone); send(Event.ExitChosen(Exit.PlanTomorrow)); at<Phase.Blocked>() } // not offered
    }

    @Test fun visibilityEverywhere() {
        val all = listOf<Hand.() -> Unit>(
            {}, { resolving() }, { buffering() }, { playing() }, { playing(); send(Event.Toggle()) }, { resolving(); fail(FailureClass.Network) },
            { resolving(); fail(FailureClass.Gone) }, { playing(); send(Event.PlayerEnded(id, p.epoch)) },
        )
        for (start in all) hand {
            start()
            val before = s.phase
            for ((v, video) in listOf(Visibility.Background to false, Visibility.Pip to true, Visibility.Foreground to true)) {
                send(Event.VisibilityChanged(v))
                assertEquals(before, s.phase)
                assertEquals(listOf<Effect>(Effect.EnableVideoTrack(video)), out)
            }
        }
        hand { // the official player cannot play hidden
            resolving(); fail(FailureClass.Refused); tick(65_000); hidden()
            at<Phase.Embed>(); assertFalse(s.wantPlay); one<Effect.PlayerPause>()
            send(Event.VisibilityChanged(Visibility.Foreground)); send(Event.Toggle()); one<Effect.PlayerPlay>()
        }
    }

    /** Lines "Playing/Buffering": the answer to a failure is the same before the first image. */
    @Test fun failuresWhileBuffering() {
        val expected = mapOf(
            FailureClass.ExpiredLink to ResolveMode.Fresh, FailureClass.Unknown to ResolveMode.Fresh,
            FailureClass.LocalMissing to ResolveMode.Fresh, FailureClass.Format to ResolveMode.Safe, FailureClass.NoStream to ResolveMode.Safe,
        )
        for ((cls, mode) in expected) hand {
            buffering(); error(cls)
            assertEquals("$cls", mode, one<Effect.Resolve>().mode)
            assertEquals(60_000, one<Effect.SaveProgress>().sample.posMs)
            resolved(); assertEquals("same place", 57_000, one<Effect.Prepare>().startAtMs)
        }
        hand { buffering(); error(FailureClass.Stuck); at<Phase.Buffering>(); assertEquals(57_000, one<Effect.Prepare>().startAtMs) }
        hand { buffering(); error(FailureClass.Refused); at<Phase.Embed>(); one<Effect.GatePenalty>() }
        hand { buffering(); error(FailureClass.Gone); assertEquals(BlockReason.Gone, at<Phase.Blocked>().reason) }
    }

    /** Last line, in each of the nine states. */
    @Test fun staleEventsChangeNothingAnywhere() {
        val old = PlayId(999)
        val stale = listOf(
            Event.PositionLoaded(old, 1, true), Event.Resolved(old, 1, media), Event.ResolveFailed(old, 1, failed(FailureClass.Gone)),
            Event.PreResolved(old, media), Event.PreResolveFailed(old, failed(FailureClass.Refused)),
            Event.PlayerReady(old, 1), Event.PlayerBuffering(old, 1), Event.PositionTick(old, 1, 9), Event.PlayerError(old, 9, failed(FailureClass.Gone)),
            Event.PlayerEnded(old, 1), Event.PlayerLost(old, 1), Event.Transitioned(old),
            Event.Toggle(old), Event.SeekTo(1, old), Event.Next(old), Event.Prev(old), Event.Stop(old), Event.ExitChosen(Exit.Embed, old),
            Event.CancelCountdown(old),
        ) + TimerKind.entries.map { Event.TimerFired(old, it) }
        val starts = listOf<Hand.() -> Unit>(
            {}, { resolving() }, { buffering() }, { playing() }, { playing(); send(Event.Toggle()) }, { resolving(); fail(FailureClass.Network) },
            { resolving(); fail(FailureClass.Gone) }, { resolving(); fail(FailureClass.Refused) },
            { playing(kind = QueueKind.Book); send(Event.PlayerEnded(id, p.epoch)) }, { playing(); appendB() },
        )
        val seen = starts.map { start ->
            val h = Hand().apply(start)
            for (e in stale) {
                val step = PlayerMachine.reduce(h.s, e, h.now)
                assertTrue("$e in ${h.s.phase}", step.dropped && step.state === h.s && step.effects.isEmpty())
            }
            h.s.phase.javaClass
        }
        assertEquals("every state", 9, seen.toSet().size)
    }

    // ---- What the table does not name ----

    @Test fun resolveTimeout() = hand {
        send(Event.Play(a)); assertEquals(25_000, one<Effect.Schedule>().delayMs); timer(TimerKind.ResolveTimeout); at<Phase.WaitingNetwork>()
        val stuck = Hand()
        stuck.send(Event.Play(a)); stuck.resolved(); stuck.timer(TimerKind.ResolveTimeout)
        assertEquals(0, stuck.one<Effect.Prepare>().startAtMs)
    }

    @Test fun pauseWhileResolving() = hand {
        playing(); val old = id
        send(Event.Play(b, listOf(a, b))); send(Event.Toggle())
        assertEquals(old, one<Effect.PlayerPause>().playId)
        position(0); resolved()
        at<Phase.Paused>(); assertFalse(one<Effect.Prepare>().play)
        send(Event.Toggle()); one<Effect.PlayerPlay>()
        val net = Hand(); net.resolving(); net.send(Event.Toggle()); net.fail(FailureClass.Network)
        net.at<Phase.Paused>(); net.none<Effect.Schedule>()
        val again = Hand(); again.resolving(); again.send(Event.Toggle()); again.send(Event.Toggle()); assertTrue(again.s.wantPlay)
    }

    @Test fun pauseWhileWaiting() = hand {
        playing(); error(FailureClass.Network); send(Event.Toggle())
        at<Phase.Paused>(); assertTrue(Effect.CancelTimers in out)
        send(Event.NetChanged(NetState(true))); at<Phase.Paused>()
        send(Event.Toggle()); one<Effect.Prepare>()
    }

    @Test fun headphonesPulledOutDuringACall() = hand {
        playing(); send(Event.FocusChanged(false)); send(Event.Noisy); send(Event.FocusChanged(true))
        assertEquals(PauseBy.Noisy, at<Phase.Paused>().by)
    }

    @Test fun aCallDuringTheCountdown() = hand {
        playing(kind = QueueKind.Book); send(Event.PlayerEnded(id, p.epoch)); send(Event.FocusChanged(false))
        assertNull(at<Phase.Ended>().countdownEndsAt); assertTrue(Effect.CancelTimers in out)
        hidden(); at<Phase.Ended>()
    }

    @Test fun countdownCancelled() = hand {
        playing(kind = QueueKind.Book); send(Event.PlayerEnded(id, p.epoch)); send(Event.CancelCountdown(id))
        assertNull(at<Phase.Ended>().countdownEndsAt)
    }

    @Test fun seek() = hand {
        playing(); tick(70_000)
        val before = p.epoch
        send(Event.SeekTo(10_000))
        assertEquals(Effect.PlayerSeek(id, before + 1, 10_000), one<Effect.PlayerSeek>())
        assertEquals(SaveCause.Seek to 10_000L, one<Effect.SaveProgress>().sample.let { it.cause to it.posMs })
        assertTrue("a tick from before the seek", dropped(Event.PositionTick(id, before, 71_000)))
        now += 1_000; tick(11_000); assertEquals(11_000, p.posMs)
        send(Event.SeekTo(-5)); assertEquals(0, p.posMs)
        send(Event.SeekTo(9_999_999)); assertEquals(3_600_000, p.posMs)
        send(Event.PlayerEnded(id, p.epoch)); send(Event.SeekTo(5_000))
        at<Phase.Buffering>(); one<Effect.PlayerPlay>()
    }

    @Test fun seekBeforeThePlaceIsKnown() = hand {
        send(Event.Play(a)); send(Event.SeekTo(5_000)); position(900_000); resolved()
        assertEquals(5_000, one<Effect.Prepare>().startAtMs)
    }

    @Test fun replayAfterTheEnd() = hand {
        playing(listOf(a)); send(Event.PlayerEnded(id, p.epoch)); send(Event.Toggle())
        at<Phase.Buffering>(); assertEquals(0, one<Effect.Prepare>().startAtMs)
        assertEquals(SaveCause.Restart, one<Effect.SaveProgress>().sample.cause)
    }

    @Test fun nextPrevAndTheEndsOfTheQueue() = hand {
        playing(); send(Event.Prev()); at<Phase.Playing>()
        send(Event.Next()); assertEquals("b", p.video.videoId)
        send(Event.Next()); assertEquals("b", p.video.videoId)
        send(Event.Prev()); assertEquals("a", p.video.videoId); assertEquals(0, s.index)
    }

    @Test fun videoOutsideItsQueue() = hand { send(Event.Play(V("x"), listOf(a, b))); assertEquals(listOf("x", "a", "b"), s.queue.map { it.videoId }) }

    @Test fun startAt() = hand {
        send(Event.Play(a, startAtMs = 30_000)); none<Effect.LoadPosition>(); resolved()
        assertEquals("exactly there", 30_000, one<Effect.Prepare>().startAtMs)
    }

    @Test fun theSameVideoTwice() = hand {
        playing(); tick(70_000); send(Event.Play(a))
        assertNull("one writer at a time", at<Phase.Resolving>().outgoing)
        assertTrue(out.indexOfFirst { it is Effect.SaveProgress } < out.indexOfFirst { it is Effect.LoadPosition })
    }

    @Test fun stop() = hand {
        playing(); tick(70_000); send(Event.Stop())
        at<Phase.Idle>(); one<Effect.PlayerStop>(); assertEquals(70_000, one<Effect.SaveProgress>().sample.posMs)
        assertNull(s.session())
    }

    @Test fun missingFileOnThePhone() = hand {
        playing(); error(FailureClass.LocalMissing)
        assertTrue(one<Effect.Resolve>().let { it.skipLocal && it.mode == ResolveMode.Fresh })
    }

    @Test fun errorWhilePaused() = hand {
        playing(); send(Event.Toggle()); error(FailureClass.ExpiredLink); at<Phase.Paused>(); assertTrue(out.isEmpty())
        send(Event.Toggle()); at<Phase.Resolving>()
        resolved(); ready(); send(Event.Toggle()); error(FailureClass.Network); send(Event.Toggle()); one<Effect.Prepare>()
    }

    @Test fun serviceLostWhilePlaying() = hand {
        playing(); tick(70_000); send(Event.PlayerLost(id, p.epoch))
        assertEquals(PauseBy.Restored, at<Phase.Paused>().by); assertFalse(s.wantPlay)
        assertEquals(70_000, one<Effect.SaveProgress>().sample.posMs)
    }

    @Test fun languageAndQuality() = hand {
        playing(); tick(70_000)
        send(Event.SetAudioLang("fr"))
        assertEquals("fr" to 70_000L, one<Effect.Prepare>().let { it.audioLang to it.startAtMs })
        send(Event.SetAudioLang("zz")); none<Effect.Prepare>()
        send(Event.SetMaxHeight(360)); assertEquals(Effect.ApplySettings(1f, 360), one<Effect.ApplySettings>())
        send(Event.SetSpeed(2f)); assertEquals(2f, s.speed)
        send(Event.SetSpeed(0f)); send(Event.SetSpeed(Float.NaN)); assertEquals(2f, s.speed)
    }

    @Test fun nextRefusedClosesTheGate() = hand {
        playing(); tick(3_520_000)
        val next = one<Effect.PreResolve>().playId
        send(Event.PreResolveFailed(next, failed(FailureClass.Refused)))
        assertEquals(Effect.GatePenalty(next, null), one<Effect.GatePenalty>())
        now += 1_000; tick(3_521_000); none<Effect.PreResolve>()
    }

    @Test fun nextIsTriedAgainWhenTheNetworkIsBack() = hand {
        playing(); tick(3_520_000)
        send(Event.PreResolveFailed(s.next!!.id, failed(FailureClass.Network)))
        now += 1_000; tick(3_521_000); none<Effect.PreResolve>()
        send(Event.NetChanged(NetState(true))); now += 1_000; tick(3_522_000); one<Effect.PreResolve>()
    }

    @Test fun afterANewPrepareTheNextIsAppendedAgain() = hand {
        playing(); appendB(); error(FailureClass.Stuck); ready(); now += 1_000; tick(3_521_000); one<Effect.Append>()
    }

    @Test fun anotherChoiceTakesTheAppendedOneBack() = hand {
        playing(listOf(a, b, V("c"))); appendB()
        val next = s.next!!.id
        send(Event.Play(V("z")))
        assertEquals(next, one<Effect.RemoveAppended>().playId)
        assertTrue(dropped(Event.Transitioned(next)))
    }

    @Test fun theListChangesAroundWhatPlays() = hand {
        val c = V("c")
        playing(listOf(a, b)); appendB()
        val next = s.next!!.id
        send(Event.SetQueue(listOf(c, a, b), QueueKind.Book))
        none<Effect.RemoveAppended>()
        assertEquals("the same one follows: what was prepared stays", next, s.next?.id)
        assertEquals(1, s.index); assertEquals(2, s.next?.index)
        send(Event.SetQueue(listOf(a, c, b), QueueKind.Plain))
        assertEquals(next, one<Effect.RemoveAppended>().playId)
        assertNull(s.next); assertEquals(c, s.upNext)
        at<Phase.Playing>()
        send(Event.SetQueue(listOf(c), QueueKind.Plain))
        assertEquals("what plays is never lost", listOf("a", "c"), s.queue.map { it.videoId })
    }

    @Test fun theListChangesAtTheEnd() = hand {
        playing(listOf(a, b), QueueKind.Book); send(Event.PlayerEnded(id, p.epoch))
        assertTrue(at<Phase.Ended>().countdownEndsAt != null)
        send(Event.SetQueue(listOf(a, b, V("c")), QueueKind.Book))
        assertTrue("same next one: the countdown goes on", at<Phase.Ended>().countdownEndsAt != null)
        send(Event.SetQueue(listOf(a, V("c")), QueueKind.Book))
        one<Effect.CancelTimers>(); assertTrue("a new next one: a new countdown", at<Phase.Ended>().countdownEndsAt != null)
        assertEquals("c", at<Phase.Ended>().upNext?.videoId)
        send(Event.CancelCountdown()); send(Event.SetQueue(listOf(a, b), QueueKind.Book))
        assertNull("the person said no", at<Phase.Ended>().countdownEndsAt)
        val idle = Hand(); idle.send(Event.SetQueue(listOf(a), QueueKind.Plain)); assertTrue(idle.s.queue.isEmpty())
    }

    @Test fun theNextOneIsFoundAfterTheEnd() = hand {
        playing(listOf(a), QueueKind.Plain); send(Event.PlayerEnded(id, p.epoch)); assertNull(at<Phase.Ended>().upNext)
        send(Event.SetQueue(listOf(a, b), QueueKind.Plain)); assertNull("a plain list on screen waits", at<Phase.Ended>().countdownEndsAt)
        send(Event.SetQueue(listOf(a, V("c")), QueueKind.Book)); assertTrue(at<Phase.Ended>().countdownEndsAt != null)
        send(Event.CancelCountdown()); send(Event.Next(tapped = false)); assertTrue(!at<Phase.Resolving>().play.tapped)

        val hidden = Hand(); hidden.playing(listOf(a), QueueKind.Plain); hidden.send(Event.VisibilityChanged(Visibility.Background))
        hidden.send(Event.PlayerEnded(hidden.id, hidden.p.epoch)); hidden.send(Event.SetQueue(listOf(a, b), QueueKind.Book))
        assertEquals("screen off: it starts at once", "b", hidden.at<Phase.Resolving>().play.video.videoId)
    }

    @Test fun playAndPauseSaidTwice() = hand {
        playing()
        send(Event.Want(true)); at<Phase.Playing>(); assertTrue(out.isEmpty())
        send(Event.Want(false)); at<Phase.Paused>()
        send(Event.Want(false)); at<Phase.Paused>(); assertTrue(out.isEmpty())
        send(Event.Want(true)); at<Phase.Buffering>(); one<Effect.PlayerPlay>(); ready()
        // Pause during a call: the end of the call starts nothing.
        send(Event.FocusChanged(false)); send(Event.Want(false)); send(Event.FocusChanged(true)); at<Phase.Paused>()
    }

    @Test fun session() = hand {
        playing(kind = QueueKind.Book); send(Event.SetSpeed(1.5f))
        val kept = s.session()!!
        assertEquals(PlaybackSession(listOf(a, b), 0, QueueKind.Book, id.value, 1.5f), kept)
        val again = Hand(); again.send(Event.Restored(kept))
        assertTrue(again.id.value > id.value)
        again.send(Event.Restored(kept.copy(index = 1))); assertEquals("a", again.p.video.videoId) // already busy
        val bad = Hand(); bad.send(Event.Restored(kept.copy(index = 9))); bad.at<Phase.Idle>()
    }
}
