package com.durus.app.ui.downloads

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
 * Downloaded lessons grouped by scholar, like the folders on the phone.
 * Tapping one plays the scholar's downloads in a row (works without internet).
 */
fun LazyListScope.downloadsSection(
    downloads: List<Download>,
    play: PlayActions,
    playingId: String?,
    progress: Map<String, Float>,
    showTitle: Boolean,
) {
    if (downloads.isEmpty()) return
    if (showTitle) item(key = "dl-title") { SectionTitle(stringResource(R.string.downloads)) }
    downloads.groupBy { it.scholar ?: it.channelName }.forEach { (group, list) ->
        item(key = "dl-g-$group") {
            Text(group, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Accent,
                modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp))
        }
        items(list, key = { "dl-" + it.videoId }) { d -> DownloadRow(d, list, group, play, playingId, progress) }
    }
}

@Composable
private fun DownloadRow(
    d: Download,
    group: List<Download>,
    groupName: String,
    play: PlayActions,
    playingId: String?,
    progress: Map<String, Float>,
) {
    val context = LocalContext.current
    val ready = group.filter { it.status == Download.Status.DONE }
    val sub = when (d.status) {
        Download.Status.DONE -> d.channelName
        Download.Status.FAILED -> stringResource(R.string.download_failed)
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
                Download.Status.DONE -> play.playList("dl:$groupName", groupName, ready.map { it.toQueueItem() },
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
        downloadsSection(shown, play, playingId, progress, showTitle = false)
    }
}
