package com.durus.core.rank

import com.durus.core.progress.dayOf
import com.durus.core.util.Clock
import java.time.ZoneId
import java.util.PriorityQueue

/** What the person likes. Stays on the phone. [language]: the one they read, for translated channels. */
data class Taste(
    val followedScholars: Set<String> = emptySet(),
    val likedSubjects: Set<String> = emptySet(),
    val language: String? = null,
    /** How easy each lesson is for this person ([com.durus.core.words.KnownShare.place]); a lesson that is absent has no reliable number. */
    val easePlaces: Map<String, Int> = emptyMap(),
) {
    /** Smallest first. All equal while nothing is known. */
    fun ease(videoId: String): Int = easePlaces[videoId] ?: com.durus.core.words.KnownShare.UNKNOWN_PLACE
}

/** `score(video)` of EXPERIENCE §6. Ages are whole local days, so the order moves once a day at most. */
class Scorer(private val library: Library, private val taste: Taste, clock: Clock, private val zone: ZoneId) {
    private val today = dayOf(clock.now(), zone).toEpochDay()
    private val tooOldSec = clock.now() / 1000 - 367 * 86_400L

    fun score(v: RankedVideo): Double {
        var s = 100.0 * (2 - v.visual.rank)
        if (v.scholar != null && v.scholar in taste.followedScholars) s += 20
        if (v.subjects.any { it in taste.likedSubjects }) s += 15
        if (taste.language != null && taste.language in v.languages) s += 10
        s += 8 * freshness(v)
        if (library.isSeen(v)) s -= 30
        if (library.isDismissed(v)) s -= 1000
        return s
    }

    /** 1 today, 0 after a year. An unknown date gets nothing and stays unknown. */
    fun freshness(v: RankedVideo): Double {
        val date = v.date ?: return 0.0
        if (date < tooOldSec) return 0.0 // most of the catalogue: no calendar work
        val age = (today - dayOf(date * 1000, zone).toEpochDay()).coerceAtLeast(0)
        return (1 - age / 365.0).coerceAtLeast(0.0)
    }

    /**
     * The easiest first when [easeFirst] (inside one subject, EXPERIENCE-3 §5.4); else ease only separates equal scores.
     * Best score, then (in the evening) the shortest, then the newest, then the id: never a random order.
     * With [limit], only the first ones are kept in order, which avoids sorting the whole catalogue for one card.
     */
    fun sort(
        videos: List<RankedVideo>,
        shortestFirst: Boolean = false,
        limit: Int = Int.MAX_VALUE,
        easeFirst: Boolean = false,
        tier: (RankedVideo) -> Int = { 0 },
    ): List<RankedVideo> {
        val order = Comparator<Row> { a, b ->
            var c = a.tier.compareTo(b.tier)
            if (c == 0 && easeFirst) c = a.ease.compareTo(b.ease)
            if (c == 0) c = b.score.compareTo(a.score)
            if (c == 0) c = a.ease.compareTo(b.ease)
            if (c == 0 && shortestFirst) c = (a.v.length ?: Int.MAX_VALUE).compareTo(b.v.length ?: Int.MAX_VALUE)
            if (c == 0) c = (b.v.date ?: Long.MIN_VALUE).compareTo(a.v.date ?: Long.MIN_VALUE)
            if (c == 0) c = a.v.id.compareTo(b.v.id)
            c
        }
        if (limit >= videos.size) return videos.map { row(it, tier) }.sortedWith(order).map { it.v }
        if (limit <= 0) return emptyList()
        val worstFirst = PriorityQueue(limit + 1, order.reversed())
        for (v in videos) {
            val row = row(v, tier)
            if (worstFirst.size < limit) {
                worstFirst += row
            } else if (order.compare(row, worstFirst.peek()) < 0) {
                worstFirst.poll()
                worstFirst += row
            }
        }
        return worstFirst.sortedWith(order).map { it.v }
    }

    private fun row(v: RankedVideo, tier: (RankedVideo) -> Int) = Row(v, score(v), tier(v), taste.ease(v.id))
    private class Row(val v: RankedVideo, val score: Double, val tier: Int, val ease: Int)
}

/**
 * A list to show (Explorer): filtered, one copy per group, best first. Seen videos sink a little, dismissed ones go last.
 * Lessons of one book keep the places the score gave them, but fill them in lesson order.
 */
fun rank(
    library: Library,
    taste: Taste,
    clock: Clock,
    zone: ZoneId,
    filter: (RankedVideo) -> Boolean = { true },
): List<RankedVideo> {
    val sorted = Scorer(library, taste, clock, zone).sort(onePerGroup(library.videos.filter(filter)))
    return keepLessonOrder(sorted, library)
}

private fun keepLessonOrder(sorted: List<RankedVideo>, library: Library): List<RankedVideo> {
    val places = HashMap<SeriesKey, ArrayList<Int>>()
    sorted.forEachIndexed { i, v ->
        val series = v.series
        if (series != null && v.lesson != null && !library.isDismissed(v)) places.getOrPut(series) { ArrayList() } += i
    }
    val out = ArrayList(sorted)
    for (at in places.values) {
        if (at.size < 2) continue
        val lessons = at.map { sorted[it] }.sortedWith(lessonOrder)
        at.forEachIndexed { n, place -> out[place] = lessons[n] }
    }
    return out
}

internal val lessonOrder: Comparator<RankedVideo> =
    compareBy<RankedVideo> { it.lesson ?: Int.MAX_VALUE }.thenBy { it.playlistPos ?: Int.MAX_VALUE }.thenBy { it.id }
