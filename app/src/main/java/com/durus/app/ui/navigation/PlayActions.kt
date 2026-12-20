package com.durus.app.ui.navigation

import com.durus.app.core.AppGraph
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import com.durus.app.player.Playback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Starting playback from any screen, then showing the player. */
class PlayActions(private val nav: Navigator) {
    suspend fun playVideo(video: Video) =
        playSingle(QueueItem(video.id, video.title, video.channelName, video.durationSec))

    suspend fun playSingle(item: QueueItem) {
        val saved = withContext(Dispatchers.IO) { AppGraph.library.context("v:${item.videoId}") }
        Playback.play(saved?.copy(finished = false) ?: QueueContext.single(item), 0, null)
        nav.open(Screen.Player)
    }

    /** For links opened from outside the app (WhatsApp, YouTube "share"...). */
    suspend fun playById(videoId: String) {
        val item = withContext(Dispatchers.IO) {
            runCatching { AppGraph.newPipe.videoItem(videoId) }.getOrDefault(QueueItem(videoId, "", ""))
        }
        playSingle(item)
    }

    fun playList(key: String, title: String, items: List<QueueItem>, index: Int) {
        if (items.isEmpty()) return
        Playback.play(QueueContext(key, title, items), index, null)
        nav.open(Screen.Player)
    }

    fun resume(ctx: QueueContext) {
        Playback.play(ctx, ctx.index, ctx.positionMs)
        nav.open(Screen.Player)
    }
}
