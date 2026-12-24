package com.durus.app.data.userdb

import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteFullException
import com.durus.app.data.legacy.LegacyImporter
import com.durus.app.data.userdb.schema.ListCtxRow
import com.durus.app.data.userdb.schema.PlaybackSessionRow
import com.durus.app.data.userdb.schema.VideoRefRow
import com.durus.core.player.PlaybackSession
import com.durus.core.player.ProgressPort
import com.durus.core.player.Sample
import com.durus.core.player.SaveCause
import com.durus.core.player.SavedPosition
import com.durus.core.progress.JournalType
import com.durus.core.progress.dayOf
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Which list is playing. [key] is the `ctx_key`; [kind] is one of [com.durus.app.data.userdb.schema.ListKind]. */
data class PlayingList(val key: String, val kind: String, val title: String, val sourceRef: String? = null)

/** What to play again after Android killed the app. The videos must pass `Catalog.authorize` again. */
data class SavedSession(val list: PlayingList, val videoIds: List<String>, val index: Int, val lastPlayId: Long, val speed: Float)

/**
 * The only writer of the progress (invariant I3, §4.3): one queue, one coroutine, one transaction per line, in the order the
 * lines were given, from any thread. When the phone is full, the lines wait in memory and are tried again: nothing is lost
 * while the app lives, and the player never sees an error.
 */
class ProgressWriter(
    private val db: UserDb,
    scope: CoroutineScope,
    /** Every failure, a full phone included (`BackgroundErrors.note` tells the person). */
    private val onError: (Failure) -> Unit,
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    io: CoroutineDispatcher = Dispatchers.IO,
) : ProgressPort {
    private sealed interface Job
    private sealed interface Write : Job
    private class Line(val sample: Sample) : Write
    private class Session(val list: PlayingList, val videos: List<VideoRefRow>, val index: Int, val lastPlayId: Long, val speed: Float, val at: Long) : Write
    private class Read<T>(val answer: CompletableDeferred<Outcome<T>>, val block: () -> T) : Job {
        fun run() { answer.complete(outcome("progress_read", block)) }
    }

    private val jobs = Channel<Job>(Channel.UNLIMITED)
    /** Not written yet, the oldest first. Used by the single coroutine only. */
    private val waiting = ArrayDeque<Write>()
    private var restMs = 0L
    private val worker = scope.launch(io) { work() }

    init {
        // Nobody may wait for ever for a writer that has stopped.
        worker.invokeOnCompletion { end ->
            jobs.close()
            while (true) (jobs.tryReceive().getOrNull() ?: break).let { if (it is Read<*>) it.answer.cancel() }
            if (end != null && waiting.isNotEmpty()) onError(Failure("progress", "${waiting.size} lines not written"))
        }
    }

    override fun save(sample: Sample) { jobs.trySend(Line(sample)) }

    /** Call it when the video, the queue or the speed changes. Also keeps the list for "Continuer" and a picture of its videos. */
    fun saveSession(list: PlayingList, session: PlaybackSession, at: Long) {
        saveList(
            list, session.queue.map { VideoRefRow(it.videoId, it.title, channelId = it.channelId.ifEmpty { null }, durationS = it.durationSec.takeIf { d -> d > 0 }, snapAt = at) },
            session.index, session.lastPlayId, session.speed, at,
        )
    }

    /** The same, for whoever has the videos of the list and not the queue of the player. */
    fun saveList(list: PlayingList, videos: List<VideoRefRow>, index: Int, lastPlayId: Long, speed: Float, at: Long) {
        if (videos.isNotEmpty()) jobs.trySend(Session(list, videos, index.coerceIn(videos.indices), lastPlayId, speed, at))
    }

    override suspend fun load(videoId: String): SavedPosition? = read {
        val waitingLines = waiting.filterIsInstance<Line>().map { it.sample }.filter { it.videoId == videoId }
        waitingLines.fold(db.progressDao().get(videoId), ProgressRule::apply)?.let { SavedPosition(it.positionMs, it.done) }
    }

    /** Null when nothing was playing. */
    suspend fun loadSession(): SavedSession? = read {
        waiting.filterIsInstance<Session>().lastOrNull()?.let { s ->
            return@read SavedSession(s.list, s.videos.map { it.videoId }, s.index, s.lastPlayId, s.speed)
        }
        val row = db.user().session() ?: return@read null
        val list = db.user().list(row.ctxKey) ?: return@read null
        val ids = db.user().videosOf(row.ctxKey)
        if (ids.isEmpty()) return@read null
        SavedSession(PlayingList(list.ctxKey, list.kind, list.title, list.sourceRef), ids, row.idx.coerceIn(ids.indices), row.lastPlayId, row.speed)
    }

    /** Everything given before is written, or known to be waiting for space: returns the number of lines waiting. */
    suspend fun flush(): Int = read { waiting.size }

    private suspend fun <T> read(block: () -> T): T {
        val answer = CompletableDeferred<Outcome<T>>()
        if (jobs.trySend(Read(answer, block)).isFailure) answer.cancel()
        return when (val result = answer.await()) {
            is Outcome.Ok -> result.value
            is Outcome.Fail -> throw result.cause.error ?: IllegalStateException(result.cause.message)
        }
    }

    private suspend fun work() {
        while (true) {
            val job = if (waiting.isEmpty()) jobs.receive() else withTimeoutOrNull(RETRY_MS) { jobs.receive() }
            when (job) {
                is Write -> { addWaiting(job); writeWaiting() }
                is Read<*> -> { writeWaiting(); job.run() }
                null -> writeWaiting()
            }
        }
    }

    /** While the phone is full, a lesson that goes on is one line, not one every ten seconds. */
    private fun addWaiting(job: Write) {
        val last = (waiting.lastOrNull() as? Line)?.sample
        val next = (job as? Line)?.sample
        if (last != null && next != null && last.videoId == next.videoId && last.cause == SaveCause.Tick && next.cause == SaveCause.Tick &&
            next.posMs >= last.posMs && next.durMs == last.durMs && dayOf(last.at, zone()) == dayOf(next.at, zone())
        ) waiting[waiting.lastIndex] = Line(next.copy(listenedMs = next.listenedMs + last.listenedMs))
        else waiting += job
    }

    private fun writeWaiting() {
        while (waiting.isNotEmpty()) {
            val job = waiting.first()
            val result = outcome("progress") {
                when (job) {
                    is Line -> write(job.sample)
                    is Session -> write(job)
                }
            }
            if (result is Outcome.Fail) {
                onError(result.cause)
                if (result.cause.maySucceedLater()) return
            }
            waiting.removeFirst()
        }
    }

    private fun Failure.maySucceedLater() = generateSequence(error) { it.cause }.take(8).any {
        it is SQLiteFullException || it is SQLiteDiskIOException || it is SQLiteDatabaseLockedException || it is SQLiteCantOpenDatabaseException
    }

    private fun write(s: Sample) {
        val listened = restMs + s.listenedMs.coerceAtLeast(0)
        val day = dayOf(s.at, zone()).toString()
        val dao = db.progressDao()
        db.transaction {
            val finished = dao.apply(s.videoId, s.posMs, s.durMs, s.cause.name, s.at)
            if (listened >= 1000) {
                dao.journalLine(day, JournalType.LISTEN.code, s.videoId, s.at)
                dao.journalAdd(day, s.videoId, (listened / 1000).toInt())
            }
            dao.touchPlayingList(s.videoId, s.cause == SaveCause.Restart, s.at)
            if (finished) {
                dao.journalLine(day, JournalType.LESSON_DONE.code, s.videoId, s.at)
                dao.advanceLists(s.videoId)
                dao.planDone(s.videoId, day, s.at)
            }
            db.user().seenUntil(LegacyImporter.SOURCE, s.at)
        }
        restMs = listened % 1000
    }

    private fun write(job: Session) {
        val list = job.list
        val user = db.user()
        db.transaction {
            user.snap(job.videos)
            user.putItems(list.key, job.videos.map { it.videoId })
            user.putList(ListCtxRow(list.key, list.kind, list.title, list.sourceRef, job.index, finished = false, updatedAt = job.at))
            // A lesson already finished is not the one to continue; a finished last lesson means a finished list (A8).
            val current = job.videos[job.index].videoId
            if (db.progressDao().get(current)?.done == true) db.progressDao().advanceLists(current)
            user.putSession(PlaybackSessionRow(1, list.key, job.index, job.lastPlayId, job.speed, job.at))
            user.seenUntil(LegacyImporter.SOURCE, job.at)
        }
    }

    private companion object {
        const val RETRY_MS = 30_000L
    }
}
