package com.durus.core.discover

import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.rank.Library
import com.durus.core.rec.Interest
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow

enum class GestureKind { KEEP, DISMISS }

/** « Garder » or « ✕ » on a video. An undone gesture is simply no longer in the list. */
data class Gesture(val videoId: String, val kind: GestureKind, val day: LocalDate)

/** What the draw learns, from clear gestures only: never from the time spent looking at a card (EXPERIENCE-2 §2.3). */
object Gestures {
    const val KEEP_WORTH = 5.0
    private const val DISMISSALS = 3
    private const val WITHIN_DAYS = 14L
    private const val QUIET_DAYS = 30L

    /**
     * Minutes of the lessons watched for half or more, plus 5 for each « Garder »; both fade by 3 % a day.
     * A lesson of unknown length counts once it is finished.
     */
    fun interest(
        journal: List<JournalEntry>,
        gestures: List<Gesture>,
        library: Library,
        today: LocalDate,
    ): Map<String, Double> {
        val half = library.watched.filter { w ->
            w.done || library.find(w.videoId)?.length?.let { w.positionMs >= it * 500L } == true
        }.mapTo(HashSet()) { it.videoId }
        journal.forEach { if (it.type == JournalType.LESSON_DONE) half += it.ref }
        val subjects = { id: String -> library.find(id)?.subjects.orEmpty() }
        val out = HashMap(Interest.bySubject(journal.filter { it.ref in half }, today, subjects))
        for (g in gestures) {
            if (g.kind != GestureKind.KEEP) continue
            val age = ChronoUnit.DAYS.between(g.day, today).coerceAtLeast(0)
            subjects(g.videoId).distinct().forEach { out.merge(it, KEEP_WORTH * Interest.DAILY_DECAY.pow(age.toDouble()), Double::plus) }
        }
        return out
    }

    /**
     * Subjects drawn half as often: 3 « ✕ » within 14 days, for the 30 days after the third one. Never zero: the subject
     * comes back by itself.
     */
    fun quieter(gestures: List<Gesture>, today: LocalDate, subjectsOf: (String) -> List<String>): Set<String> {
        val days = HashMap<String, MutableList<LocalDate>>()
        gestures.filter { it.kind == GestureKind.DISMISS }.distinctBy { it.videoId }.forEach { g ->
            subjectsOf(g.videoId).distinct().forEach { days.getOrPut(it) { ArrayList() } += g.day }
        }
        return days.filterValues { list ->
            list.sorted().windowed(DISMISSALS).any { w ->
                w.first().plusDays(WITHIN_DAYS) > w.last() && w.last().plusDays(QUIET_DAYS) > today
            }
        }.keys
    }
}
