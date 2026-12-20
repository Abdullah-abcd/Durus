package com.durus.app.work

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.media3.common.C
import androidx.media3.datasource.DataSpec
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.core.Http
import com.durus.app.data.download.DownloadStorage
import com.durus.app.data.model.Download
import com.durus.app.player.engine.YoutubeHttpDataSource

/**
 * Downloads the queue one lesson at a time: sound (m4a), picture (jpg) and original subtitles (vtt),
 * in pieces of a few MB (the way YouTube serves them). Shows its progress in a notification.
 */
@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val repo get() = AppGraph.downloads
    private val storage by lazy { DownloadStorage(applicationContext) }

    override suspend fun doWork(): Result {
        setForegroundSafely(0, "")
        while (true) {
            val d = repo.next() ?: break
            try {
                download(d)
            } catch (e: Exception) {
                repo.save(d.copy(status = Download.Status.FAILED))
            }
        }
        return Result.success()
    }

    private suspend fun download(start: Download) {
        var d = start.copy(status = Download.Status.DOWNLOADING)
        repo.save(d)
        val info = AppGraph.newPipe.downloadInfo(d.videoId)
        val folders = listOf(d.scholar ?: d.channelName.ifEmpty { "Durus" }, d.channelName.ifEmpty { "_" })
        val base = "${info.item.title.ifEmpty { d.title }} [${d.videoId}]"
        val folder = AppGraph.settings.current.downloadFolder

        // Picture and subtitles first (small), then the sound.
        val thumb = runCatching {
            val target = storage.create(folder, folders, "$base.jpg", "image/jpeg")
            target.stream.use { out ->
                Http.client.newCall(okhttp3.Request.Builder().url(d.thumbnail).build()).execute().use { r -> r.body!!.byteStream().copyTo(out) }
            }
            target.uri.toString()
        }.getOrNull()
        val subs = info.subtitlesUrl?.let { url ->
            runCatching {
                val target = storage.create(folder, folders, "$base.vtt", "text/vtt")
                target.stream.use { it.write(Http.get(url).toByteArray()) }
                target.uri.toString()
            }.getOrNull()
        }

        val audio = storage.create(folder, folders, "$base.m4a", "audio/mp4")
        val total = info.audioSize
        d = d.copy(title = info.item.title.ifEmpty { d.title }, thumbUri = thumb, subsUri = subs, bytesTotal = total)
        repo.save(d)
        val source = YoutubeHttpDataSource.Factory().setRangeParameterEnabled(true).setRnParameterEnabled(true).createDataSource()
        val buffer = ByteArray(64 * 1024)
        var pos = 0L
        audio.stream.use { out ->
            while (total <= 0 || pos < total) {
                val length = if (total > 0) minOf(CHUNK, total - pos) else CHUNK
                source.open(DataSpec.Builder().setUri(info.audioUrl).setPosition(pos).setLength(length).build())
                var read = 0L
                try {
                    while (true) {
                        val n = source.read(buffer, 0, buffer.size)
                        if (n == C.RESULT_END_OF_INPUT) break
                        out.write(buffer, 0, n)
                        read += n
                    }
                } finally {
                    source.close()
                }
                pos += read
                d = d.copy(bytesDone = pos)
                repo.save(d)
                setForegroundSafely((if (total > 0) pos * 100 / total else 0).toInt(), d.title)
                if (read == 0L || (total <= 0 && read < length)) break
            }
        }
        repo.save(d.copy(audioUri = audio.uri.toString(), status = Download.Status.DONE, bytesTotal = pos, bytesDone = pos))
    }

    private suspend fun setForegroundSafely(percent: Int, title: String) {
        val n = NotificationCompat.Builder(applicationContext, Notifier.DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(applicationContext.getString(R.string.downloading))
            .setContentText(title)
            .setProgress(100, percent, percent == 0)
            .setOngoing(true)
            .setSilent(true)
            .build()
        runCatching {
            setForeground(
                if (Build.VERSION.SDK_INT >= 29) ForegroundInfo(2001, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                else ForegroundInfo(2001, n)
            )
        }
    }

    companion object {
        private const val CHUNK = 4L * 1024 * 1024

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("downloads", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }
}
