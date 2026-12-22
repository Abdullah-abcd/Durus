package com.durus.app.ui.foryou

import com.durus.app.ui.home.ScrollTopButton
import androidx.compose.ui.res.vectorResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Video
import com.durus.app.ui.components.rememberCached
import com.durus.app.ui.home.ClipOrigin
import com.durus.app.ui.home.ClipsStart
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.launch

/**
 * "For you": one simple endless list like YouTube — big videos, and now and then four shorts
 * (often at first, then rarer). Chosen by what the user likes, never what he finished.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ForYouScreen(nav: Navigator, play: PlayActions) {
    val rows by AppGraph.catalog.rows.collectAsStateWithLifecycle()
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var version by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    val feed by rememberCached("foryou.feed", emptyList<Video>(), rows, version) {
        val recent = com.durus.app.data.hub.Signals.watched()
        val subs = AppGraph.library.subscribedChannelUrls()
        val subIds = AppGraph.catalog.channels.value.filter { it.url in subs }.mapNotNull { it.id }.toSet()
        val done = AppGraph.library.progress.value
        com.durus.app.data.hub.Taste.preferred(
            com.durus.app.data.repo.ClipsRanker(recent, subIds).rank(AppGraph.catalog.feedVideos())
                .filter { (done[it.id] ?: 0f) < 0.9f && !AppGraph.catalog.isRecitation(it) })
    }
    val clips by rememberCached("foryou.clips", emptyList<Video>(), rows, version) {
        com.durus.app.data.repo.ClipsRanker(com.durus.app.data.hub.Signals.watched(), emptySet(), com.durus.app.data.repo.SeenClips.get())
            .rank(AppGraph.catalog.shorts(200)).filter { !AppGraph.catalog.isRecitation(it) }
    }
    var shown by rememberSaveable { mutableIntStateOf(20) }
    var tip by remember { mutableStateOf(AppGraph.kv.get("tip_longpress") == null) }
    val width = LocalConfiguration.current.screenWidthDp.dp - 32.dp
    // Shorts after these many videos: 4, 4, 6, 7, 8, then every 12.
    val breaks = remember { (listOf(4, 8, 14, 21, 29) + (41..2000 step 12)).toSet() }

    // Pulled down: the wheel turns until the new list is there.
    LaunchedEffect(feed) { if (refreshing) { kotlinx.coroutines.delay(600); refreshing = false } }
    LaunchedEffect(refreshing) { if (refreshing) { kotlinx.coroutines.delay(6_000); refreshing = false } }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(isRefreshing = refreshing, onRefresh = {
        refreshing = true; com.durus.app.ui.components.MemCache.map.remove("foryou.feed"); version++
    }, modifier = Modifier.fillMaxSize()) {
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.for_you), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { nav.open(Screen.Search) }) { Icon(Icons.Filled.Search, stringResource(R.string.search)) }
                }
            }
            // Once: people do not guess the long press.
            if (tip) item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)).padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.tip_longpress), fontSize = 13.sp, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                    IconButton(onClick = { tip = false; AppGraph.kv.put("tip_longpress", "1") }) { Icon(Icons.Filled.Close, null) }
                }
            }
            if (rows.isEmpty()) item {
                com.durus.app.ui.components.CatalogWaiting(Modifier.fillMaxWidth())
            } else if (feed.isEmpty()) item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Accent) }
            }
            feed.take(shown).forEachIndexed { i, v ->
                item(key = "fy-${v.id}") {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        com.durus.app.ui.components.VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec,
                            width = width, date = v.publishedAt, item = v.toQueueItem()) { scope.launch { play.playVideo(v) } }
                    }
                }
                if ((i + 1) in breaks) {
                    val n = breaks.count { it <= i + 1 } - 1
                    val block = clips.drop(n * 4).take(4)
                    if (block.size == 4) item(key = "fys-$i") {
                        Column(Modifier.padding(vertical = 8.dp)) {
                            com.durus.app.ui.components.SectionTitle(stringResource(R.string.clips), boxed = true, leading = {
                                com.durus.app.ui.components.SectionIcon(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_clips)) })
                            com.durus.app.ui.home.ShortsGrid(block) { ClipsStart.open(it, ClipOrigin.HOME); nav.selectTab(Screen.Clips) }
                        }
                    }
                }
            }
            if (feed.size > shown) item(key = "fy-more-$shown") {
                LaunchedEffect(shown) { shown += 15 }
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = Accent)
                }
            }
        }
        ScrollTopButton(listState)
    }
}
