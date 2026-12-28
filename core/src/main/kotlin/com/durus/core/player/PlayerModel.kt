package com.durus.core.player

/**
 * A video the player may play. Implemented by `AuthorizedVideo` (core/catalog, lot B2), whose constructor is private to
 * the catalog: `PlayerController.play()` must accept only that type (invariant I5), never this interface.
 */
interface PlayableVideo {
    val videoId: String
    val channelId: String
    val title: String
    val durationSec: Int
}

/** What the engine found for one video. The media package (B2) implements it; the machine only needs this. */
interface PlayableMedia {
    /** From `expire=` in the links; null for files on the phone. */
    val expiresAtMs: Long?
    /** 0 when unknown (live). */
    val durationMs: Long
    val heights: List<Int>
    val audioLangs: List<String>
}

/** Growing, never reused; the last one is kept on disk (`playback_session.last_play_id`). */
@JvmInline
value class PlayId(val value: Long) {
    override fun toString() = value.toString()
}

/**
 * Safe and AudioOnly never read the resolution cache either: they follow a failure.
 * Normal: every height. Fresh: same, new links. Safe: H.264 at most 480p or a single stream.
 */
enum class ResolveMode { Normal, Fresh, Safe, AudioOnly }

enum class FailureClass { Network, ExpiredLink, Format, Refused, Gone, NoStream, Stuck, LocalMissing, Unknown }

enum class PauseBy { User, Focus, Noisy, Restored }

enum class Visibility { Foreground, Background, Pip }

/** Book: the lessons follow each other, so the end offers the next one with a countdown. Extracts: one thing cut in pieces, played end to end. */
enum class QueueKind { Book, Plain, Extracts }

/** [link] changes with each other network (Wi-Fi, 4G, another Wi-Fi): YouTube refuses an address, not the phone. */
data class NetState(val validated: Boolean = true, val metered: Boolean = false, val link: Int = 0)

enum class BlockReason { BotCheck, EngineBroken, Gone, NoStream }

sealed interface Exit {
    data object Embed : Exit
    data object Downloaded : Exit
    data class Retry(val at: Long) : Exit
    data object PlanTomorrow : Exit
}

enum class SaveCause { Tick, Pause, Seek, Restart, Done }

/** One line for the single progress writer (§4.3). */
data class Sample(
    val videoId: String,
    val posMs: Long,
    val durMs: Long,
    val cause: SaveCause,
    val listenedMs: Long,
    val at: Long,
)

/** What survives when Android kills the app. The position is not here: it lives only in `progress`. */
data class PlaybackSession(
    val queue: List<PlayableVideo>,
    val index: Int,
    val kind: QueueKind,
    val lastPlayId: Long,
    val speed: Float,
)

/** One playback, from the tap to the end. */
data class Playback(
    val id: PlayId,
    val video: PlayableVideo,
    /** The person's tap is still worth one request to a closed gate. */
    val tapped: Boolean,
    /** Number of the last `Resolve`: an answer to an older one is stale. */
    val attempt: Int = 0,
    val mode: ResolveMode = ResolveMode.Normal,
    /** Kept while new links are being asked for, so that the quality and language menus never empty (A9). */
    val media: PlayableMedia? = null,
    /** The device player holds this media and can go on with a simple play. */
    val prepared: Boolean = false,
    val posMs: Long = 0,
    /** Furthest point since the last seek: what is saved, so that starting 3 s earlier never moves the saved place back. */
    val reachedMs: Long = 0,
    /** false until the database answered: nothing is saved and nothing starts before. */
    val posKnown: Boolean = false,
    /** Start 3 s before [reachedMs] next time. */
    val rewind: Boolean = true,
    val durMs: Long = 0,
    /** Grows at each prepare and seek; ticks of an older epoch describe a place we left. */
    val epoch: Int = 0,
    val preparedEpoch: Int = 0,
    /** A finished lesson started again by the person: the first regular save restarts it. */
    val restart: Boolean = false,
    val savedAt: Long = 0,
    val tickAt: Long? = null,
    val listenedMs: Double = 0.0,
    val netTries: Int = 0,
    /** Since when the network is missing; null once it plays again. */
    val cutSince: Long? = null,
    val lastTryAt: Long = 0,
    val stalls: Int = 0,
    /** Times of the automatic new links in the last minute. */
    val recoveries: List<Long> = emptyList(),
    val embedTried: Boolean = false,
    /** The official player is there because YouTube takes us for a robot: if it fails too, that is what must be said. */
    val embedForBot: Boolean = false,
    val skipLocal: Boolean = false,
)

/** The next lesson, prepared before the end of the current one. */
data class NextUp(
    val id: PlayId,
    val video: PlayableVideo,
    val index: Int,
    val media: PlayableMedia? = null,
    val savedMs: Long = 0,
    val finished: Boolean = false,
    val posKnown: Boolean = false,
    val appended: Boolean = false,
    val networkFailed: Boolean = false,
)

sealed interface Phase {
    val play: Playback? get() = null

    data object Idle : Phase
    /** [outgoing]: the previous video, which goes on playing. [ready]: streams that wait for the saved position. */
    data class Resolving(
        override val play: Playback,
        val outgoing: Playback? = null,
        val ready: PlayableMedia? = null,
    ) : Phase
    data class Buffering(
        override val play: Playback,
        val since: Long,
        val lastBytes: Long? = null,
        val lastBytesAt: Long = since,
        val moves: Int = 0,
    ) : Phase
    data class Playing(override val play: Playback, val healthySince: Long) : Phase
    data class Paused(override val play: Playback, val by: PauseBy) : Phase
    data class WaitingNetwork(override val play: Playback, val n: Int, val retryAt: Long) : Phase
    data class Blocked(override val play: Playback, val reason: BlockReason, val exits: List<Exit>) : Phase
    data class Embed(override val play: Playback) : Phase
    data class Ended(override val play: Playback, val upNext: PlayableVideo?, val countdownEndsAt: Long?) : Phase
}

data class PlayerState(
    val phase: Phase = Phase.Idle,
    val queue: List<PlayableVideo> = emptyList(),
    val index: Int = 0,
    val kind: QueueKind = QueueKind.Plain,
    val next: NextUp? = null,
    val wantPlay: Boolean = false,
    val pausedBy: PauseBy = PauseBy.User,
    val visibility: Visibility = Visibility.Foreground,
    val net: NetState = NetState(),
    val speed: Float = 1f,
    val maxHeight: Int? = null,
    val audioLang: String? = null,
    val hasDownloads: Boolean = false,
    val gateClosedUntil: Long = 0,
    val nextPlayId: Long = 1,
) {
    val upNext: PlayableVideo? get() = queue.getOrNull(index + 1)

    /** To write in `playback_session` whenever it changes. */
    fun session(): PlaybackSession? =
        if (phase == Phase.Idle) null else PlaybackSession(queue, index, kind, nextPlayId - 1, speed)
}

/** The position, apart from the rest: it moves all the time and must not redraw the screens (I10). */
data class PositionSample(val playId: PlayId, val posMs: Long, val bufferedMs: Long, val durMs: Long)

/** What the screens show. Two equal views = nothing to redraw. */
data class PlayerView(
    val status: Status = Status.Idle,
    val playId: PlayId? = null,
    val video: PlayableVideo? = null,
    val wantPlay: Boolean = false,
    val pausedBy: PauseBy? = null,
    val retryAt: Long? = null,
    val reason: BlockReason? = null,
    val exits: List<Exit> = emptyList(),
    val upNext: PlayableVideo? = null,
    val countdownEndsAt: Long? = null,
    val audioOnly: Boolean = false,
    val heights: List<Int> = emptyList(),
    val audioLangs: List<String> = emptyList(),
    val speed: Float = 1f,
    val maxHeight: Int? = null,
    val audioLang: String? = null,
) {
    enum class Status { Idle, Resolving, Buffering, Playing, Paused, WaitingNetwork, Blocked, Embed, Ended }
}

fun PlayerState.view(): PlayerView {
    val p = phase
    val media = p.play?.media
    return PlayerView(
        status = when (p) {
            Phase.Idle -> PlayerView.Status.Idle
            is Phase.Resolving -> PlayerView.Status.Resolving
            is Phase.Buffering -> PlayerView.Status.Buffering
            is Phase.Playing -> PlayerView.Status.Playing
            is Phase.Paused -> PlayerView.Status.Paused
            is Phase.WaitingNetwork -> PlayerView.Status.WaitingNetwork
            is Phase.Blocked -> PlayerView.Status.Blocked
            is Phase.Embed -> PlayerView.Status.Embed
            is Phase.Ended -> PlayerView.Status.Ended
        },
        playId = p.play?.id,
        video = p.play?.video,
        wantPlay = wantPlay,
        pausedBy = (p as? Phase.Paused)?.by,
        retryAt = (p as? Phase.WaitingNetwork)?.retryAt,
        reason = (p as? Phase.Blocked)?.reason,
        exits = (p as? Phase.Blocked)?.exits.orEmpty(),
        upNext = if (p is Phase.Ended) p.upNext else upNext,
        countdownEndsAt = (p as? Phase.Ended)?.countdownEndsAt,
        audioOnly = p.play?.mode == ResolveMode.AudioOnly,
        heights = media?.heights.orEmpty(),
        audioLangs = media?.audioLangs.orEmpty(),
        speed = speed,
        maxHeight = maxHeight,
        audioLang = audioLang,
    )
}
