package com.durus.app.ui.downloads

import androidx.compose.material.icons.outlined.Download
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Download
import com.durus.app.data.search.TextNorm
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.MenuAction
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.components.downloadAll
import com.durus.app.ui.components.rememberPlayingId
import com.durus.app.ui.components.scrollbar
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.theme.Accent

/**
 * Downloaded lessons, organised like on YouTube: a downloaded channel or playlist stays one group,
 * in its own order; single videos are grouped by scholar. Lessons being downloaded come first.
 * Each group shows a few lessons and "Show more" (no endless list), and its "⋮" cancels or deletes
 * the whole group at once.
 */
fun LazyListScope.downloadsSection(
    downloads: List<Download>,
    play: PlayActions,
    playingId: String?,
    progress: Map<String, Float>,
    showTitle: Boolean,
    shown: MutableMap<String, Int>,
) {
    if (downloads.isEmpty()) return
    item(key = "dl-kick") { androidx.compose.runtime.LaunchedEffect(Unit) { AppGraph.downloads.kick() } }
    if (showTitle) item(key = "dl-title") {
        SectionTitle(stringResource(R.string.downloads), leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.Download) })
    }
    val groups = downloads.groupBy { it.collection ?: ("s:" + (it.scholar ?: it.channelName)) }
    // Groups with a download in progress first.
    groups.entries.sortedBy { (_, list) -> if (list.any { it.status != Download.Status.DONE }) 0 else 1 }
        .forEach { (key, list) ->
            val title = list.first().collectionTitle ?: list.first().scholar ?: list.first().channelName
            val ordered = list.sortedWith(compareBy<Download> {
                when (it.status) {
                    Download.Status.DOWNLOADING -> 0
                    Download.Status.QUEUED -> 1
                    Download.Status.FAILED -> 2
                    Download.Status.DONE -> 3
                }
            }.thenBy { it.position }.thenByDescending { it.addedAt })
            val limit = shown[key] ?: 5
            item(key = "dl-g-$key") { GroupHeader(title, list, key) }
            items(ordered.take(limit), key = { "dl-" + it.videoId }) { d ->
                val ready = list.filter { it.status == Download.Status.DONE }.sortedBy { it.position }
                DownloadRow(d, ready, key, title, play, playingId, progress)
            }
            if (ordered.size > limit) item(key = "dl-more-$key") {
                androidx.compose.material3.TextButton(
                    onClick = { shown[key] = limit + 20 },
                    modifier = Modifier.padding(start = 8.dp),
                ) { Text(stringResource(R.string.show_more) + " (${ordered.size - limit})", color = Accent) }
            }
        }
}

@Composable
private fun GroupHeader(title: String, list: List<Download>, key: String) {
    val done = list.count { it.status == Download.Status.DONE }
    val pending = list.count { it.status != Download.Status.DONE }
    val context = androidx.compose.ui.platform.LocalContext.current
    // A playlist only partly saved: how many are missing, and one tap to complete it.
    val url = key.removePrefix("pl:").takeIf { key.startsWith("pl:") }
    val size = url?.let { AppGraph.kv.get("plsize:$key")?.toIntOrNull() }
    val missing = size?.let { it - list.size }?.takeIf { it > 0 }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Accent, maxLines = 1)
            Text(
                if (pending > 0) stringResource(R.string.downloads_progress, done, list.size) else stringResource(R.string.downloads_count, done),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (url != null && missing != null) androidx.compose.material3.TextButton(onClick = {
            com.durus.app.ui.components.downloadPlaylist(context, url, title)
        }) { Text(stringResource(R.string.download_missing, missing), color = Accent, fontSize = 13.sp) }
        com.durus.app.ui.components.MoreMenu(buildList {
            if (url != null) add(MenuAction(androidx.compose.material.icons.Icons.Outlined.Download, stringResource(R.string.download_complete)) {
                com.durus.app.ui.components.downloadPlaylist(context, url, title)
            })
            if (pending > 0) add(MenuAction(Icons.Filled.Close, stringResource(R.string.downloads_cancel, pending)) {
                AppGraph.downloads.cancelPending(list.map { it.videoId })
            })
            add(MenuAction(Icons.Outlined.Delete, stringResource(R.string.downloads_delete_all)) {
                AppGraph.downloads.deleteAll(list.map { it.videoId })
            })
        })
    }
}

@Composable
private fun DownloadRow(
    d: Download,
    ready: List<Download>,
    groupKey: String,
    groupName: String,
    play: PlayActions,
    playingId: String?,
    progress: Map<String, Float>,
) {
    val context = LocalContext.current
    // YouTube refuses this network: say why it waits and what helps.
    val refused by com.durus.app.core.Route.refused.collectAsStateWithLifecycle()
    val sub = when (d.status) {
        Download.Status.DONE -> d.channelName
        Download.Status.FAILED -> stringResource(R.string.download_failed)
        Download.Status.QUEUED -> stringResource(if (refused) R.string.download_refused else R.string.download_waiting)
        else -> stringResource(R.string.downloading) + " " + (d.progress * 100).toInt() + " %"
    }
    Column {
        VideoRow(
            d.title, sub, d.thumbnail, progress[d.videoId], d.durationSec, highlighted = d.videoId == playingId,
            menu = buildList {
                if (d.status == Download.Status.FAILED) add(
                    MenuAction(Icons.Filled.Refresh, stringResource(R.string.retry)) { downloadAll(context, listOf(d.toQueueItem())) }
                )
                add(MenuAction(Icons.Outlined.Delete, stringResource(R.string.delete)) { AppGraph.downloads.delete(d.videoId) })
            },
        ) {
            when (d.status) {
                Download.Status.DONE -> play.playList("dl:$groupKey", groupName, ready.map { it.toQueueItem() },
                    ready.indexOfFirst { it.videoId == d.videoId }.coerceAtLeast(0))
                Download.Status.FAILED -> downloadAll(context, listOf(d.toQueueItem()))
                else -> Unit
            }
        }
        if (d.status == Download.Status.DOWNLOADING || d.status == Download.Status.QUEUED) {
            LinearProgressIndicator(
                progress = { d.progress }, color = Accent,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(2.dp),
            )
        }
    }
}

/** Home screen without internet: the app works the same, with only the downloaded lessons. */
@Composable
fun OfflineHome(play: PlayActions) {
    val downloads by AppGraph.downloads.downloads.collectAsStateWithLifecycle()
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val playingId = rememberPlayingId()
    var query by rememberSaveable { mutableStateOf("") }
    val expanded = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val words = TextNorm.normalize(query).split(' ').filter { it.isNotBlank() }
    val shown = downloads.filter { it.status == Download.Status.DONE }.filter { d ->
        val hay = TextNorm.normalize(d.title + " " + d.channelName + " " + d.scholar.orEmpty()).split(' ')
        words.all { w -> hay.any { it.startsWith(w) || TextNorm.closeEnough(it, w) } }
    }
    LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.CloudOff, null, tint = Accent)
                Text(stringResource(R.string.offline_banner), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
        if (shown.isEmpty()) item { CenteredMessage(stringResource(R.string.no_downloads)) }
        downloadsSection(shown, play, playingId, progress, showTitle = false, expanded)
    }
}
