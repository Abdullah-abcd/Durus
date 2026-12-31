package com.durus.app.ui2.screen

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.data.catalogdb.SubjectRow
import com.durus.app.data.model.QueueContext
import com.durus.app.ui2.data.LearningPath
import com.durus.app.ui2.data.PathProgress
import com.durus.app.ui2.data.RawTitle
import com.durus.app.ui2.data.current
import com.durus.app.ui2.data.parsePaths
import com.durus.core.progress.DayPath
import com.durus.core.rank.Library
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.CompilationInfo
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.Learning
import com.durus.core.hijri.EventLessons
import com.durus.core.hijri.EventNotice
import com.durus.core.hijri.HijriDate
import com.durus.core.hijri.HijriShift
import com.durus.core.plan.Planner
import com.durus.core.progress.JournalType
import com.durus.core.progress.PathStep
import com.durus.core.progress.PathDot
import com.durus.core.progress.PathState
import com.durus.core.progress.WeekDot
import com.durus.core.rec.TodayCard
import com.durus.core.rec.TodayReason
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Nothing yet, something broke, or the page. The three screens of the day use it. */
enum class Phase { LOADING, BROKEN, READY }

/** The words above the big card. */
/** [FREE]: the video of the day is watched. [COMPLETE]: the words too. Nothing more is asked after either. */
enum class Kicker { RESUME, PLANNED, NEXT_LESSON, LATER, SUGGESTED, WELCOME, FREE, COMPLETE, DOWNLOADED }

@Immutable
data class HeroUi(
    val video: VideoUi, val kicker: Kicker,
    /** Begun: « Reprendre · il reste 63 min ». */
    val resume: Boolean, val minutes: Int, val scholarId: String?, val planned: Boolean, val day: LocalDate?,
    /** Longer than a day asks: [minutes] of it are enough. */
    val piece: Boolean = false,
    /** The next lesson of the path of the person: what the player receives. Null: a lesson of its own. */
    val list: QueueContext? = null,
) {
    /** The video of the day is behind: no number, nothing to finish. */
    val free: Boolean get() = kicker == Kicker.FREE || kicker == Kicker.COMPLETE
}

/** A planned lesson and its day; null: « Plus tard ». */
@Immutable
data class LineUi(val video: VideoUi, val day: LocalDate?)

@Immutable
data class EventUi(val notice: EventNotice, val lesson: VideoUi?, val open: Boolean)

@Immutable
data class SubjectChoice(val id: String, val name: String)

@Immutable
data class TodayUi(
    val phase: Phase = Phase.LOADING,
    val today: LocalDate = LocalDate.now(),
    val hijri: HijriDate? = null,
    /** − 1, 0 or 1. */
    val shift: Int = 0,
    val week: List<WeekDot> = emptyList(),
    val event: EventUi? = null,
    val hero: HeroUi? = null,
    val path: List<PathDot> = emptyList(),
    /** The cards of the second step come from the lesson of today. */
    val lessonWords: Boolean = false,
    /** « Qu'est-ce qui t'intéresse ? » ; empty: not asked. */
    val subjects: List<SubjectChoice> = emptyList(),
    val next: List<LineUi> = emptyList(),
    /** False: this phone has not received the lessons yet. */
    val catalogue: Boolean = true,
    /** « Après ta journée » : a few compilations, never a feed. Asks nothing and counts for nothing in the day. */
    val after: List<CompilationUi> = emptyList(),
)

/** The shift only counts for its month: a past one is « Calcul ». */
fun shownShift(l: Learning): Int = shownShift(l.choices, l.today)
fun shownShift(c: Choices, today: LocalDate): Int = c.hijri?.takeIf { it == com.durus.core.hijri.HijriCalendar.shift(today, it.offset) }?.offset ?: 0

fun subjectName(s: SubjectRow, language: String) = when (language) { "ar" -> s.ar; "fr" -> s.fr; else -> s.en }

fun todayUi(
    l: Learning, firstOpening: Boolean, reopened: Boolean, paths: List<LearningPath> = emptyList(), compilations: List<CompilationInfo> = emptyList(),
): TodayUi {
    val done = l.entries.filter { it.day == l.today && it.type == JournalType.LESSON_DONE }
    val progress = l.person.progress.associateBy { it.videoId }
    // A lesson merely touched does not make a path the person's: one of its lessons heard to its end, or a minute of one.
    val path = paths.map { PathProgress(it, progress) }
        .filter { p -> p.done > 0 || p.path.lessons.any { (progress[it.id]?.positionMs ?: 0) >= PATH_TAKEN_MS } }.current()
    // Once a path was followed before today, its lessons are the video of the day; a lesson kept in the phone too, for a day without
    // Internet. A path begun today takes nothing back from what was watched before it.
    val ids = paths.flatMapTo(HashSet()) { p -> p.lessons.map { it.id } }
    // A path left aside for two weeks is still offered, and no longer the only lesson that counts.
    val lately = l.entries.filter { it.ref in ids && it.day < l.today && it.day >= l.today.minusDays(PATH_DAYS) }
    val onPath = path != null && (lately.any { it.type == JournalType.LESSON_DONE } || DayPath.takes(lately, PATH_TAKEN_MS / 1000))
    val counts = { ref: String -> !onPath || ref in ids || l.isSaved(ref) }
    val day = DayPath.of(l.today, l.entries, l.waitingCards, l.choices.wordsLater == l.today.toEpochDay(), counts)
    val watched = day.dots.first().state == PathState.DONE
    val left = (DayPath.STEP_SECONDS - DayPath.listened(l.today, l.entries, counts)).toInt().coerceAtLeast(60)
    val after = if (day.finished) Kicker.COMPLETE else if (watched) Kicker.FREE else null
    val step = path?.let { pathHero(l, it, after, left) }
    // Without Internet and without the lesson of the path in the phone: another one that is in it.
    val card = if (step != null && !step.video.needsNetwork) null else heroCard(l)?.takeIf { step == null || l.isSaved(it.video.id) }
    val hero = card?.let {
        val item = l.plannedDay(it.video.id)
        l.ui(it.video.id)?.let { v ->
            val rest = if (l.library.find(v.id)?.length == null) 0 else l.minutesLeft(v.id) * 60
            val piece = rest > DayPath.WHOLE_SECONDS
            HeroUi(
                v, after ?: if (!l.online && it.reason == TodayReason.LATER && item == null) Kicker.DOWNLOADED else kickers.getValue(it.reason),
                it.resumeAtMs != null, if (piece) minutes(left) else l.minutesLeft(v.id), l.scholarId(v.id), item != null, item?.day, piece,
            )
        }
    } ?: step
    val upcoming = Planner.upcoming(l.plan, l.today)
    val next = ((upcoming.week + upcoming.after).flatMap { it.items } + upcoming.later).filter { it.videoId != hero?.video?.id }
        .mapNotNull { p -> l.ui(p.videoId)?.let { LineUi(it, p.day) } }.take(NEXT)
    val event = l.notice?.let { n ->
        val lesson = l.eventLessons(1).firstOrNull()?.takeIf { (l.online || l.isSaved(it.id)) && it.id != hero?.video?.id }
        EventUi(n, lesson?.let { l.ui(it.id) }, lesson != null && (reopened || EventLessons.showsCard(n.event, l.today, firstOpening, lesson, l.choices.answers)))
    }
    val asks = !l.choices.subjectsAsked && l.choices.subjects.isEmpty() && l.progress.totals.lessons > 0
    // The extracts need Internet: without it, or before the lessons are here, nothing is put forward.
    val extras = if (!l.online || !l.shelf.here) emptyList() else afterDay(
        compilations, listOfNotNull(path?.path?.subject) + hero?.let { l.subjectsOf(it.video.id) }.orEmpty() + l.taste.likedSubjects, l.today, l.language,
    )
    return TodayUi(
        Phase.READY, l.today, l.calendar.of(l.today), shownShift(l), l.progress.week(l.today).dots, event, hero, day.dots,
        lessonWords = l.person.cards.any { c -> done.any { it.ref == c.videoId } },
        subjects = if (asks) l.shelf.subjects.take(SUBJECTS).map { SubjectChoice(it.id, subjectName(it, l.language)) } else emptyList(),
        // The day is complete: nothing is listed as coming after it (it stays in « Mon fil »).
        next = if (day.finished) emptyList() else next, catalogue = l.shelf.here, after = extras,
    )
}

/** [subjects]: the closest first. Those of the person come first; among equals, another one each day, the same all day. */
fun afterDay(all: List<CompilationInfo>, subjects: List<String>, today: LocalDate, language: String): List<CompilationUi> {
    if (all.isEmpty()) return emptyList()
    // The ablutions of « Sentiers » are part of the prayer for the compilations.
    val wanted = subjects.map { if (it == "wudu") "prayer" else it }.distinct()
    val turn = (today.toEpochDay() % all.size).toInt()
    return (all.drop(turn) + all.take(turn)).sortedBy { c -> wanted.indexOf(c.subject).takeIf { it >= 0 } ?: wanted.size }
        .take(AFTER).map { CompilationUi(it.id, it.title(language), it.parts, it.seconds.toLong()) }
}

private fun minutes(seconds: Int) = (seconds + 59) / 60

/** « Sentiers »: the lesson of « Tu es ici », or a piece of it; the player goes on where it stopped. */
private fun pathHero(l: Learning, p: PathProgress, after: Kicker?, left: Int): HeroUi {
    val lesson = p.path.lessons[p.here]
    val place = l.place(lesson.id)?.takeIf { !it.done }
    val at = place?.positionMs ?: 0
    val begun = at > Library.STARTED_MS
    val video = l.ui(lesson.id) ?: l.titles.of(RawTitle(lesson.title, null)).let { t ->
        VideoUi(
            lesson.id, t.title, if (l.language == "ar") p.path.scholarAr else p.path.scholar, lesson.seconds.toLong(), t.arabic, p.path.scholarAr,
            progress = (at / (lesson.seconds * 1000f)).coerceIn(0f, 1f), needsNetwork = !l.online && !l.isSaved(lesson.id),
        )
    }
    val rest = (lesson.seconds - at / 1000).toInt().coerceAtLeast(60)
    val piece = rest > DayPath.WHOLE_SECONDS
    return HeroUi(
        video, after ?: if (begun) Kicker.RESUME else Kicker.NEXT_LESSON, begun, minutes(if (piece) left else rest), l.scholarId(lesson.id),
        planned = false, day = null, piece = piece, list = p.queue(p.here),
    )
}

/** Offline: the first lesson that is in the phone, and never an empty card while there is one. */
private fun heroCard(l: Learning): TodayCard? {
    val cards = l.queue.cards
    // Nothing was ever watched nor kept: the lesson chosen to begin with.
    if (l.person.progress.isEmpty() && l.entries.isEmpty() && l.plan.isEmpty()) {
        l.shelf.welcome?.let(l.library::find)?.takeIf { l.online || l.isSaved(it.id) }?.let { return TodayCard(it, TodayReason.WELCOME) }
    }
    if (l.online) return cards.firstOrNull()
    return cards.firstOrNull { l.isSaved(it.video.id) }
        ?: l.downloads.firstNotNullOfOrNull { d -> if (l.isSaved(d.videoId)) l.library.find(d.videoId)?.takeIf { !l.library.isDone(it) }?.let { TodayCard(it, TodayReason.LATER) } else null }
        ?: cards.firstOrNull()
}

private val kickers = mapOf(
    TodayReason.RESUME to Kicker.RESUME, TodayReason.PLANNED to Kicker.PLANNED, TodayReason.NEXT_LESSON to Kicker.NEXT_LESSON,
    TodayReason.LATER to Kicker.LATER, TodayReason.SUGGESTED to Kicker.SUGGESTED, TodayReason.WELCOME to Kicker.WELCOME,
)
private const val NEXT = 2
private const val AFTER = 2
private const val PATH_TAKEN_MS = 60_000L
private const val PATH_DAYS = 14L
private const val SUBJECTS = 6

/** [read]: the file of « Sentiers ». Unreadable: the day goes on without a path. */
class TodayModel(private val learner: Learner, compilations: suspend () -> List<CompilationInfo> = { emptyList() }, read: () -> String) : ViewModel() {
    private val reopened = MutableStateFlow(false)
    private val paths = flow { emit(parsePaths(read())) }.catch { emit(emptyList()) }.flowOn(Dispatchers.IO)
    /** The day never waits for them, and goes on without them. */
    private val extras = flow { emit(compilations()) }.catch { emit(emptyList()) }.onStart { emit(emptyList()) }.flowOn(Dispatchers.IO)
    private val files = combine(paths, extras) { p, c -> p to c }
    val state: StateFlow<TodayUi> = combine(learner.now, learner.firstOpening, reopened, learner.broken, files) { now, first, open, broken, (file, extra) ->
        if (now != null) todayUi(now, first, open, file, extra) else TodayUi(if (broken) Phase.BROKEN else Phase.LOADING, learner.today())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUi(today = learner.today()))

    /** Each time the screen comes back: the day may have changed. */
    fun opened() { viewModelScope.launch { learner.openDay() } }

    fun reopenEvent() { reopened.value = true }
    fun closeEvent() { reopened.value = false; state.value.event?.let { learner.answerEvent(it.notice.event, watched = false) } }
    fun watchEvent() { reopened.value = false; state.value.event?.let { learner.answerEvent(it.notice.event, watched = true) } }
    fun shift(offset: Int) {
        val shift: HijriShift? = com.durus.core.hijri.HijriCalendar.shift(learner.today(), offset)
        learner.change { it.copy(hijri = shift) }
    }
    fun choose(subject: String?) = learner.change { it.copy(subjects = it.subjects + listOfNotNull(subject), subjectsAsked = true) }
    /** « Regarder », « Les mots » : what the path says now. */
    val current: PathStep? get() = state.value.path.firstOrNull { it.state == PathState.CURRENT }?.step
}
