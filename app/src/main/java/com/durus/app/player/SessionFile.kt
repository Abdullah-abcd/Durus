package com.durus.app.player

import com.durus.app.core.orReport
import com.durus.app.data.model.QueueContext
import com.durus.core.util.outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

/** The list being played, kept for when Android closes the app (§3.2). The place itself is only in the progress. */
class SessionFile(private val file: File, io: CoroutineScope) {
    data class Kept(val list: QueueContext, val lastPlayId: Long)

    private val last = Channel<Kept>(Channel.CONFLATED)

    init { io.launch { for (kept in last) outcome("session") { write(kept) }.orReport() } }

    fun save(list: QueueContext, lastPlayId: Long) { last.trySend(Kept(list, lastPlayId)) }

    private fun write(kept: Kept) {
        val json = JSONObject().put("key", kept.list.key).put("title", kept.list.title).put("index", kept.list.index)
            .put("items", kept.list.itemsJson()).put("play", kept.lastPlayId)
        val new = File(file.path + ".new")
        new.writeText(json.toString())
        if (!new.renameTo(file)) error("rename ${file.name}")
    }

    /** Reads the disk. */
    fun load(): Kept? {
        if (!file.exists()) return null
        return outcome("session") {
            val json = JSONObject(file.readText())
            val list = QueueContext(json.getString("key"), json.getString("title"), QueueContext.parseItems(json.getString("items")), json.getInt("index"))
            Kept(list, json.getLong("play")).takeIf { list.current != null }
        }.orReport()
    }
}
