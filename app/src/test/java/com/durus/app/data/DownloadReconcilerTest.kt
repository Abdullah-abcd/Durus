package com.durus.app.data

import com.durus.app.data.db.Database
import com.durus.app.data.db.DownloadDao
import com.durus.app.data.db.FavoriteDao
import com.durus.app.data.download.DownloadReconciler
import com.durus.app.data.legacy.ChannelNames
import com.durus.app.data.model.Download
import com.durus.app.data.model.Favorite
import com.durus.app.data.repo.UserLibrary
import com.durus.app.data.userdb.ProgressWriter
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.testing.PublishedCatalog.Companion.channelId
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Test

/** The files, the old table and `user.db` say the same thing. */
class DownloadReconcilerTest : DataTest() {
    private val files = ConcurrentHashMap<String, Long>()
    private val dao by lazy { DownloadDao(Database(context).sql) }
    private val db by lazy { openUser() }
    private fun reconciler() = DownloadReconciler(db, dao::all, dao::put, { files[it] }, { files.containsKey(it) }, { now })
    private fun down(id: String, status: Download.Status, done: Long = 100) =
        Download(id, "Lesson $id", "UC1", "Channel", null, 600, 5, "file:$id", bytesDone = done, bytesTotal = 100, status = status, addedAt = 7)
    private fun states() = io { db.user().downloads().first() }.associate { it.videoId to it.state }

    @Test fun `files that are there, gone, and back`() {
        listOf("a", "b").forEach { files["file:$it"] = 100; dao.put(down(it, Download.Status.DONE)) }
        io { reconciler().run() }
        assertEquals(mapOf("a" to "done", "b" to "done"), states())
        assertEquals("Lesson a", io { db.user().videoRef("a") }!!.title)

        files.remove("file:b") // the memory card is out
        io { reconciler().run() }
        assertEquals(mapOf("a" to "done", "b" to "missing"), states())
        dao.put(dao.get("b")!!.copy(status = Download.Status.FAILED)) // what the old app does when it is played
        io { reconciler().run() }
        assertEquals("missing", states()["b"])

        files["file:b"] = 40 // not whole
        io { reconciler().run() }
        assertEquals("missing", states()["b"])
        files["file:b"] = 100
        io { reconciler().run() }
        assertEquals("done", states()["b"])
        assertEquals("playable again in today's screens", Download.Status.DONE, dao.get("b")!!.status)
    }

    @Test fun `a download from the queue to its end, then deleted`() {
        val check = reconciler()
        fun step(d: Download) { dao.put(d); io { check.run() } }
        step(down("a", Download.Status.QUEUED, 0)); assertEquals("queued", states()["a"])
        val big = down("a", Download.Status.DOWNLOADING, 0).copy(bytesTotal = 20_000_000)
        step(big.copy(bytesDone = 1_000_000)); step(big.copy(bytesDone = 2_000_000))
        val written = io { db.user().download("a") }!!.bytesDone
        assertEquals("not at each step", 1_000_000L, written)
        step(big.copy(bytesDone = 6_000_000)); assertEquals(6_000_000L, io { db.user().download("a") }!!.bytesDone)
        files["file:a"] = 20_000_000
        step(big.copy(bytesDone = 20_000_000, status = Download.Status.DONE)); assertEquals("done", states()["a"])
        dao.delete("a"); io { check.run() }
        assertEquals(emptyMap<String, String>(), states())
    }

    @Test fun `deleted with the version before, while this one was away`() {
        listOf("a", "b").forEach { files["file:$it"] = 100; dao.put(down(it, Download.Status.DONE)) }
        io { reconciler().run() }
        dao.delete("a"); files.remove("file:a"); dao.delete("b")
        io { reconciler().run() }
        assertEquals("the file of b is still there: not forgotten", mapOf("b" to "done"), states())
    }

    @Test fun `channels followed by their name`() {
        val urls = mapOf("https://www.youtube.com/@one" to channelId(1))
        fun saved(name: String, title: String) = SavedRow(SavedRow.keyOf("channel", "https://www.youtube.com/@$name"), "channel", "https://www.youtube.com/@$name", 5, title = title, url = "https://www.youtube.com/@$name")
        io { listOf(saved("one", "Whatever"), saved("two", "قناة الثانية"), saved("twin", "Twin"), saved("lost", "Nobody")).forEach { db.user().save(it) } }
        val list = listOf(1 to "One", 2 to "قناة الثانية", 3 to "Twin", 4 to "Twin").map { (i, n) -> ChannelNames.Known(channelId(i), n, "https://www.youtube.com/channel/${channelId(i)}") }
        assertEquals(2, io { ChannelNames(db, urls::get).resolve(list) })
        assertEquals(0, io { ChannelNames(db, urls::get).resolve(list) })
        assertEquals(
            setOf(channelId(1), channelId(2), "https://www.youtube.com/@twin", "https://www.youtube.com/@lost"), io { db.user().savedNow() }.map { it.ref }.toSet(),
        )
        assertEquals(setOf(5L), io { db.user().savedNow() }.map { it.addedAt }.toSet())
        // Today's screens see it as followed, and can stop following it.
        val library = UserLibrary(db, ProgressWriter(db, scope, { errors += it }), urls::get)
        val shown = io { library.favorites(FavoriteDao(Database(context).sql).all()) }.first { it.ref == "https://www.youtube.com/channel/${channelId(1)}" }
        assertEquals(Favorite.Kind.CHANNEL, shown.kind)
        io { library.remove(shown) }
        assertEquals(3, io { db.user().savedNow() }.size)
    }
}
