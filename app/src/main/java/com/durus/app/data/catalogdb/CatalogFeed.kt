package com.durus.app.data.catalogdb

import com.durus.app.data.db.KvDao
import com.durus.app.data.db.VideoDao
import com.durus.app.data.model.Channel
import com.durus.app.data.model.Video
import com.durus.core.catalog.CatalogJson
import com.durus.core.catalog.Manifest
import com.durus.core.util.Clock
import java.time.Instant
import kotlinx.coroutines.flow.first

/**
 * Today's screens read their channels and videos in the old database: this pours the published catalogue into it, until those
 * screens leave. Not on the main thread.
 */
class CatalogFeed(private val db: CatalogDb, private val videos: VideoDao, private val kv: KvDao, private val clock: Clock) {
    /** When the catalogue of this phone was made; null: there is none. */
    fun madeAt(): Long? = db.catalog().meta(CatalogStore.MANIFEST)?.let {
        Instant.parse(CatalogJson.format.decodeFromString(Manifest.serializer(), it).generatedAt).toEpochMilli()
    }

    /** The server has been silent for too long (§5.5): the phone looks by itself at the channels that are followed. */
    fun isOld(): Boolean = madeAt()?.let { clock.now() - it > OLD_MS } ?: false

    /** The channels of the catalogue. What [known], the list of the app, says of them is kept: names of the rows, addresses. */
    suspend fun channels(known: List<Channel>): List<Channel> {
        val published = db.catalog().channels().first()
        val names = db.catalog().scholars().first().associate { it.id to (it.nameFr ?: it.nameEn ?: it.nameAr.orEmpty()) }
        val byId = known.filter { it.id != null }.associateBy { it.id }
        val order = known.mapNotNull { it.id }.withIndex().associate { it.value to it.index }
        return published.map { p ->
            byId[p.id]?.let { it.copy(avatar = it.avatar ?: p.avatar) } ?: Channel(
                url = "https://www.youtube.com/channel/${p.id}", name = p.name, official = p.official == true,
                scholars = db.catalog().scholarsOf(p.id).mapNotNull { names[it] }.filter { it.isNotEmpty() }, createdAt = null,
                subtitleLanguages = strings(p.langs), id = p.id, avatar = p.avatar, dedicatedTo = p.scholarId?.let { names[it] }?.ifEmpty { null },
                category = p.category, videoCount = (p.n ?: 0).toLong(),
            )
        }.sortedBy { order[it.id] ?: Int.MAX_VALUE }
    }

    /** Puts the new videos in the old table. Returns how many were not there: 0 the first time, when everything is new. */
    suspend fun pour(): Int {
        val names = db.catalog().channels().first().associateBy { it.id }
        val first = kv.get(MARK + VERSION) == null
        var added = 0
        fun put(rows: List<VideoRow>) = rows.filter { it.durationS == null || it.durationS > SHORT_S }
            .map { Video(it.id, it.title, it.channelId, names[it.channelId]?.name.orEmpty(), (it.publishedAt ?: 0) * 1000, (it.durationS ?: 0).toLong()) }
            // Small steps: the old database is also the one where the screens write.
            .chunked(200).forEach { added += videos.upsert(it) }
        val version = db.catalog().meta(CatalogStore.VERSION).orEmpty()
        if (kv.get(MARK + VERSION) != version) put(db.catalog().latest(LATEST).first())
        for (channel in names.values) {
            val hash = channel.loadedHash ?: continue
            if (kv.get(MARK + channel.id) == hash) continue
            put(db.catalog().latestOf(listOf(channel.id), PER_CHANNEL))
            kv.put(MARK + channel.id, hash)
        }
        kv.put(MARK + VERSION, version)
        return if (first) 0 else added
    }

    companion object {
        const val OLD_MS = 3 * 86_400_000L
        /** In `kv`: "cat:<channel>" → the file already poured. */
        const val MARK = "cat:"
        private const val VERSION = "version"
        private const val LATEST = 2_000
        private const val PER_CHANNEL = 60
        /** The catalogue does not say which videos are vertical clips: the shortest ones do not go among the lessons. */
        private const val SHORT_S = 60
    }
}
