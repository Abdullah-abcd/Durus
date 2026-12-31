package com.durus.app.data.repo

import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Topic
import com.durus.app.data.model.Video
import com.durus.app.data.search.TextNorm

/**
 * Orders clips for the user: channels he subscribed to, channels and subjects he watches
 * (e.g. a lot of business lessons -> business clips first), and new clips. A little shuffle keeps it fresh.
 */
/** Clips the user scrolled past (kept on the phone, last 600). */
object SeenClips {
    private const val KEY = "clips_seen"
    fun get(): Set<String> = com.durus.app.core.AppGraph.kv.get(KEY)?.split(',')?.filter { it.isNotEmpty() }?.toSet().orEmpty()
    fun add(id: String) = com.durus.app.core.AppGraph.kv.update(KEY) { with(it, id) }

    fun with(list: String?, id: String): String =
        (list?.split(',')?.filter { it.isNotEmpty() && it != id }.orEmpty() + id).takeLast(600).joinToString(",")
}

class ClipsRanker(
    watched: List<QueueItem>,
    private val subscribedIds: Set<String>,
    /** Clips already shown and passed without watching: they did not tempt, show others first. */
    private val seen: Set<String> = emptySet(),
) {
    private val channelWeight: Map<String, Double>
    private val topicWeight: Map<Topic, Double>

    init {
        val total = watched.size.coerceAtLeast(1).toDouble()
        channelWeight = watched.groupingBy { it.channelId }.eachCount().mapValues { it.value / total }
        topicWeight = Topic.entries.associateWith { t -> watched.count { matches(t, it.title) } / total }
    }

    private fun matches(topic: Topic, title: String): Boolean {
        val text = TextNorm.normalize(title)
        return topic.keywords.any { text.contains(TextNorm.normalize(it)) }
    }

    fun rank(clips: List<Video>, seed: Long = System.currentTimeMillis()): List<Video> {
        val now = System.currentTimeMillis()
        val random = java.util.Random(seed)
        return clips.map { v ->
            val days = ((now - v.publishedAt) / 86_400_000.0).coerceAtLeast(0.0)
            val fresh = 1.0 / (1.0 + days / 7.0)
            val subscribed = if (v.channelId in subscribedIds) 1.0 else 0.0
            val channel = channelWeight[v.channelId] ?: 0.0
            val topic = Topic.entries.filter { matches(it, v.title) }.sumOf { topicWeight[it] ?: 0.0 }
            val skipped = if (v.id in seen) 4.0 else 0.0
            v to (1.5 * fresh + 2.0 * subscribed + 3.0 * channel + 3.0 * topic + 0.6 * random.nextDouble() - skipped)
        }.sortedByDescending { it.second }.map { it.first }
    }
}
