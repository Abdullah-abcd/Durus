package com.durus.app.ui.navigation

import com.durus.app.core.AppGraph
import com.durus.app.core.LinkGate
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import com.durus.app.player.Playback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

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
    suspend fun playById(videoId: String): LinkGate.Answer {
        val (item, answer) = withContext(Dispatchers.IO) {
            // Just opened: the list of channels takes a moment to be read.
            val allowed = withTimeoutOrNull(5_000) { AppGraph.catalog.channels.first { it.isNotEmpty() } }.orEmpty()
                .mapNotNull { it.id }.toSet()
            val saved = AppGraph.downloads.downloads.value.firstOrNull { it.videoId == videoId }?.toQueueItem()
            // Already known: no need to ask YouTube (works without network for a saved lesson).
            val known = saved?.channelId?.ifEmpty { null } ?: AppGraph.catalog.knownChannelId(videoId)
            val item = saved ?: try {
                AppGraph.newPipe.videoItem(videoId)
            } catch (e: Exception) {
                QueueItem(videoId, "", "", channelId = known.orEmpty())
            }
            item to LinkGate.check(known ?: item.channelId, allowed)
        }
        if (answer == LinkGate.Answer.PLAY) playSingle(item)
        return answer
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
