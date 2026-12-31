package com.durus.core.rec

import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.SeriesTrack
import com.durus.core.rank.Taste
import com.durus.core.util.Clock
import java.time.ZoneId

/** How the lesson that has just ended was opened. */
enum class OpenedFrom {
    /** The card of the day, « Mon fil », a followed book. */
    PLAN,

    /** The next lesson of the same book: it is neither the plan nor a jump elsewhere. */
    BOOK_NEXT,

    /** A line of « À partir de cette leçon ». */
    RECOMMENDED,

    /** The draw, a search, a subject. */
    ELSEWHERE,
}

/** Lessons finished in a row through the recommendations. Any other opening starts again from zero. */
@JvmInline
value class Chain(val length: Int = 0) {
    fun finished(from: OpenedFrom): Chain = when (from) {
        OpenedFrom.RECOMMENDED -> Chain(length + 1)
        OpenedFrom.BOOK_NEXT -> this
        OpenedFrom.PLAN, OpenedFrom.ELSEWHERE -> Chain()
    }

    val planFirst: Boolean get() = length >= MAX

    companion object {
        const val MAX = 3
    }
}

/** « À partir de cette leçon »: 5 lines at most, [event] first. */
data class UnderVideo(
    /** The block named after the event, when the lesson was opened from the card of an event (§5.2). 2 at most. */
    val event: List<RankedVideo>,
    val next: NextUp?,
    val further: List<RankedVideo>,
    val complement: List<RankedVideo>,
    /** « Ton plan : … », null when nothing is planned or when it is the lesson that has just ended. */
    val plan: TodayCard?,
    /** Show [plan] above the recommendations. */
    val planFirst: Boolean,
) {
    val all: List<RankedVideo> get() = event + listOfNotNull(next?.video) + further + complement
}

const val UNDER_VIDEO_MAX = 5

/**
 * What is below a video, and at its end. Never a seen video, never the same lesson twice, never more than 5 lines.
 * [today] is the queue of the day: only what the person planned or follows counts as « ton plan ».
 */
fun underVideo(
    current: RankedVideo,
    library: Library,
    taste: Taste,
    near: Map<String, List<String>>,
    clock: Clock,
    zone: ZoneId,
    chain: Chain = Chain(),
    today: TodayQueue = TodayQueue(emptyList()),
    event: List<RankedVideo> = emptyList(),
    track: SeriesTrack? = current.series?.let(library::track),
): UnderVideo {
    val after = afterVideo(current, library, taste, near, clock, zone, track)
    val first = event.filter { it.key != current.key && library.isFresh(it) }.distinctBy { it.key }.take(2)
    val shown = first.mapTo(HashSet()) { it.key }
    var room = UNDER_VIDEO_MAX - first.size
    fun List<RankedVideo>.fit() = filter { room > 0 && shown.add(it.key) }.take(room).also { room -= it.size }
    val next = after.next?.takeIf { listOf(it.video).fit().isNotEmpty() }
    val further = after.further.fit()
    val complement = after.complement.fit()
    val plan = today.cards.firstOrNull {
        it.reason in PLAN && it.video.key != current.key
    }
    return UnderVideo(first, next, further, complement, plan, chain.planFirst && plan != null)
}

private val PLAN = setOf(TodayReason.RESUME, TodayReason.PLANNED, TodayReason.NEXT_LESSON)
