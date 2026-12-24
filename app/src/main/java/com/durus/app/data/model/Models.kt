package com.durus.app.data.model

import org.json.JSONArray
import org.json.JSONObject

/** A channel from the whitelist, plus what we resolved from YouTube. */
data class Channel(
    val url: String,
    val name: String,
    val official: Boolean,
    val scholars: List<String>,
    val createdAt: String?,
    val subtitleLanguages: List<String>,
    val id: String? = null,
    val avatar: String? = null,
    /** The scholar this channel is dedicated to (null = several scholars). */
    val dedicatedTo: String? = null,
    /** e.g. "Imam des Haram" for Quran reciters of the two Holy Mosques. */
    val category: String? = null,
    /** Still publishing: checked at every refresh. Inactive ones are checked once a week. */
    val active: Boolean = true,
    val videoCount: Long = 0,
) {
    /** Home row this channel belongs to. */
    val scholarGroup: String? get() = dedicatedTo ?: scholars.singleOrNull()
    val isHaramImam: Boolean get() = category == "Imam des Haram"
}

data class Video(
    val id: String,
    val title: String,
    val channelId: String,
    val channelName: String,
    val publishedAt: Long,
    val durationSec: Long = 0,
    /** Vertical short video (published as a YouTube "short"). */
    val isShort: Boolean = false,
) {
    val thumbnail: String get() = thumbnailFor(id)

    fun toQueueItem() = QueueItem(id, title, channelName, durationSec, channelId, publishedAt)
}

data class PlaylistRef(
    val url: String,
    val name: String,
    val thumbnail: String?,
    val count: Long,
)

/** One video inside a play queue. */
data class QueueItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val durationSec: Long = 0,
    val channelId: String = "",
    val publishedAt: Long = 0,
) {
    val thumbnail: String get() = thumbnailFor(videoId)

    fun toJson() = JSONObject()
        .put("v", videoId).put("t", title).put("c", channelName).put("d", durationSec)
        .put("ci", channelId).put("p", publishedAt)

    companion object {
        fun fromJson(o: JSONObject) = QueueItem(
            o.getString("v"), o.optString("t"), o.optString("c"), o.optLong("d"),
            o.optString("ci"), o.optLong("p"),
        )
    }
}

/**
 * Where the user is watching from: a playlist, a channel list or a single video.
 * Saved so "Continue watching" reopens the same list at the same episode and second.
 */
data class QueueContext(
    val key: String,
    val title: String,
    val items: List<QueueItem>,
    val index: Int = 0,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val finished: Boolean = false,
) {
    val current: QueueItem? get() = items.getOrNull(index)

    fun itemsJson(): String = JSONArray().apply { items.forEach { put(it.toJson()) } }.toString()

    companion object {
        fun parseItems(json: String): List<QueueItem> {
            val arr = JSONArray(json)
            return (0 until arr.length()).map { QueueItem.fromJson(arr.getJSONObject(it)) }
        }

        fun single(video: QueueItem) = QueueContext("v:${video.videoId}", video.title, listOf(video))
    }
}

/** [videoId]: also the name of an extract of a compilation. */
fun thumbnailFor(videoId: String) = "https://i.ytimg.com/vi/${com.durus.core.catalog.ExtractId.videoOf(videoId)}/hqdefault.jpg"

private val VIDEO_ID = Regex("""(?:v=|youtu\.be/|/shorts/|/live/|/embed/)([A-Za-z0-9_-]{11})""")

fun videoIdFromUrl(url: String): String? = VIDEO_ID.find(url)?.groupValues?.get(1)

/** Something the user pinned to the home screen: a video, a playlist or a channel. */
data class Favorite(
    val key: String,
    val kind: Kind,
    val title: String,
    val subtitle: String,
    val thumbnail: String?,
    /** For VIDEO: the video id. For PLAYLIST and CHANNEL: the URL. */
    val ref: String,
    val count: Long = 0,
    val addedAt: Long = System.currentTimeMillis(),
) {
    /** VIDEO = liked, CHANNEL = subscription, WATCH_LATER = to watch later. */
    enum class Kind { VIDEO, PLAYLIST, CHANNEL, WATCH_LATER }

    companion object {
        fun video(item: QueueItem) = Favorite(
            "v:${item.videoId}", Kind.VIDEO, item.title, item.channelName, item.thumbnail, item.videoId
        )

        fun watchLater(item: QueueItem) = Favorite(
            "wl:${item.videoId}", Kind.WATCH_LATER, item.title, item.channelName, item.thumbnail, item.videoId
        )

        fun playlist(p: PlaylistRef, channelName: String) = Favorite(
            "pl:${p.url}", Kind.PLAYLIST, p.name, channelName, p.thumbnail, p.url, p.count
        )

        fun channel(c: Channel) = Favorite(
            "ch:${c.url}", Kind.CHANNEL, c.name, c.dedicatedTo ?: "", c.avatar, c.url
        )
    }
}

/** A part of a video to skip automatically (sponsor, intro...). Times in ms. */
data class Segment(val startMs: Long, val endMs: Long, val category: String)
