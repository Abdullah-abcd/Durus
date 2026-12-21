package com.durus.app.ui.player

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.player.Playback
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.delay

/** Menus open over the video (gear, subtitles): the controls stay while the user chooses. */
object ControlsHold {
    val open = kotlinx.coroutines.flow.MutableStateFlow<Set<String>>(emptySet())
    fun set(name: String, on: Boolean) { open.value = if (on) open.value + name else open.value - name }
}

/**
 * Our own video controls (replace Media3's): the progress bar sits on the very bottom edge, so a tap to
 * hide the controls never lands on it; the buttons used most (subtitles, speed, full screen) are at the
 * bottom right, where the thumb is. Play/pause in the middle; −15 s / +15 s buttons only if turned on
 * in Settings (double tap does it anyway).
 */
@Composable
fun PlayerControls(
    visible: Boolean,
    fullscreen: Boolean,
    subtitlesOn: Boolean,
    onFullscreen: () -> Unit,
    onActivity: () -> Unit,
    cc: @Composable () -> Unit,
) {
    val player = Playback.sessionPlayer ?: return
    val state by Playback.state.collectAsStateWithLifecycle()
    val settings by AppGraph.settings.settings.collectAsStateWithLifecycle()
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(visible) {
        while (visible) {
            position = player.currentPosition
            duration = player.duration.coerceAtLeast(0)
            delay(250)
        }
    }
    if (!visible) return

    Box(Modifier.fillMaxSize()) {
        // Light shade so the white icons stay readable on any picture (lets touches through).
        Box(Modifier.fillMaxSize().background(Color(0x55000000)))

        // Top right: settings used now and then (subtitles, gear).
        var gear by remember { mutableStateOf(false) }
        Row(Modifier.align(Alignment.TopEnd), verticalAlignment = Alignment.CenterVertically) {
            // Autoplay on / off, like YouTube: a small switch with a play or pause sign in its knob.
            val settings by com.durus.app.core.AppGraph.settings.settings.collectAsStateWithLifecycle()
            val context = androidx.compose.ui.platform.LocalContext.current
            val on = settings.autoplay
            Box(Modifier.size(48.dp).clickable {
                onActivity()
                com.durus.app.core.AppGraph.settings.setAutoplay(!on)
                android.widget.Toast.makeText(context, if (!on) R.string.autoplay_on else R.string.autoplay_off, android.widget.Toast.LENGTH_SHORT).show()
            }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 30.dp, height = 12.dp).background(
                    if (on) com.durus.app.ui.theme.Accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.4f),
                    androidx.compose.foundation.shape.RoundedCornerShape(6.dp)))
                Box(Modifier.offset(x = if (on) 8.dp else (-8).dp).size(18.dp)
                    .background(if (on) com.durus.app.ui.theme.Accent else Color.White, androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(if (on) Icons.Filled.PlayArrow else Icons.Filled.Pause, null, tint = Color.Black, modifier = Modifier.size(12.dp))
                }
            }
            cc()
            IconButton(onClick = { onActivity(); gear = true }) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.video_settings), tint = Color.White)
            }
        }
        LaunchedEffect(gear) { ControlsHold.set("gear", gear) }
        if (gear) PlayerSettingsSheet { gear = false; onActivity() }

        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            // Optional (Settings): previous / next episode of the series.
            val ctx = state.playing
            if (settings.episodeButtons && ctx != null && ctx.items.size > 1) IconButton(
                enabled = ctx.index > 0, onClick = { onActivity(); Playback.previous() },
            ) { Icon(Icons.Filled.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            if (settings.skipButtons) RoundButton(R.drawable.ic_replay_15) {
                onActivity(); player.seekTo((player.currentPosition - 15_000).coerceAtLeast(0))
            }
            // While data is coming (after a seek / play) a spinner stands here instead of the button:
            // the video is not paused, it is loading.
            if (state.buffering) Box(Modifier.size(60.dp))
            else Box(
                Modifier.size(60.dp).clip(CircleShape).background(Color(0x66000000))
                    .clickable { onActivity(); if (player.playWhenReady && player.playbackState != androidx.media3.common.Player.STATE_IDLE) player.pause() else Playback.playOrRecover() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (state.isPlaying || player.playWhenReady) Icons.Filled.Pause else Icons.Filled.PlayArrow, null,
                    tint = Color.White, modifier = Modifier.size(40.dp))
            }
            if (settings.skipButtons) RoundButton(R.drawable.ic_forward_15) {
                onActivity(); player.seekTo(player.currentPosition + 15_000)
            }
            if (settings.episodeButtons && ctx != null && ctx.items.size > 1) IconButton(
                enabled = ctx.index < ctx.items.lastIndex, onClick = { onActivity(); Playback.next() },
            ) { Icon(Icons.Filled.SkipNext, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                val shown = dragging?.let { (it * duration).toLong() } ?: position
                Text("${clock(shown)} / ${clock(duration)}", color = Color.White, fontSize = 12.sp,
                    fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                // Speed alone, with room around it: it is tapped often, and never by mistake.
                SpeedButton(onActivity)
                Spacer(Modifier.width(18.dp))
                IconButton(onClick = { onActivity(); onFullscreen() }) {
                    Icon(if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        contentDescription = stringResource(R.string.fullscreen), tint = Color.White)
                }
            }
            TimeBar(
                fraction = dragging ?: if (duration > 0) position.toFloat() / duration else 0f,
                onDrag = { dragging = it; onActivity() },
                onRelease = { f ->
                    dragging = null
                    if (duration > 0) { player.seekTo((f * duration).toLong()); position = (f * duration).toLong() }
                },
            )
        }
    }
}

@Composable
private fun RoundButton(icon: Int, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}

/** Thin gold bar on the bottom edge; a 22 dp invisible strip above it catches the finger. */
@Composable
private fun TimeBar(fraction: Float, onDrag: (Float) -> Unit, onRelease: (Float) -> Unit) {
    var width by remember { mutableFloatStateOf(1f) }
    var last by remember { mutableFloatStateOf(0f) }
    Canvas(
        Modifier.fillMaxWidth().height(22.dp)
            .pointerInput(Unit) {
                detectTapGestures { o -> onRelease((o.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> last = (o.x / size.width).coerceIn(0f, 1f); onDrag(last) },
                    onDragEnd = { onRelease(last) },
                    onDragCancel = { onRelease(last) },
                ) { change, _ -> last = (change.position.x / size.width).coerceIn(0f, 1f); onDrag(last) }
            }
    ) {
        width = size.width
        val y = size.height - 2.dp.toPx()
        val end = size.width * fraction.coerceIn(0f, 1f)
        drawLine(Color(0x66FFFFFF), Offset(0f, y), Offset(size.width, y), 3.dp.toPx())
        drawLine(Accent, Offset(0f, y), Offset(end, y), 3.dp.toPx())
        drawCircle(Accent, 6.dp.toPx(), Offset(end.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx()), y))
    }
}

/**
 * Speed: a tap moves to the next chosen speed and back to 1×. A long press chooses which speeds
 * are in the cycle (1.25, 1.5, 1.75, 2).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SpeedButton(onActivity: () -> Unit) {
    val speed by Playback.speed.collectAsStateWithLifecycle()
    val settings by AppGraph.settings.settings.collectAsStateWithLifecycle()
    var choosing by remember { mutableStateOf(false) }
    val label = if (speed == 1f) "1×" else speed.toString().removeSuffix(".0") + "×"
    Box(
        Modifier.padding(horizontal = 4.dp).height(30.dp).clip(RoundedCornerShape(15.dp))
            .background(if (speed == 1f) Color(0x66000000) else Accent)
            .combinedClickable(
                onClick = {
                    onActivity()
                    val steps = listOf(1f) + settings.speedSteps.sorted()
                    Playback.setSpeed(steps[(steps.indexOf(speed) + 1).mod(steps.size)])
                },
                onLongClick = { choosing = true },
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (speed == 1f) Color.White else Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
    if (choosing) {
        var chosen by remember { mutableStateOf(settings.speedSteps.toSet()) }
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.speed_choose), fontSize = 17.sp) },
            text = {
                Column {
                    listOf(1.25f, 1.5f, 1.75f, 2f, 3f).forEach { s ->
                        Row(Modifier.fillMaxWidth().clickable {
                            chosen = if (s in chosen) chosen - s else chosen + s
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = s in chosen, onCheckedChange = { chosen = if (it) chosen + s else chosen - s })
                            Text(s.toString().removeSuffix(".0") + "×")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = chosen.isNotEmpty(), onClick = {
                    AppGraph.settings.setSpeedSteps(chosen.toList())
                    if (speed != 1f && speed !in chosen) Playback.setSpeed(1f)
                    choosing = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
        )
    }
}

private fun clock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600; val m = (s % 3600) / 60; val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}
