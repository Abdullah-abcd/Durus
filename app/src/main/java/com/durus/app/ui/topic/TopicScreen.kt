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
