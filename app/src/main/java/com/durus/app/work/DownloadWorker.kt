package com.durus.app.work

import android.content.Context
import androidx.media3.common.C
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.durus.app.core.AppGraph
import com.durus.app.net.Http
import com.durus.app.data.download.DownloadStorage
import com.durus.app.data.model.Download
import com.durus.app.net.YoutubeHttpDataSource
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Downloads the queue one lesson at a time: sound (m4a), picture (jpg) and original subtitles (vtt).
 * The sound comes in pieces of 4 MB and progress is saved after each piece, so if Android stops the job
 * (it may after ~10 minutes, or when the network drops) the next run continues where it stopped.
 * No foreground service on purpose: it was the cause of crashes that came back at every start.
 * Progress is shown inside the app (My list > Downloaded).
 */
@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val repo get() = AppGraph.downloads
    private val storage by lazy { DownloadStorage(applicationContext) }

    // Two jobs never write at the same time, even while one is being stopped.
    override suspend fun doWork(): Result = alone.withLock { work() }

    private suspend fun work(): Result = try {
        var result = Result.success()
        while (true) {
            if (isStopped) { result = Result.retry(); break }
            val d = repo.next() ?: break
            try {
                download(d)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (isStopped) { result = Result.retry(); break }
                // YouTube asks to "confirm you're not a bot" for this network for a while: not the
                // lesson's fault. Keep it waiting (no failure counted) and try again later.
                if (e is org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException ||
                    e.cause is org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException) {
                    repo.save(d.copy(status = Download.Status.QUEUED))
                    result = Result.retry(); break
                }
                reportFailure(d, e)
                val failures = d.failures + 1
                // Network hiccups: try again later (3 times) before showing "failed".
                repo.save(d.copy(status = if (failures >= 3) Download.Status.FAILED else Download.Status.QUEUED, failures = failures))
                if (failures < 3) { result = Result.retry(); break }
            }
        }
        result
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        runCatching { com.durus.app.core.Telemetry.send("diag", "download job failed\n" +
            com.durus.app.core.Telemetry.shorten(e.stackTraceToString()).take(2500)) }
        Result.retry()
    }

    private fun download(start: Download) {
        var d = start.copy(status = Download.Status.DOWNLOADING)
        if (d.audioUri != null && !storage.exists(d.audioUri!!)) {
            // Its file was deleted with another app: from the beginning.
            listOf(d.thumbUri, d.subsUri).forEach(storage::delete)
            d = d.copy(audioUri = null, thumbUri = null, subsUri = null, bytesDone = 0, bytesTotal = 0)
        }
        repo.save(d)
        val info = AppGraph.newPipe.downloadInfo(d.videoId)
        val folders = listOf(d.scholar ?: d.channelName.ifEmpty { "Durus" }, d.channelName.ifEmpty { "_" })
        val title = info.item.title.ifEmpty { d.title }
        val base = "$title [${d.videoId}]"
        val folder = AppGraph.settings.current.downloadFolder

        // First run for this lesson: picture, subtitles, and an empty sound file.
        if (d.audioUri == null) {
            val thumb = runCatching {
                val target = storage.create(folder, folders, "$base.jpg", "image/jpeg")
                target.stream.use { out ->
                    Http.client.newCall(okhttp3.Request.Builder().url(d.thumbnail).build()).execute()
                        .use { r -> r.body!!.byteStream().copyTo(out) }
                }
                target.uri.toString()
            }.getOrNull()
            val subsText = runCatching { com.durus.app.net.YoutubeCalls.oldCatalogue { AppGraph.subtitles.originalVtt(d.videoId) } }.getOrNull()
            val subs = subsText?.let { text ->
                runCatching {
                    val target = storage.create(folder, folders, "$base.vtt", "text/vtt")
                    target.stream.use { it.write(text.toByteArray()) }
                    target.uri.toString()
                }.getOrNull()
            }
            val audio = storage.create(folder, folders, "$base.m4a", "audio/mp4", partial = true)
            audio.stream.close()
            d = d.copy(title = title, thumbUri = thumb, subsUri = subs, audioUri = audio.uri.toString(), bytesDone = 0, bytesTotal = 0)
        }
        val total = info.audioSize
        val uri = d.audioUri!!
        // What is really in the file (more reliable than the last saved number).
        var pos = DownloadRules.startAt(storage.size(uri) ?: d.bytesDone, d.bytesTotal, total)
        storage.openAt(uri, pos).close() // cuts what is after, before the new size is remembered
        d = d.copy(bytesTotal = total, bytesDone = pos)
        repo.save(d)

        val source = YoutubeHttpDataSource.Factory().setRangeParameterEnabled(true).setRnParameterEnabled(true)
            .createDataSource()
        val buffer = ByteArray(64 * 1024)
        var lastSaved = pos
        while (total <= 0 || pos < total) {
            if (isStopped) return // continues at the next run
            if (!repo.exists(d.videoId)) { deleteFiles(d); return } // cancelled by the user
            val length = if (total > 0) minOf(CHUNK, total - pos) else CHUNK
            var read = 0L
            storage.openAt(uri, pos).use { out ->
                try {
                    source.open(DataSpec.Builder().setUri(info.audioUrl).setPosition(pos).setLength(length).build())
                    while (read < length && !isStopped) {
                        val n = source.read(buffer, 0, minOf(buffer.size.toLong(), length - read).toInt())
                        if (n == C.RESULT_END_OF_INPUT) break
                        out.write(buffer, 0, n)
                        read += n
                        // Progress every 256 KB, so the bar moves smoothly (not only every 4 MB).
                        if (pos + read - lastSaved >= 256 * 1024) {
                            lastSaved = pos + read
                            d = d.copy(bytesDone = lastSaved)
                            repo.save(d)
                        }
                    }
                } catch (e: HttpDataSource.InvalidResponseCodeException) {
                    // Size unknown: asking for what is after the end is how we learn that it was the end.
                    if (total > 0 || pos == 0L || e.responseCode != 416) throw e
                } finally {
                    source.close()
                }
            }
            pos += read
            d = d.copy(bytesDone = pos)
            repo.save(d)
            if (isStopped) return
            when (DownloadRules.afterPiece(pos, total, read)) {
                DownloadRules.Next.CONTINUE -> Unit
                DownloadRules.Next.DONE -> break
                DownloadRules.Next.BROKEN -> throw java.io.IOException("empty answer at $pos of $total")
            }
        }
        if (!repo.exists(d.videoId)) { deleteFiles(d); return }
        val size = storage.size(uri)
        if (!DownloadRules.complete(size, pos, total)) throw java.io.IOException("incomplete file: $size, $pos of $total")
        // Its final name only now: a file with its own name is always a whole lesson.
        val done = d.copy(audioUri = storage.finish(uri), status = Download.Status.DONE, bytesTotal = pos, bytesDone = pos)
        repo.save(done)
        if (!repo.exists(d.videoId)) deleteFiles(done)
    }

    private fun deleteFiles(d: Download) = listOf(d.audioUri, d.thumbUri, d.subsUri).forEach(storage::delete)

    /** Sends the error to the developer (at most 5 a day), to fix downloads that do not work. */
    private fun reportFailure(d: Download, e: Throwable) {
        com.durus.app.core.Telemetry.daily("download", "download failed ${d.videoId} (try ${d.failures + 1})\n" +
            com.durus.app.core.Telemetry.shorten(e.stackTraceToString()).take(2500))
    }

    companion object {
        private const val CHUNK = 4L * 1024 * 1024

        private val alone = Mutex()

        /** Off the main thread. */
        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 30, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val manager = WorkManager.getInstance(context)
            val alive = runCatching { manager.getWorkInfosForUniqueWork("downloads").get() }.getOrNull().orEmpty()
                .map { it.state }.filter { !it.isFinished }
            val running = WorkInfo.State.RUNNING in alive
            when (DownloadRules.queue(running, others = alive.any { it != WorkInfo.State.RUNNING })) {
                DownloadRules.Queue.KEEP -> Unit
                DownloadRules.Queue.APPEND -> manager.enqueueUniqueWork("downloads", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
                DownloadRules.Queue.REPLACE -> manager.enqueueUniqueWork("downloads", ExistingWorkPolicy.REPLACE, request)
            }
        }
    }
}
