package com.durus.app.data.repo

import android.content.Context
import com.durus.app.data.db.DownloadDao
import com.durus.app.data.download.DownloadStorage
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueItem
import com.durus.app.work.DownloadWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Lessons saved on the phone. Downloads run one after another in a background job. */
class DownloadRepository(
    private val context: Context,
    private val dao: DownloadDao,
    private val storage: DownloadStorage,
    private val io: CoroutineScope,
) {
    private val _downloads = MutableStateFlow<List<Download>>(emptyList())
    val downloads: StateFlow<List<Download>> = _downloads.asStateFlow()

    init {
        io.launch { reload() }
    }

    fun reload() {
        _downloads.value = dao.all()
    }

    /** Adds videos to the queue (already saved ones are skipped) and starts the background job. */
    fun enqueue(items: List<QueueItem>, scholarOf: (QueueItem) -> String?) {
        io.launch {
            items.forEach { item ->
                val existing = dao.get(item.videoId)
                if (existing?.status == Download.Status.FAILED) {
                    dao.put(existing.copy(status = Download.Status.QUEUED, failures = 0))
                } else if (existing == null) {
                    dao.put(Download(item.videoId, item.title, item.channelId, item.channelName, scholarOf(item),
                        item.durationSec, item.publishedAt))
                }
            }
            reload()
            DownloadWorker.start(context)
        }
    }

    fun delete(videoId: String) {
        io.launch {
            dao.get(videoId)?.let { d -> listOf(d.audioUri, d.thumbUri, d.subsUri).forEach(storage::delete) }
            dao.delete(videoId)
            reload()
        }
    }

    /** The saved copy of a video, if complete (played instead of streaming: works offline, no data used). */
    fun local(videoId: String): Download? = dao.get(videoId)?.takeIf { it.status == Download.Status.DONE && it.audioUri != null }

    // used by the worker
    internal fun next(): Download? = dao.next()
    internal fun save(d: Download) {
        dao.put(d)
        _downloads.value = _downloads.value.map { if (it.videoId == d.videoId) d else it }
    }
}
