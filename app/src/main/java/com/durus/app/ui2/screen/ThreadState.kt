package com.durus.app.ui2.screen

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.data.model.Download
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.RawTitle
import com.durus.app.ui2.data.translated
import com.durus.core.plan.Planner
import com.durus.core.progress.JournalType
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** The lessons of a day still to come; null: « Plus tard ». */
@Immutable
data class DayLines(val day: LocalDate?, val videos: List<VideoUi>)

@Immutable
data class ThreadBook(val id: String, val title: String, val titleAr: String?, val scholar: String, val done: Int, val total: Int)

@Immutable
data class SavedLine(val video: VideoUi, val state: Saved, val percent: Int, val waiting: Boolean = false)

/** [finished] false: only a part of it was heard that day. */
@Immutable
data class PastLesson(val id: String, val title: String, val finished: Boolean)

@Immutable
data class PastDay(val day: LocalDate, val lessons: List<PastLesson>, val books: List<String>, val words: Int, val cards: Int)

@Immutable
data class SubjectTime(val name: String, val seconds: Long, /** Of the longest one, 0 to 1. */ val share: Float)

/** « Déjà fait ». Totals that only go up; the days without anything are never named nor counted. */
@Immutable
data class DoneUi(
    val week: Int = 0, val comesBack: Boolean = false, val lessons: Int = 0, val listenedSec: Long = 0, val words: Int = 0,
    val begun: List<VideoUi> = emptyList(), val subjects: List<SubjectTime> = emptyList(), val days: List<PastDay> = emptyList(),
) {
    val empty get() = days.isEmpty() && begun.isEmpty() && lessons == 0 && words == 0
}

@Immutable
data class ThreadUi(
    val phase: Phase = Phase.LOADING, val today: LocalDate = LocalDate.now(), val coming: List<DayLines> = emptyList(), val books: List<ThreadBook> = emptyList(),
    val saved: List<SavedLine> = emptyList(), val done: DoneUi = DoneUi(),
)

fun threadUi(l: Learning): ThreadUi {
    val up = Planner.upcoming(l.plan, l.today)
    val days = (up.week + up.after).map { d -> DayLines(d.day, d.items.mapNotNull { l.ui(it.videoId) }) }.filter { it.videos.isNotEmpty() }
    val later = up.later.mapNotNull { l.ui(it.videoId) }
    val coming = days + if (later.isEmpty()) emptyList() else listOf(DayLines(null, later))
    return ThreadUi(Phase.READY, l.today, coming, booksOf(l), l.downloads.map { savedLine(l, it) }, doneUi(l))
}

private fun booksOf(l: Learning): List<ThreadBook> = l.followed.mapNotNull { track ->
    val b = l.shelf.books[track.key.book] ?: return@mapNotNull null
    val p = track.progress(l.library)
    val channel = l.shelf.channels[track.key.channel]
    val who = channel?.scholarId?.let(l.shelf.scholars::get)?.let(l::scholarName)?.ifBlank { null } ?: channel?.let { it.nameTr.takeIf { l.language != "ar" } ?: it.name }.orEmpty()
    ThreadBook(b.id, l.bookTitle(b), b.titleAr, who, p.done, p.total)
}

private fun savedLine(l: Learning, d: Download): SavedLine {
    val video = l.ui(d.videoId) ?: VideoUi(d.videoId, d.title, d.channelName, d.durationSec, names = RawTitle(d.title)).translated(l.titles)
    val state = when {
        l.isSaved(d.videoId) -> Saved.YES
        // Its file is gone, or it stopped: both start again the same way.
        d.status == Download.Status.FAILED || d.status == Download.Status.DONE -> Saved.FAILED
        else -> Saved.RUNNING
    }
    return SavedLine(video.copy(needsNetwork = false), state, (d.progress * 100).toInt(), d.status == Download.Status.QUEUED)
}

private fun doneUi(l: Learning): DoneUi {
    val byDay = l.entries.groupBy { it.day }
    val days = l.progress.timeline.map { t ->
        val lines = byDay[t.day].orEmpty()
        val finished = t.lessons.toSet()
        val heard = lines.filter { it.type == JournalType.LISTEN && it.ref !in finished }.groupBy { it.ref }.filterValues { e -> e.sumOf { it.seconds } >= HEARD }.keys
        fun line(id: String, whole: Boolean) = l.title(id).ifBlank { null }?.let { PastLesson(id, it, whole) }
        PastDay(
            t.day, t.lessons.mapNotNull { line(it, true) } + heard.mapNotNull { line(it, false) }, t.books.mapNotNull { id -> l.shelf.books[id]?.let(l::bookTitle)?.ifBlank { null } },
            t.words.size, lines.filter { it.type == JournalType.CARD_REVIEW }.distinctBy { it.ref }.size,
        )
    }
    val minutes = l.progress.minutesBySubject(l::subjectsOf).entries.filter { it.value > 0 }.sortedByDescending { it.value }
    val names = l.shelf.subjects.associateBy { it.id }
    val shown = minutes.mapNotNull { (id, m) -> names[id]?.let { subjectName(it, l.language) to m } }.take(SUBJECTS_SHOWN)
    return DoneUi(
        l.progress.week(l.today).doneDays, l.progress.comesBack(l.today), l.progress.totals.lessons, l.progress.totals.listenedSec, l.knownWords,
        l.person.progress.filter { !it.done && it.positionMs >= HEARD * 1000L }.sortedByDescending { it.updatedAt }.mapNotNull { l.ui(it.videoId) }.filter { !it.done }.take(BEGUN),
        shown.map { (name, m) -> SubjectTime(name, m * 60, m.toFloat() / shown.first().second) }, days,
    )
}

/** Below this, it was only opened by mistake. */
private const val HEARD = 60
private const val BEGUN = 3
private const val SUBJECTS_SHOWN = 5

class ThreadModel(private val learner: Learner) : ViewModel() {
    val state: StateFlow<ThreadUi> = combine(learner.now, learner.broken) { now, broken ->
        if (now != null) threadUi(now) else ThreadUi(if (broken) Phase.BROKEN else Phase.LOADING, learner.today())
    }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThreadUi(today = learner.today()))
}
