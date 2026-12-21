package com.durus.app.ui.components

import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueItem
import com.durus.app.ui.theme.Accent

/**
 * Puts lessons in the download queue, filed under their scholar.
 * [collection]: a whole channel ("ch:…") or playlist ("pl:…"), kept organised and in order.
 */
fun downloadAll(
    context: android.content.Context, items: List<QueueItem>,
    collection: String? = null, collectionTitle: String? = null,
) {
    if (items.isEmpty()) return
    val byId = AppGraph.catalog.channels.value.associateBy { it.id }
    AppGraph.downloads.enqueue(items, { item ->
        byId[item.channelId]?.let { c -> c.dedicatedTo ?: c.scholars.singleOrNull() }
    }, collection, collectionTitle) { added ->
        Toast.makeText(context, context.getString(R.string.download_queued) + " ($added)", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Downloads a whole playlist: its full list is fetched first (never a half-loaded page), in episode
 * order. Lessons already saved are skipped, so the same call also completes a playlist half downloaded.
 */
fun downloadPlaylist(context: android.content.Context, url: String, title: String) {
    Toast.makeText(context, R.string.download_preparing, Toast.LENGTH_SHORT).show()
    AppGraph.io.launch {
        val items = runCatching { AppGraph.newPipe.playlist(url).items }
            .onFailure { e -> com.durus.app.core.Telemetry.send("diag", "playlist download: list failed $url\n" +
                com.durus.app.core.Telemetry.shorten(e.stackTraceToString()).take(1500)) }
            .getOrNull()
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            if (items.isNullOrEmpty()) { Toast.makeText(context, R.string.error_loading, Toast.LENGTH_LONG).show(); return@withContext }
            AppGraph.kv.put("plsize:pl:$url", items.size.toString())
            val byId = AppGraph.catalog.channels.value.associateBy { it.id }
            AppGraph.downloads.enqueue(items, { item -> byId[item.channelId]?.let { c -> c.dedicatedTo ?: c.scholars.singleOrNull() } },
                "pl:$url", title) { added ->
                Toast.makeText(context, if (added == 0) context.getString(R.string.download_already)
                    else context.getString(R.string.download_queued) + " ($added)", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

/** Long press on a playlist: download it all, share it. */
@Composable
fun playlistMenu(url: String, title: String): List<MenuAction> {
    val context = LocalContext.current
    return listOf(
        MenuAction(Icons.Outlined.Download, stringResource(R.string.download_all)) { downloadPlaylist(context, url, title) },
        MenuAction(Icons.Filled.Share, stringResource(R.string.share)) {
            val link = if (url.startsWith("http")) url else "https://www.youtube.com/playlist?list=$url"
            context.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, "$title\n$link"), null))
        },
    )
}

/** Download icon: empty → tap to download; ring while downloading; gold tick when saved. */
@Composable
fun DownloadButton(item: QueueItem) {
    val context = LocalContext.current
    val downloads by AppGraph.downloads.downloads.collectAsStateWithLifecycle()
    val d = downloads.firstOrNull { it.videoId == item.videoId }
    IconButton(onClick = {
        if (d == null || d.status == Download.Status.FAILED) downloadAll(context, listOf(item))
    }) {
        when (d?.status) {
            Download.Status.DONE -> Icon(Icons.Filled.DownloadDone, stringResource(R.string.downloaded), tint = Accent)
            Download.Status.QUEUED, Download.Status.DOWNLOADING -> Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { d.progress }, modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = Accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
            else -> Icon(Icons.Outlined.Download, stringResource(R.string.download))
        }
    }
}

/** "Download all" icon for a playlist or a channel; a wheel while the list is being prepared. */
@Composable
fun DownloadAllButton(preparing: Boolean = false, onClick: () -> Unit) {
    IconButton(onClick = { if (!preparing) onClick() }) {
        if (preparing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Accent)
        else Icon(Icons.Outlined.Download, stringResource(R.string.download_all))
    }
}

/** Long-press menu of a video: download, share, report (watch later is the badge on the picture). */
@Composable
fun videoMenu(item: QueueItem): List<MenuAction> {
    val context = LocalContext.current
    val playing = com.durus.app.player.Playback.state.value.context != null
    return listOfNotNull(
        // A small queue: this lesson will start right after the current one.
        if (playing) MenuAction(Icons.Filled.QueuePlayNext, stringResource(R.string.play_next)) {
            com.durus.app.player.Playback.playNext(item)
            Toast.makeText(context, R.string.added_next, Toast.LENGTH_SHORT).show()
        } else null,
        // Watch later, for every lesson (recommended, Home, search…).
        run {
            val inList = com.durus.app.core.AppGraph.library.isFavorite("wl:${item.videoId}")
            MenuAction(Icons.Outlined.WatchLater, stringResource(if (inList) R.string.remove_from_wl else R.string.watch_later)) {
                toggleWatchLater(item)
                Toast.makeText(context, if (inList) R.string.removed_from_wl else R.string.added_wl, Toast.LENGTH_SHORT).show()
            }
        },
        MenuAction(Icons.Outlined.Download, stringResource(R.string.download)) { downloadAll(context, listOf(item)) },
        MenuAction(Icons.Filled.Share, stringResource(R.string.share)) {
            shareVideo(context, item.videoId, item.title)
        },
        MenuAction(Icons.Outlined.Flag, stringResource(R.string.report)) {
            com.durus.app.ui.report.Reports.ask(
                com.durus.app.ui.report.ReportTarget(com.durus.app.ui.report.ReportTarget.Kind.VIDEO, item.videoId, item.title)
            )
        },
    )
}
