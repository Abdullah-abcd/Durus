@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui.player

import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Recommend
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.outlined.Flag
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.PlayerView
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.durus.app.R
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.durus.app.ui.components.scrollbar
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Favorite
import com.durus.app.player.Playback
import com.durus.app.ui.components.FavoriteButton
import com.durus.app.ui.components.shareVideo
import com.durus.app.ui.components.MetaLine
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import com.durus.app.ui.components.SubscribeButton
import com.durus.app.ui.components.Avatar
import com.durus.app.ui.components.OfficialBadge
import com.durus.app.data.model.QueueItem
import com.durus.app.ui.navigation.Screen
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import com.durus.app.ui.components.toggleWatchLater
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.WatchLater
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.navigation.Navigator

@Composable
fun PlayerScreen(nav: Navigator) {
    val state by Playback.state.collectAsStateWithLifecycle()
    val settings by AppGraph.settings.settings.collectAsStateWithLifecycle()
    val favorites by AppGraph.library.favorites.collectAsStateWithLifecycle()
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val ctx = state.context
    val cur = ctx?.current
    val listState = rememberLazyListState()
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsTouched by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // Short message in the middle of the video: "+15 s", "−15 s", "2×".
    var gestureHint by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(gestureHint) {
        if (gestureHint != null && gestureHint != "2×") { kotlinx.coroutines.delay(600); gestureHint = null }
    }

    // Thumbnail shown in place of the video in "Audio only" mode.
    val context = LocalContext.current
    var artwork by remember { mutableStateOf<Drawable?>(null) }
    LaunchedEffect(cur?.videoId) {
        artwork = null
        val url = cur?.thumbnail ?: return@LaunchedEffect
        val result = context.imageLoader.execute(ImageRequest.Builder(context).data(url).allowHardware(false).build())
        artwork = (result as? SuccessResult)?.drawable
    }
    LaunchedEffect(ctx?.key, ctx?.index) {
        if (ctx != null && ctx.items.size > 1) listState.animateScrollToItem(ctx.index.coerceAtLeast(0))
    }

    // Full screen: the button, or simply turning the phone sideways.
    val fullscreenAsked by Playback.fullscreen.collectAsStateWithLifecycle()
    val landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val fullscreen = fullscreenAsked || landscape
    FullscreenEffect(fullscreen, fullscreenAsked)
    androidx.activity.compose.BackHandler(enabled = fullscreen) { Playback.setFullscreen(context, false) }

    Column(Modifier.fillMaxSize()) {
        if (!fullscreen) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = nav::back) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.back))
            }
            Text(ctx?.title.orEmpty(), maxLines = 1, fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (cur != null) {
                val keys = favorites.mapTo(HashSet()) { it.key }
                val fav = Favorite.video(cur)
                // Listening mode: sound only, image off (saves data). Gold when on.
                IconButton(onClick = { Playback.setAudioOnly(!settings.audioOnly) }) {
                    Icon(if (settings.audioOnly) Icons.Filled.Headphones else Icons.Outlined.Headphones,
                        contentDescription = stringResource(R.string.audio_only),
                        tint = if (settings.audioOnly) com.durus.app.ui.theme.Accent else MaterialTheme.colorScheme.onSurface)
                }
                // While watching: like and share at hand; download / watch later / report in "⋮".
                FavoriteButton(fav.key in keys) { AppGraph.library.toggleFavorite(fav) }
                IconButton(onClick = { shareVideo(context, cur.videoId, cur.title) }) {
                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
                }
                val later = "wl:${cur.videoId}" in keys
                com.durus.app.ui.components.MoreMenu(listOf(
                    com.durus.app.ui.components.MenuAction(Icons.Outlined.Download,
                        stringResource(R.string.download)) { com.durus.app.ui.components.downloadAll(context, listOf(cur)) },
                    // A stuck video (no pause / play): reload it at the same second, without leaving.
                    com.durus.app.ui.components.MenuAction(Icons.Filled.Refresh, stringResource(R.string.reload_video)) { Playback.reload() },
                    com.durus.app.ui.components.MenuAction(Icons.Outlined.WatchLater,
                        stringResource(if (later) R.string.remove_watch_later else R.string.watch_later)) { toggleWatchLater(cur) },
                    com.durus.app.ui.components.MenuAction(androidx.compose.material.icons.Icons.Outlined.Flag,
                        stringResource(R.string.report)) {
                        com.durus.app.ui.report.Reports.ask(com.durus.app.ui.report.ReportTarget(
                            com.durus.app.ui.report.ReportTarget.Kind.VIDEO, cur.videoId, cur.title))
                    },
                ))
            }
        }

        Box((if (fullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f / 9f)).background(Color.Black)) {
            val sessionPlayer = Playback.sessionPlayer
            AndroidView(
                factory = { c ->
                    PlayerView(c).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        // No next/previous: people move inside a lesson, not to the next one.
                        setShowNextButton(false)
                        setShowPreviousButton(false)
                        // Gestures: double tap left/right = −15 s / +15 s, hold = 2× until released.
                        var heldSpeed: Float? = null
                        var lastSeekAt = 0L
                        var seekTotal = 0
                        var seekBack = false
                        val detector = android.view.GestureDetector(c, object : android.view.GestureDetector.SimpleOnGestureListener() {
                            override fun onDown(e: android.view.MotionEvent) = true
                            override fun onSingleTapConfirmed(e: android.view.MotionEvent): Boolean {
                                controlsVisible = !controlsVisible
                                controlsTouched++
                                return true
                            }
                            override fun onDoubleTap(e: android.view.MotionEvent): Boolean {
                                val p = player ?: return true
                                val back = e.x < width / 2f
                                p.seekTo((p.currentPosition + if (back) -15_000 else 15_000).coerceAtLeast(0))
                                // Taps in a row add up, like YouTube: +15 s, +30 s, +45 s…
                                val now = android.os.SystemClock.uptimeMillis()
                                seekTotal = if (now - lastSeekAt < 1_200 && seekBack == back) seekTotal + 15 else 15
                                lastSeekAt = now; seekBack = back
                                gestureHint = (if (back) "−" else "+") + seekTotal + " s"
                                return true
                            }
                            override fun onLongPress(e: android.view.MotionEvent) {
                                val p = player ?: return
                                heldSpeed = p.playbackParameters.speed
                                p.setPlaybackSpeed(2f)
                                gestureHint = "2×"
                            }
                        })
                        setOnTouchListener { v, ev ->
                            detector.onTouchEvent(ev)
                            if (ev.actionMasked == android.view.MotionEvent.ACTION_UP ||
                                ev.actionMasked == android.view.MotionEvent.ACTION_CANCEL) {
                                heldSpeed?.let { player?.setPlaybackSpeed(it) }
                                if (heldSpeed != null) gestureHint = null
                                heldSpeed = null
                            }
                            true
                        }
                        useController = false // our own controls: ui/player/PlayerControls.kt
                        keepScreenOn = true
                        // Big, bold, readable subtitles (Arabic is too thin by default).
                        subtitleView?.apply {
                            setApplyEmbeddedStyles(false)
                            setApplyEmbeddedFontSizes(false)
                            setFractionalTextSize(0.075f)
                            setBottomPaddingFraction(0.06f)
                            setStyle(
                                androidx.media3.ui.CaptionStyleCompat(
                                    android.graphics.Color.WHITE, 0xB3000000.toInt(), android.graphics.Color.TRANSPARENT,
                                    androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_NONE, android.graphics.Color.BLACK,
                                    android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                )
                            )
                        }
                    }
                },
                update = { view ->
                    // The video area only ever shows the video opened here, never the previous one.
                    val mine = with(Playback) { state.showsRequested() }
                    val wanted = if (mine) sessionPlayer else null
                    if (view.player !== wanted) view.player = wanted
                    view.defaultArtwork = artwork
                },
                onRelease = { view -> view.player = null },
                modifier = Modifier.fillMaxSize()
            )
            val ready = with(Playback) { state.showsRequested() } && !state.loading && state.error == null
            // Controls hide by themselves after 3 s while the video plays; they stay while paused.
            val held by ControlsHold.open.collectAsStateWithLifecycle()
            LaunchedEffect(controlsVisible, controlsTouched, state.isPlaying, held) {
                if (controlsVisible && state.isPlaying && held.isEmpty()) { kotlinx.coroutines.delay(3_000); controlsVisible = false }
            }
            // Subtitles: loaded for the video really playing, only when turned on.
            val playingId = state.playing?.current?.videoId
            LaunchedEffect(playingId, settings.subtitles) {
                if (playingId != null && settings.subtitles) com.durus.app.player.Captions.load(playingId)
            }
            if (settings.subtitles && ready) CaptionOverlay(controlsVisible, Modifier.align(Alignment.BottomCenter))
            PlayerControls(
                visible = controlsVisible && ready && !state.ended, // the end screen replaces them
                fullscreen = fullscreen,
                subtitlesOn = settings.subtitles,
                onFullscreen = { Playback.setFullscreen(context, !fullscreen) },
                onActivity = { controlsTouched++ },
                cc = { CcButton(settings.subtitles, Modifier) },
            )
            gestureHint?.let { hint ->
                Text(hint, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color(0x99000000), androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp))
            }
            // Always a spinner while waiting (loading, after a seek, after play): never a frozen picture.
            val mineHere = with(Playback) { state.showsRequested() }
            if (state.loading || (state.buffering && mineHere && !state.ended)) CircularProgressIndicator(Modifier.align(Alignment.Center))
            // End of the lesson: darker picture, replay, the next step one tap away.
            if (state.ended && mineHere && state.error == null) EndOverlay(cur, nav)
            if (state.error != null) {
                Column(
                    Modifier.fillMaxSize().background(Color.Black).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                ) {
                    Text(stringResource(R.string.playback_error), color = Color.White, fontSize = 15.sp)
                    // Small technical code: helps to understand a failure when it is reported.
                    Text(state.error.orEmpty(), color = Color.Gray, fontSize = 11.sp, maxLines = 2)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { ctx?.let { c -> Playback.play(c, c.index, c.positionMs) } }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.retry))
                    }
                }
            }
        }

        // A "watch later" lesson just finished: offer, quietly, to take it off the list.
        var finishedWl by remember { mutableStateOf<QueueItem?>(null) }
        LaunchedEffect(Unit) { Playback.finishedFromWatchLater.collect { finishedWl = it } }
        LaunchedEffect(finishedWl) { if (finishedWl != null) { kotlinx.coroutines.delay(8_000); finishedWl = null } }
        finishedWl?.let { done ->
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.wl_remove_question), fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { toggleWatchLater(done); finishedWl = null }) { Text(stringResource(R.string.remove)) }
            }
        }
        if (fullscreen) return@Column
        // Everything under the video scrolls as one page (title, channel, series, suggestions):
        // the long title or the channel never take the room of the list.
        var queueOpen by androidx.compose.runtime.saveable.rememberSaveable(ctx?.key) { mutableStateOf(false) }
        var titleOpen by remember(cur?.videoId) { mutableStateOf(false) }
        val recs = rememberRecommendations(cur, ctx)
        var recShown by remember(cur?.videoId) { androidx.compose.runtime.mutableIntStateOf(6) }
        val queued by Playback.queuedIds.collectAsStateWithLifecycle()
        val series = ctx?.takeIf { it.items.size > 1 }
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            item(key = "title") {
                if (cur != null) Column(Modifier.fillMaxWidth().clickable { titleOpen = !titleOpen }
                    .padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(com.durus.app.ui.components.rememberTitle(cur.title), fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        lineHeight = 22.sp, maxLines = if (titleOpen) 10 else 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (titleOpen && com.durus.app.ui.components.rememberTitle(cur.title) != cur.title)
                        Text(cur.title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    MetaLine(cur.channelName, cur.publishedAt)
                }
            }
            item(key = "channel") { if (cur != null) ChannelBar(cur, nav, fromPlaylist = ctx?.key?.startsWith("pl:") == true) }
            if (series != null) {
                stickyHeader(key = "series") {
                    SeriesHeader(series, progress, queueOpen, onToggle = { queueOpen = !queueOpen }) {
                        if (series.key.startsWith("pl:")) nav.open(Screen.PlaylistPage(
                            com.durus.app.data.model.PlaylistRef(series.key.removePrefix("pl:"), series.title, null, series.items.size.toLong()),
                            cur?.channelName.orEmpty(), highlight = cur?.videoId))
                    }
                }
                // Like YouTube: the list scrolls inside its own box (about 4 episodes high); the page around
                // it scrolls on its own, so going back to the title never means scrolling 40 episodes.
                if (queueOpen) item(key = "queue") {
                    val inner = rememberLazyListState()
                    LaunchedEffect(series.index) { inner.animateScrollToItem((series.index - 1).coerceAtLeast(0)) }
                    LazyColumn(Modifier.fillMaxWidth().height(380.dp).scrollbar(inner), state = inner) {
                        itemsIndexed(series.items, key = { i, v -> "$i-${v.videoId}" }) { i, v ->
                            val extra = if (v.videoId in queued) " · " + stringResource(R.string.queued) else ""
                            VideoRow("${i + 1}. ${v.title}", v.channelName + extra, v.thumbnail, progress[v.videoId], v.durationSec,
                                date = v.publishedAt, highlighted = i == series.index, item = v) { Playback.jumpTo(i) }
                        }
                    }
                    androidx.compose.material3.HorizontalDivider()
                }
            }
            recommendations(recs, recShown, nav, progress) { recShown += 6 }
        }
    }
}

/**
 * The series bar (stays on top while its list scrolls): name, "episode 5 / 34 · 12 watched", one gold
 * dash per episode already watched (in any order), the current one outlined. Tap = show / hide the list.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SeriesHeader(
    ctx: com.durus.app.data.model.QueueContext, progress: Map<String, Float>, open: Boolean,
    onToggle: () -> Unit, onOpenPage: () -> Unit,
) {
    val watched = ctx.items.map { (progress[it.videoId] ?: 0f) >= 0.9f }
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).clickable(onClick = onToggle)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = com.durus.app.ui.theme.Accent)
            Spacer(Modifier.width(8.dp))
            Text(com.durus.app.ui.components.rememberTitle(ctx.title), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (ctx.key.startsWith("pl:")) IconButton(onClick = onOpenPage) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null)
        }
        Text(stringResource(R.string.episode, ctx.index + 1, ctx.items.size) + " · " +
            stringResource(R.string.series_watched, watched.count { it }, ctx.items.size),
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 32.dp))
        val gold = com.durus.app.ui.theme.Accent
        val empty = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        val current = MaterialTheme.colorScheme.onSurface
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().padding(start = 32.dp, end = 8.dp, top = 6.dp).height(6.dp)) {
            val n = watched.size
            val gap = if (n > 60) 0f else 2.dp.toPx()
            val w = (size.width - gap * (n - 1)) / n
            watched.forEachIndexed { i, done ->
                val x = i * (w + gap)
                drawRoundRect(if (done) gold else empty, androidx.compose.ui.geometry.Offset(x, 0f),
                    androidx.compose.ui.geometry.Size(w, size.height), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                if (i == ctx.index) drawRoundRect(current, androidx.compose.ui.geometry.Offset(x, 0f),
                    androidx.compose.ui.geometry.Size(w, size.height), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
            }
        }
    }
}

/** Channel of the current video with a Subscribe button, like under a YouTube video. */
@Composable
private fun ChannelBar(item: QueueItem, nav: Navigator, fromPlaylist: Boolean) {
    val channels by AppGraph.catalog.channels.collectAsStateWithLifecycle()
    val favorites by AppGraph.library.favorites.collectAsStateWithLifecycle()
    val channel by androidx.compose.runtime.produceState(AppGraph.catalog.channelOf(item), item.videoId, channels) {
        if (value == null) value = AppGraph.catalog.resolveChannel(item)
    }
    val ch = channel ?: return
    val avatar by androidx.compose.runtime.produceState(ch.avatar, ch.url) {
        if (value == null) value = AppGraph.catalog.avatarOf(ch)
    }
    ChannelBarContent(ch, avatar, favorites, nav)
    // The scholar (only when sure: named in the title or his official channel): tap = biography.
    val scholar = remember(item.videoId, ch) {
        AppGraph.catalog.scholarOf(
            com.durus.app.data.model.Video(item.videoId, item.title, item.channelId, item.channelName, item.publishedAt), ch)
    }
    if (scholar != null && AppGraph.scholars.get(scholar) != null) {
        Box(Modifier.padding(start = 16.dp, bottom = 4.dp)) { com.durus.app.ui.scholar.ScholarMedallion(scholar, nav) }
    }
    if (!fromPlaylist) PlaylistSuggestion(item, ch, nav)
}

/** "This video is part of a playlist" (found automatically), shown under the channel. */
@Composable
private fun PlaylistSuggestion(item: QueueItem, channel: com.durus.app.data.model.Channel, nav: Navigator) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val state by Playback.state.collectAsStateWithLifecycle()
    val started = with(Playback) { state.showsRequested() } && !state.loading
    var searching by remember(item.videoId) { mutableStateOf(true) }
    val playlist by androidx.compose.runtime.produceState<com.durus.app.data.model.PlaylistRef?>(null, item.videoId, started) {
        if (!started) return@produceState // the video first, the rest afterwards
        value = AppGraph.catalog.playlistOf(item, channel)
        searching = false
    }
    if (searching) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.looking_for_playlist), fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val p = playlist
    if (p == null) {
        if (started) Text(stringResource(R.string.no_playlist_found), fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        return
    }
    AssistChip(
        // Found playlist: one tap and you are in it, right here (the series bar appears, same video).
        onClick = {
            scope.launch {
                val items = withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { AppGraph.newPipe.playlist(p.url).items }.getOrNull() }
                if (!items.isNullOrEmpty()) Playback.enterSeries(com.durus.app.data.model.QueueContext("pl:${p.url}", p.name, items,
                    items.indexOfFirst { it.videoId == item.videoId }.coerceAtLeast(0)))
                else nav.open(Screen.PlaylistPage(p, channel.name, highlight = item.videoId))
            }
        },
        label = { Text(stringResource(R.string.found_playlist, p.name), maxLines = 1) },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = com.durus.app.ui.theme.Accent) },
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun ChannelBarContent(
    channel: com.durus.app.data.model.Channel,
    avatar: String?,
    favorites: List<Favorite>,
    nav: Navigator,
) {
    val fav = Favorite.channel(channel)
    val subscribed = favorites.any { it.key == fav.key }
    Row(
        Modifier.fillMaxWidth().clickable { nav.open(Screen.ChannelPage(channel)) }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(avatar, 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(channel.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false))
                if (channel.official) OfficialBadge()
            }
            if (channel.videoCount > 0) Text(stringResource(R.string.videos_count, channel.videoCount.toInt()),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SubscribeButton(subscribed) { AppGraph.library.toggleFavorite(fav) }
    }
}

/**
 * CC button over the video, like YouTube: tap = subtitles on/off, long press = choose the language
 * (original, other human-made tracks, French/English translations).
 */
/** Hides the status and navigation bars while the video fills the screen. */
@Composable
private fun FullscreenEffect(fullscreen: Boolean, asked: Boolean) {
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity ?: return
    LaunchedEffect(fullscreen) {
        val bars = androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        if (fullscreen) {
            bars.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        } else {
            bars.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            // Leaving the player always gives the normal screen back.
            androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                .show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            Playback.fullscreen.value = false
            activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

/** CC: a tap turns subtitles on/off; a long press (or the gear) picks the language. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CcButton(on: Boolean, modifier: Modifier) {
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(menu) { ControlsHold.set("cc", menu) }
    val captions by com.durus.app.player.Captions.state.collectAsStateWithLifecycle()
    Box(modifier) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).combinedClickable(
                onClick = { Playback.setSubtitles(!on) },
                onLongClick = { menu = true },
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(if (on) Icons.Filled.ClosedCaption else Icons.Outlined.ClosedCaption,
                contentDescription = stringResource(R.string.subtitles), tint = Color.White)
        }
        androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) {
            if (captions.tracks.isEmpty()) androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(if (captions.loading) R.string.loading else R.string.no_subtitles)) },
                onClick = { menu = false })
            captions.tracks.forEach { t ->
                val selected = on && captions.selected?.url == t.url
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(t.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                    leadingIcon = {
                        if (selected) Icon(Icons.Filled.ClosedCaption, contentDescription = null, tint = com.durus.app.ui.theme.Accent)
                    },
                    onClick = { menu = false; Playback.setSubtitles(true); com.durus.app.player.Captions.select(t) }
                )
            }
        }
    }
}

/** The subtitle line, drawn over the video, in sync with the sound. */
@Composable
private fun CaptionOverlay(controlsShown: Boolean, modifier: Modifier) {
    val captions by com.durus.app.player.Captions.state.collectAsStateWithLifecycle()
    var line by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(captions.cues) {
        val p = Playback.sessionPlayer ?: return@LaunchedEffect
        while (true) {
            line = com.durus.app.player.Captions.at(captions.cues, p.currentPosition)
            kotlinx.coroutines.delay(120)
        }
    }
    val text = line ?: return
    Text(
        text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 23.sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = if (controlsShown) 56.dp else 14.dp)
            .background(Color(0xB3000000), androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/**
 * End of a lesson: the picture darkens (the player's buttons go away), a replay button, and the next step
 * in quiet outlined buttons: the next book of the path after the last lesson of a book, the scholar's
 * full lessons. A double tap on the left still goes back 15 s into the video.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.EndOverlay(cur: QueueItem?, nav: Navigator) {
    val state by Playback.state.collectAsStateWithLifecycle()
    Column(
        Modifier.matchParentSize().background(Color(0xCC000000)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        if (state.findingNext) {
            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp, color = com.durus.app.ui.theme.Accent)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.finding_next), color = Color.White, fontSize = 13.sp)
            return@Column
        }
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(Color(0x33FFFFFF))
                .clickable { Playback.player?.seekTo(0); Playback.player?.play() },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Replay, contentDescription = stringResource(R.string.replay), tint = Color.White, modifier = Modifier.size(30.dp)) }
        Spacer(Modifier.height(12.dp))
        val ctx = state.playing
        // Last lesson of a book's explanation: the book usually studied next.
        val nextBook = remember(ctx?.key) {
            ctx?.takeIf { it.index == it.items.lastIndex }?.let { c ->
                val book = com.durus.app.data.islamic.Book.entries.firstOrNull { it.arabic in c.title }
                book?.let { b -> com.durus.app.data.islamic.Book.entries.firstOrNull { it.after == b } }
            }
        }
        val pill = Modifier.padding(vertical = 3.dp)
        val colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        val border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
        if (nextBook != null) androidx.compose.material3.OutlinedButton(onClick = { nav.open(Screen.BookPage(nextBook)) },
            modifier = pill, colors = colors, border = androidx.compose.foundation.BorderStroke(1.dp, com.durus.app.ui.theme.Accent)) {
            Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = com.durus.app.ui.theme.Accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.next_book, nextBook.latin), maxLines = 1)
        }
        val channel = cur?.let { c -> AppGraph.catalog.channels.value.firstOrNull { it.id == c.channelId } }
        if (channel != null) androidx.compose.material3.OutlinedButton(onClick = { nav.open(Screen.ChannelPage(channel)) },
            modifier = pill, colors = colors, border = border) {
            Text(stringResource(R.string.full_lessons), maxLines = 1)
        }
    }
}

private class Recs(val playlists: List<Pair<com.durus.app.data.model.PlaylistRef, String>>, val videos: List<com.durus.app.data.model.Video>)

/**
 * Related lessons under the video: first a series on the same subject (whole courses first), then
 * lessons of the same scholar and the same subject. A short list on purpose: enough to go on, not
 * enough to scroll for ever. No clips here.
 */
@Composable
private fun rememberRecommendations(cur: QueueItem?, ctx: com.durus.app.data.model.QueueContext?): Recs? {
    val id = cur?.videoId
    val state = androidx.compose.runtime.produceState<Recs?>(null, id) {
        if (cur == null) { value = null; return@produceState }
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val allowed = AppGraph.catalog.channels.value.mapNotNull { it.id }.toSet()
            val topic = com.durus.app.data.model.Topic.entries.firstOrNull { t -> t.keywords.any { it in cur.title } }
            val query = topic?.keywords?.first() ?: cur.title.take(40)
            val playlists = runCatching {
                val key = "recpl:$query"
                val cached = AppGraph.kv.get(key)?.let { org.json.JSONObject(it) }
                    ?.takeIf { System.currentTimeMillis() - it.getLong("at") < 3 * 86_400_000L }
                if (cached != null) {
                    val a = cached.getJSONArray("items")
                    (0 until a.length()).map { a.getJSONObject(it) }.map {
                        com.durus.app.data.model.PlaylistRef(it.getString("url"), it.getString("name"),
                            it.optString("thumb").ifEmpty { null }, it.optLong("count")) to it.optString("ch")
                    }
                } else {
                    val found = AppGraph.newPipe.searchPlaylists(query, allowed)
                    val a = org.json.JSONArray()
                    found.forEach { (p, ch) -> a.put(org.json.JSONObject().put("url", p.url).put("name", p.name)
                        .put("thumb", p.thumbnail ?: "").put("count", p.count).put("ch", ch)) }
                    AppGraph.kv.put(key, org.json.JSONObject().put("at", System.currentTimeMillis()).put("items", a).toString())
                    found
                }
            }.getOrDefault(emptyList())
                .filter { "pl:${it.first.url}" != ctx?.key }
                .sortedByDescending { com.durus.app.ui.components.isCourse(it.first.name, it.first.count) }
                .take(2)
            val inQueue = ctx?.items?.map { it.videoId }?.toSet().orEmpty()
            val sameChannel = if (cur.channelId.isNotEmpty()) AppGraph.catalog.channelLatest(cur.channelId, 20) else emptyList()
            val sameTopic = topic?.let { AppGraph.catalog.topicVideos(it.keywords).take(80).shuffled(kotlin.random.Random(cur.videoId.hashCode())) }.orEmpty()
            val videos = (sameChannel.take(4) + sameTopic + sameChannel.drop(4))
                .filter { !it.isShort && it.id != cur.videoId && it.id !in inQueue }.distinctBy { it.id }.take(60)
            Recs(playlists, videos)
        }
    }
    return state.value
}

private fun androidx.compose.foundation.lazy.LazyListScope.recommendations(
    recs: Recs?, shown: Int, nav: Navigator, progress: Map<String, Float>, onMore: () -> Unit,
) {
    if (recs == null || (recs.playlists.isEmpty() && recs.videos.isEmpty())) return
    item(key = "rec-title") {
        Column(Modifier.padding(top = 12.dp)) {
            SectionTitle(stringResource(R.string.recommended), boxed = true,
                leading = { com.durus.app.ui.components.SectionIcon(Icons.Filled.Recommend) })
            Text(stringResource(R.string.recommended_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp))
        }
    }
    // Big pictures: this part is for discovering. A series first, then lessons; more appear as you go
    // down, a few at a time (no endless wall).
    recs.playlists.take(1).forEach { (p, ch) ->
        item(key = "rec-pl-${p.url}") {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                com.durus.app.ui.components.PlaylistCard(p.name, ch, p.thumbnail, p.count,
                    width = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp - 32.dp) {
                    nav.open(Screen.PlaylistPage(p, ch))
                }
            }
        }
    }
    val list = recs.videos.take(shown)
    list.forEachIndexed { i, v ->
        if (i == 4) recs.playlists.getOrNull(1)?.let { (p, ch) ->
            item(key = "rec-pl2-${p.url}") {
                com.durus.app.ui.components.PlaylistListRow(p, ch) { nav.open(Screen.PlaylistPage(p, ch)) }
            }
        }
        item(key = "rec-v-${v.id}") {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                com.durus.app.ui.components.VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec,
                    width = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp - 32.dp,
                    date = v.publishedAt, item = v.toQueueItem()) {
                    Playback.play(com.durus.app.data.model.QueueContext("v:${v.id}", v.title, listOf(v.toQueueItem())))
                }
            }
        }
    }
    if (recs.videos.size > shown) item(key = "rec-more-$shown") {
        LaunchedEffect(shown) { kotlinx.coroutines.delay(400); onMore() }
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}
