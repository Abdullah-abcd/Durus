package com.durus.core.rec

import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Scorer
import com.durus.core.rank.SeriesTrack
import com.durus.core.rank.Taste
import com.durus.core.util.Clock
import java.time.ZoneId

/** "La suite". [countdownSec] is set only inside a book: nothing else ever starts by itself. */
data class NextUp(val video: RankedVideo, val countdownSec: Int? = null)

/** The three blocks at the end of a video (EXPERIENCE §7.2, EXPERIENCE-2 §2.4). A block with nothing true to say is empty. */
data class AfterVideo(val next: NextUp?, val further: List<RankedVideo>, val complement: List<RankedVideo>) {
    val all: List<RankedVideo> get() = listOfNotNull(next?.video) + further + complement
}

const val COUNTDOWN_SEC = 8
private const val PER_BLOCK = 2

/**
 * Never a seen, kept or dismissed video, never twice the same lesson in the three blocks, never twice the same channel
 * in a block. One exception: the next lesson of the book is offered even when it is in the plan, because the plan
 * holds it for that very reason.
 *
 * [near]: the fixed table subject → neighbouring subjects, from the catalogue.
 */
fun afterVideo(
    current: RankedVideo,
    library: Library,
    taste: Taste,
    near: Map<String, List<String>>,
    clock: Clock,
    zone: ZoneId,
    track: SeriesTrack? = current.series?.let(library::track),
): AfterVideo {
    val scorer = Scorer(library, taste, clock, zone)
    val shown = hashSetOf(current.key, current.id)
    val pool = library.fresh.filter { it.key !in shown && it.id != current.id }

    val inBook = track?.let { nextLesson(it, current, library) } ?: BookStep.None
    val next = when (inBook) {
        is BookStep.Next -> NextUp(inBook.video, COUNTDOWN_SEC)
        // The next lesson is half watched: it waits as "Reprendre". Never jump over it inside the same book.
        BookStep.Begun -> followUp(current, library, pool.filter { it.series != current.series }, scorer, skipBook = true)
        BookStep.None -> followUp(current, library, pool, scorer, skipBook = false)
    }
    next?.let { shown += it.video.key }

    fun block(accept: (RankedVideo) -> Boolean): List<RankedVideo> {
        val channels = HashSet<String>()
        // Once some lessons have a known difficulty: the subject itself, then its neighbours, and inside each the easiest.
        val tier = { v: RankedVideo -> if (taste.easePlaces.isEmpty() || v.sharesSubject(current)) 0 else 1 }
        return scorer.sort(pool.filter { it.key !in shown && accept(it) }, easeFirst = true, tier = tier)
            .asSequence().filter { channels.add(it.channel) }.take(PER_BLOCK).toList()
            .onEach { shown += it.key }
    }

    val further = block { goesFurther(it, current) }
    val neighbours = neighbours(current, near)
    val complement = block { completes(it, current, neighbours) }
    return AfterVideo(next, further, complement)
}

/** « Plus loin »: same subject, longer or one level up. The rest of the same book is the job of « La suite ». */
internal fun goesFurther(v: RankedVideo, current: RankedVideo): Boolean {
    val length = current.length
    val level = current.level
    return v.sharesSubject(current) && (current.series == null || v.series != current.series) &&
        ((length != null && (v.length ?: 0) > length) || (level != null && v.level == level + 1))
}

/** « Pour compléter » (EXPERIENCE-2 §2.4): the same subject or a neighbouring one, by another scholar. */
internal fun completes(v: RankedVideo, current: RankedVideo, neighbours: Set<String>): Boolean =
    anotherScholar(v, current) && (v.sharesSubject(current) || v.subjects.any(neighbours::contains))

internal fun neighbours(current: RankedVideo, near: Map<String, List<String>>): Set<String> =
    current.subjects.flatMap { near[it].orEmpty() }.toSet() - current.subjects.toSet()

private sealed interface BookStep {
    data class Next(val video: RankedVideo) : BookStep
    data object Begun : BookStep
    data object None : BookStep
}

private fun nextLesson(track: SeriesTrack, current: RankedVideo, library: Library): BookStep {
    val at = track.indexOf(current)
    if (at < 0) return BookStep.None
    for (lesson in track.lessons.drop(at + 1)) {
        val v = lesson.video ?: continue
        if (v.key == current.key || library.isDone(v) || library.isDismissed(v)) continue
        return if (library.isBegun(v)) BookStep.Begun else BookStep.Next(v)
    }
    return BookStep.None
}

/** Next in the playlist, else the best of the same scholar on the same subject. */
private fun followUp(
    current: RankedVideo,
    library: Library,
    pool: List<RankedVideo>,
    scorer: Scorer,
    skipBook: Boolean,
): NextUp? {
    val pos = current.playlistPos
    val inPlaylist = if (current.playlist == null || pos == null) null else library.videos
        .filter { it.playlist == current.playlist && (it.playlistPos ?: -1) > pos && it.key != current.key && library.isFresh(it) }
        .filter { !skipBook || it.series != current.series }
        .minWithOrNull(compareBy<RankedVideo> { it.playlistPos }.thenBy { it.id })
    val found = inPlaylist
        ?: scorer.sort(pool.filter { it.scholar != null && it.scholar == current.scholar && it.sharesSubject(current) }, easeFirst = true).firstOrNull()
    return found?.let { NextUp(it) }
}

/** An unknown scholar is never presented as "another scholar". */
private fun anotherScholar(v: RankedVideo, current: RankedVideo): Boolean =
    v.scholar != null && if (current.scholar != null) v.scholar != current.scholar else v.channel != current.channel
