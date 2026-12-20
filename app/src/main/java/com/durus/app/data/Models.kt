package com.durus.app.data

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
) {
    val thumbnail: String get() = thumbnailFor(id)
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
) {
    val thumbnail: String get() = thumbnailFor(videoId)

    fun toJson() = JSONObject()
        .put("v", videoId).put("t", title).put("c", channelName).put("d", durationSec)

    companion object {
        fun fromJson(o: JSONObject) = QueueItem(
            o.getString("v"), o.optString("t"), o.optString("c"), o.optLong("d")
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

fun thumbnailFor(videoId: String) = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

private val VIDEO_ID = Regex("""(?:v=|youtu\.be/|/shorts/|/live/|/embed/)([A-Za-z0-9_-]{11})""")

fun videoIdFromUrl(url: String): String? = VIDEO_ID.find(url)?.groupValues?.get(1)
