package com.durus.app.data

import android.util.Xml
import com.durus.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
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
import org.xmlpull.v1.XmlPullParser
import java.time.OffsetDateTime
import java.util.concurrent.ConcurrentHashMap

/** Getting channel feeds, channel pages and playlists from YouTube. */
object Feed {
    private val yt get() = ServiceList.YouTube
    private val CHANNEL_ID = Regex("""/channel/(UC[A-Za-z0-9_-]{22})""")

    /** Fills in the YouTube channel id (and avatar) for a whitelist entry. Cached forever. */
    suspend fun resolve(channel: Channel): Channel = withContext(Dispatchers.IO) {
        Store.resolvedChannel(channel.url)?.let {
            return@withContext channel.copy(id = it.id, name = channel.name.ifBlank { it.name }, avatar = it.avatar)
        }
        // Id already known (whitelist or URL): no network needed. The avatar comes later.
        val knownId = channel.id ?: CHANNEL_ID.find(channel.url)?.groupValues?.get(1)
        if (knownId != null) return@withContext channel.copy(id = knownId)
        val info = ChannelInfo.getInfo(yt, channel.url)
        val id = CHANNEL_ID.find(channel.url)?.groupValues?.get(1) ?: info.id
        val resolved = Store.ResolvedChannel(id, info.name, bestImage(info.avatars))
        Store.saveResolvedChannel(channel.url, resolved)
        channel.copy(id = id, name = channel.name.ifBlank { info.name }, avatar = resolved.avatar)
    }

    /**
     * Checks every channel for new videos using YouTube's public RSS feeds (fast, light).
     * Returns the resolved channels and the number of new videos found.
     */
    private const val WEEK_MS = 7L * 24 * 3600 * 1000

    suspend fun refresh(
        channels: List<Channel>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Pair<List<Channel>, Int> = coroutineScope {
        val now = System.currentTimeMillis()
        val resolved = channels.map { resolve(it) }
        // Active channels every time; inactive ones only once a week (they rarely publish).
        val due = resolved.filter { ch ->
            val last = Store.getString("rss:${ch.id}")?.toLongOrNull() ?: 0L
            ch.active || now - last > WEEK_MS
        }
        val limit = Semaphore(8)
        val done = java.util.concurrent.atomic.AtomicInteger(0)
        val added = due.map { ch ->
            async(Dispatchers.IO) {
                limit.withPermit {
                    val n = try {
                        val xml = Http.get("https://www.youtube.com/feeds/videos.xml?channel_id=${ch.id}")
                        val count = Store.upsertVideos(parseRss(xml, ch.id!!, ch.name))
                        Store.putString("rss:${ch.id}", now.toString())
                        count
                    } catch (e: Exception) {
                        0
                    }
                    onProgress(done.incrementAndGet(), due.size)
                    n
                }
            }
        }.awaitAll()
        resolved to added.sum()
    }

    /** Saves a channel's avatar the first time its page is opened. */
    private fun rememberAvatar(channel: Channel, info: ChannelInfo) {
        val id = channel.id ?: info.id
        Store.saveResolvedChannel(channel.url, Store.ResolvedChannel(id, info.name, bestImage(info.avatars)))
    }

    fun parseRss(xml: String, channelId: String, channelName: String): List<Video> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xml.reader())
        val out = ArrayList<Video>()
        var inEntry = false
        var id: String? = null
        var title: String? = null
        var published = 0L
        var tag: String? = null
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name
                    if (tag == "entry") {
                        inEntry = true; id = null; title = null; published = 0L
                    }
                }
                XmlPullParser.TEXT -> if (inEntry) {
                    val text = parser.text.trim()
                    if (text.isNotEmpty()) when (tag) {
                        "yt:videoId" -> id = text
                        "title" -> if (title == null) title = text
                        "published" -> published = runCatching {
                            OffsetDateTime.parse(text).toInstant().toEpochMilli()
                        }.getOrDefault(0L)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry") {
                        inEntry = false
                        val vid = id
                        if (vid != null) out += Video(vid, title ?: "", channelId, channelName, published)
                    }
                    tag = null
                }
            }
        }
        return out
    }

    // ---- channel page (all videos, playlists) via NewPipe ----
    private val tabCache = ConcurrentHashMap<String, Map<String, ListLinkHandler>>()

    private fun tab(channel: Channel, filter: String): ListLinkHandler? {
        val tabs = tabCache.getOrPut(channel.url) {
            val info = ChannelInfo.getInfo(yt, channel.url)
            rememberAvatar(channel, info)
            info.tabs.associateBy { it.contentFilters.firstOrNull().orEmpty() }
        }
        return tabs[filter]
    }

    data class PageResult<T>(val items: List<T>, val next: Page?)

    suspend fun channelVideos(channel: Channel, page: Page?): PageResult<QueueItem> =
        withContext(Dispatchers.IO) {
            val handler = tab(channel, ChannelTabs.VIDEOS) ?: return@withContext PageResult(emptyList(), null)
            val (items, next) = loadTab(handler, page)
            PageResult(items.filterIsInstance<StreamInfoItem>().mapNotNull { it.toQueueItem(channel.name) }, next)
        }

    suspend fun channelPlaylists(channel: Channel, page: Page?): PageResult<PlaylistRef> =
        withContext(Dispatchers.IO) {
            val handler = tab(channel, ChannelTabs.PLAYLISTS) ?: return@withContext PageResult(emptyList(), null)
            val (items, next) = loadTab(handler, page)
            PageResult(items.filterIsInstance<PlaylistInfoItem>().map {
                PlaylistRef(it.url, it.name, bestImage(it.thumbnails), it.streamCount)
            }, next)
        }

    private fun loadTab(handler: ListLinkHandler, page: Page?): Pair<List<InfoItem>, Page?> =
        if (page == null) {
            val info = ChannelTabInfo.getInfo(yt, handler)
            info.relatedItems to info.nextPage
        } else {
            val more = ChannelTabInfo.getMoreItems(yt, handler, page)
            more.items to more.nextPage
        }

    // ---- playlists ----
    data class PlaylistData(val name: String, val items: List<QueueItem>)

    /** Loads a whole playlist (up to [max] videos) so "next episode" always works. */
    suspend fun playlist(url: String, max: Int = 1000, onProgress: (PlaylistData) -> Unit = {}): PlaylistData =
        withContext(Dispatchers.IO) {
            val info = PlaylistInfo.getInfo(yt, url)
            val items = info.relatedItems.mapNotNull { it.toQueueItem(info.uploaderName.orEmpty()) }.toMutableList()
            onProgress(PlaylistData(info.name, items.toList()))
            var next = info.nextPage
            while (next != null && Page.isValid(next) && items.size < max) {
                val more = PlaylistInfo.getMoreItems(yt, url, next)
                items += more.items.mapNotNull { it.toQueueItem(info.uploaderName.orEmpty()) }
                onProgress(PlaylistData(info.name, items.toList()))
                next = more.nextPage
            }
            PlaylistData(info.name, items)
        }

    private fun StreamInfoItem.toQueueItem(fallbackChannel: String): QueueItem? {
        val id = videoIdFromUrl(url) ?: return null
        return QueueItem(id, name, uploaderName?.takeIf { it.isNotBlank() } ?: fallbackChannel,
            duration.coerceAtLeast(0))
    }

    fun bestImage(images: List<Image>?): String? =
        images?.maxByOrNull { it.height }?.url ?: images?.firstOrNull()?.url
}
