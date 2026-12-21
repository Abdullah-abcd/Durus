package com.durus.app.data.hub

import com.durus.app.core.AppGraph
import com.durus.app.data.model.Topic
import com.durus.app.data.model.Video

/**
 * What the user likes, from what he watched: his channels and his subjects. Every list (universes,
 * the season row, suggestions) puts these first. Refreshed every 10 minutes.
 */
object Taste {
    @Volatile private var at = 0L
    @Volatile private var channels: Map<String, Int> = emptyMap()
    @Volatile private var topics: Map<Topic, Int> = emptyMap()

    fun invalidate() { at = 0L }

    private fun refresh() {
        if (System.currentTimeMillis() - at < 10 * 60_000L) return
        at = System.currentTimeMillis()
        val recent = runCatching { Signals.watched(150) }.getOrDefault(emptyList())
        channels = recent.filter { it.channelId.isNotEmpty() }.groupingBy { it.channelId }.eachCount()
        topics = Topic.entries.associateWith { t -> recent.count { r -> t.keywords.any { it in r.title } } }.filterValues { it > 0 }
    }

    /** Same videos, the user's channels first (stable: otherwise the order is kept). */
    /**
     * Watched channels first; the scholars the user chose come before all; with nothing known yet, the
     * great scholars a little first.
     */
    fun preferred(videos: List<Video>): List<Video> {
        refresh()
        val chosen = ScholarRank.chosen().toSet()
        val byId = AppGraph.catalog.channels.value.associateBy { it.id }
        return videos.sortedByDescending { v ->
            val scholar = byId[v.channelId]?.dedicatedTo
            (channels[v.channelId] ?: 0) + (if (scholar != null && scholar in chosen) 1_000 else 0) +
                (scholar?.let { ((216 - AppGraph.scholars.rank(it)).coerceAtLeast(0)) / 40 } ?: 0)
        }
    }

    /** The section of a universe closest to the user's subjects (e.g. "rulings of fasting" for a fiqh lover). */
    fun bestSection(hub: Hub): Section {
        refresh()
        if (topics.isEmpty()) return hub.sections.first()
        return hub.sections.maxByOrNull { s ->
            topics.entries.sumOf { (t, n) -> if (t.keywords.any { k -> k in s.query || s.keywords.any { k in it } }) n else 0 }
        } ?: hub.sections.first()
    }
}
