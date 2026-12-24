package com.durus.app.ui2.screen

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.R
import com.durus.app.data.islamic.Surahs
import com.durus.app.ui2.component.SubjectUi
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.component.subjectIcon
import com.durus.app.ui2.data.KnownSubjects
import com.durus.app.ui2.data.Load
import com.durus.app.ui2.data.NameSearch
import com.durus.app.ui2.data.Query
import com.durus.app.ui2.data.Catalogue
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.data.translated
import com.durus.app.ui2.nav.ShelfKind
import com.durus.core.discover.SubjectLife
import com.durus.core.discover.SubjectsAlive
import com.durus.core.discover.Why
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Visual
import com.durus.core.rank.rank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/** The five lengths of « Affiner ». */
enum class Length(val label: Int, val seconds: IntRange) {
    UNDER_5(R.string.ui2_length_5, 1 until 300), UNDER_15(R.string.ui2_length_15, 300 until 900), UNDER_30(R.string.ui2_length_30, 900 until 1800),
    UNDER_60(R.string.ui2_length_60, 1800 until 3600), LONG(R.string.ui2_length_long, 3600..Int.MAX_VALUE),
}

/** What the person asks Explorer for. Everything empty: the draw. */
@Immutable
data class Ask(val text: String = "", val subject: String? = null, val seen: Boolean = false, val length: Length? = null, val scholar: String? = null) {
    val filters: Int get() = (if (seen) 1 else 0) + (if (length != null) 1 else 0) + (if (scholar != null) 1 else 0)
    /** A list of results, not the draw. */
    val searching: Boolean get() = filters > 0 || text.isNotBlank()
}

enum class ExploreStage { WAITING, EMPTY, FAILED, READY }

@Immutable data class NameUi(val id: String, val name: String, val nameAr: String? = null, val lessons: Int = 0)
@Immutable data class ChosenUi(val id: String, val name: String, val week: Int, val seen: Int)
@Immutable data class AfterUi(val next: VideoUi?, val further: List<VideoUi>, val complement: List<VideoUi>)
@Immutable data class DrawnUi(val video: VideoUi, val why: Why, val subject: String?, val offline: Boolean, val after: AfterUi? = null)
@Immutable data class DrawUi(val subject: String?, val number: Int, val cards: List<DrawnUi>, val planFirst: Boolean, val offline: Boolean)
@Immutable data class ResultsUi(
    val ask: Ask, val count: Int, /** There are more than [count]. */ val more: Boolean, val rows: List<VideoUi>,
    val subjects: List<SubjectUi> = emptyList(), val scholars: List<NameUi> = emptyList(), val books: List<NameUi> = emptyList(), val compilations: List<NameUi> = emptyList(), /** Their numbers. */ val surahs: List<Int> = emptyList(),
    /** Nothing in the chosen subject: what is shown comes from the others. */
    val elsewhere: Boolean = false,
)

@Immutable
data class ExploreUiState(
    val stage: ExploreStage = ExploreStage.WAITING,
    /** Never empty, whatever the stage (EXPERIENCE-2 §3). */
    val subjects: List<SubjectUi> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val chosen: ChosenUi? = null, val draw: DrawUi? = null, val results: ResultsUi? = null,
    val shelves: Set<ShelfKind> = emptySet(),
    val scholars: List<NameUi> = emptyList(),
    /** The catalogue knows which pictures show the scholar: else, no such filter. */
    val canSee: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class ExploreViewModel(private val study: Study, private val language: String) : ViewModel() {
    private val ask = MutableStateFlow(Ask())
    private val online = MutableStateFlow(true)
    private val drawn = MutableStateFlow(0)
    private val shown = MutableStateFlow(PAGE)
    private var leftAt = 0L

    private data class Body(val draw: DrawUi?, val results: ResultsUi?)
    private data class Front(val stage: ExploreStage, val life: List<SubjectLife>, val world: Crossed?)

    /** Changes when a subject is opened or a lesson watched, not with each letter. */
    private val front: Flow<Front> = combine(study.world, study.marksNow.distinctUntilChanged { a, b -> a.visits == b.visits }) { w, m -> w to m }.mapLatest { (w, marks) ->
        when (w) {
            Load.Waiting -> Front(ExploreStage.WAITING, emptyList(), null)
            Load.Failed -> Front(ExploreStage.FAILED, emptyList(), null)
            is Load.Ready -> w.world.let { x -> Front(if (x.shelf.isEmpty()) ExploreStage.EMPTY else ExploreStage.READY, SubjectsAlive(x.library, study.clock, study.zone(), marks.firstOpenSec, marks.visits).all(x.shelf.subjectIds), x) }
        }
    }.onStart { emit(Front(ExploreStage.WAITING, emptyList(), null)) }.distinctUntilChanged()

    private val asked = ask.debounce { if (it.text.isBlank()) 0L else 250L }

    private val body: Flow<Pair<Crossed?, Body>> = combine(study.world, asked, online, shown, drawn) { w, a, o, n, _ -> Triple(w, a, o to n) }.mapLatest { (load, a, rest) ->
        val w = (load as? Load.Ready)?.world?.takeIf { !it.shelf.isEmpty() } ?: return@mapLatest null to Body(null, null)
        w to if (a.searching) Body(null, results(w, a, rest.first, rest.second)) else Body(draw(w, a.subject, rest.first), null)
    }.onStart { emit(null to Body(null, null)) }

    val state: StateFlow<ExploreUiState> = combine(front, body, ask, study.titles.translations) { f, (made, b), a, titles ->
        val shelf = f.world?.shelf
        val subjects = shelf?.subjects?.ifEmpty { null } ?: KnownSubjects.all
        val life = f.life.associateBy { it.subject }
        ExploreUiState(
            if (f.stage == ExploreStage.READY && made == null) ExploreStage.WAITING else f.stage,
            subjects.map { SubjectUi(it.id, it.label(language), subjectIcon(it.id), life[it.id]?.dot == true) }, life.mapValues { it.value.seen },
            a.subject?.let { id -> subjects.firstOrNull { it.id == id }?.let { s -> ChosenUi(id, s.label(language), life[id]?.thisWeek ?: 0, life[id]?.seen ?: 0) } },
            b.draw?.let { d -> d.copy(cards = d.cards.map { c -> c.copy(video = c.video.translated(titles), after = c.after?.let { x -> AfterUi(x.next?.translated(titles), x.further.map { it.translated(titles) }, x.complement.map { it.translated(titles) }) }) }) },
            b.results?.let { r -> r.copy(rows = r.rows.map { it.translated(titles) }) },
            buildSet {
                if (shelf?.books?.isNotEmpty() == true) add(ShelfKind.BOOKS)
                if (shelf?.scholars?.isNotEmpty() == true) add(ShelfKind.SCHOLARS)
                if (shelf?.compilations?.isNotEmpty() == true) add(ShelfKind.COMPILATIONS)
            },
            f.world?.let { choices(it, a) }.orEmpty(), f.world?.let(::canSee) == true,
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExploreUiState(subjects = KnownSubjects.all.map { SubjectUi(it.id, it.label(language), subjectIcon(it.id)) }))

    init { study.refresh() }

    fun ask(now: Ask, online: Boolean) {
        val before = ask.value
        if (before != now) shown.value = PAGE
        this.online.value = online; ask.value = now
        if (now.subject != null && now.subject != before.subject) opened(now.subject)
    }

    /** The dot of a subject goes out when it is opened. */
    private fun opened(subject: String) = study.act("explore_visit") {
        val w = study.world.first { it is Load.Ready } as Load.Ready
        val marks = study.marksNow.first()
        study.visit(SubjectsAlive(w.world.library, study.clock, study.zone(), marks.firstOpenSec, marks.visits).visit(subject))
    }

    fun more() { if ((state.value.results?.let { it.rows.size < it.count }) == true) shown.value += PAGE }

    fun newDraw() = study.act("explore_draw") {
        val w = (study.world.value as? Load.Ready)?.world ?: return@act
        study.draw(w, ask.value.subject, offline = !online.value, new = true)
        drawn.value++
    }

    fun leave() { leftAt = study.clock.now() }
    /** After half an hour elsewhere, Explorer starts again clean. */
    fun isLate(): Boolean = leftAt != 0L && study.clock.now() - leftAt > LATE_MS

    // ---- the lists ----

    private suspend fun draw(w: Crossed, subject: String?, online: Boolean): DrawUi {
        val draw = study.draw(w, subject, offline = !online)
        val videos = study.cards(w, draw.cards.map { it.video }, online, language).associateBy { it.id }
        // « À partir de cette leçon », under the one of the draw they have just watched.
        val last = w.person.watched.filter { seen -> draw.cards.any { it.video.id == seen.videoId && w.library.isSeen(it.video) } }.maxByOrNull { it.updatedAt }?.videoId
        val names = w.shelf.subjects.associate { it.id to it.label(language) }
        return DrawUi(
            subject, draw.number,
            draw.cards.mapNotNull { c -> videos[c.video.id]?.let { DrawnUi(it, c.why, (c.subject ?: c.video.subjects.firstOrNull())?.let(names::get), !online, if (it.id == last) after(w, it.id, online) else null) } },
            draw.planFirst, !online,
        )
    }

    private suspend fun after(w: Crossed, id: String, online: Boolean): AfterUi? {
        val under = study.after(w, id) ?: return null
        val all = study.cards(w, under.all, online, language).associateBy { it.id }
        fun List<RankedVideo>.ui() = mapNotNull { all[it.id] }
        return AfterUi(under.next?.let { all[it.video.id] }, under.further.ui(), under.complement.ui()).takeIf { all.isNotEmpty() }
    }

    private suspend fun results(w: Crossed, a: Ask, online: Boolean, limit: Int): ResultsUi {
        val scholar = a.scholar?.let { w.shelf.scholars[it] }
        suspend fun find(subject: String?) = w.lessons.find(Query(a.text, subject, a.seen, a.length?.seconds, scholar?.channels), LIMIT)
            // One of the channels where he speaks, and somebody else is known to speak there.
            .let { found -> found.filter { a.scholar == null || it.scholar == null || it.scholar == a.scholar } to (found.size >= LIMIT) }
        val here = find(a.subject)
        val elsewhere = here.first.isEmpty() && a.subject != null
        val (found, cut) = if (elsewhere) find(null) else here
        val library = w.marks.library(found, w.person)
        val sorted = rank(library, w.taste, study.clock, study.zone()) { !library.isDismissed(it) }
            .let { all -> if (online) all else all.sortedBy { it.id !in w.person.downloaded } }
        val names = if (a.filters == 0) NameSearch(a.text) else null
        val s = w.shelf
        return ResultsUi(
            a, sorted.size, cut, study.cards(w, sorted.take(limit), online, language),
            names?.let { n -> s.subjects.filter { n.finds(it.fr, it.en, it.ar, *it.words.toTypedArray()) }.take(NAMES).map { SubjectUi(it.id, it.label(language), subjectIcon(it.id)) } }.orEmpty(),
            names?.let { n -> s.scholars.values.filter { n.finds(it.fr, it.en, it.ar) }.take(NAMES).map { NameUi(it.id, it.name(language), it.ar) } }.orEmpty(),
            names?.let { n -> s.books.values.filter { n.finds(it.fr, it.en, it.ar) }.take(NAMES).map { NameUi(it.id, it.title(language), it.ar) } }.orEmpty(),
            names?.let { n -> s.compilations.filter { n.finds(it.fr, it.en, it.ar, *it.words.toTypedArray()) }.take(NAMES).map { NameUi(it.id, it.title(language), it.ar) } }.orEmpty(),
            surahs = if (names == null) emptyList() else Surahs.named(a.text).take(NAMES),
            elsewhere = elsewhere && sorted.isNotEmpty(),
        )
    }

    private var seen: Pair<Catalogue, Boolean>? = null
    private fun canSee(w: Crossed): Boolean = seen?.takeIf { it.first === w.shelf }?.second ?: w.shelf.pool.any { it.visual == Visual.SCHOLAR }.also { seen = w.shelf to it }

    private var listed: Triple<Catalogue, String?, List<NameUi>>? = null
    /** The scholars with most lessons in the subject, the followed first; the chosen one always there. */
    private fun choices(w: Crossed, a: Ask): List<NameUi> {
        val old = listed?.takeIf { it.first === w.shelf && it.second == a.subject }?.third ?: run {
            val counts = HashMap<String, Int>()
            for (v in w.shelf.pool) if (v.scholar != null && (a.subject == null || a.subject in v.subjects)) counts.merge(v.scholar!!, 1, Int::plus)
            counts.entries.sortedWith(compareBy<Map.Entry<String, Int>> { it.key !in w.taste.followedScholars }.thenByDescending { it.value }.thenBy { it.key }).take(CHOICES)
                .mapNotNull { (id, n) -> w.shelf.scholars[id]?.let { NameUi(id, it.name(language), it.ar, n) } }
        }.also { listed = Triple(w.shelf, a.subject, it) }
        return if (a.scholar == null || old.any { it.id == a.scholar }) old else listOfNotNull(w.shelf.scholars[a.scholar]?.let { NameUi(it.id, it.name(language), it.ar) }) + old
    }

    private companion object {
        const val PAGE = 40; const val LIMIT = 400; const val NAMES = 3; const val CHOICES = 12
        const val LATE_MS = 30 * 60_000L
    }
}
