package com.durus.app.work

import android.content.Context
import androidx.media3.common.C
import androidx.media3.datasource.DataSpec
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.durus.app.core.AppGraph
import com.durus.app.core.Http
import com.durus.app.data.download.DownloadStorage
import com.durus.app.data.model.Download
import com.durus.app.player.engine.YoutubeHttpDataSource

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

    override suspend fun doWork(): Result = try {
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
            val subsText = runCatching { AppGraph.subtitles.originalVtt(d.videoId) }.getOrNull()
            val subs = subsText?.let { text ->
                runCatching {
                    val target = storage.create(folder, folders, "$base.vtt", "text/vtt")
                    target.stream.use { it.write(text.toByteArray()) }
                    target.uri.toString()
                }.getOrNull()
            }
            val audio = storage.create(folder, folders, "$base.m4a", "audio/mp4")
            audio.stream.close()
            d = d.copy(title = title, thumbUri = thumb, subsUri = subs, audioUri = audio.uri.toString(), bytesDone = 0)
        }
        val total = info.audioSize
        d = d.copy(bytesTotal = total)
        repo.save(d)

        val source = YoutubeHttpDataSource.Factory().setRangeParameterEnabled(true).setRnParameterEnabled(true)
            .createDataSource()
        val buffer = ByteArray(64 * 1024)
        // Resume from what is really in the file (more reliable than the last saved number).
        var pos = storage.size(d.audioUri!!) ?: d.bytesDone
        var lastSaved = pos
        while (!isStopped && (total <= 0 || pos < total)) {
            if (!repo.exists(d.videoId)) { // cancelled by the user
                listOf(d.audioUri, d.thumbUri, d.subsUri).forEach(storage::delete)
                return
            }
            val length = if (total > 0) minOf(CHUNK, total - pos) else CHUNK
            var read = 0L
            storage.openAppend(d.audioUri!!).use { out ->
                source.open(DataSpec.Builder().setUri(info.audioUrl).setPosition(pos).setLength(length).build())
                try {
                    while (true) {
                        val n = source.read(buffer, 0, buffer.size)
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
                } finally {
                    source.close()
                }
            }
            pos += read
            d = d.copy(bytesDone = pos)
            repo.save(d)
            if (read == 0L || (total <= 0 && read < length)) break
        }
        if (isStopped || !repo.exists(d.videoId)) return // continues at the next run, or was cancelled
        repo.save(d.copy(status = Download.Status.DONE, bytesTotal = pos, bytesDone = pos))
    }

    /** Sends the error to the developer (at most 5 a day), to fix downloads that do not work. */
    private fun reportFailure(d: Download, e: Throwable) {
        val kv = AppGraph.kv
        val day = (System.currentTimeMillis() / 86_400_000L).toString()
        val count = if (kv.get("dl_diag_day") == day) kv.get("dl_diag_count")?.toIntOrNull() ?: 0 else 0
        if (count >= 5) return
        kv.put("dl_diag_day", day); kv.put("dl_diag_count", (count + 1).toString())
        com.durus.app.core.Telemetry.send("diag", "download failed ${d.videoId} (try ${d.failures + 1})\n" +
            com.durus.app.core.Telemetry.shorten(e.stackTraceToString()).take(2500))
    }

    companion object {
        private const val CHUNK = 4L * 1024 * 1024

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 30, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            // REPLACE: a job waiting after an error never blocks new downloads; resuming is safe
            // because each lesson continues from the real size of its file.
            WorkManager.getInstance(context).enqueueUniqueWork("downloads", ExistingWorkPolicy.REPLACE, request)
        }
    }
}
