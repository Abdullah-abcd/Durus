package com.durus.app.data.userdb.schema

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * The tables of `user.db`: everything the person did (docs/refonte/ARCHITECTURE.md §4.2).
 *
 * This folder only ever grows: a column or a table is never removed nor renamed, a new column has a default value, and the
 * version of [com.durus.app.data.userdb.UserDb] goes up with a migration (SchemaTest refuses anything else). The same classes
 * are the lines of the export file (`user.json`): a name written there must stay readable for ever.
 */

/** A picture of any video the person touched: lists are shown even when the catalogue is empty or made again. */
@Serializable
@Entity(tableName = "video_ref", indices = [Index("dup_group")])
data class VideoRefRow(
    @PrimaryKey @ColumnInfo(name = "video_id") @SerialName("video_id") val videoId: String,
    val title: String,
    @ColumnInfo(name = "title_tr") @SerialName("title_tr") val titleTr: String? = null,
    @ColumnInfo(name = "channel_id") @SerialName("channel_id") val channelId: String? = null,
    @ColumnInfo(name = "channel_name") @SerialName("channel_name") val channelName: String? = null,
    @ColumnInfo(name = "scholar_id") @SerialName("scholar_id") val scholarId: String? = null,
    @ColumnInfo(name = "duration_s") @SerialName("duration_s") val durationS: Int? = null,
    val kind: String? = null,
    val visual: String? = null,
    @ColumnInfo(name = "book_id") @SerialName("book_id") val bookId: String? = null,
    @ColumnInfo(name = "lesson_no") @SerialName("lesson_no") val lessonNo: Int? = null,
    /** Ids separated by commas. */
    val subjects: String? = null,
    @ColumnInfo(name = "dup_group") @SerialName("dup_group") val dupGroup: String? = null,
    /** Milliseconds since 1970, null when not known. */
    @ColumnInfo(name = "published_at") @SerialName("published_at") val publishedAt: Long? = null,
    @ColumnInfo(name = "snap_at") @SerialName("snap_at") val snapAt: Long,
)

/** Written by ProgressWriter alone (and by the merge of an import, which can only move forward). */
@Serializable
@Entity(tableName = "progress", indices = [Index("updated_at"), Index("done")])
data class ProgressRow(
    @PrimaryKey @ColumnInfo(name = "video_id") @SerialName("video_id") val videoId: String,
    @ColumnInfo(name = "position_ms") @SerialName("position_ms") val positionMs: Long,
    @ColumnInfo(name = "duration_ms") @SerialName("duration_ms") val durationMs: Long,
    val done: Boolean,
    @ColumnInfo(name = "done_at") @SerialName("done_at") val doneAt: Long? = null,
    @ColumnInfo(name = "started_at") @SerialName("started_at") val startedAt: Long,
    @ColumnInfo(name = "updated_at") @SerialName("updated_at") val updatedAt: Long,
)

/** Append only: two triggers refuse any deletion and any smaller number of seconds (see Guards). */
@Serializable
@Entity(tableName = "journal", primaryKeys = ["day", "type", "ref"], indices = [Index("type", "day")])
data class JournalRow(
    /** Local day when it was written, "2026-12-24". */
    val day: String,
    /** A code of [com.durus.core.progress.JournalType]. */
    val type: String,
    val ref: String,
    val seconds: Int = 0,
    val at: Long,
)

@Serializable
@Entity(tableName = "list_ctx", indices = [Index("updated_at")])
data class ListCtxRow(
    @PrimaryKey @ColumnInfo(name = "ctx_key") @SerialName("ctx_key") val ctxKey: String,
    /** See [ListKind]. */
    val kind: String,
    val title: String,
    @ColumnInfo(name = "source_ref") @SerialName("source_ref") val sourceRef: String? = null,
    /** `pos` of the item being watched. The place inside that video is in `progress`, nowhere else. */
    val idx: Int = 0,
    val finished: Boolean = false,
    @ColumnInfo(name = "updated_at") @SerialName("updated_at") val updatedAt: Long,
)

object ListKind {
    const val PLAYLIST = "playlist"
    const val CHANNEL = "channel"
    const val BOOK = "book"
    const val COMPILATION = "compilation"
    const val SINGLE = "single"
    /** Queues of the app itself: never shown in "Continue". */
    const val CLIPS = "clips"
    const val LATER = "later"
    const val DOWNLOADS = "downloads"
}

@Serializable
@Entity(tableName = "list_item", primaryKeys = ["ctx_key", "pos"], indices = [Index("video_id")])
data class ListItemRow(
    @ColumnInfo(name = "ctx_key") @SerialName("ctx_key") val ctxKey: String,
    val pos: Int,
    @ColumnInfo(name = "video_id") @SerialName("video_id") val videoId: String,
)

/** At most one `todo` line per video: kept by a trigger (see Guards). */
@Serializable
@Entity(tableName = "plan", indices = [Index("state", "day", "ord"), Index("video_id")])
data class PlanRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "video_id") @SerialName("video_id") val videoId: String,
    @ColumnInfo(name = "ctx_key") @SerialName("ctx_key") val ctxKey: String? = null,
    /** Local day; null = "Plus tard". */
    val day: String? = null,
    val ord: Int = 0,
    /** todo, done, removed. */
    val state: String = "todo",
    val slips: Int = 0,
    @ColumnInfo(name = "rule_id") @SerialName("rule_id") val ruleId: Long? = null,
    @ColumnInfo(name = "created_at") @SerialName("created_at") val createdAt: Long,
    @ColumnInfo(name = "done_at") @SerialName("done_at") val doneAt: Long? = null,
)

@Serializable
@Entity(tableName = "plan_rule")
data class PlanRuleRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "ctx_key") @SerialName("ctx_key") val ctxKey: String,
    /** Bit 0 = Monday … bit 6 = Sunday. */
    @ColumnInfo(name = "days_mask") @SerialName("days_mask") val daysMask: Int,
    @ColumnInfo(name = "per_day") @SerialName("per_day") val perDay: Int = 1,
    @ColumnInfo(name = "from_day") @SerialName("from_day") val fromDay: String,
    val active: Boolean = true,
)

/** What the person follows or likes. [title] and [image] are a picture of it, as `video_ref` is for videos. */
@Serializable
@Entity(tableName = "saved", indices = [Index("kind")])
data class SavedRow(
    /** "<kind>:<ref>". */
    @PrimaryKey val key: String,
    /** scholar, channel, book, playlist, compilation, video (liked). */
    val kind: String,
    /** Channel id, playlist id, video id… or the address when the id is not known. */
    val ref: String,
    @ColumnInfo(name = "added_at") @SerialName("added_at") val addedAt: Long,
    @ColumnInfo(name = "has_book") @SerialName("has_book") val hasBook: Boolean = false,
    val title: String? = null,
    val subtitle: String? = null,
    val image: String? = null,
    val url: String? = null,
    val count: Long = 0,
) {
    companion object {
        fun keyOf(kind: String, ref: String) = "$kind:$ref"
    }
}

/** Files on this phone: not in the export. */
@Entity(tableName = "download", indices = [Index("state")])
data class DownloadRow(
    @PrimaryKey @ColumnInfo(name = "video_id") val videoId: String,
    @ColumnInfo(name = "audio_itag") val audioItag: Int? = null,
    @ColumnInfo(name = "video_itag") val videoItag: Int? = null,
    @ColumnInfo(name = "bytes_total") val bytesTotal: Long = 0,
    @ColumnInfo(name = "bytes_done") val bytesDone: Long = 0,
    /** queued, running, done, failed, missing (was there, the file is not found any more). */
    val state: String,
    @ColumnInfo(name = "fail_count") val failCount: Int = 0,
    /** Files made by the app before the rebuild (content:// addresses). Kept even when `missing`: a card can come back. */
    @ColumnInfo(name = "legacy_path") val legacyPath: String? = null,
    @ColumnInfo(name = "legacy_thumb") val legacyThumb: String? = null,
    @ColumnInfo(name = "legacy_subs") val legacySubs: String? = null,
    val collection: String? = null,
    @ColumnInfo(name = "collection_title") val collectionTitle: String? = null,
    @ColumnInfo(name = "collection_pos") val collectionPos: Int = 0,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

@Serializable
@Entity(tableName = "card", indices = [Index("guid", unique = true), Index("lemma", unique = true), Index("state", "due_at")])
data class CardRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val guid: String,
    val lemma: String,
    val surface: String,
    @ColumnInfo(name = "sense_en") @SerialName("sense_en") val senseEn: String? = null,
    @ColumnInfo(name = "sense_fr") @SerialName("sense_fr") val senseFr: String? = null,
    /** ok, possible, missing. */
    @ColumnInfo(name = "sense_state") @SerialName("sense_state") val senseState: String,
    @ColumnInfo(name = "sentence_ar") @SerialName("sentence_ar") val sentenceAr: String,
    @ColumnInfo(name = "sentence_tr") @SerialName("sentence_tr") val sentenceTr: String? = null,
    @ColumnInfo(name = "video_id") @SerialName("video_id") val videoId: String,
    @ColumnInfo(name = "start_ms") @SerialName("start_ms") val startMs: Long,
    @ColumnInfo(name = "end_ms") @SerialName("end_ms") val endMs: Long,
    @ColumnInfo(name = "image_path") @SerialName("image_path") val imagePath: String? = null,
    @ColumnInfo(name = "audio_path") @SerialName("audio_path") val audioPath: String? = null,
    /** new, review, known, suspended. */
    val state: String,
    val stability: Double? = null,
    val difficulty: Double? = null,
    @ColumnInfo(name = "due_at") @SerialName("due_at") val dueAt: Long,
    @ColumnInfo(name = "last_review_at") @SerialName("last_review_at") val lastReviewAt: Long? = null,
    val reps: Int = 0,
    val lapses: Int = 0,
    @ColumnInfo(name = "created_at") @SerialName("created_at") val createdAt: Long,
    /** « La phrase est fausse »: arabic_not_as_said, wrong_translation, sound_cut. Null: nothing is wrong. Since version 2. */
    val fault: String? = null,
)

@Serializable
@Entity(tableName = "review_log", indices = [Index("card_id")])
data class ReviewLogRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "card_id") @SerialName("card_id") val cardId: Long,
    val at: Long,
    /** 1 (again) to 4 (easy). */
    val rating: Int,
    @ColumnInfo(name = "elapsed_days") @SerialName("elapsed_days") val elapsedDays: Int,
    @ColumnInfo(name = "scheduled_days") @SerialName("scheduled_days") val scheduledDays: Int,
    @ColumnInfo(name = "s_before") @SerialName("s_before") val sBefore: Double? = null,
    @ColumnInfo(name = "d_before") @SerialName("d_before") val dBefore: Double? = null,
    /** « Sans regarder »: tap, silence. Null: the buttons of the card. Since version 3. */
    val origin: String? = null,
)

@Serializable
@Entity(tableName = "word_known")
data class WordKnownRow(
    @PrimaryKey val lemma: String,
    /** known, ignored. */
    val state: String,
    val at: Long,
)

/** Kept 180 days. */
@Serializable
@Entity(tableName = "signal", primaryKeys = ["video_id", "kind", "at"], indices = [Index("at")])
data class SignalRow(
    @ColumnInfo(name = "video_id") @SerialName("video_id") val videoId: String,
    /** shown, opened, watched, skipped, hidden, shared. */
    val kind: String,
    val at: Long,
)

@Entity(tableName = "sub_track", primaryKeys = ["video_id", "lang", "auto"])
data class SubTrackRow(
    @ColumnInfo(name = "video_id") val videoId: String,
    val lang: String,
    val auto: Boolean,
    @ColumnInfo(name = "seen_at") val seenAt: Long,
)

@Entity(tableName = "outbox")
data class OutboxRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val payload: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    val tries: Int = 0,
)

/** One line, id = 1: what plays again when Android has killed the app. */
@Entity(tableName = "playback_session")
data class PlaybackSessionRow(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "ctx_key") val ctxKey: String,
    val idx: Int,
    @ColumnInfo(name = "last_play_id") val lastPlayId: Long,
    val speed: Float,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "import_state")
data class ImportStateRow(
    @PrimaryKey val source: String,
    @ColumnInfo(name = "done_at") val doneAt: Long,
    val rows: Int,
    /** The newest date already taken from the source: a later run only looks at what is newer. */
    @ColumnInfo(name = "seen_until") val seenUntil: Long,
)
