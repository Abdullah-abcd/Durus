package com.durus.core.rank

/** What the picture shows, measured by the catalogue. Lower [rank] comes first (EXPERIENCE §6). */
enum class Visual(val code: String, val rank: Int) {
    /** The scholar is filmed. The only class that gets the label "On voit le savant". */
    SCHOLAR("V", 0),
    F("F", 1),
    P("P", 1),
    /** Not measured: treated as the middle, never hidden. */
    UNKNOWN("?", 1),
    FIXED_TEXT("T", 2);

    companion object {
        fun of(code: String?): Visual = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

/** A book explained in one channel. A suite never crosses to another channel. */
data class SeriesKey(val channel: String, val book: String)

/** Only what ranking needs. A null field means "unknown": nothing is ever filled in for it. */
data class RankedVideo(
    val id: String,
    val channel: String,
    val scholar: String? = null,
    val visual: Visual = Visual.UNKNOWN,
    val durationSec: Int? = null,
    /** Seconds since 1970 (field `p` of the catalogue). */
    val publishedAtSec: Long? = null,
    val book: String? = null,
    val lesson: Int? = null,
    val level: Int? = null,
    val subjects: List<String> = emptyList(),
    /** Duplicate group (field `g`): the id of its best copy. */
    val group: String? = null,
    val languages: List<String> = emptyList(),
    val playlist: String? = null,
    val playlistPos: Int? = null,
    val officialChannel: Boolean = false,
) {
    /** Two videos with the same key are the same lesson. */
    val key: String get() = group ?: id
    val series: SeriesKey? get() = book?.let { SeriesKey(channel, it) }
    val length: Int? get() = durationSec?.takeIf { it > 0 }
    val date: Long? get() = publishedAtSec?.takeIf { it > 0 }

    fun sharesSubject(other: RankedVideo) = subjects.any { it in other.subjects }
}

/** The one copy shown for a group: scholar filmed, then his official channel, then the longest, then the id. */
val bestCopyFirst: Comparator<RankedVideo> =
    compareBy<RankedVideo> { it.visual.rank }
        .thenBy { !it.officialChannel }
        .thenByDescending { it.length ?: 0 }
        .thenBy { it.id }

/** One copy per duplicate group, at the place where the group first appears. */
fun onePerGroup(videos: Iterable<RankedVideo>): List<RankedVideo> {
    val best = LinkedHashMap<String, RankedVideo>()
    for (v in videos) {
        val old = best[v.key]
        if (old == null || bestCopyFirst.compare(v, old) < 0) best[v.key] = v
    }
    return ArrayList(best.values)
}
