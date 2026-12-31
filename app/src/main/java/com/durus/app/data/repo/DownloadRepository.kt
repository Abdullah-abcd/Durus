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

    /**
     * Adds videos to the queue (already saved ones are skipped) and starts the background job.
     * [collection]/[collectionTitle]: a whole channel or playlist, kept in its own order.
     */
    fun enqueue(
        items: List<QueueItem>, scholarOf: (QueueItem) -> String?,
        collection: String? = null, collectionTitle: String? = null, onDone: (Int) -> Unit = {},
    ) {
        io.launch {
            var added = 0
            val now = System.currentTimeMillis()
            items.forEachIndexed { i, item ->
                val existing = dao.get(item.videoId)
                if (existing?.status == Download.Status.FAILED) {
                    dao.put(existing.copy(status = Download.Status.QUEUED, failures = 0)); added++
                } else if (existing == null) {
                    dao.put(Download(item.videoId, item.title, item.channelId, item.channelName, scholarOf(item),
                        item.durationSec, item.publishedAt, addedAt = now,
                        collection = collection, collectionTitle = collectionTitle, position = i))
                    added++
                } else if (collection != null && existing.collection == null) {
                    dao.put(existing.copy(collection = collection, collectionTitle = collectionTitle, position = i))
                }
            }
            reload()
            DownloadWorker.start(context)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onDone(added) }
        }
    }

    /** Cancels everything still waiting in a group (already saved lessons stay). */
    fun cancelPending(videoIds: List<String>) {
        io.launch {
            videoIds.forEach { id ->
                dao.get(id)?.takeIf { it.status != Download.Status.DONE }?.let { d ->
                    listOf(d.audioUri, d.thumbUri, d.subsUri).forEach(storage::delete)
                    dao.delete(id)
                }
            }
            reload()
        }
    }

    /** Deletes a whole group, saved files included. */
    fun deleteAll(videoIds: List<String>) {
        io.launch {
            videoIds.forEach { id ->
                dao.get(id)?.let { d -> listOf(d.audioUri, d.thumbUri, d.subsUri).forEach(storage::delete) }
                dao.delete(id)
            }
            reload()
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
    fun local(videoId: String): Download? {
        val d = dao.get(videoId)?.takeIf { it.status == Download.Status.DONE && it.audioUri != null } ?: return null
        if (storage.exists(d.audioUri!!)) return d
        // Deleted with another app: played from the internet, and the list offers to download it again.
        save(d.copy(status = Download.Status.FAILED))
        return null
    }

    /**
     * Lessons waiting but no job running (Android dropped it): start it again, and tell us once.
     * Called when the app opens and when the downloads are shown.
     * [now]: also a job that is only waiting for its next try (the network changed).
     */
    fun kick(now: Boolean = false) {
        io.launch {
            val pending = dao.all().count { it.status == Download.Status.QUEUED || it.status == Download.Status.DOWNLOADING }
            if (pending == 0) return@launch
            val infos = runCatching { androidx.work.WorkManager.getInstance(context).getWorkInfosForUniqueWork("downloads").get() }.getOrNull()
            val alive = infos?.any { it.state == androidx.work.WorkInfo.State.RUNNING || (!now && it.state == androidx.work.WorkInfo.State.ENQUEUED) } == true
            if (!alive) {
                DownloadWorker.start(context)
                if (!now) runCatching { com.durus.app.core.Telemetry.send("diag", "downloads restarted: $pending waiting, job ${infos?.map { it.state }}") }
            }
        }
    }

    // used by the reconciler
    internal fun all(): List<Download> = dao.all()

    // used by the worker
    internal fun next(): Download? = dao.next()
    /** False once the user cancelled it (the job then stops and removes the partial file). */
    internal fun exists(videoId: String) = dao.exists(videoId)

    internal fun save(d: Download) {
        if (!dao.exists(d.videoId)) return // cancelled meanwhile: never bring it back
        dao.put(d)
        _downloads.value = _downloads.value.map { if (it.videoId == d.videoId) d else it }
    }
}
