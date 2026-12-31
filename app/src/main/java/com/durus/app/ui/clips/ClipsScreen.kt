@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui.clips

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.VerticalPager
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
import kotlinx.coroutines.launch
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
    val vm: ClipsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val list by vm.clips.collectAsStateWithLifecycle()
    val clips = list
    // Opened from a clip on Home: that clip first.
    val start by com.durus.app.ui.home.ClipsStart.request.collectAsStateWithLifecycle()
    // (page, time): a new tap always counts, even on the same page as the last one.
    var startPage by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    val pip by com.durus.app.player2.Pip.showing.collectAsStateWithLifecycle()
    LaunchedEffect(start, clips != null) {
        val v = start ?: return@LaunchedEffect
        Playback.player?.pause() // the old clip stays silent while the new one loads
        if (clips != null) {
            val here = Playback.state.value.context?.takeIf { it.key == LibraryRepository.SHORTS }?.index ?: -1
            startPage = vm.bring(v, here, com.durus.app.ui.home.ClipsStart.origin, com.durus.app.ui.home.ClipsStart.query) to System.nanoTime()
            com.durus.app.ui.home.ClipsStart.request.value = null
        }
    }
    when {
        // A clip was just tapped elsewhere: the page opens straight on it, once it has its place.
        clips == null || start != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        clips.isEmpty() -> CenteredMessage(stringResource(R.string.no_clips))
        else -> {
            LaunchedEffect(Unit) {
                vm.refreshIfOld()
            }
            Box(Modifier.fillMaxSize()) {
                ClipsPager(clips, nav, startPage, vm)
                if (!pip) SwipeHint()
            }
        }
    }
}

/** The first times: a hand moving up shows that you swipe up for the next short (like TikTok/YouTube). */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.SwipeHint() {
    var show by remember { mutableStateOf((com.durus.app.core.AppGraph.kv.get("swipe_hint")?.toIntOrNull() ?: 0) < 3) }
    if (!show) return
    LaunchedEffect(Unit) {
        val n = (com.durus.app.core.AppGraph.kv.get("swipe_hint")?.toIntOrNull() ?: 0) + 1
        com.durus.app.core.AppGraph.kv.put("swipe_hint", n.toString())
        kotlinx.coroutines.delay(4_000); show = false
    }
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "swipe")
    val y by t.animateFloat(40f, -40f, androidx.compose.animation.core.infiniteRepeatable(
        androidx.compose.animation.core.tween(900), androidx.compose.animation.core.RepeatMode.Restart), label = "y")
    Column(Modifier.align(Alignment.Center).background(Color(0x99000000), androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
        .clickable { show = false }.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.material3.Icon(Icons.Filled.TouchApp, null, tint = Color.White,
            modifier = Modifier.size(48.dp).offset(y = y.dp))
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.swipe_up_hint), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ClipsPager(clips: List<Video>, nav: Navigator, startPage: Pair<Int, Long>?, vm: ClipsViewModel) {
    val state by Playback.state.collectAsStateWithLifecycle()
    val favorites by AppGraph.library.favorites.collectAsStateWithLifecycle()
    val channels by AppGraph.catalog.channels.collectAsStateWithLifecycle()
    val queue = remember(clips) {
        QueueContext(LibraryRepository.SHORTS, "Clips", clips.map { it.toQueueItem() })
    }
    // Always the latest list (the list changes when a clip is tapped on Home): an old copy made the
    // player start the clip that used to be at that place.
    val currentClips by androidx.compose.runtime.rememberUpdatedState(clips)
    val currentQueue by androidx.compose.runtime.rememberUpdatedState(queue)
    // Opens directly on the right clip: no scroll from the first one down to it.
    val pager = remember(startPage) {
        val held = Playback.state.value.context?.takeIf { it.key == LibraryRepository.SHORTS }?.current?.videoId
        androidx.compose.foundation.pager.PagerState(
            startPage?.first?.takeIf { it < clips.size } ?: ClipFollow.openingPage(clips.map { it.id }, held, vm.onScreen)
        ) { currentClips.size }
    }
    val pip by com.durus.app.player2.Pip.showing.collectAsStateWithLifecycle()

    // The page on screen is the one playing (checked by video, not only by place).
    fun playPage(page: Int) {
        val v = currentClips.getOrNull(page) ?: return
        AppGraph.io.launch { com.durus.app.data.repo.SeenClips.add(v.id) }
        val ctx = Playback.state.value.context
        if (ctx?.key != LibraryRepository.SHORTS || ctx.current?.videoId != v.id) {
            // Going back to a clip resumes where you left it.
            // Only a clip the player really holds (one still loading has no place of its own yet).
            val held = Playback.state.value.playing?.takeIf { it.key == LibraryRepository.SHORTS }?.current?.videoId
            val p = Playback.player
            if (held != null && p != null && p.currentMediaItem?.mediaId == held)
                ClipPositions.map[held] = ClipFollow.resumeAt(p.currentPosition, p.duration)
            Playback.play(currentQueue, page, ClipPositions.map[v.id] ?: 0)
        }
    }
    // The player follows the newest order of the list (no restart of the clip on screen).
    LaunchedEffect(queue) { Playback.swapQueue(queue.items) }
    // How much of each clip was watched: a clip watched to 80 % was chosen, a quick skip was not.
    val watched = remember { HashMap<String, Float>() }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1_000)
            val p = Playback.player ?: continue
            val ctx = Playback.state.value.playing ?: continue
            val id = ctx.current?.videoId ?: continue
            if (ctx.key != LibraryRepository.SHORTS || p.duration <= 0) continue
            val f = if (p.playbackState == androidx.media3.common.Player.STATE_ENDED) 1f else p.currentPosition.toFloat() / p.duration
            watched[id] = maxOf(watched[id] ?: 0f, f)
        }
    }
    LaunchedEffect(pager) {
        var last: Video? = null
        // Each time the page stops moving, the clip on it is the one that plays.
        snapshotFlow { if (pager.isScrollInProgress) null else pager.settledPage }.collect { page ->
            val here = page?.let { currentClips.getOrNull(it) } ?: return@collect
            last?.takeIf { it.id != here.id }?.let { vm.left(it, watched[it.id] ?: 0f, page) }
            last = here
            vm.onScreen = here.id
            playPage(page)
        }
    }
    // When a clip ends (or "next" on the headphones), the player moves on: follow it. Only when the clip
    // changes: a new order of the list must never move the page.
    val followed = remember(pager) { arrayOf(Playback.state.value.context?.current?.videoId) }
    LaunchedEffect(pager, state.context?.key, state.context?.current?.videoId) {
        val ctx = Playback.state.value.context
        val changed = ctx?.current?.videoId != followed[0]
        followed[0] = ctx?.current?.videoId
        if (!changed || ctx?.key != LibraryRepository.SHORTS || pager.isScrollInProgress) return@LaunchedEffect
        val i = currentClips.indexOfFirst { it.id == ctx.current?.videoId }
        when (ClipFollow.move(pager.currentPage, i)) {
            ClipFollow.Move.STAY -> Unit
            ClipFollow.Move.SLIDE -> pager.animateScrollToPage(i)
            ClipFollow.Move.JUMP -> pager.scrollToPage(i)
        }
    }
    // Coming back to the tab: the clip plays again by itself (a clip just tapped elsewhere waits until ready).
    LaunchedEffect(pager) {
        val s = Playback.state.value
        val here = currentClips.getOrNull(pager.currentPage)?.id
        if (com.durus.app.ui.home.ClipsStart.request.value == null &&
            s.playing?.key == LibraryRepository.SHORTS && s.playing?.current?.videoId == here) Playback.playOrRecover()
    }
    // Leaving the tab pauses the clip (like other apps).
    DisposableEffect(Unit) {
        onDispose { if (Playback.state.value.playing?.key == LibraryRepository.SHORTS) Playback.player?.pause() }
    }

    VerticalPager(pager, Modifier.fillMaxSize().background(Color.Black)) { page ->
        val v = clips[page]
        val playingHere = state.playing?.key == LibraryRepository.SHORTS && state.playing?.index == page
        Box(Modifier.fillMaxSize()) {
            // The clip's picture, full screen, stays until the video draws its first image over it
            // (no small square, no black flash in between).
            AsyncImage(model = v.thumbnail, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.34f; scaleY = 1.34f })
            if (playingHere) {
                val sessionPlayer = Playback.sessionPlayer
                AndroidView(
                    factory = { c ->
                        (android.view.LayoutInflater.from(c).inflate(com.durus.app.R.layout.clip_player_view, null) as PlayerView).apply {
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            keepScreenOn = true
                        }
                    },
                    update = {
                        if (it.player !== sessionPlayer) {
                            it.player = sessionPlayer
                            // Paused when coming back: draw its current image (not black, not the start).
                            Playback.player?.let { p -> if (!p.isPlaying && p.playbackState == androidx.media3.common.Player.STATE_READY) p.seekTo(p.currentPosition) }
                        }
                    },
                    onRelease = { it.player = null },
                    modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                        // Tap = pause/play; hold = 2× while held.
                        detectTapGestures(
                            onTap = { Playback.togglePlay() },
                            onLongPress = { Playback.player?.setPlaybackSpeed(2f); ClipBoost.on.value = true },
                            onPress = { tryAwaitRelease(); Playback.player?.setPlaybackSpeed(1f); ClipBoost.on.value = false },
                        )
                    }
                )
                com.durus.app.ui.player.OfficialPlayerBox(Modifier.fillMaxSize())
            }
            if (state.loading && state.context?.index == page) CircularProgressIndicator(Modifier.align(Alignment.Center))
            val channel = channels.firstOrNull { it.id == v.channelId }
            if (!pip) ClipOverlay(v, channel, playingHere, favorites, nav)
        }
    }
}

/**
 * Everything drawn over a clip. Right: channel picture with a subscribe "+" on it, like, share, and what
 * happens at the end. Bottom: title, the scholar speaking (mosque-door frame), a long seek bar.
 */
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
    val state by Playback.state.collectAsStateWithLifecycle()
    val settings by AppGraph.settings.settings.collectAsStateWithLifecycle()

    // End of the clip (stop mode): a big replay button in the middle.
    // Held: "2× ▶▶" at the top, like YouTube, so it is clear the speed changed.
    val boost by ClipBoost.on.collectAsStateWithLifecycle()
    if (playingHere && boost) Text("2×  ▶▶", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
            .background(Color(0x99000000), androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp))
    // Waiting for data (start, after a seek): a spinner, so it never looks frozen.
    if (playingHere && (state.loading || (state.buffering && !state.ended))) {
        CircularProgressIndicator(Modifier.align(Alignment.Center), color = com.durus.app.ui.theme.Accent)
    }
    // Paused: the play sign in the middle, like YouTube (a tap plays again).
    if (playingHere && !state.isPlaying && !state.loading && !state.buffering && !state.ended && state.error == null) {
        Box(Modifier.align(Alignment.Center).size(72.dp).background(Color(0x66000000), androidx.compose.foundation.shape.CircleShape)
            .clickable { Playback.togglePlay() }, contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
        }
    }
    if (playingHere && state.ended) {
        Box(
            Modifier.align(Alignment.Center).size(72.dp).background(Color(0x99000000), androidx.compose.foundation.shape.CircleShape)
                .clickable { Playback.player?.seekTo(0); Playback.player?.play() },
            contentAlignment = Alignment.Center
        ) { androidx.compose.material3.Icon(Icons.Filled.Replay, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp)) }
        // From a short extract to the full lessons: the goal is long lessons, one step at a time.
        val target = channel ?: AppGraph.catalog.channels.value.firstOrNull { it.id == v.channelId }
        if (target != null) androidx.compose.material3.Button(
            onClick = { nav.open(com.durus.app.ui.navigation.Screen.ChannelPage(target)) },
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = com.durus.app.ui.theme.Accent),
            modifier = Modifier.align(Alignment.Center).padding(top = 200.dp),
        ) { Text(stringResource(R.string.full_lessons), color = Color.Black, fontWeight = FontWeight.SemiBold) }
    }

    Column(
        Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(18.dp)
    ) {
        if (channel != null) ChannelBubble(channel, favorites, nav)
        ClipAction(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            tint = if (liked) com.durus.app.ui.theme.Accent else Color.White) {
            AppGraph.library.toggleFavorite(com.durus.app.data.model.Favorite.video(item))
        }
        ClipAction(Icons.Filled.Share) { com.durus.app.ui.components.shareVideo(context, v.id, v.title) }
        // End of clip: stop -> next -> repeat (one tap cycles).
        val (icon, next) = when (settings.clipEnd) {
            com.durus.app.data.repo.SettingsRepository.ClipEnd.STOP -> Icons.Filled.StopCircle to com.durus.app.data.repo.SettingsRepository.ClipEnd.NEXT
            com.durus.app.data.repo.SettingsRepository.ClipEnd.NEXT -> Icons.Filled.SkipNext to com.durus.app.data.repo.SettingsRepository.ClipEnd.REPEAT
            com.durus.app.data.repo.SettingsRepository.ClipEnd.REPEAT -> Icons.Filled.RepeatOne to com.durus.app.data.repo.SettingsRepository.ClipEnd.STOP
        }
        ClipAction(icon) {
            AppGraph.settings.setClipEnd(next)
            android.widget.Toast.makeText(context, context.getString(when (next) {
                com.durus.app.data.repo.SettingsRepository.ClipEnd.STOP -> R.string.clip_end_stop
                com.durus.app.data.repo.SettingsRepository.ClipEnd.NEXT -> R.string.clip_end_next
                com.durus.app.data.repo.SettingsRepository.ClipEnd.REPEAT -> R.string.clip_end_repeat
            }), android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        Modifier.align(Alignment.BottomStart).fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000))))
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
    ) {
        // A tap on the title shows the whole title and the details of the clip.
        var info by remember { mutableStateOf(false) }
        Text(com.durus.app.ui.components.rememberTitle(v.title), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 64.dp).combinedClickable(onClick = { info = true }, onLongClick = { info = true }))
        if (info) ClipInfo(v) { info = false }
        Spacer(Modifier.height(4.dp))
        // Channel · age of the clip ("3 d"), small.
        val age = com.durus.app.ui.components.shortAge(v.publishedAt)
        Text(v.channelName + if (age.isNotEmpty()) " · $age" else "", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1,
            modifier = Modifier.padding(end = 64.dp).clickable { channel?.let { nav.open(Screen.ChannelPage(it)) } })
        val scholar = remember(v.id, channel) { AppGraph.catalog.scholarOf(v, channel) }
        if (scholar != null) {
            Spacer(Modifier.height(8.dp))
            com.durus.app.ui.scholar.ScholarMedallion(scholar, nav, nameColor = Color.White)
        }
        Spacer(Modifier.height(6.dp))
        if (playingHere) SeekBar() else Spacer(Modifier.height(28.dp))
    }
}

/** Channel picture with a small subscribe "+" sitting on its bottom edge (tap picture = channel, "+" = subscribe). */
@Composable
private fun ChannelBubble(channel: com.durus.app.data.model.Channel, favorites: List<com.durus.app.data.model.Favorite>, nav: Navigator) {
    var avatar by remember(channel.url) { mutableStateOf(channel.avatar) }
    LaunchedEffect(channel.url) { if (avatar == null) avatar = AppGraph.catalog.avatarOf(channel) }
    val fav = com.durus.app.data.model.Favorite.channel(channel)
    val subscribed = favorites.any { it.key == fav.key }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.clickable { nav.open(Screen.ChannelPage(channel)) }) { com.durus.app.ui.components.Avatar(avatar, 46.dp) }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.height(22.dp)
                .background(if (subscribed) Color(0x66000000) else com.durus.app.ui.theme.Accent, androidx.compose.foundation.shape.RoundedCornerShape(11.dp))
                .clickable { AppGraph.library.toggleFavorite(fav) }
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            // Centred exactly in the pill (the default line height pushed the text down).
            Text(stringResource(if (subscribed) R.string.subscribed else R.string.subscribe),
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold,
                    color = if (subscribed) Color.White else Color.Black,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                        androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                        androidx.compose.ui.text.style.LineHeightStyle.Trim.Both),
                ), maxLines = 1)
        }
    }
}

@Composable
private fun ClipAction(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color = Color.White, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).background(Color(0x66000000), androidx.compose.foundation.shape.CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { androidx.compose.material3.Icon(icon, contentDescription = null, tint = tint) }
}

/** Always-visible seek bar: thin line, small gold dot, large touch area; tap or drag anywhere. */
@Composable
private fun SeekBar() {
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(1L) }
    var drag by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            Playback.player?.let { p ->
                duration = p.duration.takeIf { it > 0 } ?: 1L
                position = p.currentPosition
            }
            kotlinx.coroutines.delay(200)
        }
    }
    val fraction = drag ?: (position.toFloat() / duration).coerceIn(0f, 1f)
    fun seek(f: Float) = Playback.player?.seekTo((f.coerceIn(0f, 1f) * duration).toLong())
    androidx.compose.foundation.Canvas(
        Modifier.fillMaxWidth().height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { o -> seek(o.x / size.width) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> drag = o.x / size.width },
                    onHorizontalDrag = { change, _ -> drag = (change.position.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { drag?.let { seek(if (it < 0.02f) 0f else it) }; drag = null },
                    onDragCancel = { drag = null },
                )
            }
    ) {
        val y = size.height / 2
        val stroke = 3.dp.toPx()
        drawLine(Color.White.copy(alpha = 0.3f), androidx.compose.ui.geometry.Offset(0f, y),
            androidx.compose.ui.geometry.Offset(size.width, y), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(com.durus.app.ui.theme.Accent, androidx.compose.ui.geometry.Offset(0f, y),
            androidx.compose.ui.geometry.Offset(size.width * fraction, y), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(com.durus.app.ui.theme.Accent, radius = (if (drag != null) 8 else 6).dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(size.width * fraction, y))
    }
}

/** Clip details: whole title (and the original if translated), channel, date, length. */
@Composable
private fun ClipInfo(v: Video, onClose: () -> Unit) {
    val shown = com.durus.app.ui.components.rememberTitle(v.title)
    val date = remember(v.publishedAt) {
        if (v.publishedAt > 0) java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(java.util.Date(v.publishedAt)) else ""
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { androidx.compose.material3.TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
        text = {
            Column {
                Text(shown, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp)
                if (shown != v.title) Text(v.title, fontSize = 14.sp, lineHeight = 20.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(12.dp))
                Text(v.channelName, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(listOf(date, if (v.durationSec > 0) "${v.durationSec / 60}:${"%02d".format(v.durationSec % 60)}" else "")
                    .filter { it.isNotEmpty() }.joinToString(" · "), fontSize = 13.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                // Who speaks (door = biography), then the same actions as for a video.
                val nav = com.durus.app.ui.navigation.LocalNav.current
                val scholar = remember(v.id) { com.durus.app.ui.components.scholarFor(v.toQueueItem()) }
                if (scholar != null && nav != null) Box(Modifier.padding(top = 10.dp)) {
                    com.durus.app.ui.scholar.ScholarMedallion(scholar, nav, width = 30.dp)
                }
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.HorizontalDivider()
                com.durus.app.ui.components.videoMenu(v.toQueueItem()).filter { it.label != stringResource(R.string.play_next) }
                    .forEach { a ->
                        Row(Modifier.fillMaxWidth().clickable { onClose(); a.onClick() }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(a.icon, null, tint = com.durus.app.ui.theme.Accent)
                            Spacer(Modifier.width(12.dp))
                            Text(a.label, fontSize = 15.sp)
                        }
                    }
            }
        },
    )
}

/** A clip held down plays at 2× (shown on screen). */
object ClipBoost {
    val on = kotlinx.coroutines.flow.MutableStateFlow(false)
}

/** Where each clip was left (this session), to come back to the same moment. */
object ClipPositions {
    val map = HashMap<String, Long>()
}
