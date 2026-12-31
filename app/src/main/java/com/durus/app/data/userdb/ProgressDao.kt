package com.durus.app.data.userdb

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.durus.app.data.userdb.schema.ProgressRow

/**
 * The only SQL that writes `progress` (invariant I3). One statement holds the whole rule: the place never goes back by
 * itself, and finished stays finished.
 *
 * `INSERT OR IGNORE` then `UPDATE`, in one transaction, instead of `ON CONFLICT DO UPDATE`: that one needs SQLite 3.24, and
 * Android 8 and 9 (minSdk 26) have 3.18 to 3.22.
 */
@Dao
internal interface ProgressDao {
    @Query("SELECT * FROM progress WHERE video_id = :videoId")
    fun get(videoId: String): ProgressRow?

    @Query("INSERT OR IGNORE INTO progress(video_id, position_ms, duration_ms, done, started_at, updated_at) VALUES(:videoId, 0, 0, 0, :at, :at)")
    fun begin(videoId: String, at: Long)

    @Query(
        """UPDATE progress SET
             position_ms = CASE WHEN :cause IN ('Seek', 'Restart') OR :pos >= position_ms - 10000 THEN MAX(:pos, 0) ELSE position_ms END,
             duration_ms = CASE WHEN :dur > 0 THEN :dur ELSE duration_ms END,
             done = CASE WHEN :cause = 'Restart' THEN 0
                         WHEN (:dur > 0 AND :pos * 10 >= :dur * 9) OR :cause = 'Done' THEN 1 ELSE done END,
             done_at = CASE WHEN done = 0 AND :cause <> 'Restart' AND ((:dur > 0 AND :pos * 10 >= :dur * 9) OR :cause = 'Done') THEN :at ELSE done_at END,
             updated_at = :at
           WHERE video_id = :videoId""",
    )
    fun move(videoId: String, pos: Long, dur: Long, cause: String, at: Long)

    /** True when the video has just been finished. */
    @Transaction
    fun apply(videoId: String, pos: Long, dur: Long, cause: String, at: Long): Boolean {
        val before = get(videoId)?.done ?: false
        begin(videoId, at)
        move(videoId, pos, dur, cause, at)
        return !before && get(videoId)!!.done
    }

    @Query("INSERT OR IGNORE INTO journal(day, type, ref, seconds, at) VALUES(:day, :type, :ref, 0, :at)")
    fun journalLine(day: String, type: String, ref: String, at: Long)

    @Query("UPDATE journal SET seconds = seconds + :seconds WHERE day = :day AND type = 'listen' AND ref = :ref")
    fun journalAdd(day: String, ref: String, seconds: Int)

    @Query("UPDATE journal SET seconds = :seconds WHERE day = :day AND type = :type AND ref = :ref AND seconds < :seconds")
    fun journalAtLeast(day: String, type: String, ref: String, seconds: Int)

    /** Lists whose current lesson is this one go to the next; the last one finishes the list. */
    @Query(
        """UPDATE list_ctx SET
             finished = CASE WHEN EXISTS(SELECT 1 FROM list_item i WHERE i.ctx_key = list_ctx.ctx_key AND i.pos > list_ctx.idx) THEN finished ELSE 1 END,
             idx = COALESCE((SELECT MIN(i.pos) FROM list_item i WHERE i.ctx_key = list_ctx.ctx_key AND i.pos > list_ctx.idx), idx)
           WHERE EXISTS(SELECT 1 FROM list_item i WHERE i.ctx_key = list_ctx.ctx_key AND i.pos = list_ctx.idx AND i.video_id = :videoId)""",
    )
    fun advanceLists(videoId: String)

    /** The list being played is the most recent one, and is not finished any more when its last lesson starts again. */
    @Query(
        """UPDATE list_ctx SET updated_at = :at,
             finished = CASE WHEN :restart AND EXISTS(SELECT 1 FROM list_item i WHERE i.ctx_key = list_ctx.ctx_key AND i.pos = list_ctx.idx AND i.video_id = :videoId)
                             THEN 0 ELSE finished END
           WHERE ctx_key = (SELECT ctx_key FROM playback_session WHERE id = 1)
             AND EXISTS(SELECT 1 FROM list_item i WHERE i.ctx_key = list_ctx.ctx_key AND i.video_id = :videoId)""",
    )
    fun touchPlayingList(videoId: String, restart: Boolean, at: Long)

    @Query("UPDATE plan SET state = 'done', day = :day, done_at = :at WHERE video_id = :videoId AND state = 'todo'")
    fun planDone(videoId: String, day: String, at: Long)

    /** For [UserMerger] only: rows already merged by [ProgressRule.merge]. */
    @Upsert
    fun putMerged(rows: List<ProgressRow>)
}
