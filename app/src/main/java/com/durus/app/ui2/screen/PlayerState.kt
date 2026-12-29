package com.durus.app.ui2.screen

import com.durus.core.progress.PathState
import com.durus.core.progress.PathStep
import com.durus.core.progress.DayPath
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.delay
import com.durus.app.ui2.data.wholeLesson
import com.durus.core.catalog.ExtractId
import kotlinx.coroutines.flow.mapLatest
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.data.translated
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.Load
import com.durus.app.ui2.data.pathOpens
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Download
import com.durus.app.data.repo.SurahChain
import com.durus.app.ui2.data.RawTitle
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

/** What plays is one extract of a compilation: nothing to keep nor to plan, its neighbours instead. */
@Immutable
data class PieceUi(val id: ExtractId, val title: String, val index: Int, val items: List<QueueItem>, /** Its lesson, when it is allowed. */ val whole: QueueItem? = null)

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
    /** At the end, for who has no card yet: the way to make one. */
    val firstCard: Boolean = false,
    val below: BelowUi = BelowUi(),
    /** « Revenir au tirage ». */
    val fromDraw: Boolean = false, val today: LocalDate = LocalDate.now(),
    val piece: PieceUi? = null,
    /** A recitation that goes on: which surah this is, readable without the title. */
    val surah: Int? = null,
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

private fun eventLessons(l: Learning, id: String, event: HijriEvent?) = if (event != null && event == l.notice?.event) l.eventLessons(2, setOf(id)) else emptyList()

/** What is below, with only what the screen of the day knows: the whole catalogue of Explorer is not there (first start), or does not know this lesson. */
fun below(l: Learning, id: String, event: HijriEvent?): UnderVideo? {
    val current = l.library.find(id) ?: return null
    return underVideo(current, l.library, l.taste, l.shelf.near, l.clock, l.zone, today = l.queue, event = eventLessons(l, id, event), track = current.series?.let(l::track))
}

/** A lesson that neither the day nor Explorer knows: a link opened from outside, a list of the old interface. The words of an extract are already ours. */
private fun stranger(item: QueueItem, l: Learning?) = VideoUi(item.videoId, item.title, item.channelName, item.durationSec, names = RawTitle(item.title).takeIf { ExtractId.of(item.videoId) == null }).let { if (l == null) it else it.translated(l.titles) }

fun playerUi(l: Learning?, p: Playback.UiState, view: PlayerView, official: Boolean, under: UnderVideo?, speed: Float, subtitles: Boolean, event: HijriEvent? = null, cards: Map<String, VideoUi> = emptyMap(), whole: QueueItem? = null): PlayerUi {
    val ctx = p.context
    val item = ctx?.current ?: return PlayerUi()
    val id = item.videoId
    val piece = ExtractId.of(id)
    val known = l?.ui(id)
    val video = known ?: (cards[id] ?: stranger(item, l)).let { l?.now(it) ?: it }
    val saved = l?.isSaved(id) == true
    val stage = stageOf(p, official, l?.online ?: true, saved)
    val download = l?.download(id)
    // Greyed only when it really does not play: offline, the lesson of the page may already be loaded.
    val base = PlayerUi(
        stage, video.copy(needsNetwork = false), p.buffering, gone = view.reason == BlockReason.Gone, official = Exit.Embed in view.exits && piece == null,
        hasNext = ctx.index < ctx.items.lastIndex && pathOpens(ctx, ctx.index + 1, l?.person?.progress.orEmpty()), hasPrevious = ctx.index > 0, speed = speed, subtitles = subtitles,
        piece = piece?.let { PieceUi(it, ctx.title, ctx.index, ctx.items, whole) },
        surah = SurahChain.read(ctx.key)?.first,
    )
    if (l == null) return base
    if (piece != null) return base.copy(stage = stageOf(p, official, l.online, l.isSaved(piece.video)), scholarId = whole?.let { l.scholarId(it.videoId) }, online = l.online, today = l.today)
    val ended = stage == Stage.ENDED
    // After a recitation, no card is offered: the Qur'an is not made into words here.
    val asksCards = ended && SurahChain.read(ctx.key) == null && l.choices.wordsLater != l.today.toEpochDay()
    val lessonCards = if (ended) l.person.cards.count { it.videoId == id } else 0
    val chained = l.choices.chained.planFirst
    fun line(id: String) = cards[id]?.let(l::now) ?: l.ui(id)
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
        countdown = p.upNext?.let { up -> up.ctx.current?.let { n -> CountdownUi(l.ui(n.videoId) ?: stranger(n, l), up.secondsLeft) } },
        // The cards of the day done: those that wait are not pushed any more.
        firstCard = asksCards && l.person.cards.isEmpty(),
        cards = if (!asksCards) 0 else if (lessonCards > 0) lessonCards
            else if (DayPath.of(l.today, l.entries, l.waitingCards).dots.any { it.step == PathStep.WORDS && it.state == PathState.DONE }) 0 else l.waitingCards, lessonCards = lessonCards > 0,
        below = if (under == null) BelowUi() else BelowUi(
            event, under.event.mapNotNull { line(it.id) }, under.next?.let { line(it.video.id) }, under.further.mapNotNull { line(it.id) }, under.complement.mapNotNull { line(it.id) },
            under.plan?.let { line(it.video.id) }, chained && under.plan != null,
        ),
        fromDraw = l.choices.draw != null,
        today = l.today,
    )
}

/** What goes under one lesson. [cards]: its lines, and the lesson itself. */
class Below(val id: String, val event: HijriEvent?, val under: UnderVideo, val cards: Map<String, VideoUi> = emptyMap())

/**
 * Worked out once per lesson: the lines never move under the finger. The same ones as in Explorer; what the day knows if Explorer has
 * nothing after [patience].
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun belowFlow(learner: Learner, study: Study, id: String, patience: Long = 4_000): Flow<Below?> {
    val event = learner.openedEvent
    val late = flow { emit(false); delay(patience); emit(true) }
    return combine(learner.now.filterNotNull().distinctUntilChanged { a, b -> a.shelf === b.shelf }, study.world, late, ::Triple).map { (l, load, late) ->
        val w = (load as? Load.Ready)?.world?.takeIf { !it.shelf.isEmpty() }
        val under = w?.let { study.after(it, id, l.queue, eventLessons(l, id, event)) }
        if (w != null && under != null) {
            val me = w.library.find(id) ?: w.lessons.byId(listOf(id)).firstOrNull()
            Below(id, event, under, study.cards(w, listOfNotNull(me) + under.all, l.online, l.language).associateBy { it.id })
        } else if (load != Load.Waiting || late) below(l, id, event)?.let { Below(id, event, it) } else null
    }.filterNotNull().take(1).flatMapLatest { b -> study.titles.book.map { t -> Below(b.id, b.event, b.under, b.cards.mapValues { it.value.translated(t) }) } }
}

private class Whole(val id: String, val lesson: QueueItem?)

class PlayerControls(val speed: Float = 1f, val subtitles: Boolean = false, val official: Boolean = false)

/** The page of the player: what plays, crossed with the person. */
@OptIn(ExperimentalCoroutinesApi::class)
fun playerFlow(
    learner: Learner, study: Study, playback: Flow<Pair<Playback.UiState, PlayerView>>, controls: Flow<PlayerControls>, recitation: (QueueItem) -> Boolean = { false },
): Flow<PlayerUi> {
    val under = playback.map { (p, _) -> p.context?.current?.videoId }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null || ExtractId.of(id) != null) flowOf(null) else belowFlow(learner, study, id).onStart { emit(null) } }
    // Asked again when the catalogue changes: an extract may outlive its place in the white list, its button does not.
    val whole = playback.map { (p, _) -> p.context?.current }.distinctUntilChanged()
        .mapLatest { item -> item?.let { i -> ExtractId.of(i.videoId)?.let { id -> Whole(i.videoId, study.wholeLesson(id.video, study.compilations.get(id.compilation)?.segments?.getOrNull(id.index)?.channel, i.title)) } } }.onStart { emit(null) }
    return combine(learner.now, playback, combine(under, whole, ::Pair), controls) { l, (p, view), (b, w), c ->
        val here = b?.takeIf { it.id == p.context?.current?.videoId }
        playerUi(l, p, view, c.official, here?.under, c.speed, c.subtitles, here?.event, here?.cards.orEmpty(), w?.takeIf { it.id == p.context?.current?.videoId }?.lesson)
            // A recitation opened from elsewhere than its page (the thread, the phone) has no cards either.
            .let { ui -> if (ui.stage == Stage.ENDED && p.context?.current?.let(recitation) == true) ui.copy(cards = 0, firstCard = false) else ui }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)
}

class PlayerModel(private val learner: Learner, private val study: Study) : ViewModel() {
    private val ended: Flow<String?> = Playback.state.map { s -> s.context?.current?.videoId?.takeIf { s.ended && ExtractId.of(it) == null } }.distinctUntilChanged()

    val state: StateFlow<PlayerUi> = playerFlow(
        learner, study, combine(Playback.state, AppGraph.player.state, ::Pair),
        combine(Playback.speed, AppGraph.settings.settings.map { it.subtitles }, AppGraph.player.official.shown.map { it != null }, ::PlayerControls),
        recitation = { AppGraph.catalog.isRecitation(com.durus.app.data.model.Video(it.videoId, it.title, it.channelId, it.channelName, 0, it.durationSec)) },
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUi(if (Playback.state.value.context == null) Stage.NOTHING else Stage.LOADING))

    /** Only the bar of the picture reads it. */
    val place: StateFlow<Place> = AppGraph.player.position.map { p -> if (p == null) Place() else Place(p.posMs, p.durMs.coerceAtLeast(0)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), Place())

    init { viewModelScope.launch { ended.collect { if (it != null) learner.finished() } } }

    fun retry() { Playback.state.value.context?.let { Playback.play(it, it.index) } }
    fun again() { Playback.player?.run { seekTo(0); play() } }
    fun official() = AppGraph.player.choose(Exit.Embed)
}
