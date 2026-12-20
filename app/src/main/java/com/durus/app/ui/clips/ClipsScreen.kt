@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui.clips

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.Video
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.player.Playback
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.SubscribeButton
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Clips tab: short videos of the listed channels, one per screen, swipe up for the next. */
@Composable
fun ClipsScreen(nav: Navigator) {
    var clips by remember { mutableStateOf<List<Video>?>(null) }
    LaunchedEffect(Unit) {
        val catalog = AppGraph.catalog
        val library = AppGraph.library
        suspend fun ranked(): List<Video> = withContext(Dispatchers.IO) {
            val subs = library.subscribedChannelUrls()
            val subIds = catalog.channels.value.filter { it.url in subs }.mapNotNull { it.id }.toSet()
            com.durus.app.data.repo.ClipsRanker(library.recentlyWatched(), subIds).rank(catalog.shorts())
        }
        val first = ranked()
        if (first.isNotEmpty()) clips = first
        // Then get more clips from the channels' Shorts tabs; new ones are added after the current ones.
        val found = catalog.fetchShorts(library.subscribedChannelUrls())
        val current = clips.orEmpty()
        if (found > 0 || current.isEmpty()) {
            val known = current.map { it.id }.toSet()
            clips = current + ranked().filter { it.id !in known }
        }
    }
    val list = clips
    when {
        list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        list.isEmpty() -> CenteredMessage(stringResource(R.string.no_clips))
        else -> ClipsPager(list, nav)
    }
}

@Composable
private fun ClipsPager(clips: List<Video>, nav: Navigator) {
    val state by Playback.state.collectAsStateWithLifecycle()
    val favorites by AppGraph.library.favorites.collectAsStateWithLifecycle()
    val channels by AppGraph.catalog.channels.collectAsStateWithLifecycle()
    val pager = rememberPagerState { clips.size }
    val queue = remember(clips) {
        QueueContext(LibraryRepository.SHORTS, "Clips", clips.map { it.toQueueItem() })
    }

    // The page on screen is the one playing.
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            val ctx = Playback.state.value.context
            if (ctx?.key != LibraryRepository.SHORTS || ctx.index != page) Playback.play(queue, page, 0)
        }
    }
    // When a clip ends, the player moves on: follow it.
    LaunchedEffect(state.context?.index) {
        val ctx = state.context
        if (ctx?.key == LibraryRepository.SHORTS && ctx.index != pager.currentPage) pager.animateScrollToPage(ctx.index)
    }
    // Leaving the tab pauses the clip (like other apps).
    DisposableEffect(Unit) {
        onDispose { if (Playback.state.value.playing?.key == LibraryRepository.SHORTS) Playback.player?.pause() }
    }

    VerticalPager(pager, Modifier.fillMaxSize().background(Color.Black)) { page ->
        val v = clips[page]
        val playingHere = state.playing?.key == LibraryRepository.SHORTS && state.playing?.index == page
        Box(Modifier.fillMaxSize()) {
            AsyncImage(model = v.thumbnail, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
            if (playingHere) {
                val sessionPlayer = Playback.sessionPlayer
                AndroidView(
                    factory = { c ->
                        PlayerView(c).apply {
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                            keepScreenOn = true
                        }
                    },
                    update = { it.player = sessionPlayer },
                    onRelease = { it.player = null },
                    modifier = Modifier.fillMaxSize().clickable { Playback.togglePlay() }
                )
            }
            if (state.loading && state.context?.index == page) CircularProgressIndicator(Modifier.align(Alignment.Center))
            // Title, channel and Subscribe over a dark gradient at the bottom.
            val channel = channels.firstOrNull { it.id == v.channelId }
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                    .padding(16.dp)
            ) {
                Text(v.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 3)
                Spacer(Modifier.padding(top = 6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(v.channelName, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false).clickable {
                            channel?.let { nav.open(Screen.ChannelPage(it)) }
                        })
                    if (channel != null) {
                        val fav = com.durus.app.data.model.Favorite.channel(channel)
                        SubscribeButton(favorites.any { it.key == fav.key }) { AppGraph.library.toggleFavorite(fav) }
                    }
                }
            }
        }
    }
}
