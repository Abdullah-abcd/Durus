package com.durus.app.ui.inbox

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Video
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.components.scrollbar
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The bell: new videos of your subscriptions, inside the app only (no phone notifications). */
@Composable
fun InboxScreen(nav: Navigator, play: PlayActions) {
    var videos by remember { mutableStateOf<List<Video>?>(null) }
    var seenBefore by remember { mutableStateOf(0L) }
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            seenBefore = AppGraph.kv.get("inbox_seen")?.toLongOrNull() ?: 0L
            videos = AppGraph.catalog.subscriptionVideos(AppGraph.library.subscribedChannelUrls(), 60)
            AppGraph.kv.put("inbox_seen", System.currentTimeMillis().toString())
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.inbox), nav::back)
        val list = videos
        if (list != null && list.isEmpty()) CenteredMessage(stringResource(R.string.inbox_empty))
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            items(list.orEmpty(), key = { it.id }) { v ->
                // New since your last visit: highlighted in gold.
                VideoRow(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt,
                    highlighted = v.publishedAt > seenBefore, item = v.toQueueItem()) { scope.launch { play.playVideo(v) } }
            }
        }
    }
}
