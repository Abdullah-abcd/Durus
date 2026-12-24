package com.durus.app.player

import com.durus.app.core.BoundedMap
import com.durus.app.data.model.QueueItem
import com.durus.app.player2.NewPipeEngine
import com.durus.core.catalog.AuthorizedVideo
import com.durus.core.catalog.Catalog
import com.durus.core.catalog.CatalogSource
import com.durus.core.catalog.Channel
import com.durus.core.catalog.Compilation
import com.durus.core.catalog.Video
import com.durus.core.util.Outcome

/**
 * Until the new catalogue is on the phone (lot B8): permission to play, from today's white list of channels. The player still
 * gets its permissions from [Catalog] alone (invariant I5).
 */
class LegacyCatalog(
    /** Id → name of the channels of the white list. */
    private val whiteList: suspend () -> Map<String, String>,
    /** Channel of a video seen in a list before. */
    private val known: suspend (videoId: String) -> String?,
    /** Not null: this lesson is saved on the phone, so it was allowed when it was saved. */
    private val saved: suspend (videoId: String) -> String?,
    /** Last resort, only for the video the person tapped: asks YouTube. */
    private val ask: suspend (videoId: String) -> Outcome<NewPipeEngine.About>,
) : CatalogSource {
    private val catalog = Catalog(this)
    private val videos = BoundedMap<String, Video>(2_000)
    private val savedChannels = BoundedMap<String, Channel>(200)

    suspend fun authorize(item: QueueItem, tapped: Boolean): Outcome<AuthorizedVideo> {
        val list = whiteList()
        var title = item.title
        var duration = item.durationSec
        val channel = videos[item.videoId]?.channel
            ?: item.channelId.takeIf { it in list }
            ?: saved(item.videoId)?.let { (SAVED + item.videoId).also { savedChannels[it] = Channel(it, item.channelName) } }
            ?: item.channelId.ifEmpty { null }
            ?: known(item.videoId)
            // Lists of YouTube give only the name of the channel, and all our lists come from our channels.
            ?: list.entries.firstOrNull { item.channelName.isNotBlank() && it.value.equals(item.channelName.trim(), ignoreCase = true) }?.key
            ?: if (!tapped) "" else when (val answer = ask(item.videoId)) {
                is Outcome.Ok -> {
                    title = title.ifEmpty { answer.value.title }
                    if (duration <= 0) duration = answer.value.durationSec
                    answer.value.channelId
                }
                is Outcome.Fail -> return answer
            }
        videos[item.videoId] = Video(item.videoId, channel.ifEmpty { null }, title, duration = duration.toInt().takeIf { it > 0 })
        return catalog.authorize(item.videoId).also { if (it is Outcome.Fail) videos.remove(item.videoId) }
    }

    override suspend fun channel(id: String): Channel? = whiteList()[id]?.let { Channel(id, it) } ?: savedChannels[id]
    override suspend fun video(id: String): Video? = videos[id]
    override suspend fun compilation(id: String): Compilation? = null
    override suspend fun extraVideo(id: String): Video? = null

    /** A made-up channel for each saved lesson: it allows this lesson, never the rest of a channel that left the white list. */
    private companion object { const val SAVED = "saved:" }
}
