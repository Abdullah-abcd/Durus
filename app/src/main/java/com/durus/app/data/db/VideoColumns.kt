package com.durus.app.data.db

import com.durus.app.data.model.Video

/** What a new answer about a video we already know may change: only what it really knows. */
object VideoColumns {
    fun toUpdate(v: Video): Map<String, Any> = buildMap {
        if (v.title.isNotBlank()) put("title", v.title)
        if (v.channelId.isNotEmpty()) put("channel_id", v.channelId)
        if (v.channelName.isNotBlank()) put("channel_name", v.channelName)
        if (v.publishedAt > 0) put("published", v.publishedAt)
        if (v.durationSec > 0) put("duration", v.durationSec)
        if (v.isShort) put("short", 1)
    }
}
