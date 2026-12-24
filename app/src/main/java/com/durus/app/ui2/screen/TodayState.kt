package com.durus.app.ui2.screen

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.data.catalogdb.SubjectRow
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.Choices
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Nothing yet, something broke, or the page. The three screens of the day use it. */
enum class Phase { LOADING, BROKEN, READY }

/** The words above the big card. */
enum class Kicker { RESUME, PLANNED, NEXT_LESSON, LATER, SUGGESTED, WELCOME, ONE_MORE, DOWNLOADED }

@Immutable
data class HeroUi(
    val video: VideoUi, val kicker: Kicker,
    /** Begun: « Reprendre · il reste 63 min ». */
    val resume: Boolean, val minutes: Int, val scholarId: String?, val planned: Boolean, val day: LocalDate?,
)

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
)

/** The shift only counts for its month: a past one is « Calcul ». */
fun shownShift(l: Learning): Int = shownShift(l.choices, l.today)
fun shownShift(c: Choices, today: LocalDate): Int = c.hijri?.takeIf { it == com.durus.core.hijri.HijriCalendar.shift(today, it.offset) }?.offset ?: 0

fun subjectName(s: SubjectRow, language: String) = when (language) { "ar" -> s.ar; "fr" -> s.fr; else -> s.en }

fun todayUi(l: Learning, firstOpening: Boolean, reopened: Boolean): TodayUi {
    val done = l.entries.filter { it.day == l.today && it.type == JournalType.LESSON_DONE }
    val hero = heroCard(l)?.let { card ->
        val item = l.plannedDay(card.video.id)
        l.ui(card.video.id)?.let { v ->
            HeroUi(
                v, if (done.isNotEmpty()) Kicker.ONE_MORE else if (!l.online && card.reason == TodayReason.LATER && item == null) Kicker.DOWNLOADED else kickers.getValue(card.reason),
                card.resumeAtMs != null, l.minutesLeft(v.id), l.scholarId(v.id), item != null, item?.day,
            )
        }
    }
    val upcoming = Planner.upcoming(l.plan, l.today)
    val next = ((upcoming.week + upcoming.after).flatMap { it.items } + upcoming.later).filter { it.videoId != hero?.video?.id }
        .mapNotNull { p -> l.ui(p.videoId)?.let { LineUi(it, p.day) } }.take(NEXT)
    val event = l.notice?.let { n ->
        val lesson = l.eventLessons(1).firstOrNull()?.takeIf { (l.online || l.isSaved(it.id)) && it.id != hero?.video?.id }
        EventUi(n, lesson?.let { l.ui(it.id) }, lesson != null && (reopened || EventLessons.showsCard(n.event, l.today, firstOpening, lesson, l.choices.answers)))
    }
    val asks = !l.choices.subjectsAsked && l.choices.subjects.isEmpty() && l.progress.totals.lessons > 0
    return TodayUi(
        Phase.READY, l.today, l.calendar.of(l.today), shownShift(l), l.progress.week(l.today).dots, event, hero, l.path.dots,
        lessonWords = l.person.cards.any { c -> done.any { it.ref == c.videoId } },
        subjects = if (asks) l.shelf.subjects.take(SUBJECTS).map { SubjectChoice(it.id, subjectName(it, l.language)) } else emptyList(),
        next = next, catalogue = l.shelf.here,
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
private const val SUBJECTS = 6

class TodayModel(private val learner: Learner) : ViewModel() {
    private val reopened = MutableStateFlow(false)
    val state: StateFlow<TodayUi> = combine(learner.now, learner.firstOpening, reopened, learner.broken) { now, first, open, broken ->
        if (now != null) todayUi(now, first, open) else TodayUi(if (broken) Phase.BROKEN else Phase.LOADING, learner.today())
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
