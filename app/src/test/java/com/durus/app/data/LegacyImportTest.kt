package com.durus.app.data

import android.database.sqlite.SQLiteDatabase
import com.durus.app.data.db.Database
import com.durus.app.data.legacy.ImportReport
import com.durus.app.data.legacy.LegacyImporter
import com.durus.app.data.settings.ClipEnd
import com.durus.app.data.settings.Gender
import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.settings.ThemeMode
import com.durus.app.data.userdb.UserDb
import com.durus.core.player.SaveCause
import com.durus.core.player.Sample
import com.durus.core.util.Outcome
import com.durus.testing.LegacyDatabase
import com.durus.testing.LegacyDatabase.Person
import java.io.File
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** D1: nothing of the old app is lost, twice = once, the old file is not changed by one byte. */
class LegacyImportTest : DataTest() {
    private val old: File get() = context.getDatabasePath("durus.db")
    private val person by lazy { LegacyDatabase.person() }
    private val store by lazy { settings() }

    private fun sql(db: SQLiteDatabase) = LegacyDatabase.Sql { s, args -> if (args.isEmpty()) db.execSQL(s) else db.execSQL(s, args) }

    private fun make(version: Int, person: Person, change: (SQLiteDatabase) -> Unit = {}) {
        rawOpen(old).use { db ->
            db.beginTransaction()
            LegacyDatabase.migrate(sql(db), 0, version)
            LegacyDatabase.fill(sql(db), version, person)
            change(db)
            db.setTransactionSuccessful(); db.endTransaction()
            db.version = version
        }
    }

    private fun importer(db: UserDb, settings: SettingsStore = store, step: (String) -> Unit = {}) = LegacyImporter(
        old, db, settings, clock, { it.startsWith("content://") && !it.endsWith("/6") }, File(context.cacheDir, "legacy"), ZoneId.of("Europe/Paris"), inTransaction = step,
    )

    private fun import(db: UserDb): ImportReport = io { importer(db).run().value()!! }

    private fun checkAll(db: UserDb, p: Person, version: Int) = io {
        val user = db.user()
        val progress = user.progress().first().associateBy { it.videoId }
        assertEquals(p.progress.keys + p.contexts.filter { it.key == "shorts" }.map { it.lessons[it.index].id }, progress.keys)
        p.progress.forEach { (id, x) ->
            val row = progress.getValue(id)
            assertEquals(id, x.positionMs, row.positionMs)
            assertEquals(id, x.durationMs, row.durationMs)
            assertEquals(id, x.updated, row.updatedAt)
            assertEquals(id, x.positionMs >= x.durationMs * 0.9, row.done)
        }

        val lists = user.lists().first().associateBy { it.ctxKey }
        assertEquals(p.contexts.map { it.key }.toSet(), lists.keys)
        p.contexts.forEach { c ->
            val row = lists.getValue(c.key)
            assertEquals(c.lessons.map { it.id }, user.videosOf(c.key))
            assertEquals(listOf(c.title, c.index, c.finished, c.place.updated), listOf(row.title, row.idx, row.finished, row.updatedAt))
        }
        val continued = user.toContinue(1000).first()
        val expected = p.contexts.filter { !it.finished && it.key != "shorts" }.sortedByDescending { it.place.updated }
        assertEquals(expected.map { it.key }, continued.map { it.list.ctxKey })
        assertEquals(expected.map { it.lessons[it.index].title }, continued.map { it.videoTitle })
        assertEquals(expected.map { it.place.positionMs }, continued.map { it.positionMs })

        if (version >= 2) {
            val later = p.favorites.filter { it.kind == "WATCH_LATER" }
            assertEquals(later.map { it.ref to it.added }, user.planNow().map { it.videoId to it.createdAt })
            assertTrue(user.planNow().all { it.state == "todo" && it.day == null })
            val saved = user.saved().first()
            assertEquals(p.favorites.size - later.size, saved.size)
            p.favorites.filter { it.kind != "WATCH_LATER" }.forEach { f ->
                val row = saved.single { it.title == f.title && it.addedAt == f.added }
                assertEquals(f.kind.lowercase(), row.kind)
                assertEquals(f.count, row.count)
                assertEquals(when (f.kind) { "CHANNEL" -> p.channels[f.ref]; "PLAYLIST" -> f.ref.substringAfter("list="); else -> f.ref }, row.ref)
                if (f.kind != "VIDEO") assertEquals(f.ref, row.url)
            }
        }
        if (version >= 4) {
            val downloads = user.downloads().first().associateBy { it.videoId }
            assertEquals(p.downloads.size, downloads.size)
            p.downloads.forEach { d ->
                val row = downloads.getValue(d.lesson.id)
                assertEquals(d.audio, row.legacyPath)
                assertEquals(d.audio?.plus("-s"), row.legacySubs)
                assertEquals(when { d.status == "DONE" && d.audio!!.endsWith("/6") -> "missing"; d.status == "DONE" -> "done"; d.status == "FAILED" -> "failed"; else -> "queued" }, row.state)
                assertEquals(listOf(d.done, d.total, d.failures, d.added), listOf(row.bytesDone, row.bytesTotal, row.failCount, row.addedAt))
                if (version >= 6) assertEquals(d.collection to d.position, row.collection to row.collectionPos)
            }
        }
        // Everything the person touched has a title without the catalogue.
        val refs = user.allVideoRefs().first().associateBy { it.videoId }
        val titles = p.lessons.associate { it.id to it.title }
        (progress.keys + p.contexts.flatMap { c -> c.lessons.map { it.id } }).forEach { assertEquals(titles[it], refs[it]?.title) }

        val journal = user.journal().first()
        assertEquals((1..28).map { "2025-11-%02d".format(it) to it * 60 }, journal.filter { it.type == "listen" }.map { it.day to it.seconds })
        assertEquals(progress.values.filter { it.done }.map { it.videoId }.toSet(), journal.filter { it.type == "lesson_done" }.map { it.ref }.toSet())
        assertEquals(setOf("shared", "watched", "skipped"), user.signals().first().map { it.kind }.toSet())

        val s = store.current()
        assertEquals(listOf(true, false, true, true), listOf(s.audioOnly, s.sponsorBlock, s.trialVersions, s.subtitles))
        assertEquals(listOf(ThemeMode.DARK, Gender.FEMALE, ClipEnd.NEXT), listOf(s.theme, s.gender, s.clipEnd))
        assertEquals(listOf("fr", null, "fr", "content://tree/x"), listOf(s.subtitleLanguage, s.titleLanguage, s.appLanguage, s.downloadFolder))
        assertEquals(listOf(1.25f, 2f), s.speedSteps)
        assertEquals(1.75f, s.speed)
        assertEquals(480, s.maxQuality)
        for (name in listOf("search_history", "pref_scholars", "pins_series", "a_name_nobody_knows", "act_first", "onboarded")) assertEquals(p.kv[name], store.text(name))
        for (name in listOf("plof:abc", "hub:x", "rss:${LegacyDatabase.channelId(1)}", "subs_client")) assertNull(name, store.text(name))
    }

    private fun checkVersion(version: Int) {
        make(version, person)
        val before = old.readBytes()
        val db = openUser()
        val report = import(db)
        assertEquals(emptyList<String>(), report.problems)
        checkAll(db, person, version)
        val once = dump(db)
        import(db)
        assertEquals("twice = once", once, dump(db))
        assertArrayEquals("the old file has changed", before, old.readBytes())
        assertEquals(emptyList<Any>(), errors)
    }

    @Test fun `version 1`() = checkVersion(1)
    @Test fun `version 2`() = checkVersion(2)
    @Test fun `version 3`() = checkVersion(3)
    @Test fun `version 4`() = checkVersion(4)
    @Test fun `version 5`() = checkVersion(5)
    @Test fun `version 6`() = checkVersion(6)

    @Test fun `each version brought to 6 by the real old class, still open and not yet written back`() {
        for (from in 1..5) {
            context.deleteDatabase("durus.db"); context.deleteDatabase("user$from.db")
            make(from, person)
            val app = Database(context).sql // the real migrate()
            val seconds = 1234_000L
            app.execSQL("UPDATE progress SET position = $seconds, updated = updated + 500000000 WHERE video_id = ?", arrayOf(person.contexts[1].lessons[person.contexts[1].index].id))
            val wal = File(old.path + "-wal")
            assertTrue("nothing waits in the -wal file: the test proves nothing", wal.length() > 0)
            val before = old.readBytes() to wal.readBytes()
            val db = openUser("user$from.db")
            io { importer(db, settings("s$from")).run().value() }
            assertArrayEquals(before.first, old.readBytes())
            assertArrayEquals(before.second, wal.readBytes())
            io { assertEquals(seconds, db.user().progressOf(person.contexts[1].lessons[person.contexts[1].index].id).first()!!.positionMs) }
            // The old screens go on as if nothing had happened.
            app.execSQL("INSERT INTO kv VALUES('after', '1')")
            app.close()
        }
    }

    @Test fun `the app was killed with a -wal file left, nobody has it open`() {
        make(6, person)
        val app = Database(context).sql
        app.execSQL("INSERT INTO favorites VALUES('wl:lastminute1','WATCH_LATER','Dernier','c',null,'lastminute1',0,${LegacyDatabase.START * 1 + 77})")
        val (db0, wal0) = old.readBytes() to File(old.path + "-wal").readBytes()
        app.close()
        old.writeBytes(db0); File(old.path + "-wal").writeBytes(wal0); File(old.path + "-shm").delete()
        val db = openUser()
        import(db)
        assertArrayEquals(db0, old.readBytes())
        assertArrayEquals(wal0, File(old.path + "-wal").readBytes())
        io { assertTrue(db.user().planNow().any { it.videoId == "lastminute1" }) }
    }

    @Test fun `a real version 6 whose ALTER failed in silence`() {
        make(5, person)
        rawOpen(old).use { it.version = 6 } // no `collection`, no `position`
        val db = openUser()
        assertEquals(emptyList<String>(), import(db).problems)
        checkAll(db, person, 5)
    }

    @Test fun `cut in the middle, then started again`() {
        make(6, person)
        val db = openUser()
        val empty = dump(db)
        for (cut in listOf("merged", "end")) {
            val result = io { importer(db, step = { if (it == cut) throw IllegalStateException("cut") }).run() }
            assertTrue(result is Outcome.Fail)
            assertEquals(empty, dump(db))
            assertNull(io { store.text("theme") })
        }
        // The same with the files as a killed app leaves them.
        io { importer(db, step = { if (it == "end") { copyAsKilled("user.db", "killed.db"); throw IllegalStateException("cut") } }).run() }
        val killed = openUser("killed.db")
        assertEquals(empty.filterKeys { it != "room_master_table" }, dump(killed).filterKeys { it != "room_master_table" })
        import(killed)
        checkAll(killed, person, 6)
        import(db)
        assertEquals(dump(killed), dump(db))
    }

    @Test fun `killed between the database and the settings`() {
        make(6, person)
        val db = openUser()
        val broken = SettingsStore(object : androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences> {
            override val data = kotlinx.coroutines.flow.flowOf(androidx.datastore.preferences.core.emptyPreferences())
            override suspend fun updateData(transform: suspend (t: androidx.datastore.preferences.core.Preferences) -> androidx.datastore.preferences.core.Preferences) =
                throw java.io.IOException("killed")
        })
        assertTrue(io { importer(db, broken).run() } is Outcome.Fail)
        import(db)
        checkAll(db, person, 6)
    }

    @Test fun `damaged lists are saved as far as possible`() {
        val p = LegacyDatabase.person(40)
        make(6, p) { db ->
            val items = "[" + (1..5).joinToString(",") { if (it == 2) "{\"t\":\"sans id\"}" else "{\"v\":\"broken0000$it\",\"t\":\"L$it\"}" } + "]"
            fun ctx(key: String, items: String?, idx: Int) = db.execSQL("INSERT INTO contexts VALUES(?,?,?,?,?,?,?,?)", arrayOf<Any?>(key, "T", items, idx, 5000, 60000, LegacyDatabase.START, 0))
            ctx("pl:one", items, 3)
            ctx("pl:cut", items.take(items.length - 25), 4)
            ctx("v:onlyvideo01", "{not json", 0)
            ctx("pl:nothing", null, 9)
            db.execSQL("INSERT INTO kv VALUES('act:yesterday', '12')")
            db.execSQL("INSERT INTO progress VALUES('nodates0001', 5000, 60000, NULL)")
        }
        val db = openUser()
        val report = import(db)
        assertTrue(report.problems.toString(), report.problems.size >= 4)
        io {
            val user = db.user()
            assertEquals(listOf("broken00001", "broken00003", "broken00004", "broken00005"), user.videosOf("pl:one"))
            assertEquals("the same lesson", 2, user.list("pl:one")!!.idx)
            assertEquals(5000L, user.progressOf("broken00004").first()!!.positionMs)
            assertEquals("the last one is cut", listOf("broken00001", "broken00003", "broken00004"), user.videosOf("pl:cut"))
            assertEquals(listOf("onlyvideo01"), user.videosOf("v:onlyvideo01"))
            assertEquals("T", user.videoRef("onlyvideo01")!!.title)
            assertNotNull(user.list("pl:nothing"))
            assertEquals(5000L, user.progressOf("nodates0001").first()!!.positionMs)
        }
        val once = dump(db)
        import(db)
        assertEquals(once, dump(db))
    }

    @Test fun `a list too long for one line of Android`() {
        val lessons = List(14_000) { LegacyDatabase.Lesson("long%07d".format(it), "درس طويل جدا من شرح الكتاب رقم $it والعنوان لا ينتهي", "UC", "قناة العلم النافع", 60, 1) }
        val p = LegacyDatabase.person(40).let { it.copy(contexts = it.contexts + LegacyDatabase.OldContext("ch:long", "Longue", lessons, 13_000, LegacyDatabase.Place(1, 2, 3), false)) }
        assertTrue(LegacyDatabase.items(lessons).toByteArray().size > 2_500_000)
        make(6, p)
        val db = openUser()
        assertEquals(emptyList<String>(), import(db).problems)
        io {
            assertEquals(lessons.map { it.id }, db.user().videosOf("ch:long"))
            assertEquals(13_000, db.user().list("ch:long")!!.idx)
        }
    }

    @Test fun `a damaged old file is never deleted, and what can be read is taken`() {
        old.parentFile!!.mkdirs()
        old.writeBytes(ByteArray(8192) { 7 })
        val garbage = old.readBytes()
        val db = openUser()
        assertTrue(io { importer(db).run() } is Outcome.Fail)
        assertArrayEquals(garbage, old.readBytes())

        old.delete()
        make(6, person)
        rawOpen(old).use { it.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { c -> c.moveToFirst() } }
        val root = SQLiteDatabase.openDatabase(old.path, null, SQLiteDatabase.OPEN_READONLY).use { d -> d.rawQuery("SELECT rootpage FROM sqlite_master WHERE name = 'favorites'", null).use { it.moveToFirst(); it.getInt(0) } }
        java.io.RandomAccessFile(old, "rw").use { f -> f.seek((root - 1) * 4096L); f.write(ByteArray(4096) { 1 }) }
        val before = old.readBytes()
        val report = import(db)
        assertTrue(report.problems.toString(), report.problems.any { it.startsWith("favorites") })
        assertArrayEquals(before, old.readBytes())
        io { assertTrue(db.user().progress().first().size >= person.progress.size) }
    }

    @Test fun `what the old screens do after the import comes too, without undoing the new ones`() {
        make(6, person)
        val db = openUser()
        import(db)
        val writer = com.durus.app.data.userdb.ProgressWriter(db, scope, { errors += it })
        val watched = person.contexts[1].let { it.lessons[it.index] }
        val liked = person.favorites.first { it.kind == "VIDEO" }
        io {
            db.user().unsave("video:${liked.ref}")
            writer.save(Sample(watched.id, watched.seconds * 1000, watched.seconds * 1000, SaveCause.Done, 0, now))
            assertEquals(0, writer.flush())
        }
        now += 10_000
        val queued = person.downloads.first { it.status == "QUEUED" }.lesson.id
        rawOpen(old).use { o ->
            o.execSQL("UPDATE progress SET position = 1000, updated = $now WHERE video_id = '${watched.id}'")
            o.execSQL("INSERT INTO progress VALUES('brandnew001', 7000, 60000, $now)")
            o.execSQL("INSERT INTO favorites VALUES('wl:brandnew002','WATCH_LATER','N','c',null,'brandnew002',0,$now)")
            o.execSQL("UPDATE kv SET v = '9000' WHERE k = 'act:2025-11-05'")
            o.execSQL("UPDATE downloads SET status = 'DONE', audio = 'content://new' WHERE video_id = '$queued'")
        }
        now += 10_000
        import(db)
        io {
            val row = db.user().progressOf(watched.id).first()!!
            assertTrue(row.done)
            assertEquals(watched.seconds * 1000, row.positionMs)
            assertEquals(7000L, db.user().progressOf("brandnew001").first()!!.positionMs)
            assertEquals(1, db.user().planNow().count { it.videoId == "brandnew002" })
            assertEquals(9000, db.user().journal().first().single { it.day == "2025-11-05" && it.type == "listen" }.seconds)
            assertFalse("removed here, it stays removed", db.user().saved().first().any { it.ref == liked.ref && it.kind == "video" })
            assertEquals("done" to "content://new", db.user().download(queued)!!.let { it.state to it.legacyPath })
        }
    }

    @Test fun `no old database`() {
        val db = openUser()
        assertNull(io { importer(db).run().value() })
        assertFalse(old.exists())
    }
}
