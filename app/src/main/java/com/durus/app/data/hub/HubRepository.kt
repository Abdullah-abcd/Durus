package com.durus.app.data.hub

import com.durus.app.core.AppGraph
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import org.json.JSONArray
import org.json.JSONObject

/**
 * Videos of a hub row: YouTube search limited to the whitelist (the most relevant), completed with the
 * saved titles that match. Search results are kept 3 days on the phone.
 */
object HubRepository {
    fun videos(section: Section, limit: Int = 30): List<Video> {
        val allowed = AppGraph.catalog.channels.value.mapNotNull { it.id }.toSet()
        val remote = cachedSearch(section.query, allowed)
        val local = AppGraph.catalog.topicVideos(section.keywords)
        return (remote + local).distinctBy { it.id }.take(limit)
    }

    private fun cachedSearch(query: String, allowed: Set<String>): List<Video> {
        val kv = AppGraph.kv
        val key = "hub:$query"
        kv.get(key)?.let { cached ->
            runCatching {
                val o = JSONObject(cached)
                if (System.currentTimeMillis() - o.getLong("at") < 3 * 86_400_000L) return parse(o.getJSONArray("items"))
            }
        }
        val found = runCatching { AppGraph.newPipe.searchVideos(query, allowed) }.getOrNull() ?: return emptyList()
        val arr = JSONArray()
        found.forEach { q ->
            arr.put(JSONObject().put("id", q.videoId).put("t", q.title).put("c", q.channelName).put("ci", q.channelId)
                .put("p", q.publishedAt).put("d", q.durationSec))
        }
        kv.put(key, JSONObject().put("at", System.currentTimeMillis()).put("items", arr).toString())
        return found.map { it.toVideo() }
    }

    private fun parse(arr: JSONArray) = (0 until arr.length()).map { arr.getJSONObject(it) }.map {
        Video(it.getString("id"), it.getString("t"), it.optString("ci"), it.optString("c"), it.optLong("p"), it.optLong("d"))
    }

    private fun QueueItem.toVideo() = Video(videoId, title, channelId, channelName, publishedAt, durationSec)
}
