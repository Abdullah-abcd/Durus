package com.durus.core.rec

import com.durus.core.plan.PlanItem
import com.durus.core.plan.Planner
import com.durus.core.progress.dayOf
import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Scorer
import com.durus.core.rank.SeriesTrack
import com.durus.core.rank.Taste
import com.durus.core.util.Clock
import java.time.Instant
import java.time.ZoneId

/** Why this card, in the order of EXPERIENCE §7.3. */
enum class TodayReason { RESUME, PLANNED, NEXT_LESSON, LATER, SUGGESTED, WELCOME }

/** [resumeAtMs] is set when the video was begun (any reason): the button says "Reprendre". */
data class TodayCard(val video: RankedVideo, val reason: TodayReason, val resumeAtMs: Long? = null)

/** The card of the day is [first]; "Autre chose" is [after] the one on screen, back to the start at the end. */
data class TodayQueue(val cards: List<TodayCard>) {
    val first: TodayCard? get() = cards.firstOrNull()

    fun after(videoId: String): TodayCard? {
        val at = cards.indexOfFirst { it.video.id == videoId }
        return if (cards.isEmpty()) null else cards[(at + 1) % cards.size]
    }
}

private const val EVENING_HOUR = 21

/**
 * One lesson for tonight. No finished lesson, no lesson twice (all copies count as one). [library] must know every
 * planned video as kept, or a lesson planned for Friday could be suggested tonight.
 *
 * Suggestions first follow the rule of §7.3 (liked subject, not longer than usual, scholar filmed). When that gives too
 * few, the subject is dropped first, then the picture, then the length: the card is never empty while something is
 * left. [welcome], the lesson shipped with the app, is used only when there is nothing else, even if it was seen.
 */
fun todayQueue(
    library: Library,
    taste: Taste,
    plan: List<PlanItem>,
    /** Followed books, the most recently used first. */
    followed: List<SeriesTrack>,
    usualDurationSec: Int,
    clock: Clock,
    zone: ZoneId,
    welcome: RankedVideo? = null,
    limit: Int = 30,
): TodayQueue {
    val now = clock.now()
    val today = dayOf(now, zone)
    val evening = Instant.ofEpochMilli(now).atZone(zone).hour >= EVENING_HOUR
    val progress = library.watched.associateBy { it.videoId }
    val cards = ArrayList<TodayCard>()
    val shown = HashSet<String>()

    fun add(v: RankedVideo?, reason: TodayReason) {
        if (v == null || cards.size >= limit || library.isDone(v) || library.isDismissed(v) || !shown.add(v.key)) return
        val at = progress[v.id]?.positionMs?.takeIf { it > Library.STARTED_MS }
        cards += TodayCard(v, reason, at)
    }

    /** At equal place in the evening, the shortest first. */
    fun <T> List<T>.ordered(place: Comparator<T>, id: (T) -> String): List<T> {
        val length = { x: T -> library.find(id(x))?.length ?: Int.MAX_VALUE }
        return sortedWith(if (evening) place.thenBy(length).thenBy(id) else place.thenBy(id))
    }

    library.watched.filter { !it.done && it.positionMs > Library.STARTED_MS }
        .ordered(compareByDescending { it.updatedAt }) { it.videoId }
        .firstNotNullOfOrNull { w -> library.find(w.videoId)?.takeIf { !library.isDone(it) && !library.isDismissed(it) } }
        .let { add(it, TodayReason.RESUME) }

    plan.filter { it.todo && it.day != null && it.day <= today }
        .ordered(compareBy<PlanItem> { it.day }.thenBy { it.ord }) { it.videoId }
        .forEach { add(library.find(it.videoId), TodayReason.PLANNED) }

    followed.forEach { add(it.firstTodo(library), TodayReason.NEXT_LESSON) }

    Planner.laterOldestFirst(plan).ordered(compareBy { it.createdAt }) { it.videoId }
        .forEach { add(library.find(it.videoId), TodayReason.LATER) }

    if (cards.size < limit) {
        val scorer = Scorer(library, taste, clock, zone)
        scorer.sort(library.fresh, shortestFirst = evening, limit = limit + cards.size, easeFirst = true) { v ->
            val fits = v.length.let { it != null && it <= usualDurationSec }
            when {
                !fits -> 3
                v.visual.rank != 0 -> 2
                v.subjects.none { it in taste.likedSubjects } -> 1
                else -> 0
            }
        }.forEach { add(it, TodayReason.SUGGESTED) }
    }
    if (cards.isEmpty() && welcome != null) cards += TodayCard(welcome, TodayReason.WELCOME)
    return TodayQueue(cards)
}
