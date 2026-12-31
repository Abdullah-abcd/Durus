package com.durus.app.ui.navigation

import com.durus.app.core.AppGraph
import com.durus.app.core.LinkGate
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import com.durus.app.player.Playback
import com.durus.app.ui2.Ui2Switch
import com.durus.app.ui2.data.lessonOf
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Starting playback from any screen, then showing the player. */
class PlayActions(
    private val nav: Navigator,
    /** A lesson of the published catalogue. New interface only: the old one asks YouTube, as before. */
    private val published: suspend (videoId: String) -> QueueItem? = { id -> if (Ui2Switch.isOnNow()) inTheCatalogue(id) else null },
) {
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
            val inCatalogue = if (saved == null) published(videoId) else null
            val lesson = saved ?: inCatalogue
            val known = lesson?.channelId?.ifEmpty { null } ?: AppGraph.catalog.knownChannelId(videoId)
            val item = lesson ?: try {
                AppGraph.newPipe.videoItem(videoId)
            } catch (e: Exception) {
                QueueItem(videoId, "", "", channelId = known.orEmpty())
            }
            item to LinkGate.check(known ?: item.channelId, allowed, published = inCatalogue != null)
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

/** Just opened: the catalogue takes a moment to be read. */
private suspend fun inTheCatalogue(videoId: String): QueueItem? =
    withTimeoutOrNull(5_000) { AppGraph.published.filterNotNull().first() }?.db?.lessonOf(videoId)
