package com.durus.app.ui.playlist

import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.PushPin
import com.durus.app.core.AppGraph
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.Download
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.ui.components.scrollbar
import com.durus.app.data.model.PlaylistRef
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.FavoriteButton
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.components.rememberLibraryKeys
import com.durus.app.ui.components.toggleWatchLater
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions

@Composable
fun PlaylistScreen(
    ref: PlaylistRef,
    channelName: String,
    nav: Navigator,
    play: PlayActions,
    highlight: String? = null,
    vm: PlaylistViewModel = viewModel(key = "playlist:" + ref.url) { PlaylistViewModel(ref, channelName) },
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val title = state.name.ifBlank { ref.name }
    val keys = rememberLibraryKeys()
    val playback by com.durus.app.player.Playback.state.collectAsStateWithLifecycle()
    // The video being watched (or the one you came from) is highlighted in gold, like on YouTube.
    val current = playback.playing?.current?.videoId ?: highlight ?: saved?.current?.videoId
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val currentIndex = state.items.indexOfFirst { it.videoId == current }
    androidx.compose.runtime.LaunchedEffect(currentIndex >= 0) {
        if (currentIndex >= 0) listState.scrollToItem(currentIndex)
    }

    Column(Modifier.fillMaxSize()) {
        val context = androidx.compose.ui.platform.LocalContext.current
        TopBar(com.durus.app.ui.components.rememberTitle(title), nav::back, actions = {
            com.durus.app.ui.components.DownloadAllButton { com.durus.app.ui.components.downloadPlaylist(context, ref.url, title) }
            // A real course can be pinned in "Your path" on Home.
            FavoriteButton(favorites.any { it.key == vm.key }, vm::toggleFavorite)
        })
        // "Continue" only when really started (not the first time), and not for a course (its own buttons say it).
        saved?.takeIf { (it.index > 0 || it.positionMs > 30_000) && !com.durus.app.ui.components.isCourse(title, state.items.size.toLong()) }?.let { s ->
            Button(onClick = { play.resume(s) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Text(
                    stringResource(R.string.continue_watching) + " · " +
                        stringResource(R.string.episode, s.index + 1, s.items.size),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (state.error) {
            CenteredMessage(stringResource(R.string.error_loading), stringResource(R.string.retry), vm::load)
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            // A course: two clear buttons — start (or go on) and follow it in "My courses".
            if (state.items.isNotEmpty() && com.durus.app.ui.components.isCourse(title, state.items.size.toLong())) item(key = "course-actions") {
                val started = saved?.takeIf { it.index > 0 || it.positionMs > 30_000 }
                val from = started?.index ?: state.items.indexOfFirst { (progress[it.videoId] ?: 0f) < 0.9f }.coerceAtLeast(0)
                val pins by com.durus.app.data.hub.Pins.changed.collectAsStateWithLifecycle()
                val pinned = androidx.compose.runtime.remember(pins) { com.durus.app.data.hub.Pins.isPinned(ref.url) }
                val pinRef = ref.copy(name = title, count = state.items.size.toLong())
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.Button(onClick = { started?.let { play.resume(it) } ?: play.playList(vm.key, title, state.items, from) }, modifier = Modifier.weight(1f)) {
                        Icon(androidx.compose.material.icons.Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (started != null || from > 0) stringResource(R.string.resume_episode, from + 1) else stringResource(R.string.start_course))
                    }
                    androidx.compose.material3.OutlinedButton(onClick = {
                        val r = com.durus.app.data.hub.Pins.toggle(pinRef, channelName)
                        android.widget.Toast.makeText(context, when (r) {
                            com.durus.app.data.hub.Pins.Result.PINNED -> R.string.pinned
                            com.durus.app.data.hub.Pins.Result.UNPINNED -> R.string.unpinned
                            com.durus.app.data.hub.Pins.Result.FULL -> R.string.pin_full_subject
                        }, android.widget.Toast.LENGTH_LONG).show()
                    }, modifier = Modifier.weight(1f)) {
                        Icon(if (pinned) androidx.compose.material.icons.Icons.Filled.PushPin else androidx.compose.material.icons.Icons.Outlined.PushPin,
                            null, Modifier.size(18.dp), tint = if (pinned) com.durus.app.ui.theme.Accent else androidx.compose.ui.graphics.Color.Unspecified)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(if (pinned) R.string.following else R.string.follow_course), maxLines = 1)
                    }
                }
            }
            // Some lessons of this playlist are saved, not all: offer to complete it.
            item(key = "dl-missing") {
                val downloads by AppGraph.downloads.downloads.collectAsStateWithLifecycle()
                val ids = androidx.compose.runtime.remember(state.items) { state.items.map { it.videoId }.toSet() }
                val saved = downloads.count { it.videoId in ids }
                val missing = state.items.size - saved
                if (!state.loading && saved > 0 && missing > 0) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                    .background(com.durus.app.ui.theme.Accent.copy(alpha = 0.12f), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Download, null, tint = com.durus.app.ui.theme.Accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.downloads_progress, saved, state.items.size), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    androidx.compose.material3.TextButton(onClick = { com.durus.app.ui.components.downloadPlaylist(context, ref.url, title) }) {
                        Text(stringResource(R.string.download_missing, missing), color = com.durus.app.ui.theme.Accent)
                    }
                }
            }
            itemsIndexed(state.items, key = { i, v -> "$i-${v.videoId}" }) { i, v ->
                VideoRow(
                    "${i + 1}. ${v.title}", v.channelName, v.thumbnail, progress[v.videoId], v.durationSec, date = v.publishedAt,
                    highlighted = v.videoId == current,
                    item = v,
                    watchLater = "wl:${v.videoId}" in keys, onWatchLater = { toggleWatchLater(v) },
                ) { play.playList(vm.key, title, state.items, i) }
            }
            if (state.loading) item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}
