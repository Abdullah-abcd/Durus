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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Replay
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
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
    // Coming back to the tab: the clip plays again by itself.
    LaunchedEffect(Unit) {
        if (Playback.state.value.playing?.key == LibraryRepository.SHORTS) Playback.player?.play()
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
            val channel = channels.firstOrNull { it.id == v.channelId }
            ClipOverlay(v, channel, playingHere, favorites, nav)
        }
    }
}

/** Everything drawn over a clip: actions on the right, title/channel at the bottom, an easy seek bar. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ClipOverlay(
    v: Video,
    channel: com.durus.app.data.model.Channel?,
    playingHere: Boolean,
    favorites: List<com.durus.app.data.model.Favorite>,
    nav: Navigator,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val item = v.toQueueItem()
    val liked = favorites.any { it.key == "v:${v.id}" }
    var avatar by remember(channel?.url) { mutableStateOf(channel?.avatar) }
    LaunchedEffect(channel?.url) { if (avatar == null && channel != null) avatar = AppGraph.catalog.avatarOf(channel) }

    // Right side: channel picture, like, share, restart (big targets, easy to reach).
    Column(
        Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(18.dp)
    ) {
        if (channel != null) Box(Modifier.clickable { nav.open(Screen.ChannelPage(channel)) }) {
            com.durus.app.ui.components.Avatar(avatar, 46.dp)
        }
        ClipAction(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            tint = if (liked) com.durus.app.ui.theme.Accent else Color.White) {
            AppGraph.library.toggleFavorite(com.durus.app.data.model.Favorite.video(item))
        }
        ClipAction(Icons.Filled.Share) {
            com.durus.app.ui.components.shareVideo(context, v.id, v.title)
        }
        ClipAction(Icons.Filled.Replay) { Playback.player?.seekTo(0) }
    }

    // Bottom: title, channel + Subscribe, then the seek bar.
    Column(
        Modifier.align(Alignment.BottomStart).fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000))))
            .padding(start = 16.dp, end = 72.dp, top = 24.dp)
    ) {
        Text(v.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2)
        Spacer(Modifier.padding(top = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(v.channelName, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, maxLines = 1,
                modifier = Modifier.weight(1f, fill = false).clickable { channel?.let { nav.open(Screen.ChannelPage(it)) } })
            if (channel != null) {
                val fav = com.durus.app.data.model.Favorite.channel(channel)
                SubscribeButton(favorites.any { it.key == fav.key }) { AppGraph.library.toggleFavorite(fav) }
            }
        }
        Spacer(Modifier.padding(top = 4.dp))
        if (playingHere) SeekBar() else Spacer(Modifier.padding(top = 24.dp))
    }
}

@Composable
private fun ClipAction(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color = Color.White, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).background(Color(0x66000000), androidx.compose.foundation.shape.CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { androidx.compose.material3.Icon(icon, contentDescription = null, tint = tint) }
}

/** Always-visible seek bar with a big touch area: drag anywhere on it, it follows your finger. */
@Composable
private fun SeekBar() {
    var position by remember { mutableStateOf(0f) }
    var duration by remember { mutableStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            val p = Playback.player
            if (p != null && !dragging) {
                duration = p.duration.takeIf { it > 0 }?.toFloat() ?: 1f
                position = p.currentPosition.toFloat().coerceIn(0f, duration)
            }
            kotlinx.coroutines.delay(200)
        }
    }
    androidx.compose.material3.Slider(
        value = position, valueRange = 0f..duration,
        onValueChange = { dragging = true; position = it },
        onValueChangeFinished = { Playback.player?.seekTo(position.toLong()); dragging = false },
        colors = androidx.compose.material3.SliderDefaults.colors(
            thumbColor = com.durus.app.ui.theme.Accent, activeTrackColor = com.durus.app.ui.theme.Accent,
            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
        ),
        modifier = Modifier.fillMaxWidth().height(40.dp)
    )
}
