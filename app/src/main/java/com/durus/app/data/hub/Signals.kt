package com.durus.app.data.hub

import com.durus.app.core.AppGraph
import com.durus.app.data.model.QueueItem
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * What tells us the user liked something: lessons watched (twice the weight when watched to 80 %),
 * clips watched to 80 %, likes and shares. The user can pause this ("stay as it is now") or erase the
 * last hour / day / week / month / everything, like Google's history.
 */
object Signals {
    private const val LOG = "signals"
    private const val PAUSED = "taste_paused"
    private const val RESETS = "taste_resets"

    fun pausedAt(): Long? = AppGraph.kv.get(PAUSED)?.toLongOrNull()
    fun setPaused(on: Boolean) {
        if (on) AppGraph.kv.put(PAUSED, System.currentTimeMillis().toString()) else AppGraph.kv.put(PAUSED, "")
        Taste.invalidate()
    }

    /** Forgets what happened in the last [ms] (Long.MAX_VALUE: everything). */
    fun reset(ms: Long) {
        val now = System.currentTimeMillis()
        val from = if (ms == Long.MAX_VALUE) 0L else now - ms
        AppGraph.kv.update(RESETS) { old -> list(old).put(JSONObject().put("from", from).put("to", now)).toString() }
        Taste.invalidate()
    }

    private fun list(json: String?): JSONArray = runCatching { JSONArray(json ?: "[]") }.getOrDefault(JSONArray())

    private fun resets(): List<LongRange> = runCatching {
        val a = JSONArray(AppGraph.kv.get(RESETS) ?: "[]")
        (0 until a.length()).map { a.getJSONObject(it).let { o -> o.getLong("from")..o.getLong("to") } }
    }.getOrDefault(emptyList())

    /** A share, or a clip watched to 80 %. */
    fun record(kind: String, item: QueueItem) {
        val at = System.currentTimeMillis()
        AppGraph.library.signal(if (kind == "share") "shared" else "watched", item, at)
        AppGraph.io.launch {
            AppGraph.kv.update(LOG) { old ->
                val a = list(old)
                a.put(JSONObject().put("k", kind).put("id", item.videoId).put("t", item.title).put("c", item.channelName)
                    .put("ci", item.channelId).put("at", at))
                val keep = JSONArray(); val start = (a.length() - 300).coerceAtLeast(0)
                for (i in start until a.length()) keep.put(a.get(i))
                keep.toString()
            }
            Taste.invalidate()
        }
    }

    /** Removed from the history: its traces go too. */
    fun forget(videoId: String) {
        AppGraph.kv.update(LOG) { old ->
            val a = list(old)
            val keep = JSONArray()
            for (i in 0 until a.length()) a.getJSONObject(i).let { if (it.optString("id") != videoId) keep.put(it) }
            keep.toString()
        }
        Taste.invalidate()
    }

    /**
     * The lessons that shape the suggestions, a lesson appearing several times when it counts more.
     * Nothing from a paused or erased time.
     */
    fun watched(limit: Int = 150): List<QueueItem> {
        val paused = pausedAt()
        val erased = resets()
        fun ok(t: Long) = (paused == null || t <= paused) && erased.none { t in it }
        val progress = AppGraph.library.progress.value
        val out = ArrayList<QueueItem>()
        AppGraph.library.recentContexts(limit).forEach { ctx ->
            val cur = ctx.current ?: return@forEach
            if (ctx.key == com.durus.app.data.repo.LibraryRepository.SHORTS || !ok(ctx.updatedAt)) return@forEach
            out += cur
            if ((progress[cur.videoId] ?: 0f) >= 0.8f) out += cur
        }
        runCatching {
            val a = JSONArray(AppGraph.kv.get(LOG) ?: "[]")
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                if (!ok(o.getLong("at"))) continue
                val q = QueueItem(o.getString("id"), o.optString("t"), o.optString("c"), 0, o.optString("ci"))
                out += q
                if (o.optString("k") == "share") out += q
            }
        }
        // Liked lessons count twice (no date: a like is a clear choice that stays until removed).
        if (erased.none { it.first == 0L }) AppGraph.library.favorites.value
            .filter { it.kind == com.durus.app.data.model.Favorite.Kind.VIDEO }
            .forEach { f -> val q = QueueItem(f.ref, f.title, f.subtitle); out += q; out += q }
        return out
    }
}
