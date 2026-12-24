package com.durus.app.ui2.data

import java.util.concurrent.ConcurrentHashMap
import com.durus.core.util.Outcome
import com.durus.app.data.userdb.schema.JournalRow
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.app.data.userdb.schema.VideoRefRow
import com.durus.core.progress.JournalType
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.core.BackgroundErrors
import com.durus.app.core.orReport
import com.durus.app.data.PublishedCatalogue
import com.durus.app.data.UserData
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.CatalogStore
import com.durus.app.data.catalogdb.VideoRow
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.changePlanItems
import com.durus.core.hijri.EventAnswer
import com.durus.core.hijri.EventWords
import com.durus.core.hijri.HijriCalendar
import com.durus.core.hijri.HijriEvent
import com.durus.core.hijri.HijriEvents
import com.durus.core.plan.PlanItem
import com.durus.core.plan.Planner
import com.durus.core.progress.dayOf
import com.durus.core.rec.OpenedFrom
import com.durus.core.util.Clock
import com.durus.core.util.outcome
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The things outside: the player, the downloads. False ones in the tests. */
interface Outside {
    fun play(list: QueueContext)
    /** At this moment of the lesson, wherever it was left. */
    fun playAt(list: QueueContext, atMs: Long) = play(list)
    fun download(item: QueueItem)
    /** Stops a download, or takes its files out of the phone. */
    fun erase(id: String) = Unit
    /** Looks for the catalogue now: the phone has none yet. */
    suspend fun fetchCatalogue()
}

/**
 * The one door between these screens and the data. [now] is what they draw; the functions are what a finger can do. Everything is read
 * and written off the main thread, and every failure is reported, never thrown at a screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Learner(
    private val scope: CoroutineScope,
    private val userData: Flow<UserDb?>,
    private val catalogue: Flow<CatalogDb?>,
    private val find: suspend (String) -> List<VideoRow>,
    val store: ChoiceStore,
    downloads: Flow<List<Download>>,
    online: Flow<Boolean>,
    private val outside: Outside,
    private val clock: Clock = Clock.System,
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val onError: (Throwable) -> Unit = { BackgroundErrors.note("ui2_read", it) },
    /** [LibraryRepository.changePlan] in the app; null: straight in `user.db`. */
    private val plan: (suspend (at: Long, picture: VideoRefRow?, how: (List<PlanItem>) -> List<PlanItem>) -> Outcome<Unit>)? = null,
    titles: Titles? = null,
) {
    val language = MutableStateFlow("fr")
    /** The same as in Explorer; a test without them: the language of the screens. */
    private val titles = titles ?: Titles(language)
    /** « Mes téléchargements » was touched in the player: Mon fil opens on them, once. */
    val showDownloads = MutableStateFlow(false)
    /** First opening of the day, until the card of the event is answered. */
    private val _firstOpening = MutableStateFlow(false)
    val firstOpening: StateFlow<Boolean> = _firstOpening
    /** How the lesson of the player was opened, and the event it came from. */
    @Volatile var openedFrom: OpenedFrom = OpenedFrom.ELSEWHERE
        private set
    @Volatile var openedEvent: HijriEvent? = null
        private set

    fun today(): LocalDate = dayOf(clock.now(), zone())
    private val days: Flow<LocalDate> = flow { while (true) { emit(today()); delay(DAY_CHECK_MS) } }.distinctUntilChanged()

    private val person: Flow<Person> = userData.flatMapLatest { db ->
        if (db == null) flowOf(Person()) else {
            val u = db.user()
            combine(
                combine(u.progress().distinctUntilChanged(::samePlaces), u.journal().distinctUntilChanged(::sameJournal), u.plan()) { a, b, c -> Triple(a, b, c) },
                combine(u.allVideoRefs(), u.saved(), ::Pair), combine(u.cards(), u.reviews(), ::Pair),
            ) { (progress, journal, plan), (refs, saved), (cards, reviews) -> Person(progress, journal, plan, refs, saved, cards, reviews) }
        }
    }.conflate()

    private data class Needs(val subjects: Set<String>, val books: Set<String>, val ids: Set<String>, val event: HijriEvent?)

    private val shelf: Flow<Shelf> = combine(person, store.choices, days) { p, c, day ->
        val touched = p.refs.mapTo(HashSet()) { it.videoId } + p.plan.map { it.videoId } + p.progress.map { it.videoId }
        Needs(
            c.subjects, p.refs.mapNotNullTo(HashSet()) { it.bookId } + p.saved.mapNotNull { it.followedBook()?.second }, touched,
            HijriEvents(HijriCalendar(c.hijri)).notice(day)?.event,
        )
    }.distinctUntilChanged().let { needs ->
        val version = catalogue.flatMapLatest { db -> db?.catalog()?.version()?.map { db to it } ?: flowOf(null to null) }
        combine(version, needs, ::Pair).mapLatest { (v, n) -> v.first?.takeIf { v.second != null }?.let { read(it, n) } ?: Shelf() }
    }

    private suspend fun read(db: CatalogDb, n: Needs): Shelf {
        val dao = db.catalog()
        val videos = LinkedHashMap<String, VideoRow>()
        fun put(rows: List<VideoRow>) = rows.forEach { videos.putIfAbsent(it.id, it) }
        val welcome = dao.meta(CatalogStore.WELCOME)?.ifBlank { null }
        put(dao.latest(LATEST).first())
        n.subjects.forEach { put(dao.ofSubject(it, PER_SUBJECT)) }
        (n.ids + listOfNotNull(welcome)).chunked(500).forEach { put(dao.videos(it)) }
        // The books of what was touched, also when the picture kept in the phone did not name them.
        (n.books + n.ids.mapNotNull { videos[it]?.bookId }).forEach { put(dao.lessonsOf(it)) }
        val event = n.event?.let { e -> EventWords.phrases(e).flatMap { find(it) }.filter { !it.extra }.distinctBy { it.id } }.orEmpty()
        put(event)
        return Shelf(
            true, videos.values.toList(), dao.channels().first(), dao.scholars().first(), dao.subjects().first(), dao.books().first(), welcome, event.map { it.id },
        )
    }

    private val tries = MutableStateFlow(0)
    private val _broken = MutableStateFlow(false)
    /** The phone could not read its own data: « Réessayer » calls [retry]. */
    val broken: StateFlow<Boolean> = _broken
    fun retry() { _broken.value = false; tries.value++ }

    private val live: Flow<Learning> = combine(
        combine(person, shelf, ::Pair), combine(store.choices, store.newPerDay, ::Pair), downloads, combine(online, language, ::Pair), days,
    ) { (p, s), (c, words), d, (net, lang), day -> Learning(p, s, c, d, net, lang, day, clock, zone(), words).also { it.queue; it.path } }

    /** Null while the phone reads. */
    val now: StateFlow<Learning?> = tries
        .flatMapLatest { live.catch { e -> onError(e); _broken.value = true } }
        .combine(this.titles.book) { l, titles -> l.named(titles) }
        .conflate().flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.WhileSubscribed(KEEP_MS), null)

    // ---- the day ----

    /** Each time Aujourd'hui comes on the screen. Twice the same day changes nothing. */
    suspend fun openDay() {
        val day = today()
        var first = false
        store.change { c -> first = c.visit != day.toEpochDay(); if (first) c.copy(visit = day.toEpochDay()) else c }
        if (!first) return
        _firstOpening.value = true
        changePlan(null) { Planner.rollOver(it, day) }
    }

    fun answerEvent(event: HijriEvent, watched: Boolean) {
        change { it.answered(EventAnswer(event, today().toEpochDay(), watched)) }
        _firstOpening.value = false
    }

    fun act(where: String, work: suspend () -> Unit) { scope.launch { outcome(where) { work() }.orReport() } }
    fun change(how: (Choices) -> Choices) { scope.launch { outcome("choices") { store.change(how) }.orReport() } }

    // ---- the plan ----

    fun keep(id: String) = edit(id) { Planner.keep(it, id, clock.now()) }
    fun schedule(id: String, day: LocalDate) = edit(id) { Planner.schedule(it, id, day, today(), clock.now()) }
    fun later(id: String) = edit(id) { Planner.later(Planner.keep(it, id, clock.now()), id) }
    fun remove(id: String) = edit(null) { Planner.remove(it, id) }

    /** One gesture after the other, in the order of the finger: « Retirer » then « Garder » must not be written the other way round. */
    private val gestures = Mutex()
    private val taken = ConcurrentHashMap<String, LocalDate>()

    /**
     * « Garder » of Explorer and its pages: the same line as [keep] and [remove], for a lesson that this shelf may not hold yet.
     * Put back at once (« Annuler »), it finds its day again.
     */
    suspend fun keep(video: QueueItem, on: Boolean) {
        val id = video.videoId
        if (!on) gestures.withLock { changePlan(null) { p -> p.firstOrNull { it.todo && it.videoId == id }?.day.let { d -> if (d == null) taken.remove(id) else taken[id] = d }; Planner.remove(p, id) } }
        else gestures.withLock {
            // Asked inside: the line may still be on its way out of the plan.
            changePlan(id, video) { p -> val day = taken.remove(id)?.takeIf { it >= today() }; if (day == null) Planner.keep(p, id, clock.now()) else Planner.schedule(p, id, day, today(), clock.now()) }
        }
    }

    private fun edit(id: String?, how: (List<PlanItem>) -> List<PlanItem>) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { gestures.withLock { withContext(Dispatchers.IO) { changePlan(id, null, how) } } }
    }

    private suspend fun changePlan(id: String?, video: QueueItem? = null, how: (List<PlanItem>) -> List<PlanItem>) {
        val at = clock.now()
        val picture = id?.let { knows(it)?.ref(it, at) } ?: video?.let { VideoRefRow(it.videoId, it.title, channelId = it.channelId.ifBlank { null }, channelName = it.channelName.ifBlank { null }, durationS = it.durationSec.toInt().takeIf { s -> s > 0 }, snapAt = at) }
        if (plan != null) { plan.invoke(at, picture, how).orReport(); return }
        val db = userData.first() ?: return
        outcome("plan") {
            picture?.let { db.user().snap(listOf(it)) }
            db.user().changePlanItems(at, how)
        }.orReport()
    }

    /** What is known of this lesson: from what these screens hold, else from the whole catalogue (a lesson found in Explorer). */
    private suspend fun knows(id: String): Learning? {
        now.value?.let { l -> if (l.item(id) != null) return l }
        val around = outcome("lesson") {
            catalogue.first()?.catalog()?.let { dao ->
                dao.videos(listOf(id)).firstOrNull()?.let { v ->
                    val rows = (listOf(v) + v.bookId?.let { dao.lessonsOf(it) }.orEmpty()).distinctBy { it.id }
                    Learning(Person(), Shelf(true, rows, dao.channels().first(), dao.scholars().first(), emptyList(), dao.books().first()), Choices(), emptyList(), true, language.value, today(), clock, zone(), titles = titles.now)
                }
            }
        }
        return when (around) { is Outcome.Ok -> around.value; is Outcome.Fail -> { BackgroundErrors.note(around.cause); null } }
    }

    // ---- the lesson ----

    /** [otherwise]: when the catalogue does not know this lesson. */
    fun play(id: String, from: OpenedFrom, event: HijriEvent? = null, draw: DrawPlace? = null, otherwise: QueueContext? = null) {
        now.value?.list(id)?.let { open(it, from, event, draw); return }
        scope.launch(Dispatchers.IO) { (knows(id)?.list(id) ?: otherwise)?.let { open(it, from, event, draw) } }
    }

    /** Every lesson of this interface starts here. [draw]: touched in the draw; a recommendation keeps the one of the lesson before. */
    fun open(list: QueueContext, from: OpenedFrom, event: HijriEvent? = null, draw: DrawPlace? = null, atMs: Long? = null) {
        openedFrom = from
        openedEvent = event
        if (draw != null || from != OpenedFrom.RECOMMENDED && from != OpenedFrom.BOOK_NEXT) change { if (it.draw == draw) it else it.copy(draw = draw) }
        if (atMs == null) outside.play(list) else outside.playAt(list, atMs)
    }

    /** The lesson of the player was heard to its end. */
    fun finished() {
        val from = openedFrom
        change { it.copy(chain = it.chained.finished(from).length) }
        // In a book, the next one starts by itself: it is still the book.
        if (from != OpenedFrom.BOOK_NEXT) openedFrom = OpenedFrom.BOOK_NEXT
    }

    fun fetchCatalogue() { scope.launch { outcome("catalogue") { outside.fetchCatalogue() }.orReport() } }
    fun download(id: String) { now.value?.item(id)?.let(outside::download) }
    fun erase(id: String) = outside.erase(id)

    companion object {
        /** Start of the key of a list that is a book: the only one with a countdown. */
        const val BOOK = "book:"
        fun bookKey(channel: String, book: String) = "$BOOK$channel:$book"
        private const val LATEST = 1_500
        private const val PER_SUBJECT = 300
        private const val KEEP_MS = 5_000L
        private const val DAY_CHECK_MS = 60_000L

        fun real(scope: CoroutineScope, user: Flow<UserData?>, published: Flow<PublishedCatalogue?>, store: ChoiceStore, downloads: Flow<List<Download>>, online: Flow<Boolean>, outside: Outside, library: LibraryRepository) = Learner(
            scope, user.map { it?.db }, published.map { it?.db }, { published.first()?.store?.search(it).orEmpty() }, store, downloads, online, outside, plan = library::changePlan, titles = AppTitles.titles,
        )
    }
}

/*
 * While a lesson plays, its place and its listening time are written every ten seconds. These screens count in minutes: everything is
 * made again (thousands of lines on a used phone) when a minute has passed, or when something else changed.
 */
private const val MINUTE_MS = 60_000L

internal fun samePlaces(a: List<ProgressRow>, b: List<ProgressRow>): Boolean = a.size == b.size && a.indices.all { i ->
    val x = a[i]; val y = b[i]
    x === y || x.videoId == y.videoId && x.done == y.done && x.positionMs / MINUTE_MS == y.positionMs / MINUTE_MS && x.durationMs == y.durationMs && x.startedAt == y.startedAt
}

internal fun sameJournal(a: List<JournalRow>, b: List<JournalRow>): Boolean = a.size == b.size && a.indices.all { i ->
    val x = a[i]; val y = b[i]
    x === y || x.ref == y.ref && x.type == y.type && x.day == y.day && if (x.type == JournalType.LISTEN.code) x.seconds / 60 == y.seconds / 60 else x.seconds == y.seconds && x.at == y.at
}
