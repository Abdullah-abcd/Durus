package com.durus.app.ui2.data

import com.durus.app.data.model.QueueContext
import com.durus.core.cards.SessionRules
import com.durus.app.data.catalogdb.BookRow
import com.durus.app.data.catalogdb.ChannelRow
import com.durus.app.data.catalogdb.ScholarRow
import com.durus.app.data.catalogdb.SubjectRow
import com.durus.app.data.catalogdb.VideoRow
import com.durus.app.data.catalogdb.strings
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueItem
import com.durus.app.data.userdb.schema.CardRow
import com.durus.app.data.userdb.schema.JournalRow
import com.durus.app.data.userdb.schema.PlanRow
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.app.data.userdb.schema.ReviewLogRow
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.app.data.userdb.schema.VideoRefRow
import com.durus.app.data.userdb.toCard
import com.durus.app.data.userdb.toEntry
import com.durus.app.data.userdb.toItem
import com.durus.app.data.userdb.toWatched
import com.durus.app.ui2.component.VideoUi
import com.durus.core.cards.CardState
import com.durus.core.cards.Evening
import com.durus.core.cards.Fsrs6
import com.durus.core.hijri.EventLessons
import com.durus.core.hijri.EventNotice
import com.durus.core.hijri.HijriCalendar
import com.durus.core.hijri.HijriEvents
import com.durus.core.hijri.Titled
import com.durus.core.plan.PlanItem
import com.durus.core.progress.DayPath
import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.progress.Progress
import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.SeriesKey
import com.durus.core.rank.SeriesTrack
import com.durus.core.rank.Taste
import com.durus.core.rank.VideoRef
import com.durus.core.rank.Visual
import com.durus.core.rec.Interest
import com.durus.core.rec.TodayQueue
import com.durus.core.rec.todayQueue
import com.durus.core.util.Clock
import java.time.LocalDate
import java.time.ZoneId

/** The saved line « Suivre ce livre »: its channel (null: written without one) and its book. Null: another line, « J'ai le livre » included. */
fun SavedRow.followedBook(): Pair<String?, String>? = if (kind != "book" || hasBook) null else ref.substringBeforeLast(':', "").ifEmpty { null } to ref.substringAfterLast(':')

/** What the person did, as `user.db` holds it now. */
class Person(
    val progress: List<ProgressRow> = emptyList(), val journal: List<JournalRow> = emptyList(), val plan: List<PlanRow> = emptyList(),
    val refs: List<VideoRefRow> = emptyList(), val saved: List<SavedRow> = emptyList(), val cards: List<CardRow> = emptyList(),
    val reviews: List<ReviewLogRow> = emptyList(),
) {
    val entries: List<JournalEntry> by lazy { journal.mapNotNull { it.toEntry() } }
}

/** The part of the catalogue that these screens need, read once. [here] false: this phone has not received one yet. */
class Shelf(
    val here: Boolean = false, val videos: List<VideoRow> = emptyList(), channels: List<ChannelRow> = emptyList(), scholars: List<ScholarRow> = emptyList(),
    val subjects: List<SubjectRow> = emptyList(), books: List<BookRow> = emptyList(), val welcome: String? = null,
    /** Lessons whose title names the event of the day. */
    val event: List<String> = emptyList(),
) {
    val channels = channels.associateBy { it.id }
    val scholars = scholars.associateBy { it.id }
    val books = books.associateBy { it.id }
    val rows = videos.associateBy { it.id }
    val near: Map<String, List<String>> by lazy { subjects.associate { it.id to strings(it.near) } }
    val ranked: List<RankedVideo> by lazy { videos.map { it.toRanked(this.channels[it.channelId]) } }
}

fun VideoRow.toRanked(channel: ChannelRow?) = RankedVideo(
    id, channelId, channel?.scholarId, Visual.of(visual), durationS, publishedAt, bookId, lessonNo, level, strings(subjects), dupGroup,
    channel?.let { strings(it.langs) }.orEmpty(), officialChannel = channel?.official == true,
)

private fun VideoRefRow.toRanked() = RankedVideo(
    videoId, channelId.orEmpty(), scholarId, Visual.of(visual), durationS, publishedAt?.div(1000), bookId, lessonNo,
    subjects = subjects?.split(',')?.filter { it.isNotBlank() }.orEmpty(), group = dupGroup,
)

private val arabic = Regex("[\\u0600-\\u06FF]")
/** At least a third of the letters: « كتاب التوحيد (HD) » is Arabic, « Le mot صبر » is not. */
fun isArabic(text: String): Boolean = text.count { it.isLetter() }.let { all -> all > 0 && arabic.findAll(text).count() * 3 >= all }

/**
 * The person and the catalogue, crossed: everything the screens Aujourd'hui, Mon fil, Bienvenue and the player show comes from here.
 * Never changes; [Learner] makes a new one. Heavy: made off the main thread.
 */
class Learning(
    val person: Person, val shelf: Shelf, val choices: Choices, val downloads: List<Download>, val online: Boolean,
    /** fr, en or ar. */
    val language: String,
    val today: LocalDate, val clock: Clock, val zone: ZoneId, private val newPerDay: Int = SessionRules().newPerDay,
    val titles: TitleBook = TitleBook(language), private val from: Learning? = null,
    /** How easy each lesson is for the person ([Shares.places]). */
    private val easePlaces: Map<String, Int> = emptyMap(),
) {
    /** The same day with other titles: nothing is worked out again. */
    fun named(titles: TitleBook) = Learning(person, shelf, choices, downloads, online, language, today, clock, zone, newPerDay, titles, from ?: this, easePlaces)

    val entries get() = person.entries
    val plan: List<PlanItem> = from?.plan ?: person.plan.map { it.toItem() }
    val progress: Progress = from?.progress ?: Progress(entries)
    private val refs: Map<String, VideoRefRow> = from?.refs ?: person.refs.associateBy { it.videoId }
    private val places: Map<String, ProgressRow> = from?.places ?: person.progress.associateBy { it.videoId }
    private val saved: Map<String, Download> = from?.saved ?: downloads.filter { it.audioUri != null }.associateBy { it.videoId }

    fun subjectsOf(id: String): List<String> =
        shelf.rows[id]?.let { strings(it.subjects) } ?: refs[id]?.subjects?.split(',')?.filter { it.isNotBlank() }.orEmpty()
    val taste: Taste = from?.taste ?: Taste(
        followedScholars = person.saved.filter { it.kind == "scholar" }.mapTo(HashSet()) { it.ref } +
            person.saved.filter { it.kind == "channel" }.mapNotNull { shelf.channels[it.ref]?.scholarId },
        likedSubjects = Interest.liked(Interest.bySubject(entries, today, ::subjectsOf), choices.subjects),
        language = language, easePlaces = easePlaces,
    )
    private val kept = plan.filter { it.todo }.map { VideoRef(it.videoId, refs[it.videoId]?.dupGroup) }
    private fun libraryOf(videos: List<RankedVideo>) =
        Library(videos, person.progress.map { it.toWatched(refs[it.videoId]) }, kept, snapshots = person.refs.map { it.toRanked() } + shelf.ranked)
    val library: Library = from?.library ?: libraryOf(shelf.ranked)

    /** Books with a saved mark or a lesson begun, the last used first: one track per book, in the channel where the person is. */
    val followed: List<SeriesTrack> by lazy {
        if (from != null) return@lazy from.followed
        val used = person.progress.sortedByDescending { it.updatedAt }.mapNotNull { library.find(it.videoId)?.series }.distinctBy { it.book }
        val marked = person.saved.mapNotNull { it.followedBook() }.mapNotNull { (channel, book) ->
            if (channel != null) SeriesKey(channel, book)
            else shelf.ranked.filter { it.book == book }.groupBy { it.channel }.maxByOrNull { it.value.size }?.let { SeriesKey(it.key, book) }
        }
        // The explanation that was chosen wins over the one of a lesson watched once; its place is that of the last use.
        val chosen = marked.associateBy { it.book }
        (used.map { chosen[it.book] ?: it } + marked).distinctBy { it.book }.mapNotNull(::track)
    }
    private val tracks = HashMap<SeriesKey, SeriesTrack?>()
    @Synchronized fun track(key: SeriesKey): SeriesTrack? = if (from != null) from.track(key) else tracks.getOrPut(key) {
        // The catalogue numbers its lessons; the engine also accepts a playlist, so the numbers serve as places.
        SeriesTrack.build(key, shelf.ranked.filter { it.book == key.book && it.channel == key.channel }.map { it.copy(playlist = it.lesson?.let { _ -> key.book }, playlistPos = it.lesson) })
            .takeIf { it.lessons.isNotEmpty() }
    }

    /** One lesson for tonight. The level that was chosen only holds back the suggestions, never what the person kept. */
    val queue: TodayQueue by lazy {
        if (from != null) return@lazy from.queue
        val level = choices.level
        val fit = if (level == null) library else libraryOf(shelf.ranked.filter { v -> (v.level ?: 0) <= level })
        todayQueue(fit, taste, plan, followed, Interest.usualDurationSec(sessions()), clock, zone, shelf.welcome?.let(library::find))
    }
    private fun sessions() = entries.filter { it.type == JournalType.LISTEN }.sortedByDescending { it.at }.map { it.seconds }

    /** The cards that « Réviser » would show now. */
    val waitingCards: Int by lazy {
        if (from != null) from.waitingCards
        else if (person.cards.isEmpty()) 0
        else Evening(Fsrs6(), clock, zone, SessionRules(newPerDay = newPerDay)).available(person.cards.map { it.toCard() }, person.reviews.filter { it.sBefore == null }.map { it.at })
    }
    val path: DayPath by lazy { from?.path ?: DayPath.of(today, entries, waitingCards, choices.wordsLater == today.toEpochDay()) }
    val knownWords: Int get() = progress.totals.words + person.cards.count { it.state == CardState.KNOWN.name.lowercase() && entries.none { e -> e.type == JournalType.WORD_KNOWN && e.ref == it.lemma } }

    // ---- the day ----
    val calendar = HijriCalendar(choices.hijri)
    val notice: EventNotice? = HijriEvents(calendar).notice(today)
    /** Best first. Only lessons whose title says the name of the event. */
    fun eventLessons(limit: Int, except: Set<String> = emptySet()): List<RankedVideo> {
        val event = notice?.event ?: return emptyList()
        val titled = shelf.event.mapNotNull { id -> library.find(id)?.let { v -> shelf.rows[id]?.let { Titled(v, listOfNotNull(it.title, it.titleFr)) } } }
        return EventLessons.of(event, titled, library, taste, clock, zone, limit, except)
    }

    // ---- what is drawn ----
    fun isSaved(id: String) = id in saved
    fun download(id: String): Download? = downloads.firstOrNull { it.videoId == id }
    fun place(id: String): ProgressRow? = places[id]
    fun plannedDay(id: String): PlanItem? = plan.firstOrNull { it.todo && it.videoId == id }
    fun scholarId(id: String): String? = library.find(id)?.scholar?.takeIf { it in shelf.scholars }
    fun bookOf(id: String): BookRow? = library.find(id)?.book?.let(shelf.books::get)
    fun bookTitle(b: BookRow): String = (when (language) { "ar" -> b.titleAr; "fr" -> b.titleFr; else -> b.titleEn } ?: b.titleFr ?: b.titleEn ?: b.titleAr).orEmpty()
    fun scholarName(s: ScholarRow): String = (when (language) { "ar" -> s.nameAr; "fr" -> s.nameFr; else -> s.nameEn } ?: s.nameFr ?: s.nameEn ?: s.nameAr).orEmpty()

    private fun original(id: String): String = shelf.rows[id]?.title ?: refs[id]?.title ?: saved[id]?.title.orEmpty()
    /** The catalogue of today wins over the picture kept beside the plan. */
    private fun names(id: String) = RawTitle(original(id), shelf.rows[id].let { row -> if (row != null) row.titleFr else refs[id]?.titleTr })
    fun title(id: String): String = titles.of(names(id)).title

    /** Null: nothing at all is known of this video. */
    fun ui(id: String): VideoUi? {
        val v = library.find(id)
        if (v == null && id !in saved) return null
        val names = names(id)
        val shown = titles.of(names)
        val channel = v?.channel?.let(shelf.channels::get)
        val scholar = v?.scholar?.let(shelf.scholars::get)
        val name = scholar?.let(::scholarName)?.ifBlank { null } ?: channel?.let { c -> c.nameTr.takeIf { language != "ar" } ?: c.name }
            ?: refs[id]?.channelName ?: saved[id]?.channelName.orEmpty()
        val place = places[id]
        return VideoUi(
            id, shown.title, name, (v?.length ?: saved[id]?.durationSec?.toInt() ?: 0).toLong(), shown.arabic, scholar?.nameAr,
            scholarSeen = v?.visual == Visual.SCHOLAR,
            progress = place?.takeIf { it.durationMs > 0 }?.let { (it.positionMs.toFloat() / it.durationMs).coerceIn(0f, 1f) } ?: 0f,
            done = v?.let(library::isDone) ?: (place?.done == true), needsNetwork = !online && id !in saved, kept = plannedDay(id) != null, names = names,
        )
    }

    /** Minutes still to watch: at least one. */
    fun minutesLeft(id: String): Int {
        val total = (library.find(id)?.length ?: 0) * 1000L
        val at = places[id]?.takeIf { !it.done }?.positionMs ?: 0
        return ((total - at + 30_000) / 60_000).toInt().coerceAtLeast(1)
    }

    /** For the player: the original title, as the present screens write it. */
    fun item(id: String): QueueItem? {
        val row = shelf.rows[id]
        val ref = refs[id]
        if (row == null && ref == null) return saved[id]?.toQueueItem()
        val channel = row?.channelId ?: ref?.channelId.orEmpty()
        return QueueItem(
            id, original(id), shelf.channels[channel]?.name ?: ref?.channelName.orEmpty(), (row?.durationS ?: ref?.durationS ?: 0).toLong(), channel,
            row?.publishedAt?.times(1000) ?: ref?.publishedAt ?: 0,
        )
    }

    /** The picture kept beside the plan, so that the line stays whole if the catalogue loses the lesson. */
    fun ref(id: String, at: Long): VideoRefRow? = shelf.rows[id]?.let { r ->
        val c = shelf.channels[r.channelId]
        VideoRefRow(
            r.id, r.title, r.titleFr, r.channelId, c?.name, c?.scholarId, r.durationS, r.kind, r.visual, r.bookId, r.lessonNo,
            strings(r.subjects).joinToString(",").ifEmpty { null }, r.dupGroup, r.publishedAt?.times(1000), at,
        )
    } ?: refs[id]

    /** A line made elsewhere (the whole catalogue of Explorer), with what the person did since. */
    fun now(v: VideoUi): VideoUi = v.copy(kept = plannedDay(v.id) != null, needsNetwork = !online && !isSaved(v.id))

    /** What the player receives. A lesson of a book brings its book: what follows is the next lesson. Alone otherwise, and nothing follows by itself. */
    fun list(id: String): QueueContext? {
        val item = item(id) ?: return null
        return bookList(id) ?: QueueContext("v:$id", item.title, listOf(item))
    }

    private fun bookList(id: String): QueueContext? {
        val track = library.find(id)?.series?.let(::track) ?: return null
        val items = track.videos.mapNotNull { item(it.id) }
        val at = items.indexOfFirst { it.videoId == id }
        if (at < 0 || items.size < 2) return null
        return QueueContext(Learner.bookKey(track.key.channel, track.key.book), bookOf(id)?.let(::bookTitle)?.ifBlank { null } ?: items[at].title, items, at)
    }
}
