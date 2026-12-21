package com.durus.app.ui.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.hub.Hub
import com.durus.app.data.hub.HubRepository
import com.durus.app.data.model.Video
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.VideoCard
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.components.rememberLibraryKeys
import com.durus.app.ui.components.scrollbar
import com.durus.app.ui.components.toggleWatchLater
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A universe: one title, a few clear rows (each row = one precise theme), "See more" for each. */
@Composable
fun HubScreen(hub: Hub, nav: Navigator, play: PlayActions) {
    Column(Modifier.fillMaxSize()) {
        TopBar(hub.title.get(), nav::back)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            hub.sections.forEachIndexed { i, section ->
                item(key = "s$i") { HubRow(hub, i, nav, play) }
            }
        }
    }
}

@Composable
private fun HubRow(hub: Hub, index: Int, nav: Navigator, play: PlayActions) {
    val section = hub.sections[index]
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val keys = rememberLibraryKeys()
    val scope = rememberCoroutineScope()
    val videos by produceState<List<Video>?>(null, section) { value = withContext(Dispatchers.IO) { HubRepository.videos(section) } }
    val series by produceState(emptyList<Pair<com.durus.app.data.model.PlaylistRef, String>>(), section) {
        value = withContext(Dispatchers.IO) { HubRepository.playlists(section) }
    }
    Column(Modifier.padding(top = 14.dp)) {
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(section.title.get(), fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if ((videos?.size ?: 0) > 6) TextButton(onClick = { nav.open(Screen.HubSection(hub, index)) }) {
                Text(stringResource(R.string.see_all), color = Accent)
            }
        }
        val list = videos
        when {
            list == null -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.padding(8.dp), strokeWidth = 2.dp)
            }
            list.isEmpty() -> Text(stringResource(R.string.no_results), color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            else -> LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // A whole series first (it is what we want people to follow), then single lessons,
                // with a second series further on — never only series in a row.
                series.firstOrNull()?.let { (p, ch) ->
                    item(key = "pl0") {
                        com.durus.app.ui.components.PlaylistCard(p.name, ch, p.thumbnail, p.count, width = 210.dp) {
                            nav.open(Screen.PlaylistPage(p, ch))
                        }
                    }
                }
                items(list.take(4), key = { it.id }) { v ->
                    VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, width = 210.dp, date = v.publishedAt,
                        watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }, item = v.toQueueItem()) {
                        scope.launch { play.playVideo(v) }
                    }
                }
                series.getOrNull(1)?.let { (p, ch) ->
                    item(key = "pl1") {
                        com.durus.app.ui.components.PlaylistCard(p.name, ch, p.thumbnail, p.count, width = 210.dp) {
                            nav.open(Screen.PlaylistPage(p, ch))
                        }
                    }
                }
                items(list.drop(4).take(8), key = { it.id }) { v ->
                    VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, width = 210.dp, date = v.publishedAt,
                        watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }, item = v.toQueueItem()) {
                        scope.launch { play.playVideo(v) }
                    }
                }
            }
        }
    }
}

/** All the videos of one row, as a list. */
@Composable
fun HubSectionScreen(hub: Hub, index: Int, nav: Navigator, play: PlayActions) {
    val section = hub.sections[index]
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val videos by produceState<List<Video>?>(null, section) { value = withContext(Dispatchers.IO) { HubRepository.videos(section, 100) } }
    Column(Modifier.fillMaxSize()) {
        TopBar(section.title.get(), nav::back)
        val list = videos
        if (list == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else if (list.isEmpty()) CenteredMessage(stringResource(R.string.no_results))
        else LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            items(list, key = { it.id }) { v ->
                VideoRow(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt, item = v.toQueueItem()) {
                    scope.launch { play.playVideo(v) }
                }
            }
        }
    }
}
