@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui.player

import androidx.compose.ui.res.vectorResource
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Explore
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
    // A new video (a recommendation, the next episode): back to the top, on its title.
    LaunchedEffect(cur?.videoId) { if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0) }

    // Full screen: the button, or simply turning the phone sideways.
    val fullscreenAsked by Playback.fullscreen.collectAsStateWithLifecycle()
    val landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // In the small window the picture fills everything; the full screen of before is kept for the return.
    val pip by com.durus.app.player.Pip.active.collectAsStateWithLifecycle()
    var wasFull by remember { mutableStateOf(false) }
    if (!pip) androidx.compose.runtime.SideEffect { wasFull = fullscreenAsked || landscape }
    val fullscreen = pip || fullscreenAsked || landscape
    var swipedDown by remember { mutableStateOf(0) }
    val exitScope = androidx.compose.runtime.rememberCoroutineScope()
    val leave: () -> Unit = {
        exitScope.launch { PlayerExit.leave(context as? android.app.Activity, nav) }
    }
    LaunchedEffect(swipedDown) { if (swipedDown > 0) leave() }
    // What the leaving animation needs (see PlayerExit).
    LaunchedEffect(artwork) { PlayerExit.thumbnail = (artwork as? android.graphics.drawable.BitmapDrawable)?.bitmap }
    // YouTube refused this network, then the phone changed network: try the video again by itself.
    val networkChanges by com.durus.app.core.NetworkState.changes.collectAsStateWithLifecycle()
    val changesSeen = remember { networkChanges }
    LaunchedEffect(networkChanges) {
        fun refused() = Playback.state.value.error.orEmpty().startsWith(Playback.NETWORK_REFUSED)
        if (networkChanges != changesSeen && refused()) {
            kotlinx.coroutines.delay(1_500) // let the new network settle
            // Read again: another video may have been started meanwhile. Position 0 = unknown: use the saved one.
            if (refused()) Playback.state.value.context?.let { c ->
                Playback.play(c, c.index, c.positionMs.takeIf { it > 0 })
            }
        }
    }
    FullscreenEffect(if (pip) wasFull else fullscreen, fullscreenAsked)
    androidx.activity.compose.BackHandler(enabled = fullscreen && !pip) { Playback.setFullscreen(context, false) }

    Column(Modifier.fillMaxSize()) {
        if (!fullscreen) Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            // A clear arrow to go back, where every app has it.
            IconButton(onClick = leave, modifier = Modifier.size(52.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), modifier = Modifier.size(28.dp))
            }
            Text(ctx?.title?.let { com.durus.app.ui.components.rememberTitle(it) }.orEmpty(), maxLines = 1, fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (cur != null) {
                com.durus.app.ui.components.MoreMenu(listOf(
                    com.durus.app.ui.components.MenuAction(androidx.compose.material.icons.Icons.Outlined.Flag,
                        stringResource(R.string.report)) {
                        com.durus.app.ui.report.Reports.ask(com.durus.app.ui.report.ReportTarget(
                            com.durus.app.ui.report.ReportTarget.Kind.VIDEO, cur.videoId, cur.title))
                    },
                    // Only here in the app: reload a stuck video at the same second (set apart by a line).
                    com.durus.app.ui.components.MenuAction(Icons.Filled.Refresh, stringResource(R.string.reload_video), separated = true) {
                        Playback.reload()
                    },
                ))
            }
        }

        Box((if (fullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f / 9f)).background(Color.Black)
            .onGloballyPositioned { PlayerExit.video = it.boundsInRoot() }) {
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
                            // Swipe the video down (not in full screen): it becomes the small player at the
                            // bottom and you are back where you were, like the back arrow but within reach.
                            override fun onFling(e1: android.view.MotionEvent?, e2: android.view.MotionEvent, vx: Float, vy: Float): Boolean {
                                val start = e1 ?: return false
                                val dy = e2.y - start.y; val dx = e2.x - start.x
                                if (!Playback.fullscreen.value && dy > 120 && dy > kotlin.math.abs(dx) * 1.5f && vy > 600) { swipedDown++; return true }
                                return false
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
                    PlayerExit.surface = (view.videoSurfaceView as? android.view.SurfaceView)?.let { java.lang.ref.WeakReference(it) }
                    PlayerExit.soundOnly = !mine || settings.audioOnly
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
            if (settings.subtitles && ready && !state.ended && !pip) CaptionOverlay(controlsVisible, Modifier.align(Alignment.BottomCenter))
            PlayerControls(
                visible = controlsVisible && ready && !state.ended && !pip, // the end screen replaces them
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
            if (state.loading || (state.buffering && mineHere && !state.ended)) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
                if (state.waitingNetwork && !pip) Text(stringResource(R.string.waiting_network), color = Color.White, fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp, start = 16.dp, end = 16.dp)
                        .background(Color(0x99000000), androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp))
            }
            // End of the lesson: darker picture, replay, the next step one tap away.
            val choices = state.endChoices
            if (state.ended && mineHere && state.error == null && state.upNext == null && choices.isNullOrEmpty() && !pip) EndOverlay(cur, nav)
            // Next lesson in a few seconds (autoplay), with "play now" / "cancel" — also in full screen.
            state.upNext?.takeIf { !pip }?.let { UpNextOverlay(it, fullscreen) }
            // No autoplay, or cancelled: what was coming (left) and the best recommendation (right).
            // Shown only once sure no countdown is coming (it used to flash for half a second before it).
            var choicesReady by remember { mutableStateOf(false) }
            LaunchedEffect(choices, state.upNext, state.findingNext) {
                choicesReady = false
                if (!choices.isNullOrEmpty() && state.upNext == null && !state.findingNext) { kotlinx.coroutines.delay(700); choicesReady = true }
            }
            if (choicesReady && state.upNext == null && !choices.isNullOrEmpty() && state.ended && !pip) EndChoicesOverlay(choices, fullscreen)
            // The last lesson of "watch later" ended: big prompt to take it off the list (also in full screen).
            var finishedWl by remember { mutableStateOf<QueueItem?>(null) }
            LaunchedEffect(Unit) { Playback.finishedFromWatchLater.collect { finishedWl = it } }
            LaunchedEffect(finishedWl) { if (finishedWl != null) { kotlinx.coroutines.delay(10_000); finishedWl = null } }
            finishedWl?.takeIf { !pip }?.let { done ->
                Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color(0xE6000000)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.wl_remove_question), color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Button(onClick = { toggleWatchLater(done); finishedWl = null }) { Text(stringResource(R.string.remove)) }
                }
            }
            if (state.error != null) {
                Column(
                    Modifier.fillMaxSize().background(Color.Black).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                ) {
                    val refused = state.error.orEmpty().startsWith(Playback.NETWORK_REFUSED)
                    Text(stringResource(if (refused) R.string.network_refused else R.string.playback_error),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = Color.White, fontSize = 15.sp)
                    // Small technical code: helps to understand a failure when it is reported.
                    if (!refused) Text(state.error.orEmpty(), color = Color.Gray, fontSize = 11.sp, maxLines = 2)
                    Spacer(Modifier.height(12.dp))
                    if (!pip) Button(onClick = { ctx?.let { c -> Playback.play(c, c.index, c.positionMs.takeIf { it > 0 }) } }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.retry))
                    }
                }
            }
        }

        if (fullscreen) return@Column
        // Everything under the video scrolls as one page (title, channel, series, suggestions):
        // the long title or the channel never take the room of the list.
        var queueOpen by androidx.compose.runtime.saveable.rememberSaveable(ctx?.key) { mutableStateOf(ctx?.key != null && ctx.key == Playback.openedSeries) }
        var titleOpen by remember(cur?.videoId) { mutableStateOf(false) }
        val recs = rememberRecommendations(cur, ctx)
        LaunchedEffect(cur?.videoId) { if (cur != null && ctx?.items?.size == 1) Playback.prepareNext(cur) }
        val tick by Playback.plannedTick.collectAsStateWithLifecycle()
        val planned = androidx.compose.runtime.remember(tick, recs, ctx) { Playback.planned() }
        LaunchedEffect(recs) { Playback.recommendedList = (recs?.precise.orEmpty() + recs?.more.orEmpty() + recs?.forYou.orEmpty()).map { it.toQueueItem() } }
        var recShown by remember(cur?.videoId) { androidx.compose.runtime.mutableIntStateOf(6) }
        val queued by Playback.queuedIds.collectAsStateWithLifecycle()
        val series = ctx?.takeIf { it.items.size > 1 }
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            item(key = "title") {
                // Some space under the video, so a tap low on the video never folds the title by mistake.
                if (cur != null) Column(Modifier.fillMaxWidth().padding(top = 12.dp).clickable { titleOpen = !titleOpen }
                    .padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(com.durus.app.ui.components.rememberTitle(cur.title), fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        lineHeight = 22.sp, maxLines = if (titleOpen) 10 else 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (titleOpen && com.durus.app.ui.components.rememberTitle(cur.title) != cur.title)
                        Text(cur.title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    MetaLine(cur.channelName, cur.publishedAt)
                }
            }
            item(key = "channel") { if (cur != null) ChannelBar(cur, nav, fromPlaylist = ctx?.key?.startsWith("pl:") == true) }
            // Like YouTube: the actions as labelled buttons under the title (like, share, listen, later, download).
            item(key = "actions") { if (cur != null) ActionPills(cur, settings.audioOnly) }
            if (series != null) {
                stickyHeader(key = "series") {
                    SeriesHeader(series, progress, queueOpen, queueMode = queued.isNotEmpty() || series.key.startsWith("v:"),
                        onToggle = { queueOpen = !queueOpen }) {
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
            // Inside a playlist the next lesson is the next episode: no recommendations to get lost in.
            if (series == null || series.key.startsWith("v:")) recommendations(recs, recShown, nav, progress, planned) { recShown += 6 }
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
    queueMode: Boolean = false, onToggle: () -> Unit, onOpenPage: () -> Unit,
) {
    val watched = ctx.items.map { (progress[it.videoId] ?: 0f) >= 0.9f }
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).clickable(onClick = onToggle)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Lessons added with "watch after this one": it is the user's own queue, not an official list.
            Icon(if (queueMode) Icons.Filled.QueueMusic else Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null,
                tint = com.durus.app.ui.theme.Accent)
            Spacer(Modifier.width(8.dp))
            Text(if (queueMode) stringResource(R.string.your_queue) else com.durus.app.ui.components.rememberTitle(ctx.title),
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (ctx.key.startsWith("pl:")) IconButton(onClick = onOpenPage) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            // Said in words: this list opens.
            Row(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (open) R.string.hide_episodes else R.string.show_episodes), fontSize = 12.sp)
                Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
            }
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
        val channel = cur?.let { c -> AppGraph.catalog.channels.value.firstOrNull { it.id == c.channelId } }
        if (channel != null) androidx.compose.material3.OutlinedButton(onClick = { nav.open(Screen.ChannelPage(channel)) },
            modifier = pill, colors = colors, border = border) {
            Text(stringResource(R.string.full_lessons), maxLines = 1)
        }
        if (nextBook != null) androidx.compose.material3.OutlinedButton(onClick = { nav.open(Screen.BookPage(nextBook)) },
            modifier = pill, colors = colors, border = androidx.compose.foundation.BorderStroke(1.dp, com.durus.app.ui.theme.Accent)) {
            Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = com.durus.app.ui.theme.Accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.next_book, nextBook.latin), maxLines = 1)
        }
    }
}

private class Recs(
    val precise: List<com.durus.app.data.model.Video>,
    val shorts: List<com.durus.app.data.model.Video>,
    val playlists: List<Triple<com.durus.app.data.model.PlaylistRef, String, Boolean>>,
    val more: List<com.durus.app.data.model.Video>,
    val forYou: List<com.durus.app.data.model.Video>,
    val forYouShorts: List<com.durus.app.data.model.Video> = emptyList(),
)

/** Words of a title that carry its subject (no numbers, no "episode", no tiny words). */
private fun subjectQuery(title: String): String {
    val stop = setOf("الحلقة", "حلقة", "الدرس", "درس", "مقطع", "الجزء", "جزء", "episode", "part", "lesson", "الشيخ", "للشيخ", "فضيلة")
    return title.replace(Regex("[\\d|()\\[\\]\\-_:،,.!؟?#]+"), " ").split(Regex("\\s+"))
        .filter { it.length >= 3 && it.lowercase() !in stop }.take(6).joinToString(" ")
}

/**
 * Under the video, from the closest to the widest:
 * 1. "Same subject" (≤ 5): this scholar on this subject first, then other scholars on exactly it
 *    (YouTube search on the words of the title, limited to the list), the user's scholars first.
 * 2. Four related clips. 3. "More on this subject": other scholars, nuances, a series now and then
 *    (marked when it contains this video). 4. "For you": what the user likes in general.
 */
@Composable
private fun rememberRecommendations(cur: QueueItem?, ctx: com.durus.app.data.model.QueueContext?): Recs? {
    val id = cur?.videoId
    val state = androidx.compose.runtime.produceState<Recs?>(null, id) {
        if (cur == null) { value = null; return@produceState }
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val catalog = AppGraph.catalog
            val allowed = catalog.channels.value.mapNotNull { it.id }.toSet()
            val topic = com.durus.app.data.model.Topic.entries.firstOrNull { t -> t.keywords.any { it in cur.title } }
            val inQueue = ctx?.items?.map { it.videoId }?.toSet().orEmpty() + cur.videoId
            fun ok(v: com.durus.app.data.model.Video) = !v.isShort && v.id !in inQueue && !catalog.isRecitation(v)
            val query = subjectQuery(cur.title)
            val bySubject = if (query.isBlank()) emptyList() else runCatching {
                val key = "recq:$query"
                val cached = AppGraph.kv.get(key)?.let { org.json.JSONObject(it) }
                    ?.takeIf { System.currentTimeMillis() - it.getLong("at") < 3 * 86_400_000L }
                if (cached != null) {
                    val a = cached.getJSONArray("items")
                    (0 until a.length()).map { a.getJSONObject(it) }.map {
                        com.durus.app.data.model.Video(it.getString("id"), it.getString("t"), it.optString("ci"), it.optString("c"),
                            it.optLong("p"), it.optLong("d"))
                    }
                } else {
                    val found = AppGraph.newPipe.searchVideos(query, allowed)
                    val a = org.json.JSONArray()
                    found.forEach { q -> a.put(org.json.JSONObject().put("id", q.videoId).put("t", q.title).put("c", q.channelName)
                        .put("ci", q.channelId).put("p", q.publishedAt).put("d", q.durationSec)) }
                    AppGraph.kv.put(key, org.json.JSONObject().put("at", System.currentTimeMillis()).put("items", a).toString())
                    found.map { com.durus.app.data.model.Video(it.videoId, it.title, it.channelId, it.channelName, it.publishedAt, it.durationSec) }
                }
            }.getOrDefault(emptyList()).filter(::ok)
            val words = query.split(" ").filter { it.length >= 3 }
            val sameScholar = catalog.channelLatest(cur.channelId, 40).filter(::ok)
                .filter { v -> words.count { it in v.title } >= 2 || (topic != null && topic.keywords.any { it in v.title }) }
            val precise = (sameScholar.take(2) + com.durus.app.data.hub.Taste.preferred(bySubject)).distinctBy { it.id }.take(5)
            val shown = precise.map { it.id }.toSet()
            val more = com.durus.app.data.hub.Taste.preferred(
                (bySubject + (topic?.let { catalog.topicVideos(it.keywords).shuffled(kotlin.random.Random(cur.videoId.hashCode())) }.orEmpty()))
                    .filter { ok(it) && it.id !in shown }.distinctBy { it.id }
            ).take(40)
            val shorts = catalog.shorts(300).filter { v -> words.count { it in v.title } >= 1 || (topic != null && topic.keywords.any { it in v.title }) }
                .take(4)
            val ownSeries = runCatching { catalog.resolveChannel(cur)?.let { catalog.playlistOf(cur, it)?.url } }.getOrNull()
            val plQuery = topic?.keywords?.first() ?: query
            val playlists = runCatching {
                if (plQuery.isBlank()) return@runCatching emptyList<Pair<com.durus.app.data.model.PlaylistRef, String>>()
                val key = "recpl:$plQuery"
                val cached = AppGraph.kv.get(key)?.let { org.json.JSONObject(it) }
                    ?.takeIf { System.currentTimeMillis() - it.getLong("at") < 3 * 86_400_000L }
                if (cached != null) {
                    val a = cached.getJSONArray("items")
                    (0 until a.length()).map { a.getJSONObject(it) }.map {
                        com.durus.app.data.model.PlaylistRef(it.getString("url"), it.getString("name"),
                            it.optString("thumb").ifEmpty { null }, it.optLong("count")) to it.optString("ch")
                    }
                } else {
                    val found = AppGraph.newPipe.searchPlaylists(plQuery, allowed)
                    val a = org.json.JSONArray()
                    found.forEach { (p, ch) -> a.put(org.json.JSONObject().put("url", p.url).put("name", p.name)
                        .put("thumb", p.thumbnail ?: "").put("count", p.count).put("ch", ch)) }
                    AppGraph.kv.put(key, org.json.JSONObject().put("at", System.currentTimeMillis()).put("items", a).toString())
                    found
                }
            }.getOrDefault(emptyList())
                .filter { ctx?.key?.contains(it.first.url) != true }
                .map { (p, ch) -> Triple(p, ch, p.url == ownSeries) }
                .sortedWith(compareByDescending<Triple<com.durus.app.data.model.PlaylistRef, String, Boolean>> { it.third }
                    .thenByDescending { com.durus.app.ui.components.isCourse(it.first.name, it.first.count) })
                .take(4)
            val taken = shown + more.map { it.id }
            val recent = runCatching { com.durus.app.data.hub.Signals.watched() }.getOrDefault(emptyList<QueueItem>())
            val forYou = com.durus.app.data.repo.ClipsRanker(recent, emptySet()).rank(catalog.feedVideos(300))
                .filter { ok(it) && it.id !in taken }.take(40)
            val usedShorts = shorts.map { it.id }.toSet()
            val forYouShorts = com.durus.app.data.repo.ClipsRanker(recent, emptySet(), com.durus.app.data.repo.SeenClips.get())
                .rank(catalog.shorts(200)).filter { it.id !in usedShorts }.take(40)
            Recs(precise, shorts, playlists, more, forYou, forYouShorts)
        }
    }
    return state.value
}

private fun androidx.compose.foundation.lazy.LazyListScope.recommendations(
    recs: Recs?, shown: Int, nav: Navigator, progress: Map<String, Float>, planned: Pair<String?, String?>, onMore: () -> Unit,
) {
    if (recs == null) return
    val wide = @Composable { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp - 32.dp }
    @Composable fun card(v: com.durus.app.data.model.Video) {
        // One block: the video and its two buttons together, clearly apart from the next video.
        Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            .background(com.durus.app.ui.theme.Card, androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
            .padding(10.dp)) {
            Column {
                Box {
                    com.durus.app.ui.components.VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec,
                        width = wide() - 20.dp, date = v.publishedAt, item = v.toQueueItem()) {
                        Playback.play(com.durus.app.data.model.QueueContext("v:${v.id}", v.title, listOf(v.toQueueItem())))
                    }
                    // What plays after this video, and the other choice at the end, are marked on their picture.
                    val mark = when (v.id) { planned.first -> R.string.choice_next; planned.second -> R.string.choice_other; else -> null }
                    if (mark != null) Text(stringResource(mark), color = if (v.id == planned.first) Color.Black else Color.White,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                            .background(if (v.id == planned.first) com.durus.app.ui.theme.Accent else Color(0xCC000000),
                                androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 2.dp))
                }
                // One tap: watch later, or watch right after this one.
                val context = androidx.compose.ui.platform.LocalContext.current
                val queued by Playback.queuedIds.collectAsStateWithLifecycle()
                val favs by AppGraph.library.favorites.collectAsStateWithLifecycle()
                val inWl = favs.any { it.key == "wl:${v.id}" }
                Row(Modifier.padding(top = 2.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    RecAction(Icons.Outlined.WatchLater, stringResource(if (inWl) R.string.removed_short else R.string.watch_later), inWl) {
                        toggleWatchLater(v.toQueueItem())
                        android.widget.Toast.makeText(context, if (inWl) R.string.removed_from_wl else R.string.added_wl, android.widget.Toast.LENGTH_SHORT).show()
                    }
                    RecAction(Icons.Filled.QueuePlayNext, stringResource(R.string.play_next), v.id in queued) {
                        Playback.playNext(v.toQueueItem())
                        android.widget.Toast.makeText(context, R.string.added_queue, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    @Composable fun series(p: com.durus.app.data.model.PlaylistRef, ch: String, contains: Boolean) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            com.durus.app.ui.components.PlaylistCard(p.name, ch, p.thumbnail, p.count, width = wide()) { nav.open(Screen.PlaylistPage(p, ch)) }
            // On the picture itself: this series holds the video being watched.
            if (contains) Row(Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 16.dp)
                .background(Color(0xCC000000), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                .padding(start = 6.dp, end = 9.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, null, tint = com.durus.app.ui.theme.Accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.contains_this_video), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
    // 1. Same subject (the closest, at most 5).
    if (recs.precise.isNotEmpty()) {
        item(key = "rec-title") {
            SectionTitle(stringResource(R.string.same_subject), boxed = true,
                leading = { com.durus.app.ui.components.SectionIcon(Icons.Filled.Recommend) })
        }
        recs.precise.forEach { v -> item(key = "rec-p-${v.id}") { card(v) } }
    }
    // 2. Four clips on it.
    if (recs.shorts.size == 4) item(key = "rec-shorts") {
        // Always titled "Shorts", like in For you: the same look everywhere.
        Column(Modifier.padding(vertical = 8.dp)) {
            com.durus.app.ui.components.SectionTitle(stringResource(R.string.clips), boxed = true, leading = {
                com.durus.app.ui.components.SectionIcon(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_clips)) })
            com.durus.app.ui.home.ShortsGrid(recs.shorts) { com.durus.app.ui.home.ClipsStart.open(it, com.durus.app.ui.home.ClipOrigin.HOME); nav.selectTab(Screen.Clips) }
        }
    }
    // 3. More on the subject: a short list (a series first, then now and then), then "for you".
    if (recs.more.isNotEmpty()) {
        item(key = "rec-more-title") {
            SectionTitle(stringResource(R.string.more_on_subject), boxed = true,
                leading = { com.durus.app.ui.components.SectionIcon(Icons.Filled.Explore) })
        }
        recs.more.take(8).forEachIndexed { i, v ->
            if (i % 5 == 0) recs.playlists.getOrNull(i / 5)?.let { (p, ch, contains) ->
                item(key = "rec-pl-${p.url}") { series(p, ch, contains) }
            }
            item(key = "rec-v-${v.id}") { card(v) }
        }
    }
    // 4. For you (general taste), well apart: 5 lessons, 4 clips, again, as you go down.
    if (recs.forYou.isEmpty()) return
    item(key = "rec-foryou") {
        Column(Modifier.padding(top = 28.dp)) {
            androidx.compose.material3.HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            SectionTitle(stringResource(R.string.for_you), boxed = true,
                leading = { com.durus.app.ui.components.SectionIcon(Icons.Filled.Person) })
        }
    }
    recs.forYou.take(shown).forEachIndexed { i, v ->
        item(key = "rec-fy-${v.id}") { card(v) }
        if (i % 5 == 4) {
            val block = recs.forYouShorts.drop(i / 5 * 4).take(4)
            if (block.size == 4) item(key = "rec-fys-$i") {
                Column(Modifier.padding(vertical = 8.dp)) {
                    com.durus.app.ui.components.SectionTitle(stringResource(R.string.clips), boxed = true, leading = {
                com.durus.app.ui.components.SectionIcon(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_clips)) })
                    com.durus.app.ui.home.ShortsGrid(block) { com.durus.app.ui.home.ClipsStart.open(it, com.durus.app.ui.home.ClipOrigin.HOME); nav.selectTab(Screen.Clips) }
                }
            }
        }
    }
    if (recs.forYou.size > shown) item(key = "rec-load-$shown") {
        LaunchedEffect(shown) { kotlinx.coroutines.delay(400); onMore() }
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = com.durus.app.ui.theme.Accent)
        }
    }
}

/** "Next in 8 s": the picture and the title of what follows, play now or cancel; big buttons. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.UpNextOverlay(next: Playback.UpNext, fullscreen: Boolean) {
    val item = next.ctx.current ?: return
    Column(
        Modifier.matchParentSize().background(Color(0xE6000000)).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text(stringResource(when (next.kind) {
            Playback.UpNextKind.SERIES -> R.string.up_next_series
            Playback.UpNextKind.RECOMMENDED -> R.string.up_next_recommended
            Playback.UpNextKind.WATCH_LATER -> R.string.up_next_watch_later
        }, next.secondsLeft), color = com.durus.app.ui.theme.Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        // The picture tells at once if it is the sequel, the same scholar…
        Row(Modifier.fillMaxWidth(if (fullscreen) 0.6f else 1f).clickable { Playback.playUpNextNow() },
            verticalAlignment = Alignment.CenterVertically) {
            coil.compose.AsyncImage(item.thumbnail, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.width(if (fullscreen) 200.dp else 120.dp).aspectRatio(16f / 9f)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)))
            Spacer(Modifier.width(10.dp))
            Text(com.durus.app.ui.components.rememberTitle(item.title), color = Color.White, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 3, lineHeight = 18.sp, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.OutlinedButton(onClick = { Playback.cancelUpNext() },
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))) { Text(stringResource(R.string.cancel)) }
            Button(onClick = { Playback.playUpNextNow() }) { Text(stringResource(R.string.play_now)) }
            // Watch later: the lesson just watched can leave the list with one tap.
            val done = next.finished
            if (next.kind == Playback.UpNextKind.WATCH_LATER && done != null) {
                var removed by remember(done.videoId) { mutableStateOf(false) }
                androidx.compose.material3.FilledTonalButton(enabled = !removed, onClick = { toggleWatchLater(done); removed = true }) {
                    Icon(Icons.Outlined.WatchLater, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (removed) R.string.removed_short else R.string.remove))
                }
            }
        }
    }
}

/** The end without autoplay (or after "cancel"): left what comes next, right the other choice; pictures with the title on them. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.EndChoicesOverlay(choices: List<Playback.UpNext>, fullscreen: Boolean) {
    Column(Modifier.matchParentSize().background(Color(0xF0000000)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(if (fullscreen) 0.7f else 1f).align(Alignment.CenterHorizontally)) {
            choices.forEachIndexed { n, c ->
                val item = c.ctx.current ?: return@forEachIndexed
                Column(Modifier.weight(1f)) {
                    // A small label above: "Next" in gold, "Other choice" quieter.
                    Text(stringResource(if (n == 0) R.string.choice_next else R.string.choice_other).uppercase(),
                        color = if (n == 0) com.durus.app.ui.theme.Accent else Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, maxLines = 1)
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .border(if (n == 0) 1.5.dp else 0.dp, if (n == 0) com.durus.app.ui.theme.Accent else Color.Transparent,
                            androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .clickable { Playback.chooseEnd(c) }) {
                        coil.compose.AsyncImage(item.thumbnail, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize())
                        // Thin shade so white pictures keep the title readable, the picture still seen.
                        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to Color(0x33000000), 0.45f to Color(0x55000000), 1f to Color(0xD9000000))))
                        Text(com.durus.app.ui.components.rememberTitle(item.title), color = Color.White,
                            fontSize = if (fullscreen) 14.sp else 12.sp, lineHeight = if (fullscreen) 18.sp else 15.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = if (fullscreen) 3 else 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 6f)),
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp))
                        Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(30.dp)
                            .background(Color(0x66000000), androidx.compose.foundation.shape.CircleShape).padding(4.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        androidx.compose.material3.TextButton(onClick = { Playback.player?.seekTo(0); Playback.playOrRecover() },
            modifier = Modifier.align(Alignment.CenterHorizontally).height(36.dp)) {
            Icon(Icons.Filled.Replay, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.replay), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun RecAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
        .background(if (on) com.durus.app.ui.theme.Accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
        .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (on) com.durus.app.ui.theme.Accent else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 12.sp)
    }
}

/** YouTube-like row of labelled buttons under the title. */
@Composable
private fun ActionPills(cur: QueueItem, audioOnly: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val favorites by AppGraph.library.favorites.collectAsStateWithLifecycle()
    val keys = favorites.mapTo(HashSet()) { it.key }
    val fav = Favorite.video(cur)
    val liked = fav.key in keys
    val later = "wl:${cur.videoId}" in keys
    androidx.compose.foundation.lazy.LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        item { Pill(if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, stringResource(R.string.like), liked) {
            AppGraph.library.toggleFavorite(fav) } }
        item { Pill(Icons.Filled.Share, stringResource(R.string.share), false) { shareVideo(context, cur.videoId, cur.title) } }
        // Listen only (sound, no image): said in words, the headphones alone were not understood.
        item { Pill(if (audioOnly) Icons.Filled.Headphones else Icons.Outlined.Headphones, stringResource(R.string.listen_only), audioOnly) {
            Playback.setAudioOnly(!audioOnly) } }
        item { Pill(Icons.Outlined.WatchLater, stringResource(if (later) R.string.removed_short else R.string.watch_later), later) {
            toggleWatchLater(cur) } }
        item { Pill(Icons.Outlined.Download, stringResource(R.string.download), false) {
            com.durus.app.ui.components.downloadAll(context, listOf(cur)) } }
    }
}

@Composable
private fun Pill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.height(36.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
        .background(if (on) com.durus.app.ui.theme.Accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant)
        .clickable(onClick = onClick).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, modifier = Modifier.size(18.dp), tint = if (on) com.durus.app.ui.theme.Accent else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
