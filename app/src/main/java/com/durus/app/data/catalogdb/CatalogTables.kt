package com.durus.app.data.catalogdb

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/* The tables of `catalog.db` (docs/refonte/ARCHITECTURE.md §4.4): a copy of the published files, made again when needed. Lists are JSON. */

@Entity(tableName = "channel", indices = [Index("scholar_id")])
data class ChannelRow(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_tr") val nameTr: String?,
    val avatar: String?,
    val official: Boolean?,
    @ColumnInfo(name = "scholar_id") val scholarId: String?,
    val category: String?,
    val langs: String,
    val n: Int?,
    /** The file that the present version names. */
    @ColumnInfo(name = "file_hash") val fileHash: String?,
    /** The file whose videos are in `video`; different or null: to download. */
    @ColumnInfo(name = "loaded_hash") val loadedHash: String?,
)

/** [row] is the number shared with `video_fts`; everything else uses [id]. */
@Entity(
    tableName = "video",
    indices = [
        Index("id", unique = true), Index("channel_id", "published_at"), 
        // « Newest first », without sorting everything. Never put `extra` in front: SQLite then prefers this index to the search and to the channels, 50 times slower (SpeedTest).
        Index("published_at", "id", orders = [Index.Order.DESC, Index.Order.ASC]), Index("book_id", "channel_id", "lesson_no"), Index("dup_group"),
    ],
)
data class VideoRow(
    @PrimaryKey(autoGenerate = true) val row: Int = 0,
    val id: String,
    @ColumnInfo(name = "channel_id") val channelId: String,
    val title: String,
    @ColumnInfo(name = "title_fr") val titleFr: String?,
    @ColumnInfo(name = "duration_s") val durationS: Int?,
    /** Seconds since 1970. */
    @ColumnInfo(name = "published_at") val publishedAt: Long?,
    val kind: String?,
    val visual: String?,
    @ColumnInfo(name = "book_id") val bookId: String?,
    @ColumnInfo(name = "lesson_no") val lessonNo: Int?,
    val level: Int?,
    @ColumnInfo(name = "dup_group") val dupGroup: String?,
    val subjects: String,
    val tr: String,
    @ColumnInfo(name = "human_subs") val humanSubs: Int?,
    @ColumnInfo(name = "rules_ver") val rulesVer: Int?,
    /** Outside the white list: playable only inside its compilations, never found nor listed. */
    val extra: Boolean,
    /** What the search reads: the titles through `TextNorm`. Empty for [extra]. */
    val norm: String,
)

@Fts4(contentEntity = VideoRow::class)
@Entity(tableName = "video_fts")
data class VideoFtsRow(val norm: String)

@Entity(tableName = "video_subject", primaryKeys = ["subject_id", "video_id"], indices = [Index("video_id")])
data class VideoSubjectRow(@ColumnInfo(name = "subject_id") val subjectId: String, @ColumnInfo(name = "video_id") val videoId: String)

@Entity(tableName = "subject")
data class SubjectRow(@PrimaryKey val id: String, val ord: Int, val fr: String, val en: String, val ar: String, val near: String, val picks: String)

@Entity(tableName = "scholar")
data class ScholarRow(
    @PrimaryKey val id: String,
    val ord: Int,
    @ColumnInfo(name = "name_fr") val nameFr: String?,
    @ColumnInfo(name = "name_en") val nameEn: String?,
    @ColumnInfo(name = "name_ar") val nameAr: String?,
    val birth: Int?, val death: Int?, val country: String?, val level: String?,
    /** `Photo` as published; ask `Scholar.shownPhoto` before showing it. */
    val photo: String?,
    val specialties: String,
    @ColumnInfo(name = "file_hash") val fileHash: String?,
    @ColumnInfo(name = "loaded_hash") val loadedHash: String?,
    @ColumnInfo(name = "bio_fr") val bioFr: String?,
    @ColumnInfo(name = "bio_en") val bioEn: String?,
    @ColumnInfo(name = "bio_ar") val bioAr: String?,
)

@Entity(tableName = "scholar_proof", primaryKeys = ["scholar_id", "ord"])
data class ScholarProofRow(@ColumnInfo(name = "scholar_id") val scholarId: String, val ord: Int, val proof: String)

@Entity(tableName = "scholar_teacher", primaryKeys = ["scholar_id", "teacher_id"], indices = [Index("teacher_id")])
data class ScholarTeacherRow(@ColumnInfo(name = "scholar_id") val scholarId: String, @ColumnInfo(name = "teacher_id") val teacherId: String)

@Entity(tableName = "channel_scholar", primaryKeys = ["channel_id", "scholar_id"], indices = [Index("scholar_id")])
data class ChannelScholarRow(@ColumnInfo(name = "channel_id") val channelId: String, @ColumnInfo(name = "scholar_id") val scholarId: String)

@Entity(tableName = "book")
data class BookRow(
    @PrimaryKey val id: String,
    val ord: Int,
    @ColumnInfo(name = "title_ar") val titleAr: String?,
    @ColumnInfo(name = "title_fr") val titleFr: String?,
    @ColumnInfo(name = "title_en") val titleEn: String?,
    val author: String?, val subject: String?, val level: Int?, val isbn: String?, val links: String,
)

@Entity(tableName = "series", indices = [Index("book_id"), Index("channel_id")])
data class SeriesRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "book_id") val bookId: String,
    @ColumnInfo(name = "channel_id") val channelId: String,
    @ColumnInfo(name = "scholar_id") val scholarId: String?,
    val playlist: String?, val title: String?,
    /** Lessons, the missing ones included. */
    val lessons: Int,
)

/** [lessonNo] from 1. A missing lesson has no line. */
@Entity(tableName = "series_item", primaryKeys = ["series_id", "lesson_no"], indices = [Index("video_id")])
data class SeriesItemRow(
    @ColumnInfo(name = "series_id") val seriesId: String,
    @ColumnInfo(name = "lesson_no") val lessonNo: Int,
    @ColumnInfo(name = "video_id") val videoId: String,
)

@Entity(tableName = "compilation", indices = [Index("subject_id")])
data class CompilationRow(
    @PrimaryKey val id: String,
    val ord: Int,
    val title: String?,
    @ColumnInfo(name = "title_fr") val titleFr: String?,
    @ColumnInfo(name = "title_en") val titleEn: String?,
    @ColumnInfo(name = "title_ar") val titleAr: String?,
    @ColumnInfo(name = "subject_id") val subjectId: String,
    val keywords: String,
)

@Entity(tableName = "compilation_segment", primaryKeys = ["compilation_id", "ord"], indices = [Index("video_id")])
data class CompilationSegmentRow(
    @ColumnInfo(name = "compilation_id") val compilationId: String,
    val ord: Int,
    @ColumnInfo(name = "video_id") val videoId: String,
    @ColumnInfo(name = "start_s") val startS: Int,
    @ColumnInfo(name = "end_s") val endS: Int,
    val label: String?,
    @ColumnInfo(name = "label_fr") val labelFr: String?,
    @ColumnInfo(name = "channel_id") val channelId: String?,
    @ColumnInfo(name = "scholar_id") val scholarId: String?,
    val checked: String?,
)

@Entity(tableName = "lemma")
data class LemmaRow(
    @PrimaryKey val lemma: String,
    val rank: Int?, val root: String?, val cls: String?,
    @ColumnInfo(name = "sense_en") val senseEn: String?,
    @ColumnInfo(name = "sense_fr") val senseFr: String?,
    @ColumnInfo(name = "sense_state") val senseState: String?,
    val pack: String,
)

/** Both columns are the key: without vowels one form is several words (ذهب: "gold", "he went"). */
@Entity(tableName = "lemma_form", primaryKeys = ["form", "lemma"])
data class LemmaFormRow(val form: String, val lemma: String)

@Entity(tableName = "meta")
data class MetaRow(@PrimaryKey val key: String, val value: String)
