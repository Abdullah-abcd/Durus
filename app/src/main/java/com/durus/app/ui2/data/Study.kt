package com.durus.app.ui2.data

import com.durus.core.rec.OpenedFrom
import com.durus.core.rec.TodayQueue
import androidx.compose.runtime.staticCompositionLocalOf
import com.durus.app.data.Compilations
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.app.ui2.component.VideoUi
import com.durus.core.discover.Discover
import com.durus.core.discover.Draw
import com.durus.core.progress.dayOf
import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Taste
import com.durus.core.rec.Interest
import com.durus.core.rec.UnderVideo
import com.durus.core.rec.underVideo
import com.durus.core.catalog.Compilation
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The catalogue crossed with the person, at one moment. */
class Crossed(val lessons: LessonSource, val shelf: Catalogue, val person: Habits, val marks: Marks, val library: Library, val taste: Taste, val today: LocalDate)

sealed interface Load {
    data object Waiting : Load
    data object Failed : Load
    class Ready(val world: Crossed) : Load
}

/** What the buttons do, outside the screens. */
interface Hands {
    /** « Garder »: kept without a day. */
    suspend fun keep(video: QueueItem, on: Boolean)
    /** « Prévoir », for a lesson that no shelf may hold. */
    suspend fun schedule(video: QueueItem, day: java.time.LocalDate) = keep(video, true)
    /** « ✕ », for the other screens. */
    suspend fun hide(videoId: String, on: Boolean)
    suspend fun follow(row: SavedRow, on: Boolean)
    /** A lesson, where it was left, with its book when it has one; or a list. [draw]: touched in the draw, or in what follows one of its lessons. */
    suspend fun play(list: QueueContext, index: Int, from: OpenedFrom, draw: DrawPlace? = null)
    /** A lesson never begun starts at this moment; one that was left goes on where it was. */
    suspend fun playFrom(lesson: QueueItem, atMs: Long) = play(QueueContext.single(lesson), 0, OpenedFrom.ELSEWHERE)
    /** « Rester » on an extract: the lesson goes on from the moment heard, even if it was begun elsewhere. */
    suspend fun stay(lesson: QueueItem, atMs: Long) = playFrom(lesson, atMs)
    /** Asks for what is missing. [asked]: by a touch, so at once; else only when it is old. */
    suspend fun refresh(asked: Boolean) {}

    object None : Hands {
        override suspend fun keep(video: QueueItem, on: Boolean) = Unit
        override suspend fun hide(videoId: String, on: Boolean) = Unit
        override suspend fun follow(row: SavedRow, on: Boolean) = Unit
        override suspend fun play(list: QueueContext, index: Int, from: OpenedFrom, draw: DrawPlace?) = Unit
    }
}

/**
 * Behind Explorer and the pages that open from it. One for the whole app: the catalogue in memory is shared, and forgotten by
 * nobody while a page needs it. Everything heavy is done off the main thread.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Study(
    private val scope: CoroutineScope,
    /** Null while nobody knows yet which catalogue there is. */
    source: Flow<LessonSource?>,
    person: Flow<Habits>,
    private val marks: MarksStore?,
    val titles: Titles = Titles(),
    val hands: Hands = Hands.None,
    val proofs: ScholarProofs = NoProofs,
    val clock: Clock = Clock.System,
    val zone: () -> ZoneId = ZoneId::systemDefault,
    private val language: () -> String = { java.util.Locale.getDefault().language },
    private val work: CoroutineDispatcher = Dispatchers.Default,
    private val onError: (Failure) -> Unit = {},
    val compilations: Compilations = Compilations.None,
    /** What the player holds: the id of a lesson, or the name of an extract. */
    val playing: Flow<String?> = flowOf(null),
    /** [Shares.places] */
    eases: Flow<Map<String, Int>> = flowOf(emptyMap()),
) {
    private var kept: Pair<Any, Catalogue>? = null

    private val shelves: Flow<Pair<LessonSource, Catalogue>?> = source.transformLatest { s ->
        if (s == null) { emit(null); return@transformLatest }
        val here = kept?.takeIf { it.first == s.stamp }?.second ?: s.shelf().let { c -> compilations.all().let { if (it.isEmpty()) c else c.with(it.map(Compilation::info)) } }.also { kept = s.stamp to it }
        emit(s to here)
    }

    private val retry = MutableStateFlow(0)

    /** Alive a little after the last screen: a tab left and taken again shows at once what it showed. */
    val world: StateFlow<Load> = retry.transformLatest {
        val all = outcome("explore") {
            // Draws and visits do not change the library: only the « ✕ » do.
            combine(shelves, person, marks?.marks?.distinctUntilChanged { a, b -> a.dismissed == b.dismissed } ?: emptyFlow(), eases.distinctUntilChanged()) { shelf, p, m, e -> if (shelf == null) null else suspend { world(shelf.first, shelf.second, p, m, e) } }
                .collect { make -> emit(if (make == null) Load.Waiting else Load.Ready(make())) }
        }
        if (all is Outcome.Fail) { onError(all.cause); emit(Load.Failed) }
    }.flowOn(work).stateIn(scope, SharingStarted.WhileSubscribed(60_000), Load.Waiting)

    fun retry() { retry.value++; scope.launch { report("explore_refresh") { hands.refresh(true) } } }
    fun refresh() = act("explore_refresh") { hands.refresh(false) }

    private suspend fun world(lessons: LessonSource, shelf: Catalogue, person: Habits, marks: Marks, eases: Map<String, Int>): Crossed {
        // What the person touched, and what a draw showed, may be outside the pool.
        val here = shelf.pool.mapTo(HashSet()) { it.id }
        val touched = (person.watched.map { it.videoId } + person.kept.keys + person.journal.map { it.ref } + marks.draws.flatMap { d -> d.videos.map { it.id } } + marks.dismissed.map { it.id }).filter { it !in here }
        val videos = if (touched.isEmpty()) shelf.pool else shelf.pool + lessons.byId(touched)
        val library = marks.library(videos, person)
        val today = dayOf(clock.now(), zone())
        val followed = person.saved.values.mapNotNullTo(HashSet()) { s -> when (s.kind) { "scholar" -> s.ref; "channel" -> shelf.channels[s.ref]?.scholar; else -> null } }
        val liked = Interest.liked(Interest.bySubject(person.journal, today) { library.find(it)?.subjects.orEmpty() })
        return Crossed(lessons, shelf, person, marks, library, Taste(followed, liked, language(), easePlaces = eases), today)
    }

    // ---- the search ----

    @Volatile private var finder: Pair<Catalogue, PhraseFinder>? = null

    /** The answers to a sentence, inside the phone alone. [easy]: [Shares.easy], for « Facile pour moi ». */
    suspend fun answer(w: Crossed, text: String, filter: Query = Query(), easy: ((String) -> Boolean)? = null): Answered = withContext(work) {
        val f = finder?.takeIf { it.first === w.shelf }?.second ?: PhraseFinder(w.lessons, w.shelf, clock, zone, work).also { finder = w.shelf to it }
        f.search(w, text, filter, easy)
    }

    // ---- the draw ----

    private suspend fun discover(w: Crossed, now: Marks) = Discover(w.library, w.taste, w.shelf.subjectIds, w.shelf.near, w.person.journal, now.gestures(w.person), now.seed, clock, zone())

    /** The draw on screen, or a [new] one. Kept at once: leaving and coming back shows the same. [offline]: only what is in the phone. */
    suspend fun draw(w: Crossed, subject: String?, offline: Boolean, new: Boolean = false): Draw = withContext(work) {
        val store = marks ?: return@withContext Draw(1, subject, emptyList(), false, null)
        val now = store.load()
        val d = discover(w, now)
        val only: ((RankedVideo) -> Boolean)? = if (offline) { v -> v.id in w.person.downloaded } else null
        val draw = if (new) d.next(now.draws, subject, only) else d.current(now.draws, subject, only)
        draw.toSave?.let { store.addDraw(it, d::prune) }
        draw
    }

    /** « À partir de cette leçon »: the next, two further, two that complete. Null: the catalogue does not know this lesson. */
    suspend fun after(w: Crossed, videoId: String, today: TodayQueue = TodayQueue(emptyList()), event: List<RankedVideo> = emptyList()): UnderVideo? = withContext(work) {
        val found = w.library.find(videoId)?.takeIf { it.channel.isNotEmpty() } ?: w.lessons.byId(listOf(videoId)).firstOrNull() ?: return@withContext null
        // The pool only has some lessons of a book: its next lesson is looked for in the whole book.
        val lessons = found.book?.let { w.lessons.lessonsOf(it) }.orEmpty()
        val v = lessons.firstOrNull { it.id == videoId } ?: found
        val track = v.series?.let { key -> w.marks.library(lessons, w.person).track(key) ?: w.library.track(key) }
        underVideo(v, w.library, w.taste, w.shelf.near, clock, zone(), today = today, event = event, track = track)
    }

    val marksNow: Flow<Marks> get() = marks?.marks ?: emptyFlow()
    fun visit(visit: com.durus.core.discover.SubjectVisit) { act("explore_visit") { marks?.visit(visit) } }

    // ---- gestures ----

    fun act(where: String, block: suspend () -> Unit) { scope.launch { report(where, block) } }
    private suspend fun report(where: String, block: suspend () -> Unit) { outcome(where) { block() }.let { if (it is Outcome.Fail) onError(it.cause) } }

    private val plan = InOrder(scope, work)
    /** [act] for the plan, one after the other in the order of the finger: « Garder » and « Annuler » may come faster than a title is read. */
    fun inOrder(where: String, block: suspend () -> Unit) = plan.add { report(where, block) }

    fun keep(video: VideoUi, on: Boolean) = inOrder("keep") { item(video.id)?.let { hands.keep(it, on) } }

    fun dismiss(id: String, on: Boolean) = act("dismiss") {
        val store = marks ?: return@act
        if (on) store.dismiss(Dismissed(id, (world.value as? Load.Ready)?.world?.library?.find(id)?.group, dayOf(clock.now(), zone()).toEpochDay())) else store.undismiss(id)
        hands.hide(id, on)
    }

    fun follow(kind: String, ref: String, on: Boolean, title: String? = null, image: String? = null, url: String? = null, hasBook: Boolean = false) =
        act("follow") { hands.follow(SavedRow(SavedRow.keyOf(kind, ref), kind, ref, clock.now(), hasBook, title, null, image, url), on) }

    private suspend fun item(id: String): QueueItem? = items(listOf(id)).firstOrNull()

    private suspend fun items(ids: List<String>): List<QueueItem> {
        val w = (world.value as? Load.Ready)?.world ?: return emptyList()
        val titles = w.lessons.titles(ids)
        return ids.mapNotNull { titles[it] }.map { t ->
            QueueItem(t.id, t.title, w.shelf.channels[t.channel]?.name.orEmpty(), (t.durationSec ?: 0).toLong(), t.channel, (t.publishedSec ?: 0) * 1000)
        }
    }

    fun play(id: String, from: OpenedFrom = OpenedFrom.ELSEWHERE, draw: DrawPlace? = null) = act("play") { item(id)?.let { hands.play(QueueContext.single(it), 0, from, draw) } }

    /** « Revenir au tirage » was touched: Explorer goes to that card, once. */
    val backToDraw = MutableStateFlow<DrawPlace?>(null)

    /** A book, or a channel, from [id]. */
    fun playList(key: String, title: String, ids: List<String>, id: String) = act("play") {
        val items = items(ids)
        val at = items.indexOfFirst { it.videoId == id }
        if (at >= 0) hands.play(QueueContext(key, title, items), at, if (key.startsWith(Learner.BOOK)) OpenedFrom.PLAN else OpenedFrom.ELSEWHERE)
    }

    // ---- from a lesson to its card ----

    /** In the order given; a lesson whose titles are gone is left out. Titles are asked for in the person's language. */
    suspend fun cards(w: Crossed, videos: List<RankedVideo>, online: Boolean, language: String): List<VideoUi> = withContext(work) {
        val found = w.lessons.titles(videos.map { it.id })
        val book = titles.now
        videos.mapNotNull { v ->
            val t = found[v.id] ?: return@mapNotNull null
            val names = RawTitle(t.title, t.french)
            val shown = book.of(names)
            val scholar = v.scholar?.let { w.shelf.scholars[it] }
            VideoUi(
                v.id, shown.title, w.shelf.scholarName(v, language), (v.length ?: 0).toLong(),
                titleAr = shown.arabic, names = names, scholarAr = scholar?.ar,
                scholarSeen = v.visual == com.durus.core.rank.Visual.SCHOLAR, progress = w.person.part[v.id] ?: 0f, done = w.library.isDone(v),
                needsNetwork = !online && v.id !in w.person.downloaded, kept = w.person.isSaved(v.id),
            )
        }
    }

    companion object {
        /** Without data: tests of the navigation, previews. The screens then wait. */
        val Nothing: Study by lazy { Study(com.durus.app.core.BackgroundErrors.scope(Dispatchers.Default), flowOf(null), flowOf(Habits()), null) }

        fun isArabic(text: String) = text.any { it in '\u0600'..'\u06FF' }
    }
}

/** The title of now: a translation may have arrived since the card was made. */
fun VideoUi.translated(titles: TitleBook): VideoUi = names?.let(titles::of)?.let { copy(title = it.title, titleAr = it.arabic) } ?: this

val LocalStudy = staticCompositionLocalOf { Study.Nothing }
