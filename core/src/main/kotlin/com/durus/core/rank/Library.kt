package com.durus.core.rank

/** Progress of one video. [group] comes from the saved copy, so it works when the catalogue lost the video. */
data class Watched(
    val videoId: String,
    val positionMs: Long,
    val done: Boolean,
    val updatedAt: Long = 0,
    val group: String? = null,
)

/** A video the person kept (plan or "Plus tard") or dismissed. */
data class VideoRef(val videoId: String, val group: String? = null)

/**
 * The catalogue crossed with what the person did. Every "already seen" question is answered here, for the whole
 * duplicate group. [snapshots] are saved copies of videos missing from [videos]: found by id, never recommended.
 */
class Library(
    videos: List<RankedVideo>,
    watched: List<Watched> = emptyList(),
    kept: List<VideoRef> = emptyList(),
    dismissed: List<VideoRef> = emptyList(),
    snapshots: List<RankedVideo> = emptyList(),
) {
    val videos: List<RankedVideo>
    val watched: List<Watched> = watched
    private val byId = HashMap<String, RankedVideo>((videos.size + snapshots.size) * 2)
    private val doneKeys = HashSet<String>()
    private val seenKeys = HashSet<String>()
    private val keptKeys = HashSet<String>()
    private val dismissedKeys = HashSet<String>()

    init {
        this.videos = videos.filter { byId.putIfAbsent(it.id, it) == null }
        snapshots.forEach { byId.putIfAbsent(it.id, it) }
        for (w in watched) {
            if (w.done) mark(doneKeys, w.videoId, w.group)
            if (w.done || w.positionMs > STARTED_MS) mark(seenKeys, w.videoId, w.group)
        }
        kept.forEach { mark(keptKeys, it.videoId, it.group) }
        dismissed.forEach { mark(dismissedKeys, it.videoId, it.group) }
    }

    /** The group may be known to the saved copy, to today's catalogue, or to both. */
    private fun mark(into: HashSet<String>, id: String, group: String?) {
        into += id
        if (group != null) into += group
        byId[id]?.let { into += it.key }
    }

    fun find(id: String): RankedVideo? = byId[id]

    private fun HashSet<String>.has(v: RankedVideo) = v.key in this || v.id in this
    fun isDone(v: RankedVideo) = doneKeys.has(v)

    /** More than one minute watched, or finished, in any copy. */
    fun isSeen(v: RankedVideo) = seenKeys.has(v)
    fun isBegun(v: RankedVideo) = isSeen(v) && !isDone(v)
    fun isKept(v: RankedVideo) = keptKeys.has(v)
    fun isDismissed(v: RankedVideo) = dismissedKeys.has(v)
    fun isFresh(v: RankedVideo) = !isSeen(v) && !isKept(v) && !isDismissed(v)

    /** What may be recommended: never seen, kept or dismissed, one copy per group. */
    val fresh: List<RankedVideo> by lazy {
        // A group is out as soon as one of its copies is, even when only that copy's id was marked.
        val out = HashSet<String>()
        for (v in this.videos) if (!isFresh(v)) out += v.key
        onePerGroup(this.videos.filter { it.key !in out })
    }

    /** The lessons of a book in one channel; null when there is none. */
    fun track(key: SeriesKey): SeriesTrack? =
        SeriesTrack.build(key, videos.filter { it.book == key.book && it.channel == key.channel }).takeIf { it.lessons.isNotEmpty() }

    companion object {
        /** Below this, a video was only opened by mistake. */
        const val STARTED_MS = 60_000L
    }
}
