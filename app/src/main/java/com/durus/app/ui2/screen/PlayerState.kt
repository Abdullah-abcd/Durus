package com.durus.app.ui2.screen

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Download
import com.durus.app.player.Playback
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.Learning
import com.durus.core.hijri.HijriEvent
import com.durus.core.player.BlockReason
import com.durus.core.player.Exit
import com.durus.core.player.PlayerView
import com.durus.core.rec.UnderVideo
import com.durus.core.rec.underVideo
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the picture shows. [OFFICIAL]: YouTube's own player, which has its own buttons. */
enum class Stage { NOTHING, LOADING, PLAYING, PAUSED, NO_NETWORK, BLOCKED, OFFICIAL, ENDED }

enum class Saved { NO, RUNNING, YES, FAILED }

@Immutable
data class BookUi(val id: String, val title: String, val lesson: Int?)

@Immutable
data class CountdownUi(val video: VideoUi, val seconds: Int)

/** « À partir de cette leçon ». */
@Immutable
data class BelowUi(
    val event: HijriEvent? = null, val eventLessons: List<VideoUi> = emptyList(), val next: VideoUi? = null, val further: List<VideoUi> = emptyList(), val complement: List<VideoUi> = emptyList(),
    val plan: VideoUi? = null, val planFirst: Boolean = false,
) {
    val any get() = next != null || further.isNotEmpty() || complement.isNotEmpty()
}

@Immutable
data class PlayerUi(
    val stage: Stage = Stage.NOTHING, val video: VideoUi? = null,
    /** Waits for data: a turning circle, the picture stays. */
    val buffering: Boolean = false,
    /** YouTube took this lesson away: trying again changes nothing. */
    val gone: Boolean = false,
    /** « La vidéo de secours » can be tried. */
    val official: Boolean = false,
    val scholarId: String? = null, val book: BookUi? = null, val hasNext: Boolean = false, val hasPrevious: Boolean = false,
    val day: LocalDate? = null, val saved: Saved = Saved.NO, val percent: Int = 0, val online: Boolean = true,
    val speed: Float = 1f, val subtitles: Boolean = false,
    val countdown: CountdownUi? = null,
    /** At the end: cards made from this lesson, or cards that wait. */
    val cards: Int = 0, val lessonCards: Boolean = false,
    val below: BelowUi = BelowUi(), val today: LocalDate = LocalDate.now(),
)

fun stageOf(p: Playback.UiState, official: Boolean, online: Boolean, saved: Boolean): Stage = when {
    p.context?.current == null -> Stage.NOTHING
    official -> Stage.OFFICIAL
    p.error == "network" || !online && !saved && (p.loading || p.error != null) -> Stage.NO_NETWORK
    p.error != null -> Stage.BLOCKED
    p.ended -> Stage.ENDED
    p.loading -> Stage.LOADING
    p.isPlaying || p.buffering -> Stage.PLAYING
    else -> Stage.PAUSED
}

/** What is below, worked out once per lesson: the lines never move under the finger. */
fun below(l: Learning, id: String, event: HijriEvent?): UnderVideo? {
    val current = l.library.find(id) ?: return null
    val lessons = if (event != null && event == l.notice?.event) l.eventLessons(2, setOf(id)) else emptyList()
    return underVideo(current, l.library, l.taste, l.shelf.near, l.clock, l.zone, today = l.queue, event = lessons, track = current.series?.let(l::track))
}

fun playerUi(l: Learning?, p: Playback.UiState, view: PlayerView, official: Boolean, under: UnderVideo?, speed: Float, subtitles: Boolean, event: HijriEvent? = null): PlayerUi {
    val ctx = p.context
    val item = ctx?.current ?: return PlayerUi()
    val id = item.videoId
    val known = l?.ui(id)
    val video = known ?: VideoUi(id, item.title, item.channelName, item.durationSec)
    val saved = l?.isSaved(id) == true
    val stage = stageOf(p, official, l?.online ?: true, saved)
    val download = l?.download(id)
    // Greyed only when it really does not play: offline, the lesson of the page may already be loaded.
    val base = PlayerUi(
        stage, video.copy(needsNetwork = false), p.buffering, gone = view.reason == BlockReason.Gone, official = Exit.Embed in view.exits,
        hasNext = ctx.index < ctx.items.lastIndex, hasPrevious = ctx.index > 0, speed = speed, subtitles = subtitles,
    )
    if (l == null) return base
    val ended = stage == Stage.ENDED
    val lessonCards = if (ended) l.person.cards.count { it.videoId == id } else 0
    val chained = l.choices.chained.planFirst
    return base.copy(
        scholarId = l.scholarId(id), book = l.bookOf(id)?.let { b -> l.bookTitle(b).ifBlank { null }?.let { BookUi(b.id, it, l.library.find(id)?.lesson) } },
        day = l.plannedDay(id)?.day, online = l.online, percent = ((download?.progress ?: 0f) * 100).toInt(),
        saved = when {
            saved -> Saved.YES
            download == null -> Saved.NO
            download.status == Download.Status.FAILED -> Saved.FAILED
            download.status == Download.Status.DONE -> Saved.NO // its file is gone
            else -> Saved.RUNNING
        },
        countdown = p.upNext?.let { up -> up.ctx.current?.let { n -> CountdownUi(l.ui(n.videoId) ?: VideoUi(n.videoId, n.title, n.channelName, n.durationSec), up.secondsLeft) } },
        cards = if (!ended || l.choices.wordsLater == l.today.toEpochDay()) 0 else if (lessonCards > 0) lessonCards else l.waitingCards, lessonCards = lessonCards > 0,
        below = if (under == null) BelowUi() else BelowUi(
            event, under.event.mapNotNull { l.ui(it.id) }, under.next?.let { l.ui(it.video.id) }, under.further.mapNotNull { l.ui(it.id) }, under.complement.mapNotNull { l.ui(it.id) },
            under.plan?.let { l.ui(it.video.id) }, chained && under.plan != null,
        ),
        today = l.today,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerModel(private val learner: Learner) : ViewModel() {
    private val current: Flow<String?> = Playback.state.map { it.context?.current?.videoId }.distinctUntilChanged()
    private val ended: Flow<String?> = Playback.state.map { s -> s.context?.current?.videoId?.takeIf { s.ended } }.distinctUntilChanged()

    private class Below(val id: String, val event: HijriEvent?, val under: UnderVideo?)
    private val under: Flow<Below?> = current.flatMapLatest { id ->
        // Again only when the lesson, the catalogue or the network changes.
        if (id == null) flowOf(null)
        else learner.now.distinctUntilChanged { a, b -> a?.shelf === b?.shelf && a?.online == b?.online }.map { l -> l?.let { Below(id, learner.openedEvent, below(it, id, learner.openedEvent)) } }
    }.flowOn(Dispatchers.Default)

    private val controls = combine(Playback.speed, AppGraph.settings.settings.map { it.subtitles }, AppGraph.player.official.shown.map { it != null }, ::Triple)

    val state: StateFlow<PlayerUi> = combine(learner.now, combine(Playback.state, AppGraph.player.state, ::Pair), under, controls) { l, (p, view), b, (speed, subtitles, official) ->
        playerUi(l, p, view, official, b?.under?.takeIf { _ -> b.id == p.context?.current?.videoId }, speed, subtitles, b?.event)
    }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUi(if (Playback.state.value.context == null) Stage.NOTHING else Stage.LOADING))

    /** Only the bar of the picture reads it. */
    val place: StateFlow<Place> = AppGraph.player.position.map { p -> if (p == null) Place() else Place(p.posMs, p.durMs.coerceAtLeast(0)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), Place())

    init { viewModelScope.launch { ended.collect { if (it != null) learner.finished() } } }

    fun retry() { Playback.state.value.context?.let { Playback.play(it, it.index) } }
    fun again() { Playback.player?.run { seekTo(0); play() } }
    fun official() = AppGraph.player.choose(Exit.Embed)
    fun wordsLater() = learner.change { it.copy(wordsLater = learner.today().toEpochDay()) }
}
