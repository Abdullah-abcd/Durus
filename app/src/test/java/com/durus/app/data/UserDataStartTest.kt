package com.durus.app.data

import com.durus.app.data.db.ContextDao
import com.durus.app.data.db.Database
import com.durus.app.data.db.FavoriteDao
import com.durus.app.data.db.KvDao
import com.durus.app.data.db.ProgressDao
import com.durus.app.data.legacy.LegacyImporter
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.data.settings.SettingsMirror
import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.userdb.UserDb
import com.durus.core.player.SaveCause
import com.durus.core.player.Sample
import com.durus.testing.LegacyDatabase
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The step to `user.db` at the start of the app (lot B8): nothing lost, today's screens see the same thing, and one can go back. */
class UserDataStartTest : DataTest() {
    /** One start of the app. */
    private inner class Phone(val store: SettingsStore, step: (String) -> Unit = {}) {
        val sql = Database(context).sql
        val kv = KvDao(sql)
        val library = LibraryRepository(ProgressDao(sql), ContextDao(sql), FavoriteDao(sql), scope)
        val start = UserDataStart(context, scope, clock, store, { true }, { null }, { errors += it }, opener(), inTransaction = step)
        fun open(): UserData? = io { start.open(library) }
        fun flush() = io { library.flush() }
        fun close(data: UserData?) { flush(); data?.db?.close(); sql.close() }
    }

    private val store by lazy { settings() }
    private val person by lazy { LegacyDatabase.person() }

    private fun oldPhone() = rawOpen(context.getDatabasePath("durus.db")).use { db ->
        val sql = LegacyDatabase.Sql { s, args -> if (args.isEmpty()) db.execSQL(s) else db.execSQL(s, args) }
        LegacyDatabase.migrate(sql, 0, 6)
        LegacyDatabase.fill(sql, 6, person)
        db.version = 6
    }

    private fun until(what: String, test: () -> Boolean) = io {
        try { withTimeout(10_000) { while (!test()) delay(20) } } catch (e: kotlinx.coroutines.TimeoutCancellationException) { throw AssertionError("never: $what", e) }
    }

    private fun item(id: String, title: String = "Lesson $id") = QueueItem(id, title, "Channel", 600, "UC1")
    private val series = QueueContext("pl:https://www.youtube.com/playlist?list=PL1", "Series", listOf(item("a"), item("b"), item("c")))
    private fun at(id: String, sec: Int, cause: SaveCause = SaveCause.Tick, listened: Long = 10_000) = Sample(id, sec * 1000L, 600_000, cause, listened, ++now)

    @Test fun `a new phone`() {
        val phone = Phone(store)
        val data = phone.open()!!
        assertTrue(phone.library.usesUserDb)
        phone.library.save(at("a", 60), series)
        phone.flush()
        until("progress shown") { phone.library.progress.value == mapOf("a" to 0.1f) }
        until("list shown") { phone.library.continueWatching.value.map { it.key to it.positionMs } == listOf(series.key to 60_000L) }
        assertEquals(60_000L, io { phone.library.place("a") }!!.posMs)
        assertEquals(series.items, io { phone.library.context(series.key) }!!.items)
        assertEquals(1, io { data.db.user().lists().first() }.size)
        assertTrue("$errors", errors.isEmpty())
    }

    @Test fun `an old phone sees the same thing after the step, start after start`() {
        oldPhone()
        val before = Phone(store)
        before.flush()
        val (lists, favorites, progress) = Triple(before.library.continueWatching.value, before.library.favorites.value, before.library.progress.value)
        val series = before.library.allSeries()
        val subscribed = before.library.subscribedChannelUrls()
        assertTrue(lists.isNotEmpty() && favorites.isNotEmpty() && progress.isNotEmpty())
        val data = before.open()!!
        repeat(2) { n ->
            val library = if (n == 0) before.library else { before.close(data); Phone(store).also { it.open()!! }.library }
            // The old database counted the clips among its 20 lists, then hid them.
            assertEquals(lists.map { listOf(it.key, it.title, it.index, it.positionMs, it.items.map { i -> i.videoId }) },
                library.continueWatching.value.take(lists.size).map { listOf(it.key, it.title, it.index, it.positionMs, it.items.map { i -> i.videoId }) })
            assertEquals(favorites.map { listOf(it.key, it.kind, it.title, it.ref, it.addedAt) }.toSet(), library.favorites.value.map { listOf(it.key, it.kind, it.title, it.ref, it.addedAt) }.toSet())
            progress.forEach { (id, part) -> assertEquals(id, part, library.progress.value.getValue(id), 0.0001f) }
            assertEquals(series.map { it.key to it.items.size }, io { library.allSeries() }.map { it.key to it.items.size })
            assertEquals(subscribed, io { library.subscribedChannelUrls() })
        }
        assertTrue("$errors", errors.isEmpty())
    }

    @Test fun `what is done afterwards is in both databases, and is not counted twice`() {
        oldPhone()
        val phone = Phone(store)
        val data = phone.open()!!
        val fav = Favorite.channel(com.durus.app.data.model.Channel("https://www.youtube.com/@new", "New", true, emptyList(), null, emptyList()))
        phone.library.save(at("a", 500), series)
        phone.library.save(at("a", 545), series) // over 90 %: finished
        phone.library.toggleFavorite(fav)
        phone.library.toggleFavorite(Favorite.watchLater(item("w")))
        phone.flush()
        until("favourites") { phone.library.isFavorite(fav.key) && phone.library.isFavorite("wl:w") }
        assertEquals("the list goes on", 1, io { phone.library.context(series.key) }!!.index)
        assertEquals("but this is what was watched", "a", io { phone.library.recentlyWatched(1) }.single().videoId)
        // The old database, as the version before would find it.
        assertEquals(545_000L to 600_000L, ProgressDao(phone.sql).get("a"))
        assertEquals(series.items, ContextDao(phone.sql).get(series.key)!!.items)
        assertTrue(FavoriteDao(phone.sql).all().map { it.key }.containsAll(listOf(fav.key, "wl:w")))
        val journal = io { data.db.user().journal().first() }
        assertEquals(1, journal.count { it.ref == "a" && it.type == "lesson_done" })
        val all = dump(data.db) - "import_state"
        phone.close(data)
        val again = Phone(store)
        assertEquals(all, dump(again.open()!!.db) - "import_state")
        assertTrue("$errors", errors.isEmpty())
    }

    @Test fun `a finished lesson stays in watch later until it is taken away`() {
        val phone = Phone(store)
        val data = phone.open()!!
        val later = Favorite.watchLater(item("a"))
        phone.library.toggleFavorite(later)
        phone.library.save(at("a", 590, SaveCause.Done), QueueContext("wl", "Later", listOf(item("a"))))
        phone.flush()
        assertEquals("done", io { data.db.user().planNow() }.single().state)
        until("still shown") { phone.library.progress.value.isNotEmpty() && phone.library.isFavorite(later.key) }
        phone.library.toggleFavorite(later)
        until("taken away") { !phone.library.isFavorite(later.key) }
        phone.library.toggleFavorite(later)
        until("asked again") { phone.library.isFavorite(later.key) }
        phone.library.toggleFavorite(later)
        until("changed his mind") { !phone.library.isFavorite(later.key) }
        phone.flush()
        assertEquals(listOf("done", "removed"), io { data.db.user().planNow() }.map { it.state })
        assertTrue(FavoriteDao(phone.sql).all().isEmpty())
    }

    @Test fun `removing a list or a lesson from the history`() {
        val phone = Phone(store)
        phone.open()!!
        phone.library.save(at("a", 60), series)
        phone.library.save(at("x", 60), QueueContext.single(item("x")))
        phone.library.removeFromContinue(series.key)
        phone.library.removeFromHistory("x")
        phone.flush()
        until("empty") { phone.library.continueWatching.value.isEmpty() }
        assertNull(io { phone.library.context(series.key) })
        assertEquals("the place stays", 60_000L, io { phone.library.place("a") }!!.posMs)
        phone.library.save(at("a", 70), series)
        phone.flush()
        assertNotNull("played again: back in the list", io { phone.library.context(series.key) })
    }

    @Test fun `what is written while the import runs is not lost`() {
        oldPhone()
        lateinit var phone: Phone
        var once = true
        phone = Phone(store) { step -> if (step == "end" && once) { once = false; phone.library.save(at("a", 60), series); Thread.sleep(200) } }
        phone.open()!!
        assertTrue(phone.library.usesUserDb)
        assertEquals(60_000L, io { phone.library.place("a") }!!.posMs)
        assertEquals(0, io { phone.library.context(series.key) }!!.index)
    }

    @Test fun `an import that fails leaves the old database in charge, and the next start does it`() {
        oldPhone()
        val broken = Phone(store) { if (it == "merged") error("cut") }
        broken.flush()
        val lists = broken.library.continueWatching.value
        assertNull(broken.open())
        assertFalse(broken.library.usesUserDb)
        assertEquals("reported", 1, errors.size)
        broken.library.save(at("a", 60), series)
        broken.flush()
        assertEquals((listOf(series.key) + lists.map { it.key }).take(19), broken.library.continueWatching.value.map { it.key })
        assertEquals(60_000L, io { broken.library.place("a") }!!.posMs)
        broken.close(null)
        val next = Phone(store)
        next.open()!!
        assertEquals(60_000L, io { next.library.place("a") }!!.posMs)
        assertEquals(1, errors.size)
    }

    @Test fun `a database that cannot be opened is not a crash`() {
        oldPhone()
        // Made by a newer version of the app.
        rawOpen(context.getDatabasePath(UserDb.NAME)).use { it.execSQL("CREATE TABLE x(a)"); it.version = 99 }
        val phone = Phone(store)
        assertNull(phone.open())
        phone.library.save(at("a", 580), series)
        assertTrue("the old rule", io { phone.library.place("a") }!!.done)
        assertEquals(1, errors.size)
        rawOpen(context.getDatabasePath(UserDb.NAME)).use { assertEquals("left alone", 99, it.version) }
    }

    @Test fun `back to the version before, then here again`() {
        oldPhone()
        val phone = Phone(store)
        val data = phone.open()!!
        phone.library.save(at("a", 100), series)
        phone.close(data)
        // The version before: it only knows durus.db.
        now += 1000
        Database(context).sql.use { sql ->
            assertEquals(100_000L to 600_000L, ProgressDao(sql).get("a"))
            ProgressDao(sql).put("a", 200_000, 600_000, now)
            ContextDao(sql).put(series.copy(index = 0, positionMs = 200_000, updatedAt = now))
            FavoriteDao(sql).put(Favorite.video(item("liked")).copy(addedAt = now))
        }
        val back = Phone(store)
        back.open()!!
        assertEquals(200_000L, io { back.library.place("a") }!!.posMs)
        assertTrue(back.library.isFavorite("v:liked"))
    }

    @Test fun `the time listened is counted once`() {
        val phone = Phone(store)
        val day = LocalDate.of(2026, 9, 21).toString()
        phone.kv.put("act:$day", "100")
        val data = phone.open()!!
        fun before() = io { data.db.user().journal().first() }.filter { it.ref == LegacyImporter.LISTENED_BEFORE }.map { it.day to it.seconds }
        assertEquals(listOf(day to 100), before())
        phone.kv.put("act:$day", "160"); phone.kv.put("counted:$day", "60") // both, as Activity does
        phone.kv.put("act:2026-09-22", "30"); phone.kv.put("counted:2026-09-22", "30")
        phone.close(data)
        val next = Phone(store).open()!!
        assertEquals(listOf(day to 100), io { next.db.user().journal().first() }.map { it.day to it.seconds })
    }

    @Test fun `the settings follow the old table, and keep what the new screens chose`() {
        val phone = Phone(store)
        phone.kv.put("theme", "DARK"); phone.kv.put("plof:x", "cache")
        phone.open()
        SettingsMirror(phone.kv, store).start(scope)
        until("first") { io { store.text("theme") } == "DARK" }
        phone.kv.put("theme", "LIGHT")
        until("followed") { io { store.text("theme") } == "LIGHT" }
        io { store.putText("theme", "SYSTEM") } // chosen in a new screen
        phone.kv.put("speed", "1.5")
        until("speed") { io { store.text("speed") } == "1.5" }
        SettingsMirror(phone.kv, store).start(scope) // next start
        phone.kv.put("gender", "MALE")
        until("gender") { io { store.text("gender") } == "MALE" }
        assertEquals("SYSTEM", io { store.text("theme") })
        assertNull(io { store.text("plof:x") })
    }
}
