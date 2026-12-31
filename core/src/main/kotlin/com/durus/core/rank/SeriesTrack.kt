package com.durus.core.rank

/** One line of a followed book. [video] null = "leçon 12 introuvable": shown, never hidden. */
data class Lesson(val number: Int?, val video: RankedVideo?)

data class BookProgress(val done: Int, val total: Int, val missing: Int) {
    val finished get() = total > 0 && done == total
}

/** The lessons of one book in one channel, in order (EXPERIENCE §5.4). */
data class SeriesTrack(val key: SeriesKey, val lessons: List<Lesson>) {
    val videos: List<RankedVideo> get() = lessons.mapNotNull { it.video }

    /** "Leçon suivante": the first one not finished. */
    fun firstTodo(library: Library): RankedVideo? = videos.firstOrNull { !library.isDone(it) && !library.isDismissed(it) }

    fun progress(library: Library) =
        BookProgress(videos.count { library.isDone(it) }, videos.size, lessons.count { it.video == null })

    fun indexOf(v: RankedVideo): Int {
        val same = lessons.indexOfFirst { it.video?.id == v.id }
        if (same >= 0) return same
        val copy = lessons.indexOfFirst { it.video?.key == v.key }
        return if (copy >= 0 || v.lesson == null) copy else lessons.indexOfFirst { it.number == v.lesson }
    }

    companion object {
        /** A bigger jump is a number read wrongly in a title (a year, a page), not that many lost lessons. */
        const val MAX_GAP = 50

        /**
         * The playlist with most lessons is preferred; numbered lessons outside it only fill what it lacks.
         * Without numbers the playlist order is kept. A lesson with neither has no known place and is left out.
         */
        fun build(key: SeriesKey, members: List<RankedVideo>): SeriesTrack {
            val playlist = members.filter { it.playlist != null && it.playlistPos != null }
                .groupBy { it.playlist!! }.entries
                .sortedWith(compareByDescending<Map.Entry<String, List<RankedVideo>>> { it.value.size }.thenBy { it.key })
                .firstOrNull()?.value.orEmpty()
                .sortedWith(compareBy<RankedVideo> { it.playlistPos }.thenBy { it.id })
                .distinctBy { it.key }
            val numbered = playlist.mapNotNull { it.lesson }
            val usable = numbered.size == playlist.size && numbered.toSet().size == playlist.size
            if (!usable) return SeriesTrack(key, playlist.map { Lesson(it.lesson, it) })

            val byNumber = playlist.associateByTo(HashMap()) { it.lesson!! }
            val taken = playlist.mapTo(HashSet()) { it.key }
            for (v in members.sortedWith(bestCopyFirst)) {
                val n = v.lesson ?: continue
                if (n !in byNumber && taken.add(v.key)) byNumber[n] = v
            }
            val out = ArrayList<Lesson>()
            var last = 0
            for (n in byNumber.keys.sorted()) {
                if (n - last - 1 in 1..MAX_GAP) for (gap in last + 1 until n) out += Lesson(gap, null)
                out += Lesson(n, byNumber[n])
                last = n
            }
            return SeriesTrack(key, out)
        }
    }
}
