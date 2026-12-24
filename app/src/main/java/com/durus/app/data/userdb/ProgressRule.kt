package com.durus.app.data.userdb

import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.core.player.SaveCause
import com.durus.core.player.Sample

/** The rule of [ProgressDao.move] in Kotlin, for the lines that wait because the phone is full, and to check the SQL in the tests. */
internal object ProgressRule {
    const val BACK_MS = 10_000L

    fun apply(old: ProgressRow?, s: Sample): ProgressRow {
        val row = old ?: ProgressRow(s.videoId, 0, 0, false, null, s.at, s.at)
        val restart = s.cause == SaveCause.Restart
        val reached = !restart && (s.durMs > 0 && s.posMs * 10 >= s.durMs * 9 || s.cause == SaveCause.Done)
        return row.copy(
            positionMs = if (restart || s.cause == SaveCause.Seek || s.posMs >= row.positionMs - BACK_MS) s.posMs.coerceAtLeast(0) else row.positionMs,
            durationMs = if (s.durMs > 0) s.durMs else row.durationMs,
            done = if (restart) false else reached || row.done,
            doneAt = if (!row.done && reached) s.at else row.doneAt,
            updatedAt = s.at,
        )
    }

    /** Two phones, or the old app and the new one: the furthest place, and finished wins. Same result in any order, any number of times. */
    fun merge(a: ProgressRow, b: ProgressRow) = ProgressRow(
        videoId = a.videoId,
        positionMs = maxOf(a.positionMs, b.positionMs),
        durationMs = maxOf(a.durationMs, b.durationMs),
        done = a.done || b.done,
        doneAt = listOfNotNull(a.doneAt, b.doneAt).minOrNull(),
        startedAt = minOf(a.startedAt, b.startedAt),
        updatedAt = maxOf(a.updatedAt, b.updatedAt),
    )
}
