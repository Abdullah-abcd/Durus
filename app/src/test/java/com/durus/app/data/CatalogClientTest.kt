package com.durus.app.data

import com.durus.app.data.catalogdb.CatalogClient
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.CatalogFeed
import com.durus.app.data.catalogdb.CatalogStore
import com.durus.app.data.catalogdb.CatalogVisit
import com.durus.app.data.db.ChannelDao
import com.durus.app.data.db.Database
import com.durus.app.data.db.KvDao
import com.durus.app.data.db.VideoDao
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import com.durus.app.data.repo.CatalogRepository
import com.durus.app.data.source.NewPipeSource
import com.durus.app.data.source.WhitelistSource
import com.durus.app.player.LegacyCatalog
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.testing.PublishedCatalog
import com.durus.testing.PublishedCatalog.Companion.EXTRA
import com.durus.testing.PublishedCatalog.Companion.channelId
import com.durus.testing.PublishedCatalog.Companion.videoId
import java.io.File
import java.security.KeyPairGenerator
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Lot B8: the catalogue comes by the network, whole or not at all; without it the app works as before. */
class CatalogClientTest : DataTest() {
    private val site = File(context.cacheDir, "site")
    private val asked = CopyOnWriteArrayList<String>()
    /** What goes wrong: path → answer. */
    @Volatile private var trouble: (String) -> MockResponse? = { null }
    private val server = MockWebServer().apply {
        dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path!!.removePrefix("/")
                asked += path
                trouble(path)?.let { return it }
                val file = File(site, path).takeIf { it.isFile } ?: return MockResponse().setResponseCode(404)
                val etag = "\"${file.readBytes().contentHashCode()}\""
                if (request.getHeader("If-None-Match") == etag) return MockResponse().setResponseCode(304)
                return MockResponse().setHeader("ETag", etag).setBody(Buffer().write(file.readBytes()))
            }
        }
    }
    private val db by lazy { CatalogDb.build(context) }
    private val root = File(context.filesDir, "catalog")
    private val http = OkHttpClient.Builder().callTimeout(3, TimeUnit.SECONDS).build()
    private val first = PublishedCatalog()
    @Volatile private var addresses = emptyList<String>()

    @Before fun start() { server.start(); addresses = listOf(server.url("/").toString().trimEnd('/')) }
    @After fun stop() { server.shutdown(); db.close() }

    private fun store(step: (String) -> Unit = {}) = CatalogStore(db, root, PublishedCatalog.keys.public, 100, PublishedCatalog.limits, inTransaction = step)
    private fun client(app: Int = 100, batch: Int = 2, step: (String) -> Unit = {}) =
        CatalogClient(db, store(step), root, PublishedCatalog.keys.public, app, { addresses }, { http }, batch)
    private fun publish(c: PublishedCatalog) { site.deleteRecursively(); c.writeTo(site) }
    private fun version() = io { db.catalog().version().first() }
    private fun dump() = io { dump(db.openHelper.readableDatabase) }

    @Test fun `nothing published, and no network, change nothing`() {
        assertEquals(CatalogVisit.NotPublished, io { client().visit(true) })
        assertEquals(listOf("manifest.json"), asked.toList())
        server.shutdown()
        assertTrue(io { client().visit(true) } is CatalogVisit.Later)
        assertEquals(null, version())
    }

    @Test fun `everything on Wi-Fi, then nothing more until it changes`() {
        publish(first)
        assertEquals(CatalogVisit.Installed(1), io { client().visit(true) })
        assertEquals(60, io { db.catalog().latest(1000).first() }.size)
        assertEquals("Une vie", io { db.catalog().scholar("S001") }!!.bioFr)
        assertEquals(emptyList<String>(), io { db.catalog().channelsToLoad() })
        asked.clear()
        assertEquals(CatalogVisit.UpToDate, io { client().visit(true) })
        assertEquals("the mark is enough", listOf("manifest.json"), asked.toList())
        asked.clear()
        val next = first.copy(version = 2, videos = first.videos + (2 to first.videos.getValue(2) + PublishedCatalog.video(2, 77)))
        publish(next)
        assertEquals(CatalogVisit.Installed(2), io { client().visit(true) })
        assertEquals("only the channel that changed", 1, asked.count { it.startsWith("ch/") })
        assertEquals(61, io { db.catalog().latest(1000).first() }.size)
    }

    @Test fun `on a paid network, the followed channels only, and the rest when it is asked for`() {
        publish(first)
        assertEquals(CatalogVisit.Installed(1), io { client().visit(false, setOf(channelId(3))) })
        assertEquals(1, asked.count { it.startsWith("ch/") }); assertEquals(0, asked.count { it.startsWith("s/") })
        assertEquals(5, io { db.catalog().channelsToLoad() }.size)
        assertEquals(CatalogVisit.UpToDate, io { client().visit(false, setOf(channelId(3))) })
        assertEquals(CatalogVisit.Installed(1), io { client().load(listOf(channelId(5)), listOf("S001")) })
        assertEquals(10, io { db.catalog().latestOf(listOf(channelId(5)), 100) }.size)
        assertEquals("Une vie", io { db.catalog().scholar("S001") }!!.bioFr)
        assertEquals("Wi-Fi: the others", CatalogVisit.Installed(1), io { client().visit(true) })
        assertEquals(emptyList<String>(), io { db.catalog().channelsToLoad() })
    }

    @Test fun `a catalogue signed by somebody else is not even downloaded`() {
        publish(first)
        io { client().visit(true) }
        val before = dump()
        asked.clear()
        site.deleteRecursively()
        first.copy(version = 2).writeTo(site, sign = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair())
        assertEquals("signature", (io { client().visit(true) } as CatalogVisit.Refused).problems.single().code)
        assertEquals(setOf("manifest.json", "manifest.sig"), asked.toSet())
        assertEquals(before, dump())
    }

    @Test fun `for a newer app, or older than ours, or refused by the validator`() {
        publish(first.copy(version = 5))
        assertEquals("app_too_old", (io { client(app = 0).visit(true) } as CatalogVisit.Refused).problems.single().code)
        io { client().visit(true) }
        publish(first.copy(version = 4))
        assertEquals("a copy that is late", CatalogVisit.UpToDate, io { client().visit(true) })
        val before = dump()
        publish(first.copy(version = 6, videos = first.videos.filterKeys { it <= 3 }))
        assertTrue(io { client().visit(true) } is CatalogVisit.Refused)
        assertEquals(before, dump())
    }

    @Test fun `a cut in the middle keeps the version before, and goes on from there`() {
        publish(first)
        io { client().visit(true) }
        val before = dump()
        publish(first.copy(version = 2, videos = first.videos.mapValues { (c, v) -> v + PublishedCatalog.video(c, 50) }))
        trouble = { if (it.startsWith("books")) MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY).setBody("x".repeat(5000)) else null }
        // The books do not change: only `common` is new. Cut that one.
        trouble = { if (it.startsWith("common")) MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY).setBody("x".repeat(5000)) else null }
        assertTrue(io { client().visit(true) } is CatalogVisit.Later)
        assertEquals(before, dump())
        var n = 0
        trouble = { if (it.startsWith("ch/") && ++n > 3) MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START) else null }
        assertTrue(io { client().visit(true) } is CatalogVisit.Later)
        assertEquals(2L, version()) // the new version is there, with a part of its channels
        assertEquals("the channels that did not come keep their videos", 60, io { db.catalog().latest(1000).first() }.size.coerceAtMost(60))
        trouble = { null }; asked.clear()
        assertEquals(CatalogVisit.Installed(2), io { client().visit(true) })
        assertEquals(66, io { db.catalog().latest(1000).first() }.size)
        assertTrue("not all again: $asked", asked.count { it.startsWith("ch/") } < 6)
    }

    @Test fun `killed while the database is being written`() {
        publish(first)
        io { client().visit(true) }
        val before = dump()
        publish(first.copy(version = 2, videos = first.videos + (1 to first.videos.getValue(1) + PublishedCatalog.video(1, 50))))
        assertTrue(io { client { if (it == "end") error("killed") }.visit(true) } is CatalogVisit.Later)
        assertEquals(before, dump())
        assertEquals(CatalogVisit.Installed(2), io { client().visit(true) })
    }

    @Test fun `a login page or a broken first address, the second one is asked`() {
        publish(first)
        addresses = listOf(server.url("/portal").toString(), addresses.single())
        trouble = { if (it.startsWith("portal")) MockResponse().setResponseCode(503) else null }
        assertEquals(CatalogVisit.Installed(1), io { client().visit(true) })
        // The login page answers 200 to everything.
        addresses = listOf(addresses.first())
        trouble = { MockResponse().setBody("<html>Sign in</html>") }
        assertTrue(io { client().visit(true) } is CatalogVisit.Refused)
        assertEquals(1L, version())
    }

    // ---- today's screens ----

    private val sql by lazy { Database(context).sql }
    private val rss = CopyOnWriteArrayList<String>()
    private var followed = emptySet<String>()

    /** The list of the app: the channels of the catalogue and others. */
    private fun whiteList(n: Int = 60) = File(context.filesDir, "whitelist.json").writeText((1..n).joinToString(",", "[", "]") {
        """{"url":"https://www.youtube.com/channel/${channelId(it)}","channel_id":"${channelId(it)}","name":"Liste $it","official":true,"scholars":["Savant $it"],"dedicated_to":"Savant $it"}"""
    })

    private fun repository(opened: Boolean = true): Pair<CatalogRepository, PublishedCatalogue> {
        val kv = KvDao(sql)
        val repo = CatalogRepository(WhitelistSource(context), { id, name -> rss += id; listOf(Video("rss_$id", "New", id, name, now)) }, NewPipeSource(), ChannelDao(sql), VideoDao(sql), kv, scope, "Several")
        val published = PublishedCatalogue(db, store(), client(), CatalogFeed(db, VideoDao(sql), kv, clock), clock, { true }, { followed }, { null }, { errors += it })
        io { published.open() }
        repo.published(published.takeIf { opened })
        return repo to published
    }

    @Test fun `without a catalogue, today's way, without an error`() {
        whiteList()
        val (repo, published) = repository()
        assertEquals(CatalogVisit.NotPublished, io { published.visit() })
        assertEquals(60, io { repo.refresh(auto = true) })
        assertEquals(60, rss.toSet().size)
        assertEquals(60, repo.rows.value.size)
        assertTrue("$errors", errors.isEmpty())
        // And when the catalogue cannot even be opened.
        KvDao(sql).let { kv -> (1..60).forEach { kv.put("rss:${channelId(it)}", "0") } }
        rss.clear()
        io { repository(opened = false).first.refresh() }
        assertEquals(60, rss.size)
    }

    @Test fun `with a catalogue, the home is filled without asking YouTube`() {
        whiteList()
        now = Instant.parse("2026-12-24T09:00:00Z").toEpochMilli()
        publish(first)
        val (repo, published) = repository()
        assertEquals(CatalogVisit.Installed(1), io { published.visit() })
        assertEquals("not announced as 60 new videos", 0, io { repo.refresh(auto = true) })
        assertEquals("nothing asked to YouTube", emptyList<String>(), rss.toList())
        assertEquals((1..6).map { "Savant $it" }.toSet(), repo.rows.value.map { it.title }.toSet())
        assertEquals("the names of the list stay", "Liste 6", repo.channels.value.last().name)
        assertEquals(videoId(6, 9), repo.latest.value.first().id)
        assertEquals((1_700_000_000L + 609) * 1000, repo.latest.value.first().publishedAt)
        publish(first.copy(version = 2, videos = first.videos + (2 to first.videos.getValue(2) + PublishedCatalog.video(2, 77)) + (7 to List(3) { PublishedCatalog.video(7, it) })))
        assertEquals("asked by hand", 4, io { repo.refresh() })
        assertEquals("a channel that the list of the app does not have either way", 7, repo.channels.value.size)
        assertEquals(emptyList<String>(), rss.toList())
    }

    @Test fun `our server silent for days, the followed channels are asked, ten a day`() {
        whiteList()
        now = Instant.parse("2026-12-30T09:00:00Z").toEpochMilli()
        publish(first)
        followed = setOf(2, 3).map { "https://www.youtube.com/channel/${channelId(it)}" }.toSet()
        val (repo, published) = repository()
        io { published.visit() }
        io { repo.refresh(auto = true); repo.refresh(auto = true) }
        assertEquals(listOf(channelId(2), channelId(3)), rss.sorted())
        assertTrue(repo.latest.value.any { it.id == "rss_${channelId(2)}" })
    }

    @Test fun `permission from the catalogue first, then from the list, never outside`() {
        publish(first)
        val (_, published) = repository()
        var asks = 0
        val permissions = LegacyCatalog({ mapOf(channelId(1) to "One") }, { null }, { null }, { asks++; Outcome.Fail(Failure("net", "no")) }, { published.source })
        fun allowed(id: String, channel: String = "") = io { permissions.authorize(QueueItem(id, "t", "c", 0, channel), tapped = false) } is Outcome.Ok
        assertFalse("no catalogue yet", allowed(videoId(4, 1)))
        io { published.visit() }
        assertTrue("without knowing its channel", allowed(videoId(4, 1)))
        assertTrue("of this morning", allowed("new_video_1", channelId(1)))
        assertFalse(allowed("new_video_2", channelId(900)))
        assertFalse("only inside its compilation", allowed(EXTRA, channelId(999)))
        assertEquals(0, asks)
    }
}
