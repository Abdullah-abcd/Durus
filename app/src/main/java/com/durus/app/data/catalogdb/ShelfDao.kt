package com.durus.app.data.catalogdb

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery

/** A video without its texts: thousands of them stay in memory to be ranked. */
data class LightVideo(
    val id: String,
    @ColumnInfo(name = "channel_id") val channelId: String,
    @ColumnInfo(name = "duration_s") val durationS: Int?,
    @ColumnInfo(name = "published_at") val publishedAt: Long?,
    val visual: String?,
    @ColumnInfo(name = "book_id") val bookId: String?,
    @ColumnInfo(name = "lesson_no") val lessonNo: Int?,
    val level: Int?,
    @ColumnInfo(name = "dup_group") val dupGroup: String?,
    val subjects: String,
    val tr: String,
) {
    /** As [LINE]. */
    fun writeTo(w: Appendable) {
        w.append(id).append(NEXT_CELL).append(channelId).append(NEXT_CELL)
        for (x in arrayOf<Any?>(durationS, publishedAt, visual, bookId, lessonNo, level, dupGroup)) { if (x != null) w.append(x.toString()); w.append(NEXT_CELL) }
        w.append(subjects).append(NEXT_CELL).append(tr)
    }

    companion object {
        const val COLUMNS = "v.id, v.channel_id, v.duration_s, v.published_at, v.visual, v.book_id, v.lesson_no, v.level, v.dup_group, v.subjects, v.tr"
        /** The same columns, in one text. */
        const val LINE = "v.id || char(31) || v.channel_id || char(31) || ifnull(v.duration_s, '') || char(31) || ifnull(v.published_at, '') || char(31) || ifnull(v.visual, '') || char(31) || " +
            "ifnull(v.book_id, '') || char(31) || ifnull(v.lesson_no, '') || char(31) || ifnull(v.level, '') || char(31) || ifnull(v.dup_group, '') || char(31) || v.subjects || char(31) || v.tr"
        const val NEXT_LINE = '\u001E'
        private const val CELLS = 11
        private const val NEXT_CELL = '\u001F'

        /** What [ShelfDao.bestOf] says, after its first [from] letters. Neither separator can be in an id, nor written as such in JSON. */
        fun lines(text: String?, from: Int = 0): List<LightVideo> {
            if (text.isNullOrEmpty()) return emptyList()
            val all = ArrayList<LightVideo>()
            var at = from
            // From one lesson to the next, the channel, the subjects or the languages are often the same: the same text then, not a copy.
            val last = arrayOfNulls<String>(CELLS)
            fun cell(n: Int): String {
                var end = at
                while (end < text.length) { val c = text[end]; if (c == NEXT_CELL || c == NEXT_LINE) break; end++ }
                val before = last[n]
                val now = if (before != null && before.length == end - at && text.startsWith(before, at)) before else text.substring(at, end).also { last[n] = it }
                at = end + 1
                return now
            }
            fun orNull(n: Int) = cell(n).ifEmpty { null }
            while (at < text.length) all += LightVideo(
                cell(0), cell(1), cell(2).toIntOrNull(), cell(3).toLongOrNull(), orNull(4), orNull(5), cell(6).toIntOrNull(), cell(7).toIntOrNull(), orNull(8), cell(9), cell(10),
            )
            return all
        }
    }
}

data class VideoTitle(
    val id: String,
    @ColumnInfo(name = "channel_id") val channelId: String,
    val title: String,
    @ColumnInfo(name = "title_fr") val titleFr: String?,
    @ColumnInfo(name = "duration_s") val durationS: Int?,
    @ColumnInfo(name = "published_at") val publishedAt: Long?,
)

/** Reading for the screens that rank and filter (Explorer and the pages behind it). Extra videos are never here. */
@Dao
interface ShelfDao {
    /**
     * What shows the scholar first, then the newest; no recitation. All in ONE text, to be read with [LightVideo.lines]. Explorer takes tens of thousands of them: asked cell by
     * cell (11 in each), a phone spends its time between SQLite and Kotlin.
     */
    @Query(
        """SELECT group_concat(line, char(30)) FROM (
           SELECT """ + LightVideo.LINE + """ AS line
           FROM video v WHERE v.extra = 0 AND v.channel_id = :channel AND (v.kind IS NULL OR v.kind <> 'r')
           ORDER BY CASE v.visual WHEN 'V' THEN 0 WHEN 'T' THEN 2 ELSE 1 END, v.published_at DESC, v.id LIMIT :limit)""",
    )
    fun bestOf(channel: String, limit: Int): String?

    /** What is new since [from], as [bestOf]. A text of 5 000 lessons is about 400 KB; Android refuses 2 MB. */
    @Query(
        """SELECT group_concat(line, char(30)) FROM (
           SELECT """ + LightVideo.LINE + """ AS line
           FROM video v WHERE v.extra = 0 AND v.published_at > :from AND (v.kind IS NULL OR v.kind <> 'r') ORDER BY v.published_at DESC LIMIT :limit)""",
    )
    fun newSince(from: Long, limit: Int): String?

    /** All of them, a part of the table at a time, in the order of the disk: for a catalogue of ordinary size, much faster than channel by channel. */
    @Query(
        "SELECT group_concat(" + LightVideo.LINE + ", char(30)) FROM video v WHERE v.row > :after AND v.row <= :to AND v.extra = 0 AND (v.kind IS NULL OR v.kind <> 'r')",
    )
    fun part(after: Int, to: Int): String?

    /** Never the same twice: a lesson added since gives another number. */
    @Query("SELECT max(row) FROM video") fun lastRow(): Int?

    /** A query of `PublishedLessons`: only [LightVideo.COLUMNS], values always as arguments. */
    @RawQuery fun find(query: SupportSQLiteQuery): List<LightVideo>

    @Query("SELECT id, channel_id, title, title_fr, duration_s, published_at FROM video WHERE id IN (:ids) AND extra = 0")
    fun titles(ids: List<String>): List<VideoTitle>

    @Query("SELECT * FROM channel_scholar ORDER BY rowid") fun channelScholars(): List<ChannelScholarRow>
    @Query("SELECT * FROM series ORDER BY id") fun series(): List<SeriesRow>
    @Query("SELECT compilation_id AS id, COUNT(*) AS parts, SUM(end_s - start_s) AS seconds, MIN(CASE WHEN ord = 0 THEN video_id END) AS firstVideo FROM compilation_segment GROUP BY compilation_id")
    fun compilationSizes(): List<CompilationSize>
}

data class CompilationSize(val id: String, val parts: Int, val seconds: Int, val firstVideo: String?)
