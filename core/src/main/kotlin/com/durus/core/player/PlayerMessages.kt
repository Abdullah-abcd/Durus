package com.durus.core.player

enum class TimerKind { Retry, ResolveTimeout, SkipBlocked, Countdown }

sealed interface Event {
    /** A tap on a video. [queue] contains [video]; when it does not, [video] is put first. */
    data class Play(
        val video: PlayableVideo,
        val queue: List<PlayableVideo> = listOf(video),
        val startAtMs: Long? = null,
        val kind: QueueKind = QueueKind.Plain,
    ) : Event
    /**
     * The list around the current video changes; what plays goes on untouched. When [queue] does not hold the current
     * video, that one is put first. Ignored when nothing is playing. A new next lesson found just after the end follows on as
     * if it had been known at the end.
     */
    data class SetQueue(val queue: List<PlayableVideo>, val kind: QueueKind) : Event
    data class Restored(val session: PlaybackSession) : Event

    /** The person's gestures. [playId] = the playback the screen showed; null = the current one (headset button). */
    sealed interface Intent : Event { val playId: PlayId? }
    data class Toggle(override val playId: PlayId? = null) : Intent
    /** "Play" or "Pause" said by a headset, a car or the notification: saying it twice changes nothing, unlike [Toggle]. */
    data class Want(val play: Boolean, override val playId: PlayId? = null) : Intent
    data class SeekTo(val posMs: Long, override val playId: PlayId? = null) : Intent
    /** [tapped] false: the app moves on by itself, which is not worth a request to a closed gate. */
    data class Next(override val playId: PlayId? = null, val tapped: Boolean = true) : Intent
    data class Prev(override val playId: PlayId? = null) : Intent
    data class Stop(override val playId: PlayId? = null) : Intent
    data class ExitChosen(val exit: Exit, override val playId: PlayId? = null) : Intent
    data class CancelCountdown(override val playId: PlayId? = null) : Intent

    /** Settings and facts about the whole phone: no playback id. */
    data class SetSpeed(val speed: Float) : Event
    data class SetMaxHeight(val height: Int?) : Event
    data class SetAudioLang(val lang: String?) : Event
    data class DownloadsChanged(val any: Boolean) : Event
    data class GateClosed(val until: Long) : Event
    data class NetChanged(val net: NetState) : Event
    data class VisibilityChanged(val visibility: Visibility) : Event
    data class FocusChanged(val hasFocus: Boolean) : Event
    data object Noisy : Event

    /** [savedMs] null = never watched, or the database did not answer. */
    data class PositionLoaded(val playId: PlayId, val savedMs: Long?, val done: Boolean) : Event
    data class Resolved(val playId: PlayId, val attempt: Int, val media: PlayableMedia) : Event
    data class ResolveFailed(val playId: PlayId, val attempt: Int, val failure: Classified) : Event
    data class PreResolved(val playId: PlayId, val media: PlayableMedia) : Event
    data class PreResolveFailed(val playId: PlayId, val failure: Classified) : Event
    data class TimerFired(val playId: PlayId, val kind: TimerKind) : Event

    /** From the device player (Media3 or the official one). [epoch] = the one of the last command it carried out. */
    sealed interface FromPlayer : Event { val playId: PlayId; val epoch: Int }
    /** Ready to play. Sent again after each `PlayerPlay` when the player is ready already. */
    data class PlayerReady(override val playId: PlayId, override val epoch: Int, val durationMs: Long = 0) : FromPlayer
    data class PlayerBuffering(override val playId: PlayId, override val epoch: Int) : FromPlayer
    /** About every second, also while buffering. [bytes]: total read so far, whatever the source (file, cache, network). */
    data class PositionTick(
        override val playId: PlayId,
        override val epoch: Int,
        val posMs: Long,
        val bufferedMs: Long = posMs,
        val bytes: Long = 0,
    ) : FromPlayer
    data class PlayerError(override val playId: PlayId, override val epoch: Int, val failure: Classified) : FromPlayer
    data class PlayerEnded(override val playId: PlayId, override val epoch: Int) : FromPlayer
    /** Android destroyed the service: the player is empty. */
    data class PlayerLost(override val playId: PlayId, override val epoch: Int) : FromPlayer
    /** The device moved by itself to the appended item; [playId] is the one of the NEW item. */
    data class Transitioned(override val playId: PlayId, override val epoch: Int = 1) : FromPlayer
}

sealed interface Effect {
    val playId: PlayId? get() = null

    /** Must read after every [SaveProgress] sent before it is written. */
    data class LoadPosition(override val playId: PlayId, val videoId: String) : Effect
    data class Resolve(
        override val playId: PlayId,
        val attempt: Int,
        val videoId: String,
        val mode: ResolveMode,
        val tapped: Boolean,
        /** The file on the phone is missing or broken: use the network. */
        val skipLocal: Boolean,
    ) : Effect
    data class PreResolve(override val playId: PlayId, val videoId: String) : Effect
    data class Schedule(override val playId: PlayId, val kind: TimerKind, val delayMs: Long) : Effect
    data object CancelTimers : Effect
    data class SaveProgress(override val playId: PlayId, val sample: Sample) : Effect
    /** [attempt] null: the refusal came from the preparation of the next lesson. */
    data class GatePenalty(override val playId: PlayId, val attempt: Int?) : Effect

    /** For the device player, in this order. In [Phase.Embed], pause, play, seek and stop go to the official player. */
    sealed interface Device : Effect
    /** Replaces everything the player holds, appended item included. */
    data class Prepare(
        override val playId: PlayId,
        val epoch: Int,
        val videoId: String,
        val media: PlayableMedia,
        val startAtMs: Long,
        val play: Boolean,
        val audioLang: String?,
    ) : Device
    data class PlayerPlay(override val playId: PlayId) : Device
    data class PlayerPause(override val playId: PlayId) : Device
    data class PlayerSeek(override val playId: PlayId, val epoch: Int, val posMs: Long) : Device
    data class PlayerStop(override val playId: PlayId) : Device
    /** The item's events carry epoch 1. */
    data class Append(override val playId: PlayId, val videoId: String, val media: PlayableMedia, val startAtMs: Long) : Device
    data class RemoveAppended(override val playId: PlayId) : Device
    data class EnableVideoTrack(val enabled: Boolean) : Device
    data class ApplySettings(val speed: Float, val maxHeight: Int?) : Device

    /** For the app around the player. */
    sealed interface App : Effect
    /** The official player disappears as soon as the state is no longer [Phase.Embed]. */
    data class ShowEmbed(
        override val playId: PlayId,
        val epoch: Int,
        val videoId: String,
        val startAtMs: Long,
        val play: Boolean,
    ) : App
    /** Blocked while nobody looks at the screen. */
    data class Notify(override val playId: PlayId, val reason: BlockReason) : App
    data class MarkUnplayable(override val playId: PlayId, val videoId: String, val reason: BlockReason) : App
    data class OpenDownloads(override val playId: PlayId) : App
    data class PlanForTomorrow(override val playId: PlayId, val videoId: String) : App
    data class Report(override val playId: PlayId, val metric: String) : App
}
