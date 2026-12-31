package com.durus.app.data.legacy

import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.transaction
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.core.text.TextNorm

/**
 * Old versions followed some channels by an address "youtube.com/@name": this finds their real id, without the network. By the
 * address when the app knows it; else by the name, when exactly one channel of the list has exactly this one. A channel that is
 * not found stays as it is.
 */
class ChannelNames(private val db: UserDb, private val channelIdOf: (url: String) -> String?) {
    class Known(val id: String, val name: String, val url: String)

    /** Returns how many were found. Not on the main thread. */
    fun resolve(list: List<Known>): Int {
        val lost = db.user().savedNow().filter { it.kind == "channel" && !LegacyImporter.isChannelId(it.ref) }
        if (lost.isEmpty()) return 0
        val byId = list.associateBy { it.id }
        val byName = list.groupBy { TextNorm.normalize(it.name) }
        var found = 0
        for (row in lost) {
            val url = row.url ?: row.ref
            val id = channelIdOf(url)?.takeIf(LegacyImporter::isChannelId)
                ?: row.title?.let(TextNorm::normalize)?.takeIf { it.isNotBlank() }?.let { byName[it]?.singleOrNull()?.id }
                ?: continue
            db.transaction {
                // Under the address that today's screens know, so that they show it as followed.
                db.user().renameSaved(row, row.copy(key = SavedRow.keyOf("channel", id), ref = id, url = byId[id]?.url ?: row.url))
                db.user().list("ch:$url")?.takeIf { it.sourceRef != id }?.let { db.user().putList(it.copy(sourceRef = id)) }
            }
            found++
        }
        return found
    }
}
