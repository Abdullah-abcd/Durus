package com.durus.app.data.source

import com.durus.app.data.model.Channel
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.videoIdFromUrl
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import com.durus.app.net.YoutubeCalls
import com.durus.app.net.YoutubeLabel
import com.durus.core.gate.GatePriority
import com.durus.core.gate.GateRequest
import java.util.concurrent.ConcurrentHashMap

/** Channel pages and playlists via NewPipe Extractor. All calls are blocking: use from IO. */
class NewPipeSource {
    private val yt get() = ServiceList.YouTube

    data class ChannelHeader(val id: String, val name: String, val avatar: String?)
    data class PageResult<T>(val items: List<T>, val next: Page?)
    data class PlaylistData(val name: String, val items: List<QueueItem>)

    private val tabCache = ConcurrentHashMap<String, Map<String, ListLinkHandler>>()

    /** Opens the channel once; returns its header (id, avatar) and caches its tabs. */
    fun channelHeader(url: String): ChannelHeader {
        val info = YoutubeCalls.oldCatalogue { ChannelInfo.getInfo(yt, url) }
        tabCache[url] = info.tabs.associateBy { it.contentFilters.firstOrNull().orEmpty() }
        return ChannelHeader(info.id, info.name, bestImage(info.avatars))
    }

    private fun tab(url: String, filter: String): ListLinkHandler? {
        if (!tabCache.containsKey(url)) channelHeader(url)
        return tabCache[url]?.get(filter)
    }

    fun channelVideos(channel: Channel, page: Page?): PageResult<QueueItem> {
        val handler = tab(channel.url, ChannelTabs.VIDEOS) ?: return PageResult(emptyList(), null)
        val (items, next) = loadTab(handler, page)
        return PageResult(items.filterIsInstance<StreamInfoItem>().mapNotNull { it.toQueueItem(channel.name) }, next)
    }

    /** What the channel streams live right now (its "Live" tab, only streams that are on air). */
    fun liveNow(channel: Channel): List<com.durus.app.data.model.Video> {
        val handler = tab(channel.url, ChannelTabs.LIVESTREAMS) ?: return emptyList()
        val (items, _) = loadTab(handler, null)
        return items.filterIsInstance<StreamInfoItem>()
            .filter { it.streamType == org.schabi.newpipe.extractor.stream.StreamType.LIVE_STREAM }
            .mapNotNull { item ->
                val id = videoIdFromUrl(item.url) ?: return@mapNotNull null
                com.durus.app.data.model.Video(id, item.name, channel.id ?: "", channel.name, System.currentTimeMillis(), 0)
            }
    }

    /** The channel's short videos (its "Shorts" tab), newest first. */
    fun channelShorts(channel: Channel): List<com.durus.app.data.model.Video> {
        val handler = tab(channel.url, ChannelTabs.SHORTS) ?: return emptyList()
        val (items, _) = loadTab(handler, null)
        return items.filterIsInstance<StreamInfoItem>().mapNotNull {
            val id = videoIdFromUrl(it.url) ?: return@mapNotNull null
            // The Shorts tab rarely gives dates: 0 = unknown, never an invented one.
            val date = it.uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() ?: 0L
            com.durus.app.data.model.Video(id, it.name, channel.id ?: "", channel.name, date, it.duration.coerceAtLeast(0), isShort = true)
        }
    }

    fun channelPlaylists(channel: Channel, page: Page?): PageResult<PlaylistRef> {
        val handler = tab(channel.url, ChannelTabs.PLAYLISTS) ?: return PageResult(emptyList(), null)
        val (items, next) = loadTab(handler, page)
        return PageResult(items.filterIsInstance<PlaylistInfoItem>().map {
            PlaylistRef(it.url, it.name, bestImage(it.thumbnails), it.streamCount)
        }, next)
    }

    private fun loadTab(handler: ListLinkHandler, page: Page?): Pair<List<InfoItem>, Page?> =
        if (page == null) {
            val info = YoutubeCalls.oldCatalogue { ChannelTabInfo.getInfo(yt, handler) }
            info.relatedItems to info.nextPage
        } else {
            val more = YoutubeCalls.oldCatalogue { ChannelTabInfo.getMoreItems(yt, handler, page) }
            more.items to more.nextPage
        }

    /** Loads a whole playlist (up to [max] videos) so "next episode" always works. */
    fun playlist(url: String, max: Int = 1000, onProgress: (PlaylistData) -> Unit = {}): PlaylistData {
        val info = YoutubeCalls.oldCatalogue { PlaylistInfo.getInfo(yt, url) }
        val uploader = info.uploaderName.orEmpty()
        val items = info.relatedItems.mapNotNull { it.toQueueItem(uploader) }.toMutableList()
        onProgress(PlaylistData(info.name, EpisodeOrder.fix(items)))
        var next = info.nextPage
        while (next != null && Page.isValid(next) && items.size < max) {
            val more = YoutubeCalls.oldCatalogue { PlaylistInfo.getMoreItems(yt, url, next) }
            items += more.items.mapNotNull { it.toQueueItem(uploader) }
            onProgress(PlaylistData(info.name, EpisodeOrder.fix(items)))
            next = more.nextPage
        }
        val ordered = EpisodeOrder.fix(items)
        com.durus.app.data.hub.CourseCheck.remember(url, ordered)
        return PlaylistData(info.name, ordered)
    }

    /** What a download needs: the best sound file (m4a), its size, and the original subtitles. */
    data class DownloadInfo(val audioUrl: String, val audioSize: Long, val subtitlesUrl: String?, val item: QueueItem)

    fun downloadInfo(videoId: String): DownloadInfo {
        val info = YoutubeCalls.labelled(YoutubeLabel(GateRequest(GatePriority.Background), streamsOnly = true, oldCatalogue = true)) {
            org.schabi.newpipe.extractor.stream.StreamInfo.getInfo(yt, "https://www.youtube.com/watch?v=$videoId")
        }
        val audio = info.audioStreams
            .filter { it.isUrl && it.deliveryMethod == org.schabi.newpipe.extractor.stream.DeliveryMethod.PROGRESSIVE_HTTP }
            .let { com.durus.app.player.engine.AudioPick.forDownload(it) } ?: error("No downloadable sound for $videoId")
        val subs = info.subtitles.filter { it.isUrl && it.format == org.schabi.newpipe.extractor.MediaFormat.VTT }
        val original = subs.firstOrNull { !it.isAutoGenerated } ?: subs.firstOrNull()
        val channelId = info.uploaderUrl?.substringAfter("/channel/", "")?.takeIf { it.startsWith("UC") }.orEmpty()
        val item = QueueItem(videoId, info.name, info.uploaderName.orEmpty(), info.duration, channelId,
            info.uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() ?: 0L)
        return DownloadInfo(audio.content, audio.itagItem?.contentLength ?: -1L, original?.content, item)
    }

    /** Title and channel of a single video (for links shared from outside). */
    fun videoItem(videoId: String): QueueItem {
        val info = YoutubeCalls.labelled(YoutubeLabel(GateRequest(GatePriority.Aux), streamsOnly = true)) {
            org.schabi.newpipe.extractor.stream.StreamInfo.getInfo(yt, "https://www.youtube.com/watch?v=$videoId")
        }
        val channelId = info.uploaderUrl?.substringAfter("/channel/", "")?.takeIf { it.startsWith("UC") }.orEmpty()
        return QueueItem(videoId, info.name, info.uploaderName.orEmpty(), info.duration, channelId,
            info.uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() ?: 0L)
    }

    /** Whether a playlist contains a video (reads at most [maxPages] pages of 100). */
    fun playlistContains(url: String, videoId: String, maxPages: Int = 5): Boolean {
        val info = YoutubeCalls.oldCatalogue { PlaylistInfo.getInfo(yt, url) }
        if (info.relatedItems.any { videoIdFromUrl(it.url) == videoId }) return true
        var next = info.nextPage
        var pages = 1
        while (next != null && Page.isValid(next) && pages < maxPages) {
            val more = YoutubeCalls.oldCatalogue { PlaylistInfo.getMoreItems(yt, url, next) }
            if (more.items.any { videoIdFromUrl(it.url) == videoId }) return true
            next = more.nextPage
            pages++
        }
        return false
    }

    private fun StreamInfoItem.toQueueItem(fallbackChannel: String): QueueItem? {
        val id = videoIdFromUrl(url) ?: return null
        val channelId = uploaderUrl?.substringAfter("/channel/", "")?.takeIf { it.startsWith("UC") }.orEmpty()
        val published = uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() ?: 0L
        return QueueItem(id, name, uploaderName?.takeIf { it.isNotBlank() } ?: fallbackChannel,
            duration.coerceAtLeast(0), channelId, published)
    }

    /** Videos found by YouTube search, only from whitelisted channels (their own lessons). */
    fun searchVideos(query: String, allowed: Set<String>): List<QueueItem> {
        val handler = yt.searchQHFactory.fromQuery(query,
            listOf(org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory.VIDEOS), "")
        val info = YoutubeCalls.oldCatalogue { org.schabi.newpipe.extractor.search.SearchInfo.getInfo(yt, handler) }
        return info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toQueueItem("") }
            .filter { it.channelId in allowed }
    }

    /**
     * Playlists explaining a book (e.g. "شرح الأصول الثلاثة"), only from whitelisted channels.
     * [allowed]: channel ids of the whitelist.
     */
    fun searchPlaylists(query: String, allowed: Set<String>): List<Pair<PlaylistRef, String>> {
        val handler = yt.searchQHFactory.fromQuery(query,
            listOf(org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory.PLAYLISTS), "")
        val info = YoutubeCalls.oldCatalogue { org.schabi.newpipe.extractor.search.SearchInfo.getInfo(yt, handler) }
        return info.relatedItems.filterIsInstance<PlaylistInfoItem>().mapNotNull { p ->
            val channelId = p.uploaderUrl?.substringAfter("/channel/", "")?.takeIf { it.startsWith("UC") }
            if (channelId == null || channelId !in allowed) null
            else PlaylistRef(p.url, p.name, bestImage(p.thumbnails), p.streamCount) to p.uploaderName.orEmpty()
        }
    }

    private fun bestImage(images: List<Image>?): String? =
        images?.maxByOrNull { it.height }?.url ?: images?.firstOrNull()?.url
}

/**
 * Some playlists are upside down (episode 40 first). Episode numbers in the titles tell it:
 * then the list is turned over, so it always starts at episode 1, at the top.
 */
object EpisodeOrder {
    private val marker = Regex("(?:الحلقة|حلقة|الدرس|درس|المجلس|مجلس|الجزء|جزء|المحاضرة|محاضرة|episode|part|lesson|#)\\s*\\(?\\s*([0-9٠-٩]{1,4})", RegexOption.IGNORE_CASE)
    private val any = Regex("([0-9٠-٩]{1,4})")

    private fun number(title: String): Int? {
        val m = marker.find(title) ?: any.find(title) ?: return null
        val d = m.groupValues[1].map { c -> if (c in '٠'..'٩') '0' + (c - '٠') else c }.joinToString("")
        return d.toIntOrNull()
    }

    fun isReversed(items: List<QueueItem>): Boolean {
        val nums = items.mapNotNull { number(it.title) }
        if (nums.size < 3) return false
        var down = 0; var up = 0
        nums.zipWithNext().forEach { (a, b) -> if (b < a) down++ else if (b > a) up++ }
        return down > up * 2
    }

    fun fix(items: List<QueueItem>): List<QueueItem> = if (isReversed(items)) items.reversed() else items.toList()
}
