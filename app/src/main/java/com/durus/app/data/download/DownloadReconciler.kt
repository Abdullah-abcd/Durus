package com.durus.app.data.download

import com.durus.app.data.legacy.LegacyImporter
import com.durus.app.data.model.Download
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.schema.DownloadRow
import com.durus.app.data.userdb.schema.VideoRefRow
import com.durus.app.data.userdb.transaction

/**
 * Keeps three things in agreement: the files on the phone, the old table (the one the download job works on) and `download` in
 * `user.db`. A file that is not found is `missing`, never forgotten: a memory card can come back.
 */
class DownloadReconciler(
    private val db: UserDb,
    private val old: () -> List<Download>,
    /** Changes one line of the old table. */
    private val saveOld: (Download) -> Unit,
    /** Size of a file; null when it cannot be read. */
    private val size: (uri: String) -> Long?,
    private val exists: (uri: String) -> Boolean,
    private val now: () -> Long,
) {
    /** What was written last, to write only what changes. */
    private var last: Map<String, DownloadRow>? = null

    /** The whole comparison, files included, the first time; then only what changed in the old table. Not on the main thread. */
    fun run() {
        val before = last ?: db.user().downloadsNow().associateBy { it.videoId }
        val all = old()
        val rows = all.associate { d -> d.videoId to row(d, before[d.videoId], look = last == null) }
        val changed = rows.values.filter { it.worthWriting(before[it.videoId]) }
        // Deleted by the person. In `user.db` alone since longer: only when the file is gone too.
        val gone = before.values.filter { it.videoId !in rows && it.audioItag == null && it.videoItag == null }
            .filter { last != null || it.legacyPath?.let(exists) != true }.map { it.videoId }
        if (changed.isNotEmpty() || gone.isNotEmpty()) db.transaction {
            val refs = all.associateBy { it.videoId }
            db.user().snap(changed.mapNotNull { refs[it.videoId] }.map {
                VideoRefRow(
                    it.videoId, it.title, channelId = it.channelId.ifBlank { null }, channelName = it.channelName.ifBlank { null },
                    durationS = it.durationSec.takeIf { d -> d > 0 }?.toInt(), publishedAt = it.publishedAt.takeIf { p -> p > 0 }, snapAt = now(),
                )
            })
            changed.forEach(db.user()::addOrReplaceDownload)
            gone.forEach(db.user()::removeDownload)
        }
        val written = changed.mapTo(HashSet()) { it.videoId }
        last = rows.mapValues { (id, row) -> if (id in written) row else before.getValue(id) }
    }

    private fun row(d: Download, before: DownloadRow?, look: Boolean): DownloadRow {
        var state = LegacyImporter.downloadState(d.status.name)
        val file = d.audioUri
        // The old app says "failed" of a finished lesson whose file was not found (see DownloadRepository.local).
        val lost = d.status == Download.Status.FAILED && file != null && d.failures == 0 && d.bytesTotal > 0 && d.bytesDone >= d.bytesTotal
        when {
            state == "done" && file == null -> state = "missing"
            state == "done" && (look || before?.state != "done" || before.legacyPath != file) -> if (!exists(file!!)) state = "missing"
            lost -> {
                state = "missing"
                // Back, and whole: playable again without a new download.
                if (look && (size(file!!) ?: 0) >= d.bytesTotal) { state = "done"; saveOld(d.copy(status = Download.Status.DONE)) }
            }
        }
        return DownloadRow(
            d.videoId, bytesTotal = d.bytesTotal, bytesDone = d.bytesDone, state = state, failCount = d.failures, legacyPath = file,
            legacyThumb = d.thumbUri, legacySubs = d.subsUri, collection = d.collection, collectionTitle = d.collectionTitle,
            collectionPos = d.position, addedAt = d.addedAt,
        )
    }

    /** Bytes alone: every [STEP] only, the job saves them four times a megabyte. */
    private fun DownloadRow.worthWriting(before: DownloadRow?) =
        before == null || copy(bytesDone = 0) != before.copy(bytesDone = 0) || kotlin.math.abs(bytesDone - before.bytesDone) >= STEP

    private companion object { const val STEP = 4_000_000L }
}
