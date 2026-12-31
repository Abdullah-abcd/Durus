package com.durus.app.ui2.screen

import androidx.compose.ui.text.TextLayoutResult
import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.player.Captions
import com.durus.app.player.Playback
import com.durus.app.ui.player.OfficialPlayerBox
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.VideoThumb
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.OnPicture
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.core.catalog.ExtractId
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

/** Where the lesson is, in milliseconds. */
data class Place(val at: Long = 0, val length: Long = 0)

class PictureActions(
    val small: () -> Unit = {}, val toggle: () -> Unit = {}, val seek: (Long) -> Unit = {}, val jump: (seconds: Int) -> Unit = {}, val hold: (Boolean) -> Unit = {},
    val next: () -> Unit = {}, val previous: () -> Unit = {}, val speed: () -> Unit = {}, val subtitles: () -> Unit = {}, val window: (() -> Unit)? = null, val full: () -> Unit = {},
    val retry: () -> Unit = {}, val official: () -> Unit = {}, val tomorrow: () -> Unit = {}, val again: () -> Unit = {}, val downloads: () -> Unit = {},
    val nextNow: () -> Unit = {}, val stopNext: () -> Unit = {},
)

/**
 * The picture and what is written on it. 16 : 9, higher when the words need it (very large text): nothing is ever cut.
 * [picture]: the real video; a still in the tests. [place] is read by the bar alone: the rest is not drawn again every second.
 */
@Composable
fun PlayerPicture(state: PlayerUi, place: StateFlow<Place>, full: Boolean, bare: Boolean, actions: PictureActions, modifier: Modifier = Modifier, subtitles: @Composable (Modifier) -> Unit = {}, picture: @Composable (Modifier) -> Unit) {
    CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides OnPicture.text) {
        BoxWithConstraints(modifier.background(Color.Black).testTag("picture")) {
            val shape = if (full) Modifier.fillMaxSize() else Modifier.fillMaxWidth().heightIn(min = maxWidth * 9 / 16)
            Box(shape, contentAlignment = Alignment.Center) {
                picture(Modifier.matchParentSize())
                if (bare && state.stage == Stage.PLAYING) subtitles(Modifier.align(Alignment.BottomCenter))
                if (bare || state.stage == Stage.OFFICIAL && full) return@Box
                when (state.stage) {
                    Stage.PLAYING, Stage.PAUSED -> Controls(state, place, full, actions, subtitles)
                    Stage.LOADING -> Veil(state) { Turning() }
                    Stage.NO_NETWORK -> Veil(state) { Say(DurusIcons.CloudOff, stringResource(R.string.ui2_play_no_network)); QuietOnPicture(stringResource(R.string.ui2_play_downloads), actions.downloads) }
                    Stage.BLOCKED -> Veil(state) {
                        Say(DurusIcons.Retry, stringResource(if (state.gone) R.string.ui2_play_gone else R.string.ui2_play_refused))
                        if (!state.gone) StrongOnPicture(stringResource(R.string.ui2_retry), actions.retry)
                        if (state.official) QuietOnPicture(stringResource(R.string.ui2_play_official), actions.official)
                        if (!state.gone) QuietOnPicture(stringResource(R.string.ui2_play_tomorrow), actions.tomorrow)
                    }
                    Stage.ENDED -> Veil(state) {
                        val next = state.countdown
                        if (next == null) { Say(DurusIcons.Check, stringResource(if (state.piece != null) R.string.ui2_comp_done else R.string.ui2_play_done)); QuietOnPicture(stringResource(R.string.ui2_play_again), actions.again) }
                        else {
                            Text(stringResource(R.string.ui2_play_next_in, next.seconds.toString()), style = Type.kicker, textAlign = TextAlign.Center)
                            Text(sameOrder(next.video.title), Modifier.padding(vertical = Space.xs), style = Type.strong, textAlign = TextAlign.Center, maxLines = if (Durus.textSize.isHuge) Int.MAX_VALUE else 2)
                            StrongOnPicture(stringResource(R.string.ui2_play_now), actions.nextNow)
                            QuietOnPicture(stringResource(R.string.ui2_play_stop), actions.stopNext)
                        }
                    }
                    Stage.NOTHING, Stage.OFFICIAL -> Unit
                }
                // Always there, whatever happens: the way out.
                if (state.stage != Stage.PLAYING && state.stage != Stage.PAUSED) CornerButton(actions, full, Modifier.align(Alignment.TopStart))
            }
        }
    }
}

@Composable
private fun CornerButton(actions: PictureActions, full: Boolean, modifier: Modifier = Modifier) = InkIconButton(
    if (full) Icons.Outlined.FullscreenExit else DurusIcons.Down, stringResource(if (full) R.string.ui2_play_full_off else R.string.ui2_player_small),
    if (full) actions.full else actions.small, modifier.padding(Space.xs), tint = OnPicture.text,
)

/** Words over a dark picture; their height makes the height of the picture. */
@Composable
private fun BoxScope.Veil(state: PlayerUi, content: @Composable () -> Unit) {
    // The words can be higher than a film: then nothing behind them.
    val still = !Durus.textSize.isHuge && (state.stage == Stage.LOADING || state.stage == Stage.ENDED)
    state.video?.takeIf { still }?.let { VideoThumb(it, Modifier.matchParentSize(), badges = false, shape = androidx.compose.ui.graphics.RectangleShape) }
    Box(Modifier.matchParentSize().background(if (still) Color(0xCC060E0E) else Color(0xFF060E0E)))
    Column(
        Modifier.widthIn(max = 420.dp).padding(horizontal = 48.dp, vertical = Space.l).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
    ) { content() }
}

@Composable
private fun Say(icon: ImageVector, text: String) {
    Icon(icon, null, Modifier.size(28.dp), tint = Amber)
    Text(text, Modifier.padding(vertical = Space.xs), style = Type.chip, textAlign = TextAlign.Center)
}

/** The amber of the dark theme: the picture is always dark. */
private val Amber = Color(0xFFF2B24B)

@Composable
private fun StrongOnPicture(text: String, onClick: () -> Unit) = Box(
    Modifier.clip(Radius.button).background(Amber).clickable(role = Role.Button, onClick = onClick).heightIn(min = Space.touch).padding(horizontal = Space.xl, vertical = Space.s),
    contentAlignment = Alignment.Center,
) { Text(text, color = Color(0xFF14201F), style = Type.chip, textAlign = TextAlign.Center) }

@Composable
private fun QuietOnPicture(text: String, onClick: () -> Unit) = Box(
    Modifier.clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = Space.touch).padding(horizontal = Space.l, vertical = Space.s), contentAlignment = Alignment.Center,
) { Text(text, color = Color(0xFFD5DEDC), style = Type.chip, textAlign = TextAlign.Center) }

@Composable
private fun Turning() {
    val label = stringResource(R.string.ui2_loading)
    CircularProgressIndicator(Modifier.size(40.dp).semantics { contentDescription = label }, color = Amber, strokeWidth = 3.dp)
}

/** They go away after 3 seconds of film; a touch, or a pause (also from the headset or the notification), brings them back. With TalkBack they stay. */
@Composable
private fun BoxScope.Controls(state: PlayerUi, place: StateFlow<Place>, full: Boolean, actions: PictureActions, subtitles: @Composable (Modifier) -> Unit) {
    val context = LocalContext.current
    val talkBack = remember { context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true }
    var shown by remember { mutableStateOf(true) }
    var touched by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf<String?>(null) }
    val act by rememberUpdatedState(actions)
    val playing = state.stage == Stage.PLAYING
    LaunchedEffect(playing) { if (!playing) shown = true }
    LaunchedEffect(shown, touched, playing) { if (shown && playing && !talkBack) { delay(3_000); shown = false } }
    LaunchedEffect(hint) { if (hint != null && hint != FAST) { delay(700); hint = null } }
    val seconds = stringResource(R.string.ui2_seconds)
    val showLabel = stringResource(R.string.ui2_play_show)
    Box(
        Modifier.matchParentSize()
            .pointerInput(full) {
                var down = 0f
                // Pulled down: the small player. In full screen: out of it.
                detectVerticalDragGestures(onDragStart = { down = 0f }, onDragEnd = { if (down > 64.dp.toPx()) if (full) act.full() else act.small() }) { _, y -> down += y }
            }
            .pointerInput(Unit) {
                var held = false
                detectTapGestures(
                    onTap = { shown = !shown },
                    onDoubleTap = { at ->
                        val back = at.x < size.width / 2
                        act.jump(if (back) -STEP else STEP); hint = (if (back) "−" else "+") + seconds.format(STEP.toString()); touched++
                    },
                    onLongPress = { held = true; act.hold(true); hint = FAST },
                    onPress = { tryAwaitRelease(); if (held) { held = false; act.hold(false); hint = null } },
                )
            }
            .semantics { onClick(showLabel) { shown = !shown; true } },
    ) {
        if (shown) {
            Box(Modifier.matchParentSize().background(Color(0x66000000)))
            Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(Space.xs), verticalAlignment = Alignment.CenterVertically) {
                CornerButton(actions, full)
                Spacer(Modifier.weight(1f))
                val speed = speedText(state.speed, uiLanguage())
                val speedLabel = stringResource(R.string.ui2_play_speed)
                Box(
                    Modifier.clip(Radius.pill).clickable(role = Role.Button, onClick = actions.speed).size(width = 56.dp, height = Space.touch).semantics { contentDescription = speedLabel; stateDescription = speed },
                    contentAlignment = Alignment.Center,
                ) { Text(speed, color = if (state.speed != 1f) Amber else OnPicture.text, style = Type.kicker, maxLines = 1, softWrap = false) }
                InkIconButton(
                    if (state.subtitles) Icons.Filled.ClosedCaption else Icons.Outlined.ClosedCaption, stringResource(if (state.subtitles) R.string.ui2_play_subs_off else R.string.ui2_play_subs_on), actions.subtitles,
                    tint = if (state.subtitles) Amber else OnPicture.text,
                )
                actions.window?.let { InkIconButton(DurusIcons.SmallWindow, stringResource(R.string.ui2_play_window), it, tint = OnPicture.text) }
            }
            // A film goes the same way in every language.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                // A little higher with the subtitles: two lines of them must not cover « Pause ».
                Row(Modifier.align(Alignment.Center).offset(y = if (state.subtitles && !full) (-28).dp else 0.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.hasNext || state.hasPrevious) InkIconButton(DurusIcons.Next, stringResource(R.string.ui2_play_previous), actions.previous, Modifier.mirrored(), tint = OnPicture.text, enabled = state.hasPrevious)
                    if (state.buffering) Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) { Turning() }
                    else Box(
                        Modifier.size(64.dp).clip(Radius.pill).background(Color(0x59000000)).clickable(role = Role.Button) { actions.toggle(); touched++ }, contentAlignment = Alignment.Center,
                    ) { Icon(if (playing) DurusIcons.PauseFilled else DurusIcons.PlayFilled, stringResource(if (playing) R.string.ui2_pause else R.string.ui2_play), Modifier.size(36.dp)) }
                    if (state.hasNext || state.hasPrevious) InkIconButton(DurusIcons.Next, stringResource(R.string.ui2_play_next), actions.next, tint = OnPicture.text, enabled = state.hasNext)
                }
                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = Space.m), verticalAlignment = Alignment.CenterVertically) {
                    Bar(place, Modifier.weight(1f)) { actions.seek(it); touched++ }
                    InkIconButton(if (full) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen, stringResource(if (full) R.string.ui2_play_full_off else R.string.ui2_play_full), actions.full, tint = OnPicture.text)
                }
            }
        } else if (state.buffering) Box(Modifier.align(Alignment.Center)) { Turning() }
        // Over the layer that takes the gestures: a word can be touched. Above the bar when it is shown.
        subtitles(Modifier.align(Alignment.BottomCenter).padding(bottom = if (!shown) 0.dp else if (full) Space.touch else 20.dp))
        hint?.let { Text(it, Modifier.align(Alignment.TopCenter).padding(top = Space.m).background(OnPicture.veil, Radius.pill).padding(horizontal = Space.l, vertical = Space.xs), style = Type.chip) }
    }
}

private fun Modifier.mirrored() = scale(-1f, 1f)

/** The time, the bar, the length. The finger moves the bar; the film follows when it lets go. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Bar(place: StateFlow<Place>, modifier: Modifier, onSeek: (Long) -> Unit) {
    val now by place.collectAsStateWithLifecycle()
    var held by remember { mutableFloatStateOf(-1f) }
    val at = if (held >= 0) (held * now.length).toLong() else now.at
    val share = if (held >= 0) held else if (now.length > 0) (now.at.toFloat() / now.length).coerceIn(0f, 1f) else 0f
    val label = stringResource(R.string.ui2_play_bar)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        Text(clockText(at), style = Type.tiny, maxLines = 1, softWrap = false)
        Slider(
            share, { held = it }, Modifier.weight(1f).heightIn(min = Space.touch).semantics { contentDescription = label; stateDescription = clockText(at) }, enabled = now.length > 0,
            onValueChangeFinished = { if (held >= 0) onSeek((held * now.length).toLong()); held = -1f },
            thumb = { Box(Modifier.size(16.dp).background(Amber, Radius.pill)) },
            track = {
                Box(Modifier.fillMaxWidth().heightIn(min = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Box(Modifier.fillMaxWidth().height(4.dp).background(Color(0x66FFFFFF), Radius.pill))
                    Box(Modifier.fillMaxWidth(it.value).height(4.dp).background(Amber, Radius.pill))
                }
            },
        )
        Text(clockText(now.length), style = Type.tiny, maxLines = 1, softWrap = false)
    }
}

/** 1:02:07 */
fun clockText(ms: Long): String {
    val s = ms.coerceAtLeast(0) / 1000
    return if (s >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) else String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60)
}

/** « 1,5× » in French, "1.5×" elsewhere. */
fun speedText(speed: Float, language: String): String =
    (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0').let { if (language == "fr") it.replace('.', ',') else it }) + "×"

private const val STEP = 10
private const val FAST = "2×"

// ---- the real film ----

/** The one player of the app in this place, its subtitles, and YouTube's own player when it is the only way. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun RealPicture(state: PlayerUi, modifier: Modifier) = Box(modifier) {
    val playback by Playback.state.collectAsStateWithLifecycle()
    val mine = with(Playback) { playback.showsRequested() }
    AndroidView(
        factory = { c -> androidx.media3.ui.PlayerView(c).apply { useController = false; subtitleView?.visibility = android.view.View.GONE } },
        // Only ever the lesson of this page, never the one before.
        update = { v -> val wanted = if (mine) Playback.sessionPlayer else null; if (v.player !== wanted) v.player = wanted; v.keepScreenOn = playback.isPlaying },
        onRelease = { it.player = null; it.keepScreenOn = false }, modifier = Modifier.matchParentSize(),
    )
    val id = playback.playing?.current?.videoId?.let(ExtractId::videoOf)
    LaunchedEffect(id, state.subtitles) { if (id != null && state.subtitles) Captions.load(id) }
    OfficialPlayerBox(Modifier.matchParentSize())
}

/** Only while the film of this page is the one that plays: the lines of another lesson never come here. */
@Composable
fun Subtitles(modifier: Modifier, onWord: (String?) -> Unit) {
    val playback by Playback.state.collectAsStateWithLifecycle()
    if (!with(Playback) { playback.showsRequested() }) return
    val captions by Captions.state.collectAsStateWithLifecycle()
    var line by remember { mutableStateOf<String?>(null) }
    // The text is that of the whole lesson, the player counts from the start of the extract.
    val from = playback.playing?.current?.videoId?.let(ExtractId::of)?.let { it.startSec * 1000L } ?: 0
    LaunchedEffect(captions.cues, from) {
        while (true) { line = Playback.sessionPlayer?.let { Captions.at(captions.cues, from + it.currentPosition) }; delay(150) }
    }
    line?.takeIf { it.isNotBlank() }?.let { SubtitleLine(it, modifier, onWord) }
}

/** A touch on an Arabic word gives it; anywhere else on the line, null: the whole sentence. */
@Composable
fun SubtitleLine(line: String, modifier: Modifier = Modifier, onWord: (String?) -> Unit) {
    var drawn by remember { mutableStateOf<TextLayoutResult?>(null) }
    val touch by rememberUpdatedState(onWord)
    val keep = stringResource(R.string.ui2_cards_add)
    Text(
        line, modifier.padding(start = Space.l, end = Space.l, bottom = Space.m).background(OnPicture.veil, Radius.badge).padding(horizontal = 10.dp, vertical = Space.xs)
            .pointerInput(line) { detectTapGestures { at -> touch(drawn?.let { wordAt(line, it.getOffsetForPosition(at)) }) } }
            .semantics { onClick(keep) { touch(null); true } },
        color = OnPicture.text, style = Type.strong, textAlign = TextAlign.Center, onTextLayout = { drawn = it },
    )
}

/** The Arabic word of [line] around the letter [at], as it is written. */
internal fun wordAt(line: String, at: Int): String? {
    fun inWord(i: Int) = i in line.indices && (line[i].isLetter() || Character.getType(line[i]) == Character.NON_SPACING_MARK.toInt())
    val here = if (inWord(at)) at else if (inWord(at - 1)) at - 1 else return null
    var from = here; while (inWord(from - 1)) from--
    var to = here; while (inWord(to + 1)) to++
    return line.substring(from, to + 1).takeIf { w -> w.any { it in '\u0600'..'\u06FF' } }
}

/** The bars of the phone go away while the film fills the screen, and always come back. */
@Composable
fun FullScreen(full: Boolean) {
    val activity = LocalContext.current as? Activity ?: return
    LaunchedEffect(full) {
        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (full) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
    }
    DisposableEffect(activity) {
        onDispose {
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).show(WindowInsetsCompat.Type.systemBars())
            if (!activity.isChangingConfigurations) {
                Playback.fullscreen.value = false
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
}
