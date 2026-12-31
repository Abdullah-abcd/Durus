package com.durus.app.data.userdb

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.durus.app.data.userdb.schema.*
import kotlinx.coroutines.flow.Flow

/** A list to continue, with its current video. The place comes from `progress`, its only home. */
data class ContinueRow(
    @Embedded val list: ListCtxRow,
    @ColumnInfo(name = "video_id") val videoId: String,
    @ColumnInfo(name = "video_title") val videoTitle: String?,
    @ColumnInfo(name = "video_channel") val videoChannel: String?,
    @ColumnInfo(name = "position_ms") val positionMs: Long,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    val items: Int,
)

/** A video of a list, as its picture in `video_ref` shows it. */
data class ListVideo(
    @ColumnInfo(name = "ctx_key") val ctxKey: String,
    @ColumnInfo(name = "video_id") val videoId: String,
    val title: String?,
    @ColumnInfo(name = "channel_id") val channelId: String?,
    @ColumnInfo(name = "channel_name") val channelName: String?,
    @ColumnInfo(name = "duration_s") val durationS: Int?,
    @ColumnInfo(name = "published_at") val publishedAt: Long?,
)

/** Everything about `user.db` except writing `progress`. The functions returning a Flow follow each change of their tables. */
@Dao
abstract class UserDao {
    // ---- progress (reading only) ----
    @Query("SELECT * FROM progress ORDER BY updated_at DESC")
    abstract fun progress(): Flow<List<ProgressRow>>

    @Query("SELECT * FROM progress WHERE video_id = :videoId")
    abstract fun progressOf(videoId: String): Flow<ProgressRow?>

    @Query("SELECT * FROM progress")
    abstract fun progressNow(): List<ProgressRow>

    @Query("SELECT * FROM progress WHERE video_id IN (:ids)")
    abstract fun progressOf(ids: List<String>): List<ProgressRow>

    // ---- journal: lines are added, never changed (the listening time is added by ProgressWriter) ----
    @Query("SELECT * FROM journal ORDER BY day, at")
    abstract fun journal(): Flow<List<JournalRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addToJournal(line: JournalRow)

    // ---- lists ----
    /** "Continuer", the most recent first. */
    @Query(
        """SELECT l.*, i.video_id AS video_id, v.title AS video_title, v.channel_name AS video_channel,
                  COALESCE(p.position_ms, 0) AS position_ms, COALESCE(NULLIF(p.duration_ms, 0), v.duration_s * 1000, 0) AS duration_ms,
                  (SELECT COUNT(*) FROM list_item n WHERE n.ctx_key = l.ctx_key) AS items
           FROM list_ctx l JOIN list_item i ON i.ctx_key = l.ctx_key AND i.pos = l.idx
           LEFT JOIN video_ref v ON v.video_id = i.video_id LEFT JOIN progress p ON p.video_id = i.video_id
           WHERE l.finished = 0 AND l.kind NOT IN ('clips') ORDER BY l.updated_at DESC, l.ctx_key LIMIT :limit""",
    )
    abstract fun toContinue(limit: Int): Flow<List<ContinueRow>>

    @Query("SELECT * FROM list_ctx ORDER BY updated_at DESC, ctx_key")
    abstract fun lists(): Flow<List<ListCtxRow>>

    @Query("SELECT * FROM list_ctx WHERE ctx_key = :key")
    abstract fun list(key: String): ListCtxRow?

    /** The most recent first, without the clips. */
    @Query("SELECT * FROM list_ctx WHERE kind <> 'clips' AND (finished = 0 OR :finishedToo) ORDER BY updated_at DESC, ctx_key LIMIT :limit")
    abstract fun recentLists(limit: Int, finishedToo: Boolean): List<ListCtxRow>

    @Query(
        """SELECT i.ctx_key, i.video_id, v.title, v.channel_id, v.channel_name, v.duration_s, v.published_at
           FROM list_item i LEFT JOIN video_ref v ON v.video_id = i.video_id WHERE i.ctx_key IN (:keys) ORDER BY i.ctx_key, i.pos""",
    )
    abstract fun listVideos(keys: List<String>): List<ListVideo>

    @Query("SELECT video_id FROM list_item WHERE ctx_key = :key ORDER BY pos")
    abstract fun videosOf(key: String): List<String>

    @Query("SELECT * FROM list_item ORDER BY ctx_key, pos")
    abstract fun allItems(): List<ListItemRow>

    /** "Retirer de Continuer": the videos keep their progress. */
    @Transaction
    open fun removeList(key: String) { deleteItems(key); deleteList(key) }

    @Query("DELETE FROM list_ctx WHERE ctx_key = :key") protected abstract fun deleteList(key: String)
    @Query("DELETE FROM list_item WHERE ctx_key = :key") protected abstract fun deleteItems(key: String)
    @Upsert internal abstract fun putList(list: ListCtxRow)
    @Insert protected abstract fun insertItems(items: List<ListItemRow>)

    @Transaction
    internal open fun putItems(key: String, videoIds: List<String>) {
        if (videosOf(key) == videoIds) return
        deleteItems(key)
        insertItems(videoIds.mapIndexed { i, id -> ListItemRow(key, i, id) })
    }

    // ---- videos the person touched ----
    @Query("SELECT * FROM video_ref WHERE video_id = :videoId")
    abstract fun videoRef(videoId: String): VideoRefRow?

    @Query("SELECT * FROM video_ref WHERE video_id IN (:ids)")
    protected abstract fun videoRefs(ids: List<String>): List<VideoRefRow>

    @Query("SELECT * FROM video_ref")
    abstract fun allVideoRefs(): Flow<List<VideoRefRow>>

    @Upsert protected abstract fun putVideoRefs(rows: List<VideoRefRow>)

    /** What the new picture does not know keeps its old value. */
    @Transaction
    open fun snap(rows: List<VideoRefRow>) {
        for (part in rows.distinctBy { it.videoId }.chunked(500)) {
            val old = videoRefs(part.map { it.videoId }).associateBy { it.videoId }
            val changed = part.map { n -> old[n.videoId]?.let { it.completedBy(n) } ?: n }.filter { it != old[it.videoId] }
            if (changed.isNotEmpty()) putVideoRefs(changed)
        }
    }

    // ---- plan ----
    @Query("SELECT * FROM plan ORDER BY id")
    abstract fun plan(): Flow<List<PlanRow>>

    @Query("SELECT * FROM plan ORDER BY id")
    abstract fun planNow(): List<PlanRow>

    @Query("SELECT * FROM plan_rule ORDER BY id")
    abstract fun rules(): Flow<List<PlanRuleRow>>

    @Query("SELECT * FROM plan_rule ORDER BY id")
    abstract fun rulesNow(): List<PlanRuleRow>

    @Insert abstract fun insertPlan(row: PlanRow): Long
    @Upsert protected abstract fun upsertPlan(rows: List<PlanRow>)
    @Insert abstract fun insertRule(row: PlanRuleRow): Long
    @Upsert abstract suspend fun putRule(row: PlanRuleRow)
    @Query("DELETE FROM plan WHERE id IN (:ids)") protected abstract fun deletePlan(ids: List<Long>)

    /**
     * Changes the whole plan with a function of `Planner`, in one transaction: nothing done in between is lost.
     * Only the lines that differ are written.
     */
    @Transaction
    open fun changePlan(change: (List<PlanRow>) -> List<PlanRow>) {
        val before = planNow()
        val after = change(before)
        val kept = after.mapTo(HashSet()) { it.id }
        (before.map { it.id } - kept).chunked(500).forEach(::deletePlan)
        val old = before.associateBy { it.id }
        // Lines that stop being "todo" first: the trigger allows only one per video.
        val changed = after.filter { it != old[it.id] }.sortedBy { it.state == "todo" }
        if (changed.isNotEmpty()) upsertPlan(changed)
    }

    // ---- saved ----
    @Query("SELECT * FROM saved ORDER BY added_at DESC, `key`")
    abstract fun saved(): Flow<List<SavedRow>>

    @Query("SELECT * FROM saved ORDER BY added_at DESC, `key`")
    abstract fun savedNow(): List<SavedRow>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun save(row: SavedRow)

    @Query("DELETE FROM saved WHERE `key` IN (:keys)")
    abstract fun unsaveNow(keys: List<String>)

    /** The same thing under its real id. If that one is there already, only the old line goes. */
    @Transaction
    internal open fun renameSaved(old: SavedRow, new: SavedRow) { unsaveNow(listOf(old.key)); saveAll(listOf(new)) }

    @Query("DELETE FROM saved WHERE `key` = :key")
    abstract suspend fun unsave(key: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    internal abstract fun saveAll(rows: List<SavedRow>)

    // ---- downloads ----
    @Query("SELECT * FROM download ORDER BY added_at DESC, collection_pos")
    abstract fun downloads(): Flow<List<DownloadRow>>

    @Query("SELECT * FROM download") abstract fun downloadsNow(): List<DownloadRow>
    @Query("DELETE FROM download WHERE video_id = :videoId") internal abstract fun removeDownload(videoId: String)

    @Upsert abstract suspend fun putDownload(row: DownloadRow)
    @Query("DELETE FROM download WHERE video_id = :videoId") abstract suspend fun deleteDownload(videoId: String)
    @Insert(onConflict = OnConflictStrategy.IGNORE) internal abstract fun addDownloads(rows: List<DownloadRow>)

    @Query("SELECT * FROM download WHERE video_id = :videoId") abstract fun download(videoId: String): DownloadRow?
    @Upsert internal abstract fun addOrReplaceDownload(row: DownloadRow)

    // ---- words and cards ----
    @Query("SELECT * FROM card ORDER BY id")
    abstract fun cards(): Flow<List<CardRow>>

    @Query("SELECT * FROM card WHERE guid = :guid OR lemma = :lemma LIMIT 1")
    abstract fun card(guid: String, lemma: String): CardRow?

    @Upsert abstract fun putCard(row: CardRow)
    @Insert abstract fun insertCard(row: CardRow): Long
    @Insert abstract fun insertReview(row: ReviewLogRow): Long

    @Query("SELECT * FROM review_log ORDER BY id")
    abstract fun reviews(): Flow<List<ReviewLogRow>>

    @Query("SELECT EXISTS(SELECT 1 FROM review_log WHERE card_id = :cardId AND at = :at)")
    internal abstract fun hasReview(cardId: Long, at: Long): Boolean

    /** The answer to a card and its line in the history, together or not at all. */
    @Transaction
    open fun answer(card: CardRow, review: ReviewLogRow): Long { putCard(card); return insertReview(review.copy(cardId = card.id)) }

    @Query("DELETE FROM review_log WHERE id = :id")
    internal abstract fun deleteReview(id: Long): Int

    /**
     * « Reculer »: the line [reviewId] leaves the history, and the card is again what the answer had changed in [before]. What is not
     * part of an answer (a sentence set aside since) stays. Nothing at all if that line is not there any more.
     */
    @Transaction
    open fun unanswer(before: CardRow, reviewId: Long) {
        if (deleteReview(reviewId) == 0) return
        val now = card(before.guid, before.lemma) ?: return
        putCard(
            now.copy(
                state = before.state, stability = before.stability, difficulty = before.difficulty, dueAt = before.dueAt,
                lastReviewAt = before.lastReviewAt, reps = before.reps, lapses = before.lapses,
            ),
        )
    }

    @Query("SELECT * FROM word_known")
    abstract fun words(): Flow<List<WordKnownRow>>

    @Query("SELECT * FROM word_known WHERE lemma = :lemma")
    internal abstract fun word(lemma: String): WordKnownRow?

    @Upsert abstract fun putWord(row: WordKnownRow)
    @Query("DELETE FROM word_known WHERE lemma = :lemma") abstract suspend fun forgetWord(lemma: String)

    // ---- signals, subtitles, reports ----
    @Query("SELECT * FROM signal ORDER BY at")
    abstract fun signals(): Flow<List<SignalRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addSignal(row: SignalRow)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    internal abstract fun addSignals(rows: List<SignalRow>)

    @Query("DELETE FROM signal WHERE video_id = :videoId")
    abstract fun forgetSignals(videoId: String)

    /** Give now − 180 days. */
    @Query("DELETE FROM signal WHERE at < :before")
    abstract suspend fun dropSignalsBefore(before: Long)

    @Upsert abstract suspend fun putSubTrack(row: SubTrackRow)
    @Query("SELECT * FROM sub_track WHERE video_id = :videoId") abstract suspend fun subTracks(videoId: String): List<SubTrackRow>

    @Insert abstract suspend fun queueReport(row: OutboxRow): Long
    @Query("SELECT * FROM outbox ORDER BY id LIMIT :limit") abstract suspend fun reports(limit: Int): List<OutboxRow>
    @Query("UPDATE outbox SET tries = tries + 1 WHERE id = :id") abstract suspend fun reportFailed(id: Long)
    @Query("DELETE FROM outbox WHERE id = :id") abstract suspend fun reportSent(id: Long)

    // ---- session, imports ----
    @Query("SELECT * FROM playback_session WHERE id = 1")
    abstract fun session(): PlaybackSessionRow?

    @Upsert internal abstract fun putSession(row: PlaybackSessionRow)

    @Query("SELECT * FROM import_state WHERE source = :source")
    abstract fun importState(source: String): ImportStateRow?

    @Upsert internal abstract fun putImportState(row: ImportStateRow)

    /** What is written in both databases must not be imported from the old one. Only once everything before has been. */
    @Query("UPDATE import_state SET seen_until = :at WHERE source = :source AND seen_until < :at")
    internal abstract fun seenUntil(source: String, at: Long)
}

private fun VideoRefRow.completedBy(n: VideoRefRow) = VideoRefRow(
    videoId, n.title.ifBlank { title }, n.titleTr ?: titleTr, n.channelId ?: channelId, n.channelName ?: channelName, n.scholarId ?: scholarId,
    n.durationS ?: durationS, n.kind ?: kind, n.visual ?: visual, n.bookId ?: bookId, n.lessonNo ?: lessonNo, n.subjects ?: subjects,
    n.dupGroup ?: dupGroup, n.publishedAt ?: publishedAt, snapAt,
)
