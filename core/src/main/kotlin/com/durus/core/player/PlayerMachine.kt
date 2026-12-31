package com.durus.core.player

import kotlin.math.max
import kotlin.math.min

/*
 * The player as a pure function (docs/refonte/ARCHITECTURE.md §3). No clock, no Android, no thread: [PlayerLoop] runs it.
 *
 * Where the architecture contradicts itself or is silent, the choice that is safest for the user:
 *  1. §3.3 blocks on EngineBroken / NoStream after a player failure, §1 and §3.5 promise the official player BEFORE any
 *     message. On screen: official player first, once per playback. Otherwise (hidden, or it failed too): Blocked with
 *     exits. A video that YouTube itself says is gone or has no stream is blocked at once, as in the table.
 *  2. §3.4 appends the next lesson to the Media3 queue, which would start it without the cancellable countdown of §3.3.
 *     It is always PREPARED 90 s before the end, but APPENDED only while nobody looks (background, small window), taken
 *     back when the app returns to the screen, and appended at once when it leaves it.
 *  3. "The old video goes on playing" while the new one resolves, yet events of another id change nothing: the old one
 *     is kept aside as `outgoing`. Its ticks save its own place, its failures and its end never touch the new one, and
 *     it is stopped as soon as the new one leaves `Resolving`, so two sounds never play at once.
 *  4. The same PlayId is kept through retries (table: only Play creates one), so `attempt` tells the answers apart and
 *     `epoch` the ticks from before a seek or a prepare.
 *  5. "Position = saved - 3 s" and "the position never moves back alone": playback starts 3 s earlier, but what is saved
 *     is the furthest point reached, so repeated pauses do not eat the lesson.
 *  6. While the network is not validated, the retry timer runs but really tries only every 5 min: a 30 min tunnel must
 *     not use up the YouTube budget, and a network that Android wrongly calls bad still gets its chance.
 *  7. ResolveFailed(link, format, unknown), errors while paused, a lost service and a resolution that never answers
 *     (25 s) are not in the table: they follow the same rules as the nearest line.
 *  8. A finished lesson opened again starts at 0. It is "restarted" only after 10 s of playback following a tap:
 *     opening it by mistake keeps it finished.
 *  9. "3 new links a minute" bounds every automatic recovery, stalls included.
 */

data class Step(val state: PlayerState, val effects: List<Effect>, /** Stale: ignored, to be counted. */ val dropped: Boolean = false)

object PlayerMachine {
    const val REWIND_MS = 3_000L
    const val SAVE_EVERY_MS = 10_000L
    const val STALL_MS = 12_000L
    const val HEALTHY_MS = 30_000L
    const val NEXT_BEFORE_END_MS = 90_000L
    const val COUNTDOWN_MS = 8_000L
    const val SKIP_BLOCKED_MS = 4_000L
    const val RESOLVE_TIMEOUT_MS = 25_000L
    const val BLIND_RETRY_MS = 5 * 60_000L
    /** How long a player starved by a cut keeps its lesson: it keeps the phone awake. Then it is emptied, the place kept. */
    const val HOLD_MS = 30 * 60_000L
    const val RECOVERY_WINDOW_MS = 60_000L
    const val MAX_RECOVERIES = 3
    const val LINK_MARGIN_MS = 10 * 60_000L
    /** This close to the end, a lesson counts as finished when it is opened again. */
    const val END_MARGIN_MS = 5_000L
    private val BACKOFF_MS = longArrayOf(1_000, 2_000, 4_000, 8_000, 16_000, 30_000)

    fun backoff(n: Int): Long = BACKOFF_MS[n.coerceIn(0, BACKOFF_MS.lastIndex)]

    fun reduce(state: PlayerState, event: Event, now: Long): Step {
        if (!accepts(state, event)) return Step(state, emptyList(), dropped = true)
        return Reduction(state, now).apply { on(event) }.let { Step(it.s, it.effects) }
    }

    /** The ONE place where stale events are sorted out (invariant I2). */
    fun accepts(state: PlayerState, event: Event): Boolean {
        val phase = state.phase
        val play = phase.play
        return when (event) {
            is Event.Intent -> event.playId == null || event.playId == play?.id
            is Event.Resolved -> phase is Phase.Resolving && event.playId == phase.play.id && event.attempt == phase.play.attempt
            is Event.ResolveFailed -> phase is Phase.Resolving && event.playId == phase.play.id && event.attempt == phase.play.attempt
            is Event.PreResolved -> event.playId == state.next?.id
            is Event.PreResolveFailed -> event.playId == state.next?.id
            is Event.PositionLoaded -> event.playId == play?.id || event.playId == state.next?.id
            is Event.TimerFired -> event.playId == play?.id
            is Event.Transitioned -> play?.prepared == true && state.next?.appended == true && event.playId == state.next.id
            is Event.FromPlayer -> {
                val target = listOfNotNull(play, (phase as? Phase.Resolving)?.outgoing).firstOrNull { it.id == event.playId }
                when {
                    target == null -> false
                    event is Event.PositionTick || event is Event.PlayerEnded -> event.epoch == target.epoch
                    event is Event.PlayerLost -> true
                    else -> event.epoch >= target.preparedEpoch
                }
            }
            is Event.Play, is Event.SetQueue, is Event.Restored, is Event.SetSpeed, is Event.SetMaxHeight, is Event.SetAudioLang,
            is Event.DownloadsChanged, is Event.GateClosed, is Event.NetChanged, is Event.VisibilityChanged,
            is Event.FocusChanged, Event.Noisy -> true
        }
    }

    /** Links about to expire are not worth a start. */
    fun isFresh(media: PlayableMedia, now: Long): Boolean = media.expiresAtMs?.let { it - LINK_MARGIN_MS > now } ?: true
}

/** One call of `reduce`: mutable inside, thrown away after. */
private class Reduction(var s: PlayerState, private val now: Long) {
    val effects = mutableListOf<Effect>()

    private fun emit(effect: Effect) { effects += effect }

    fun on(event: Event) {
        when (event) {
            is Event.Play -> onPlay(event)
            is Event.SetQueue -> onQueue(event)
            is Event.Restored -> onRestored(event.session)
            is Event.Toggle -> onToggle()
            is Event.Want ->
                if (!event.play) interrupt(PauseBy.User)
                else if (!s.wantPlay || s.phase is Phase.Blocked || s.phase is Phase.Ended) onToggle()
            is Event.SeekTo -> onSeek(event.posMs)
            is Event.Next -> s.upNext?.let { begin(it, s.index + 1, tapped = event.tapped) }
            is Event.Prev -> s.queue.getOrNull(s.index - 1)?.let { begin(it, s.index - 1, tapped = true) }
            is Event.Stop -> stop()
            is Event.ExitChosen -> onExit(event.exit)
            is Event.CancelCountdown -> cancelCountdown()
            is Event.SetSpeed -> if (event.speed.isFinite() && event.speed > 0f) {
                s = s.copy(speed = event.speed.coerceIn(0.25f, 4f))
                emit(Effect.ApplySettings(s.speed, s.maxHeight))
            }
            is Event.SetMaxHeight -> {
                s = s.copy(maxHeight = event.height)
                emit(Effect.ApplySettings(s.speed, s.maxHeight))
            }
            is Event.SetAudioLang -> onAudioLang(event.lang)
            is Event.DownloadsChanged -> { s = s.copy(hasDownloads = event.any); refreshExits() }
            is Event.GateClosed -> { s = s.copy(gateClosedUntil = event.until); refreshExits() }
            is Event.NetChanged -> onNet(event.net)
            is Event.VisibilityChanged -> onVisibility(event.visibility)
            is Event.FocusChanged -> if (event.hasFocus) onFocusBack() else interrupt(PauseBy.Focus)
            Event.Noisy -> interrupt(PauseBy.Noisy)
            is Event.PositionLoaded -> onPosition(event)
            is Event.Resolved -> onResolved(event.media)
            is Event.ResolveFailed -> onResolveFailed(event.failure)
            is Event.PreResolved -> { s = s.copy(next = s.next?.copy(media = event.media)); appendIfHidden() }
            is Event.PreResolveFailed -> onPreResolveFailed(event.failure)
            is Event.TimerFired -> onTimer(event.kind)
            is Event.Transitioned -> onTransitioned()
            is Event.FromPlayer -> {
                val outgoing = (s.phase as? Phase.Resolving)?.outgoing
                if (outgoing?.id == event.playId) onOutgoing(outgoing, event) else onPlayer(event)
            }
        }
    }

    // ---- Starting -------------------------------------------------------------------------------------------------

    private fun onPlay(e: Event.Play) {
        val at = e.queue.indexOfFirst { it.videoId == e.video.videoId }
        val queue = if (at >= 0) e.queue else listOf(e.video) + e.queue
        dropNext() // it belonged to the old queue
        s = s.copy(queue = queue, kind = e.kind)
        begin(e.video, max(at, 0), tapped = true, startAt = e.startAtMs?.coerceAtLeast(0))
    }

    private fun onQueue(e: Event.SetQueue) {
        val current = s.phase.play?.video ?: return
        val at = e.queue.indexOfFirst { it.videoId == current.videoId }
        val queue = if (at >= 0) e.queue else listOf(current) + e.queue
        val index = max(at, 0)
        val up = queue.getOrNull(index + 1)
        // What was prepared stays good when the same lesson still follows.
        if (s.next?.video?.videoId == up?.videoId) s = s.copy(next = s.next?.copy(index = index + 1)) else dropNext()
        s = s.copy(queue = queue, index = index, kind = e.kind)
        waitOnScreen()
        (s.phase as? Phase.Ended)?.let { p ->
            if (p.upNext?.videoId == up?.videoId && (up == null || e.kind == QueueKind.Book || p.countdownEndsAt == null)) {
                s = s.copy(phase = p.copy(upNext = up))
            } else {
                if (p.countdownEndsAt != null) emit(Effect.CancelTimers)
                followOn(p.play)
            }
        }
    }

    private fun begin(video: PlayableVideo, index: Int, tapped: Boolean, startAt: Long? = null) {
        val outgoing = setAside(video)
        val next = s.next
        val reuse = next?.media?.takeIf {
            startAt == null && next.posKnown && next.index == index && next.video.videoId == video.videoId &&
                PlayerMachine.isFresh(it, now)
        }
        dropNext()
        s = s.copy(index = index, wantPlay = true)
        emit(Effect.CancelTimers)
        if (reuse != null) {
            prepare(ofNext(next, tapped).copy(media = reuse), outgoing)
            return
        }
        val play = Playback(
            id = newId(), video = video, tapped = tapped, durMs = video.durationSec.coerceAtLeast(0) * 1000L,
            posMs = startAt ?: 0, reachedMs = startAt ?: 0, posKnown = startAt != null, rewind = startAt == null, savedAt = now,
        )
        if (startAt == null) emit(Effect.LoadPosition(play.id, video.videoId))
        resolve(play, ResolveMode.Normal, outgoing)
    }

    /** What happens to the current video when another one is asked for: what plays goes on, the rest is closed. */
    private fun setAside(new: PlayableVideo): Playback? = when (val p = s.phase) {
        is Phase.Playing, is Phase.Buffering, is Phase.Paused -> p.play?.let { play ->
            val saved = save(play, SaveCause.Pause)
            when {
                !saved.prepared -> null
                // The same video twice: one writer at a time, or its place would jump around.
                saved.video.videoId == new.videoId -> { emit(Effect.PlayerStop(saved.id)); null }
                else -> saved
            }
        }
        is Phase.Resolving -> p.outgoing?.let { old ->
            if (old.video.videoId == new.videoId) { save(old, SaveCause.Pause); emit(Effect.PlayerStop(old.id)); null } else old
        }
        is Phase.Embed -> { save(p.play, SaveCause.Pause); emit(Effect.PlayerStop(p.play.id)); null }
        // Left in the player, it would sound again when the network returns.
        is Phase.WaitingNetwork -> { if (p.play.prepared) emit(Effect.PlayerStop(p.play.id)); null }
        is Phase.Blocked, is Phase.Ended, Phase.Idle -> null
    }

    private fun newId(): PlayId = PlayId(s.nextPlayId).also { s = s.copy(nextPlayId = s.nextPlayId + 1) }

    private fun ofNext(next: NextUp, tapped: Boolean) = withPosition(
        Playback(
            id = next.id, video = next.video, tapped = tapped, media = next.media,
            durMs = next.media?.durationMs?.takeIf { it > 0 } ?: (next.video.durationSec.coerceAtLeast(0) * 1000L), savedAt = now,
        ),
        next.savedMs, next.finished,
    )

    private fun withPosition(play: Playback, savedMs: Long, done: Boolean): Playback {
        val saved = savedMs.coerceAtLeast(0)
        val finished = done || (play.durMs > 0 && saved >= play.durMs - PlayerMachine.END_MARGIN_MS && saved > 0)
        return if (finished) play.copy(posMs = 0, reachedMs = 0, posKnown = true, rewind = false, restart = play.tapped)
        else play.copy(posMs = saved, reachedMs = saved, posKnown = true)
    }

    private fun resolve(play: Playback, mode: ResolveMode, outgoing: Playback? = null) {
        val p = play.copy(attempt = play.attempt + 1, mode = mode, prepared = false, lastTryAt = now)
        s = s.copy(phase = Phase.Resolving(p, outgoing))
        emit(Effect.Resolve(p.id, p.attempt, p.video.videoId, mode, p.tapped, p.skipLocal))
        emit(Effect.Schedule(p.id, TimerKind.ResolveTimeout, PlayerMachine.RESOLVE_TIMEOUT_MS))
    }

    private fun onResolved(media: PlayableMedia) {
        val p = s.phase as Phase.Resolving
        val play = p.play.copy(media = media, durMs = media.durationMs.takeIf { it > 0 } ?: p.play.durMs)
        if (play.posKnown) prepare(play, p.outgoing) else s = s.copy(phase = p.copy(play = play, ready = media))
    }

    private fun onPosition(e: Event.PositionLoaded) {
        val next = s.next
        if (next?.id == e.playId) {
            if (!next.posKnown) s = s.copy(next = next.copy(savedMs = e.savedMs ?: 0, finished = e.done, posKnown = true))
            appendIfHidden()
            return
        }
        val old = s.phase.play ?: return
        if (old.posKnown) return // the person moved in the meantime
        val play = withPosition(old, e.savedMs ?: 0, e.done)
        when (val p = s.phase) {
            is Phase.Resolving -> if (p.ready != null) prepare(play, p.outgoing) else setPlay(play)
            is Phase.Embed -> showEmbed(play)
            else -> setPlay(play)
        }
    }

    /** Hands [play] to the device player, at its own place. */
    private fun prepare(play: Playback, outgoing: Playback? = null) {
        handOver(outgoing)
        val media = play.media ?: return resolve(play, play.mode)
        val start = if (play.rewind) max(0, play.reachedMs - PlayerMachine.REWIND_MS) else play.posMs
        val epoch = play.epoch + 1
        val p = play.copy(
            posMs = start, rewind = false, epoch = epoch, preparedEpoch = epoch, prepared = true, tickAt = null,
            savedAt = now, lastTryAt = now,
        )
        emit(Effect.CancelTimers)
        emit(Effect.Prepare(p.id, epoch, p.video.videoId, media, start, s.wantPlay, s.audioLang))
        s = s.copy(
            next = s.next?.copy(appended = false), // Prepare empties the device's queue
            phase = if (s.wantPlay) Phase.Buffering(p, since = now) else Phase.Paused(p, s.pausedBy),
        )
    }

    /** Stops the previous video, its place saved. */
    private fun handOver(outgoing: Playback?) {
        if (outgoing == null) return
        save(outgoing, SaveCause.Pause)
        emit(Effect.PlayerStop(outgoing.id))
    }

    private fun onRestored(session: PlaybackSession) {
        s = s.copy(nextPlayId = max(s.nextPlayId, session.lastPlayId + 1))
        val video = session.queue.getOrNull(session.index)
        if (s.phase != Phase.Idle || video == null) return // the person was faster
        val speed = if (session.speed.isFinite() && session.speed > 0f) session.speed.coerceIn(0.25f, 4f) else 1f
        s = s.copy(queue = session.queue, index = session.index, kind = session.kind, speed = speed, wantPlay = false)
        // Nothing starts from here without a tap on Play.
        val play = Playback(id = newId(), video = video, tapped = true, durMs = video.durationSec.coerceAtLeast(0) * 1000L, savedAt = now)
        pausedAs(play, PauseBy.Restored)
        emit(Effect.ApplySettings(s.speed, s.maxHeight))
        emit(Effect.LoadPosition(play.id, video.videoId))
    }

    // ---- The person's gestures ------------------------------------------------------------------------------------

    private fun onToggle() {
        when (val p = s.phase) {
            Phase.Idle -> Unit
            is Phase.Paused -> resume(p.play, tapped = true)
            is Phase.Resolving, is Phase.Buffering, is Phase.Playing, is Phase.WaitingNetwork, is Phase.Embed ->
                if (s.wantPlay) interrupt(PauseBy.User) else onFocusBack(anyReason = true)
            is Phase.Blocked -> retry(p.play)
            is Phase.Ended -> {
                emit(Effect.CancelTimers)
                val from = p.play.copy(posMs = 0, reachedMs = 0, rewind = false, restart = false, tapped = true, embedTried = false)
                s = s.copy(wantPlay = true)
                restart(save(from, SaveCause.Restart))
            }
        }
    }

    /** From a known place: with what the phone already has when possible. */
    private fun restart(play: Playback) {
        val media = play.media
        if (media != null && PlayerMachine.isFresh(media, now)) prepare(play) else resolve(play, play.mode)
    }

    private fun resume(play: Playback, tapped: Boolean) {
        s = s.copy(wantPlay = true)
        val p = play.copy(tapped = play.tapped || tapped, cutSince = null)
        if (!p.prepared) return restart(p)
        emit(Effect.PlayerPlay(p.id))
        s = s.copy(phase = Phase.Buffering(p.copy(tickAt = null), since = now))
    }

    /** Everything that silences the player: a tap, a call, headphones pulled out. */
    private fun interrupt(by: PauseBy) {
        if (!s.wantPlay) {
            // Headphones pulled out during a call: the end of the call must not start the loudspeaker.
            if (by != PauseBy.Focus) {
                s = s.copy(pausedBy = by)
                (s.phase as? Phase.Paused)?.let { if (it.by == PauseBy.Focus) s = s.copy(phase = it.copy(by = by)) }
            }
            return
        }
        when (val p = s.phase) {
            is Phase.Playing, is Phase.Buffering -> {
                s = s.copy(wantPlay = false)
                val play = requireNotNull(p.play)
                emit(Effect.PlayerPause(play.id))
                pausedAs(save(play, SaveCause.Pause), by)
            }
            is Phase.Resolving -> {
                s = s.copy(wantPlay = false, pausedBy = by)
                p.outgoing?.let {
                    emit(Effect.PlayerPause(it.id))
                    s = s.copy(phase = p.copy(outgoing = save(it, SaveCause.Pause)))
                }
            }
            is Phase.WaitingNetwork -> {
                s = s.copy(wantPlay = false)
                emit(Effect.CancelTimers)
                if (p.play.prepared) emit(Effect.PlayerPause(p.play.id))
                pausedAs(p.play, by)
            }
            is Phase.Embed -> {
                s = s.copy(wantPlay = false, pausedBy = by)
                emit(Effect.PlayerPause(p.play.id))
                setPlay(save(p.play, SaveCause.Pause))
            }
            is Phase.Ended -> cancelCountdown()
            // Nothing sounds, but nothing must start alone either (next lesson after a blocked one).
            is Phase.Blocked -> { s = s.copy(wantPlay = false, pausedBy = by); emit(Effect.CancelTimers) }
            is Phase.Paused, Phase.Idle -> Unit
        }
    }

    private fun onFocusBack(anyReason: Boolean = false) {
        if (s.wantPlay || !(anyReason || s.pausedBy == PauseBy.Focus)) return
        when (val p = s.phase) {
            is Phase.Paused -> if (anyReason || p.by == PauseBy.Focus) resume(p.play, tapped = false)
            is Phase.Resolving -> s = s.copy(wantPlay = true)
            is Phase.Embed -> {
                s = s.copy(wantPlay = true)
                emit(Effect.PlayerPlay(p.play.id))
            }
            is Phase.Buffering, is Phase.Playing, is Phase.WaitingNetwork, is Phase.Blocked, is Phase.Ended, Phase.Idle -> Unit
        }
    }

    private fun pausedAs(play: Playback, by: PauseBy) {
        s = s.copy(pausedBy = by, phase = Phase.Paused(play.copy(tickAt = null), by))
    }

    private fun onSeek(posMs: Long) {
        val old = s.phase.play ?: return
        val to = max(0, posMs).let { if (old.durMs > 0) min(it, old.durMs) else it }
        val inPlayer = old.prepared || s.phase is Phase.Embed
        val play = save(
            old.copy(
                posMs = to, reachedMs = to, posKnown = true, rewind = false, tickAt = null,
                epoch = if (inPlayer) old.epoch + 1 else old.epoch,
            ),
            SaveCause.Seek,
        )
        when (val p = s.phase) {
            is Phase.Ended -> {
                emit(Effect.CancelTimers)
                s = s.copy(wantPlay = true)
                if (play.prepared) {
                    emit(Effect.PlayerSeek(play.id, play.epoch, to))
                    emit(Effect.PlayerPlay(play.id))
                    s = s.copy(phase = Phase.Buffering(play, since = now))
                } else restart(play.copy(tapped = true, embedTried = false))
            }
            // The streams were only waiting for a place: here it is.
            is Phase.Resolving -> if (p.ready != null) prepare(play, p.outgoing) else setPlay(play)
            is Phase.Embed -> if (old.posKnown) {
                setPlay(play)
                emit(Effect.PlayerSeek(play.id, play.epoch, to))
            } else showEmbed(play)
            else -> {
                if (play.prepared) emit(Effect.PlayerSeek(play.id, play.epoch, to))
                setPlay(play)
                (s.phase as? Phase.Buffering)?.let { s = s.copy(phase = it.copy(lastBytesAt = now, moves = 0)) }
            }
        }
    }

    private fun onAudioLang(lang: String?) {
        if (lang == s.audioLang) return
        s = s.copy(audioLang = lang)
        val p = s.phase
        val play = p.play ?: return
        val known = lang == null || lang in play.media?.audioLangs.orEmpty()
        if (known && play.prepared && (p is Phase.Playing || p is Phase.Buffering || p is Phase.Paused)) {
            prepare(play.copy(rewind = false))
        }
    }

    private fun stop() {
        val play = s.phase.play ?: return
        closePlayer()
        dropNext()
        emit(Effect.CancelTimers)
        emit(Effect.PlayerStop(play.id))
        s = s.copy(phase = Phase.Idle, queue = emptyList(), index = 0, wantPlay = false)
    }

    /** Saves what was playing before the screen moves on. */
    private fun closePlayer() {
        when (val p = s.phase) {
            is Phase.Resolving -> handOver(p.outgoing)
            is Phase.Playing, is Phase.Buffering, is Phase.Embed -> save(requireNotNull(p.play), SaveCause.Pause)
            is Phase.Paused, is Phase.WaitingNetwork, is Phase.Blocked, is Phase.Ended, Phase.Idle -> Unit
        }
    }

    private fun onExit(exit: Exit) {
        val p = s.phase
        val play = p.play ?: return
        when (p) {
            is Phase.Blocked -> if (p.exits.none { it.javaClass == exit.javaClass }) return
            is Phase.Embed -> if (exit == Exit.Embed || (exit == Exit.Downloaded && !s.hasDownloads)) return
            else -> return
        }
        when (exit) {
            Exit.Embed -> { s = s.copy(wantPlay = true); embed(play.copy(embedForBot = (p as? Phase.Blocked)?.reason == BlockReason.BotCheck)) }
            is Exit.Retry -> {
                if (p is Phase.Embed) emit(Effect.PlayerStop(play.id))
                retry(if (p is Phase.Embed) save(play, SaveCause.Pause) else play)
            }
            Exit.Downloaded -> { stop(); emit(Effect.OpenDownloads(play.id)) }
            Exit.PlanTomorrow -> { stop(); emit(Effect.PlanForTomorrow(play.id, play.video.videoId)) }
        }
    }

    /** A tap asks for one more honest attempt, all counters forgotten. */
    private fun retry(play: Playback) {
        emit(Effect.CancelTimers)
        s = s.copy(wantPlay = true)
        val clean = play.copy(tapped = true, recoveries = emptyList(), stalls = 0, netTries = 0, embedTried = false)
        resolve(clean, ResolveMode.Fresh)
    }

    private fun cancelCountdown() {
        val p = s.phase as? Phase.Ended ?: return
        if (p.countdownEndsAt != null) emit(Effect.CancelTimers)
        s = s.copy(wantPlay = false, pausedBy = PauseBy.User, phase = p.copy(countdownEndsAt = null))
    }

    // ---- The phone around the player ------------------------------------------------------------------------------

    private fun onNet(net: NetState) {
        val moved = net.validated && net.link != s.net.link
        // While there is no internet, the last network that worked is remembered.
        s = s.copy(net = if (net.validated) net else net.copy(link = s.net.link))
        if (!net.validated) return
        if (s.next?.networkFailed == true) dropNext() // the next tick prepares it again
        (s.phase as? Phase.WaitingNetwork)?.let { tryAgain(it.play) }
        // "Switch between Wi-Fi and mobile data: it will start again by itself."
        (s.phase as? Phase.Blocked)?.let { if (moved && it.reason == BlockReason.BotCheck && s.wantPlay) retry(it.play) }
    }

    private fun onVisibility(visibility: Visibility) {
        s = s.copy(visibility = visibility)
        emit(Effect.EnableVideoTrack(visibility != Visibility.Background))
        val p = s.phase
        if (visibility == Visibility.Foreground) return waitOnScreen()
        appendIfHidden()
        if (visibility == Visibility.Background && p is Phase.Embed) interrupt(PauseBy.User) // it cannot play hidden
        if (p is Phase.Ended && p.countdownEndsAt != null) startNext()
    }

    private fun onTimer(kind: TimerKind) {
        val p = s.phase
        when (kind) {
            TimerKind.Retry -> if (p is Phase.WaitingNetwork) {
                if (!s.net.validated && p.play.prepared && now - (p.play.cutSince ?: now) >= PlayerMachine.HOLD_MS) {
                    emit(Effect.PlayerStop(p.play.id))
                    setPlay(p.play.copy(prepared = false))
                }
                val play = requireNotNull(s.phase.play)
                if (s.net.validated || now - play.lastTryAt >= PlayerMachine.BLIND_RETRY_MS) tryAgain(play)
                else waitNetwork(play)
            }
            TimerKind.ResolveTimeout -> if (p is Phase.Resolving) {
                if (p.ready != null) prepare(p.play.copy(posKnown = true, rewind = false), p.outgoing) // the database is stuck
                else {
                    emit(Effect.Report(p.play.id, "resolve_timeout"))
                    onResolveFailed(Classified(FailureClass.Network))
                }
            }
            TimerKind.SkipBlocked -> if (p is Phase.Blocked && s.wantPlay) startNext()
            TimerKind.Countdown -> if (p is Phase.Ended && p.countdownEndsAt != null) startNext()
        }
    }

    private fun startNext() {
        s.upNext?.let { begin(it, s.index + 1, tapped = false) }
    }

    // ---- Failures -------------------------------------------------------------------------------------------------

    private fun onResolveFailed(failure: Classified) {
        val p = s.phase as Phase.Resolving
        handOver(p.outgoing)
        s = s.copy(phase = p.copy(outgoing = null))
        emit(Effect.CancelTimers)
        fail(p.play, failure, resolving = true)
    }

    /** The one table of answers to a failure, wherever it comes from. The player holds nothing usable any more. */
    private fun fail(old: Playback, failure: Classified, resolving: Boolean) {
        val play = old.copy(prepared = false)
        when (failure.cls) {
            FailureClass.Network -> waitNetwork(play, failure.retryAt)
            FailureClass.Refused -> {
                if (!failure.fromGate) emit(Effect.GatePenalty(play.id, play.attempt))
                emit(Effect.Report(play.id, "refused"))
                secondPath(play.copy(tapped = false), BlockReason.BotCheck)
            }
            FailureClass.Gone -> gone(play, BlockReason.Gone)
            FailureClass.NoStream -> if (resolving) gone(play, BlockReason.NoStream) else simpler(play)
            FailureClass.Format -> simpler(play)
            FailureClass.LocalMissing -> newLinks(play.copy(skipLocal = true))
            FailureClass.ExpiredLink, FailureClass.Unknown -> newLinks(play)
            FailureClass.Stuck -> if (resolving) newLinks(play) else stalled(play)
        }
    }

    private fun waitNetwork(play: Playback, notBefore: Long? = null) {
        if (!s.wantPlay) return pausedAs(play, s.pausedBy)
        val delay = max(PlayerMachine.backoff(play.netTries), (notBefore ?: 0) - now)
        val waiting = play.copy(netTries = play.netTries + 1, tickAt = null, cutSince = play.cutSince ?: now)
        s = s.copy(phase = Phase.WaitingNetwork(waiting, play.netTries, now + delay))
        emit(Effect.Schedule(play.id, TimerKind.Retry, delay))
    }

    private fun tryAgain(play: Playback) {
        emit(Effect.CancelTimers)
        // New links are needed first: the old ones must not start playing meanwhile.
        if (play.prepared && play.media?.let { PlayerMachine.isFresh(it, now) } != true) emit(Effect.PlayerStop(play.id))
        restart(play)
    }

    private fun newLinks(play: Playback) {
        val recent = play.recoveries.filter { now - it in 0 until PlayerMachine.RECOVERY_WINDOW_MS }
        if (recent.size >= PlayerMachine.MAX_RECOVERIES) {
            emit(Effect.Report(play.id, "engine_broken"))
            return secondPath(play, BlockReason.EngineBroken)
        }
        // A phone that needed a simpler format still needs it with new links.
        val mode = if (play.mode == ResolveMode.Normal) ResolveMode.Fresh else play.mode
        resolve(play.copy(recoveries = recent + now), mode)
    }

    private fun simpler(play: Playback) = when (play.mode) {
        ResolveMode.Normal, ResolveMode.Fresh -> resolve(play, ResolveMode.Safe)
        ResolveMode.Safe -> resolve(play, ResolveMode.AudioOnly)
        ResolveMode.AudioOnly -> secondPath(play, BlockReason.NoStream)
    }

    private fun stalled(play: Playback) {
        emit(Effect.Report(play.id, "stall"))
        val p = play.copy(stalls = play.stalls + 1)
        if (play.stalls == 0 && p.media != null) prepare(p.copy(rewind = false))
        else {
            emit(Effect.PlayerStop(p.id))
            newLinks(p)
        }
    }

    /** Before any message: the official player, when someone is looking and it was not tried yet. */
    private fun secondPath(play: Playback, reason: BlockReason) {
        if (s.visibility == Visibility.Foreground && !play.embedTried)
            embed(play.copy(embedForBot = reason == BlockReason.BotCheck))
        else block(play, reason)
    }

    private fun embed(play: Playback) {
        emit(Effect.CancelTimers)
        emit(Effect.PlayerStop(play.id))
        dropNext()
        val p = play.copy(embedTried = true, prepared = false)
        if (p.posKnown) showEmbed(p) else s = s.copy(phase = Phase.Embed(p)) // shown when its place is known
    }

    private fun showEmbed(play: Playback) {
        val start = if (play.rewind) max(0, play.reachedMs - PlayerMachine.REWIND_MS) else play.posMs
        val epoch = play.epoch + 1
        val p = play.copy(posMs = start, rewind = false, epoch = epoch, preparedEpoch = epoch, tickAt = null, savedAt = now)
        s = s.copy(phase = Phase.Embed(p))
        emit(Effect.ShowEmbed(p.id, epoch, p.video.videoId, start, s.wantPlay))
    }

    private fun gone(play: Playback, reason: BlockReason) {
        emit(Effect.MarkUnplayable(play.id, play.video.videoId, reason))
        block(play, reason)
        if (s.wantPlay && s.upNext != null) emit(Effect.Schedule(play.id, TimerKind.SkipBlocked, PlayerMachine.SKIP_BLOCKED_MS))
    }

    private fun block(play: Playback, reason: BlockReason) {
        val p = play.copy(prepared = false, tickAt = null)
        s = s.copy(phase = Phase.Blocked(p, reason, exits(p, reason)))
        if (s.visibility != Visibility.Foreground) emit(Effect.Notify(p.id, reason))
    }

    /** Never empty: a message always comes with a way out. */
    private fun exits(play: Playback, reason: BlockReason): List<Exit> = buildList {
        if (reason != BlockReason.Gone && !play.embedTried) add(Exit.Embed)
        if (s.hasDownloads) add(Exit.Downloaded)
        add(Exit.Retry(if (reason == BlockReason.BotCheck) max(now, s.gateClosedUntil) else now))
        if (reason != BlockReason.Gone) add(Exit.PlanTomorrow)
    }

    private fun refreshExits() {
        (s.phase as? Phase.Blocked)?.let { s = s.copy(phase = it.copy(exits = exits(it.play, it.reason))) }
    }

    // ---- What the device player says ------------------------------------------------------------------------------

    /** The previous video while the new one resolves: it only looks after its own place. */
    private fun onOutgoing(old: Playback, e: Event.FromPlayer) {
        val p = s.phase as Phase.Resolving
        val left: Playback? = when (e) {
            is Event.PositionTick -> ticked(old, e, playing = s.wantPlay).let {
                if (now - it.savedAt >= PlayerMachine.SAVE_EVERY_MS && s.wantPlay) save(it, SaveCause.Tick) else it
            }
            is Event.PlayerEnded -> { save(old, SaveCause.Done); null }
            is Event.PlayerError, is Event.PlayerLost -> { save(old, SaveCause.Pause); null }
            is Event.PlayerReady, is Event.PlayerBuffering, is Event.Transitioned -> old
        }
        s = s.copy(phase = p.copy(outgoing = left))
    }

    private fun onPlayer(e: Event.FromPlayer) {
        val p = s.phase
        when (e) {
            is Event.PlayerReady -> {
                p.play?.let { if (e.durationMs > 0) setPlay(it.copy(durMs = e.durationMs)) }
                (s.phase as? Phase.Buffering)?.let { startPlaying(it.play) }
                // The player got through by itself, before Android said that the network was back.
                (s.phase as? Phase.WaitingNetwork)?.takeIf { it.play.prepared }?.let {
                    emit(Effect.CancelTimers)
                    startPlaying(it.play)
                }
            }
            is Event.PlayerBuffering -> if (p is Phase.Playing) s = s.copy(phase = Phase.Buffering(p.play, since = now))
            is Event.PositionTick -> when (p) {
                is Phase.Playing -> onPlayingTick(p, e)
                is Phase.Buffering -> onBufferingTick(p, e)
                is Phase.Embed -> setPlay(saveRegularly(ticked(p.play, e, playing = s.wantPlay)))
                is Phase.Paused -> if (p.play.prepared) setPlay(ticked(p.play, e, playing = false))
                is Phase.Resolving, is Phase.WaitingNetwork, is Phase.Blocked, is Phase.Ended, Phase.Idle -> Unit
            }
            is Event.PlayerError -> onPlayerError(p, e.failure)
            is Event.PlayerEnded -> if (p is Phase.Playing || p is Phase.Buffering || p is Phase.Embed || (p is Phase.Paused && p.play.prepared)) {
                finish(requireNotNull(p.play))
            }
            is Event.PlayerLost -> onLost(p)
            is Event.Transitioned -> Unit // handled before
        }
    }

    private fun startPlaying(play: Playback) {
        // The 10 s that restart a finished lesson are 10 s of playback, not of waiting.
        val p = (if (play.restart) play.copy(savedAt = now) else play).copy(cutSince = null)
        s = s.copy(phase = Phase.Playing(p, healthySince = now))
    }

    private fun onPlayingTick(p: Phase.Playing, e: Event.PositionTick) {
        var play = saveRegularly(ticked(p.play, e, playing = true))
        val since = min(p.healthySince, now)
        if (now - since >= PlayerMachine.HEALTHY_MS) play = play.copy(stalls = 0, netTries = 0, recoveries = emptyList())
        s = s.copy(phase = Phase.Playing(play, since))
        prepareNext(play)
    }

    private fun onBufferingTick(p: Phase.Buffering, e: Event.PositionTick) {
        val play = ticked(p.play, e, playing = true)
        val moved = p.play.tickAt != null && play.posMs > p.play.posMs
        // Two moves in a row: it plays, even if "ready" got lost.
        if (moved && p.moves >= 1) {
            startPlaying(play)
            return prepareNext(play)
        }
        val alive = moved || p.lastBytes == null || e.bytes != p.lastBytes || p.lastBytesAt > now
        // The first tick only tells where the count stands: the wait began with the phase.
        val aliveAt = if (p.lastBytes == null && !moved && p.lastBytesAt <= now) p.lastBytesAt else if (alive) now else p.lastBytesAt
        if (p.lastBytes == null || now - aliveAt < PlayerMachine.STALL_MS) {
            s = s.copy(phase = p.copy(play = play, lastBytes = e.bytes, lastBytesAt = aliveAt, moves = if (moved) p.moves + 1 else 0))
        } else if (s.net.validated) {
            stalled(save(play, SaveCause.Pause))
        } else {
            // The player keeps what it holds and goes on waiting: the lock screen and the headset still have the lesson.
            waitNetwork(save(play, SaveCause.Pause))
        }
    }

    /** The place only goes forward within an epoch; what was listened to is counted, jumps are not (§4.3). */
    private fun ticked(play: Playback, e: Event.PositionTick, playing: Boolean): Playback {
        val pos = max(play.posMs, e.posMs).let { if (play.durMs > 0) min(it, max(play.durMs, play.posMs)) else it }
        val heard = if (playing && play.tickAt != null) {
            (pos - play.posMs).toDouble().coerceIn(0.0, max(0L, now - play.tickAt) * s.speed * 1.1)
        } else 0.0
        return play.copy(
            posMs = pos, reachedMs = max(play.reachedMs, pos), tickAt = now, listenedMs = play.listenedMs + heard,
            savedAt = min(play.savedAt, now),
        )
    }

    private fun saveRegularly(play: Playback): Playback =
        if (now - play.savedAt >= PlayerMachine.SAVE_EVERY_MS) save(play, SaveCause.Tick) else play

    private fun onPlayerError(p: Phase, failure: Classified) {
        when (p) {
            is Phase.Playing, is Phase.Buffering -> {
                val play = save(requireNotNull(p.play), SaveCause.Pause)
                emit(Effect.CancelTimers)
                fail(play, failure, resolving = false)
            }
            // Nobody waits for the sound: Play will start again from here.
            is Phase.Paused -> {
                val expired = failure.cls != FailureClass.Network && failure.cls != FailureClass.Stuck
                setPlay(p.play.copy(prepared = false, media = if (expired) null else p.play.media))
            }
            is Phase.Embed -> {
                emit(Effect.Report(p.play.id, "embed_failed"))
                emit(Effect.PlayerStop(p.play.id))
                block(save(p.play, SaveCause.Pause), when {
                    failure.cls == FailureClass.Gone -> BlockReason.Gone
                    p.play.embedForBot -> BlockReason.BotCheck
                    else -> BlockReason.EngineBroken
                })
            }
            is Phase.Ended -> setPlay(p.play.copy(prepared = false))
            // It gave up while waiting: start over when the network is back, with new links if these were refused.
            is Phase.WaitingNetwork -> setPlay(p.play.copy(prepared = false, media = p.play.media.takeIf { failure.cls == FailureClass.Network }))
            is Phase.Resolving, is Phase.Blocked, Phase.Idle -> Unit
        }
    }

    /** The service is gone. Never start again without being asked; the place comes from the state, never from the player. */
    private fun onLost(p: Phase) {
        s = s.copy(next = null) // no RemoveAppended: there is no player left to tell
        fun emptied(play: Playback) = play.copy(prepared = false, media = null, rewind = true)
        when (p) {
            is Phase.Playing, is Phase.Buffering -> {
                s = s.copy(wantPlay = false)
                pausedAs(emptied(save(requireNotNull(p.play), SaveCause.Pause)), PauseBy.Restored)
            }
            is Phase.Paused -> if (p.play.prepared) setPlay(emptied(p.play))
            is Phase.Ended -> setPlay(p.play.copy(prepared = false, media = null))
            is Phase.WaitingNetwork -> setPlay(p.play.copy(prepared = false))
            is Phase.Resolving, is Phase.Blocked, is Phase.Embed, Phase.Idle -> Unit
        }
    }

    // ---- The end and what follows ---------------------------------------------------------------------------------

    private fun finish(play: Playback) {
        val done = save(play, SaveCause.Done)
        emit(Effect.CancelTimers)
        followOn(done)
    }

    /** Nobody to ask, or nothing to ask: the next one starts by itself. */
    private val alone get() = s.visibility != Visibility.Foreground || s.kind == QueueKind.Extracts

    /** On screen the player must not go on by itself, except from an extract to the next. */
    private fun waitOnScreen() {
        val next = s.next?.takeIf { it.appended && !alone } ?: return
        emit(Effect.RemoveAppended(next.id))
        s = s.copy(next = next.copy(appended = false))
    }

    /** What comes after the end, or after a new next lesson arrives there. */
    private fun followOn(done: Playback) {
        val up = s.upNext
        val countdown = up != null && s.wantPlay && s.kind == QueueKind.Book && s.visibility == Visibility.Foreground
        s = s.copy(phase = Phase.Ended(done, up, if (countdown) now + PlayerMachine.COUNTDOWN_MS else null))
        when {
            countdown -> emit(Effect.Schedule(done.id, TimerKind.Countdown, PlayerMachine.COUNTDOWN_MS))
            up != null && s.wantPlay && alone -> startNext()
        }
    }

    private fun prepareNext(play: Playback) {
        val up = s.upNext
        if (up == null || play.durMs <= 0 || play.durMs - play.posMs > PlayerMachine.NEXT_BEFORE_END_MS) return
        if (s.next == null) {
            val next = NextUp(newId(), up, s.index + 1)
            s = s.copy(next = next)
            emit(Effect.LoadPosition(next.id, up.videoId))
            emit(Effect.PreResolve(next.id, up.videoId))
        } else appendIfHidden()
    }

    private fun appendIfHidden() {
        val next = s.next ?: return
        val media = next.media ?: return
        val p = s.phase
        val playing = (p is Phase.Playing || p is Phase.Buffering) && p.play?.prepared == true
        if (next.appended || !next.posKnown || !playing || !alone) return
        if (!PlayerMachine.isFresh(media, now)) return
        val play = ofNext(next, tapped = false)
        emit(Effect.Append(next.id, next.video.videoId, media, max(0, play.reachedMs - PlayerMachine.REWIND_MS)))
        s = s.copy(next = next.copy(appended = true))
    }

    private fun onPreResolveFailed(failure: Classified) {
        val next = s.next ?: return
        if (failure.cls == FailureClass.Refused && !failure.fromGate) emit(Effect.GatePenalty(next.id, null))
        s = s.copy(next = next.copy(networkFailed = failure.cls == FailureClass.Network))
    }

    private fun onTransitioned() {
        val next = s.next ?: return
        val old = s.phase.play ?: return
        save(old, SaveCause.Done)
        val play = ofNext(next, tapped = false).let {
            it.copy(
                posMs = max(0, it.reachedMs - PlayerMachine.REWIND_MS), rewind = false, prepared = true, epoch = 1, preparedEpoch = 1,
                lastTryAt = now,
            )
        }
        s = s.copy(
            index = next.index, next = null,
            phase = if (s.wantPlay) Phase.Playing(play, healthySince = now) else Phase.Paused(play, s.pausedBy),
        )
    }

    private fun dropNext() {
        s.next?.takeIf { it.appended }?.let { emit(Effect.RemoveAppended(it.id)) }
        s = s.copy(next = null)
    }

    // ---- Small tools ----------------------------------------------------------------------------------------------

    /** Nothing is ever saved before the real place is known: that is how a lesson used to go back to 0:00 (A3). */
    private fun save(play: Playback, cause: SaveCause): Playback {
        if (!play.posKnown) return play
        val real = if (cause == SaveCause.Tick && play.restart) SaveCause.Restart else cause
        val pos = if (cause == SaveCause.Done && play.durMs > 0) play.durMs else play.reachedMs
        emit(Effect.SaveProgress(play.id, Sample(play.video.videoId, pos, play.durMs, real, play.listenedMs.toLong(), now)))
        return play.copy(savedAt = now, listenedMs = 0.0, restart = play.restart && real != SaveCause.Restart)
    }

    private fun setPlay(play: Playback) {
        s = s.copy(
            phase = when (val p = s.phase) {
                Phase.Idle -> p
                is Phase.Resolving -> p.copy(play = play)
                is Phase.Buffering -> p.copy(play = play)
                is Phase.Playing -> p.copy(play = play)
                is Phase.Paused -> p.copy(play = play)
                is Phase.WaitingNetwork -> p.copy(play = play)
                is Phase.Blocked -> p.copy(play = play)
                is Phase.Embed -> p.copy(play = play)
                is Phase.Ended -> p.copy(play = play)
            },
        )
    }
}
