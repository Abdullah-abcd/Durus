package com.durus.app.ui.topic

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.ui.components.scrollbar
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Topic
import com.durus.app.data.model.Video
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.components.rememberLibraryKeys
import com.durus.app.ui.components.toggleWatchLater
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Lessons of one science (fiqh, tafsir...) or one subject (marriage, prayer...). */
@Composable
fun TopicScreen(topic: Topic, nav: Navigator, play: PlayActions) {
    com.durus.app.data.hub.Hub.of(topic)?.let { com.durus.app.ui.hub.HubScreen(it, nav, play); return }
    TopicByScholar(topic, nav, play)
}

/** Subjects without their own universe: one row per scholar instead of one endless list. */
@Composable
private fun TopicByScholar(topic: Topic, nav: Navigator, play: PlayActions) {
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val groups by androidx.compose.runtime.produceState<List<Pair<String, List<Video>>>?>(null, topic) {
        value = withContext(Dispatchers.IO) {
            val byId = AppGraph.catalog.channels.value.associateBy { it.id }
            AppGraph.catalog.topicVideos(topic.keywords, recitations = topic == Topic.RECITATION)
                .groupBy { v -> byId[v.channelId]?.scholarGroup ?: v.channelName }
                .entries.sortedByDescending { it.value.size }.take(12).map { it.key to it.value }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(topic.label), nav::back)
        val list = groups
        if (list != null && list.isEmpty()) CenteredMessage(stringResource(R.string.no_results))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            list.orEmpty().forEach { (name, videos) ->
                item(key = "h$name") {
                    Text(name, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp))
                }
                item(key = "r$name") {
                    androidx.compose.foundation.lazy.LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                        items(videos.take(15), key = { it.id }) { v ->
                            com.durus.app.ui.components.VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec,
                                width = 210.dp, date = v.publishedAt, item = v.toQueueItem()) { scope.launch { play.playVideo(v) } }
                        }
                    }
                }
            }
        }
    }
}

@Suppress("unused")
@Composable
private fun TopicList(topic: Topic, nav: Navigator, play: PlayActions) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val playingId = com.durus.app.ui.components.rememberPlayingId()
    var videos by remember { mutableStateOf<List<Video>?>(null) }
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val keys = rememberLibraryKeys()
    val scope = rememberCoroutineScope()
    LaunchedEffect(topic) { videos = withContext(Dispatchers.IO) { AppGraph.catalog.topicVideos(topic.keywords) } }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(topic.label), nav::back)
        val list = videos
        if (list != null && list.isEmpty()) CenteredMessage(stringResource(R.string.no_results))
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            items(list.orEmpty(), key = { it.id }) { v ->
                VideoRow(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt,
                        highlighted = v.id == playingId, item = v.toQueueItem(),
                    watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }) {
                    scope.launch { play.playVideo(v) }
                }
            }
        }
    }
}
