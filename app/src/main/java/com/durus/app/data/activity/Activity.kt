package com.durus.app.data.activity

import com.durus.app.core.AppGraph
import com.durus.app.data.legacy.LegacyImporter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Seconds of lessons watched per day, kept on the phone (kv "act:yyyy-MM-dd"). Feeds the calm activity
 * map of "My list" (like Anki's): no reminders, no notifications, only the pleasure of seeing it fill.
 */
object Activity {
    private val day = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
    private var pending = 0

    // SimpleDateFormat mixes up its dates when two threads use it at once.
    fun key(date: Date) = "act:" + synchronized(day) { day.format(date) }

    /** Called every 5 seconds of playback; written every 30 seconds. */
    fun addFive() {
        pending += 5
        if (pending < 30) return
        val add = pending
        pending = 0
        AppGraph.io.launch {
            if (AppGraph.kv.get("act_first") == null) AppGraph.kv.put("act_first", System.currentTimeMillis().toString())
            val key = key(Date())
            AppGraph.kv.update(key) { ((it?.toIntOrNull() ?: 0) + add).toString() }
            // `user.db` counts this time by itself, lesson by lesson: the importer must not add it again.
            if (AppGraph.library.usesUserDb) AppGraph.kv.update(LegacyImporter.COUNTED + key.removePrefix("act:")) { ((it?.toIntOrNull() ?: 0) + add).toString() }
        }
    }

    /** First day with learning (start of the map), or today. */
    fun firstDay(): Long = AppGraph.kv.get("act_first")?.toLongOrNull() ?: System.currentTimeMillis()

    /** Seconds watched on a given day. */
    fun on(date: Date): Int = AppGraph.kv.get(key(date))?.toIntOrNull() ?: 0

    /** Seconds watched on each of the last [days] days (oldest first). */
    fun lastDays(days: Int): List<Int> {
        val now = System.currentTimeMillis()
        return (days - 1 downTo 0).map { d ->
            AppGraph.kv.get(key(Date(now - d * 86_400_000L)))?.toIntOrNull() ?: 0
        }
    }
}
