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
    companion object {
        const val COLUMNS = "v.id, v.channel_id, v.duration_s, v.published_at, v.visual, v.book_id, v.lesson_no, v.level, v.dup_group, v.subjects, v.tr"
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
    /** What shows the scholar first, then the newest; no recitation. */
    @Query(
        """SELECT v.id, v.channel_id, v.duration_s, v.published_at, v.visual, v.book_id, v.lesson_no, v.level, v.dup_group, v.subjects, v.tr
           FROM video v WHERE v.extra = 0 AND v.channel_id = :channel AND (v.kind IS NULL OR v.kind <> 'r')
           ORDER BY CASE v.visual WHEN 'V' THEN 0 WHEN 'T' THEN 2 ELSE 1 END, v.published_at DESC, v.id LIMIT :limit""",
    )
    fun bestOf(channel: String, limit: Int): List<LightVideo>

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
