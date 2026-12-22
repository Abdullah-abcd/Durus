package com.durus.app.data.hub

import com.durus.app.core.AppGraph
import com.durus.app.data.model.Video
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Lessons streamed live now by the user's scholars and the great scholars (about 30 channels, checked
 * at most every 10 minutes). Round-the-clock streams (Haram cameras, Quran radios) are left out:
 * a live here is a lesson happening now.
 */
object Lives {
    @Volatile private var cache: Pair<Long, List<Video>>? = null
    private val nonStop = listOf("24/7", "24 ساعة", "٢٤", "مباشر الحرم", "قناة القرآن", "radio", "راديو", "إذاعة")

    suspend fun now(): List<Video> {
        cache?.let { (at, list) -> if (System.currentTimeMillis() - at < 10 * 60_000L) return list }
        val rows = AppGraph.catalog.rows.value.filter { !it.haram }
        val channels = ScholarRank.sort(rows) { AppGraph.catalog.mainChannel(it).name }.take(30)
            .map { AppGraph.catalog.mainChannel(it) }
        val found = coroutineScope {
            channels.chunked(6).flatMap { chunk ->
                chunk.map { ch -> async { runCatching { AppGraph.newPipe.liveNow(ch) }.getOrDefault(emptyList()) } }.awaitAll().flatten()
            }
        }.filter { v -> nonStop.none { v.title.contains(it, ignoreCase = true) } }.distinctBy { it.id }
        cache = System.currentTimeMillis() to found
        return found
    }
}
