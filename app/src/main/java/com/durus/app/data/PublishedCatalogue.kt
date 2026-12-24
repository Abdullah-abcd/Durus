package com.durus.app.data

import com.durus.app.data.catalogdb.CatalogClient
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.CatalogFeed
import com.durus.app.data.catalogdb.CatalogStore
import com.durus.app.data.catalogdb.CatalogVisit
import com.durus.app.data.catalogdb.RoomCatalog
import com.durus.app.data.model.Channel
import com.durus.app.data.repo.CatalogRepository
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome

/** The published catalogue of this phone, open: [db]`.catalog()` to read it, [store] to search, [client] to bring more of it. */
class PublishedCatalogue(
    val db: CatalogDb,
    val store: CatalogStore,
    val client: CatalogClient,
    private val feed: CatalogFeed,
    private val clock: Clock,
    /** A network that is not paid by the megabyte. */
    private val freeNetwork: () -> Boolean,
    private val followedUrls: () -> Set<String>,
    private val channelIdOf: (url: String) -> String?,
    private val onError: (Failure) -> Unit,
) : CatalogRepository.Published {
    private val room = RoomCatalog(db)
    @Volatile private var visitedAt = 0L

    /** Null while nothing was received: everything then works as before there was a catalogue. */
    val source get() = room.takeIf { isHere() }

    /** Call it once, first: the database may be empty while its files are here. */
    suspend fun open() { store.reload().let { if (it is Outcome.Fail) onError(it.cause) } }

    override fun isHere() = db.catalog().meta(CatalogStore.VERSION) != null
    override fun isOld() = feed.isOld()
    override fun followed() = followedUrls()
    override suspend fun channels(known: List<Channel>) = feed.channels(known)
    override suspend fun pour() = feed.pour()

    override suspend fun update(now: Boolean) {
        if (now || clock.now() - visitedAt > REST_MS) visit()
    }

    /** All of it on Wi-Fi; on a paid network, what the screens need and the followed channels. */
    suspend fun visit(): CatalogVisit {
        val visit = client.visit(freeNetwork(), followed().mapNotNullTo(HashSet(), channelIdOf))
        if (visit !is CatalogVisit.Later) visitedAt = clock.now()
        // Never shown to the person: what was here goes on working. No network is not worth a report.
        if (visit is CatalogVisit.Refused) onError(Failure("catalog_refused", visit.problems.take(10).joinToString("\n")))
        if (visit is CatalogVisit.Later && visit.cause.error !is java.io.IOException) onError(visit.cause)
        return visit
    }

    private companion object { const val REST_MS = 6 * 3_600_000L }
}
