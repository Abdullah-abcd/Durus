package com.durus.core.discover

import com.durus.core.progress.dayOf
import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Taste
import com.durus.core.rank.onePerGroup
import com.durus.core.rank.rank
import com.durus.core.util.Clock
import java.time.ZoneId
import kotlinx.serialization.Serializable

/** The last time a subject was opened: the date of its newest lesson then, so that one published before but received after still shows. */
@Serializable
data class SubjectVisit(val subject: String, val newestSec: Long)

/** « 12 nouvelles cette semaine · 4 vues », and the amber dot. */
data class SubjectLife(val subject: String, val sinceVisit: Int, val thisWeek: Int, val seen: Int, val total: Int) {
    val dot: Boolean get() = sinceVisit > 0
}

/** « Nouveau », « Pas encore vu », « Déjà vu ». Each lesson is in one list only. */
data class SubjectPage(val new: List<RankedVideo>, val unseen: List<RankedVideo>, val seen: List<RankedVideo>)

/**
 * Subjects that live (EXPERIENCE-2 §3). [firstOpenSec]: first start of the app; it stands for the visit of a subject never
 * opened. Copies of one lesson count once, dismissed ones never.
 */
class SubjectsAlive(
    private val library: Library,
    private val clock: Clock,
    private val zone: ZoneId,
    private val firstOpenSec: Long,
    visits: List<SubjectVisit>,
) {
    private val visits = visits.associate { it.subject to it.newestSec }
    private val today = dayOf(clock.now(), zone)
    private val week = today.minusDays(6).atStartOfDay(zone).toEpochSecond()
    private val tomorrow = today.plusDays(1).atStartOfDay(zone).toEpochSecond()

    /** A date in the future is a mistake of the catalogue: it is never « new ». */
    private fun RankedVideo.after(sec: Long) = date.let { it != null && it > sec && it < tomorrow }
    private fun RankedVideo.thisWeek() = after(week - 1)
    private fun since(subject: String) = visits[subject] ?: firstOpenSec

    /** In the order of [subjects]; one pass over the catalogue. */
    fun all(subjects: List<String>): List<SubjectLife> {
        val at = subjects.withIndex().associate { (i, s) -> s to i }
        val counts = Array(subjects.size) { IntArray(4) }
        for (v in onePerGroup(library.videos)) {
            if (v.subjects.isEmpty() || library.isDismissed(v)) continue
            val seen = library.isSeen(v)
            for (s in v.subjects) {
                val c = counts[at[s] ?: continue]
                if (!seen && v.after(since(s))) c[0]++
                if (v.thisWeek()) c[1]++
                if (seen) c[2]++
                c[3]++
            }
        }
        return subjects.mapIndexed { i, s -> counts[i].let { SubjectLife(s, it[0], it[1], it[2], it[3]) } }
    }

    fun page(subject: String, taste: Taste): SubjectPage {
        val sorted = rank(library, taste, clock, zone) { subject in it.subjects && !library.isDismissed(it) }
        val (seen, left) = sorted.partition(library::isSeen)
        val (new, unseen) = left.partition { it.thisWeek() || it.after(since(subject)) }
        return SubjectPage(new, unseen, seen)
    }

    /** To save when the subject is opened, after reading [page]: the dot goes out. */
    fun visit(subject: String): SubjectVisit = SubjectVisit(
        subject,
        library.videos.filter { subject in it.subjects }.mapNotNull { it.date }.filter { it < tomorrow }.maxOrNull()
            .let { maxOf(it ?: 0, since(subject)) },
    )
}
