package com.durus.app.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.core.AppGraph
import com.durus.app.player2.OfficialPlayerView

/** YouTube's own player, over the picture, only when YouTube refuses to give us the streams. Nothing the rest of the time. */
@Composable
fun OfficialPlayerBox(modifier: Modifier = Modifier) {
    val official = AppGraph.player.official
    val shown by official.shown.collectAsStateWithLifecycle()
    if (shown != null) AndroidView(factory = { OfficialPlayerView(it, official) }, onRelease = { it.release() }, modifier = modifier)
}
