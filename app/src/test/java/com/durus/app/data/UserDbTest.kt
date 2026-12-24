package com.durus.app.data

import android.database.sqlite.SQLiteDatabase
import com.durus.app.data.backup.UserBackup
import com.durus.app.data.backup.UserExport
import com.durus.app.data.settings.ThemeMode
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.UserMerger
import com.durus.app.data.userdb.UserBundle
import com.durus.app.data.userdb.changePlanItems
import com.durus.app.data.userdb.schema.*
import com.durus.app.data.userdb.toCard
import com.durus.app.data.userdb.toRow
import com.durus.core.cards.SentenceFault
import com.durus.core.plan.Planner
import com.durus.core.util.Outcome
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** D2 (schemas), backups, export, settings. */
class UserDbTest : DataTest() {
    private val schemas = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, "app/schemas/${UserDb::class.java.name}") }.first { it.isDirectory }
    private fun schema(version: Int) = JSONObject(File(schemas, "$version.json").readText()).getJSONObject("database")
    private val file get() = context.getDatabasePath("user.db")

    private fun card(n: Int, reviewed: Long? = null) = CardRow(
        id = 0, guid = "g$n", lemma = "l$n", surface = "s", senseState = "ok", sentenceAr = "جملة", videoId = "v", startMs = 0, endMs = 1, imagePath = "c$n.jpg",
        state = if (reviewed == null) "new" else "review", stability = reviewed?.let { 2.5 }, difficulty = reviewed?.let { 5.0 }, dueAt = 1, lastReviewAt = reviewed, createdAt = 1,
    )

    private fun fill(db: UserDb, n: Int = 1) = io {
        val u = db.user()
        db.runInTransaction {
            UserMerger(db).merge(
                UserBundle(
                    videos = listOf(VideoRefRow("v$n", "T$n", snapAt = 1)),
                    progress = listOf(ProgressRow("v$n", 10L * n, 100, n % 2 == 0, null, 1, 5L * n)),
                    journal = listOf(JournalRow("2026-01-01", "listen", "v", 60 * n, 1)),
                    lists = listOf(ListCtxRow("pl:x", "playlist", "L", null, 1, false, 5L * n)), items = List(3) { ListItemRow("pl:x", it, "v$it") },
                    plan = listOf(PlanRow(id = 1, videoId = "p$n", createdAt = n.toLong(), ruleId = 7)), rules = listOf(PlanRuleRow(7, "book:x", 0b101, 1, "2026-01-01")),
                    saved = listOf(SavedRow("channel:$n", "channel", "$n", 1)), cards = listOf(card(n, 10L * n).copy(id = 3)),
                    reviews = listOf(ReviewLogRow(9, 3, 10L * n, 3, 0, 1)), words = listOf(WordKnownRow("w$n", "known", 1)), signals = listOf(SignalRow("v", "shown", 1)),
                ),
            )
        }
        assertNotNull(u.card("g$n", "l$n"))
    }

    // ---- D2 ----

    /** The file as the app of version [v] made it. */
    private fun createOld(v: Int, fill: (SQLiteDatabase) -> Unit) = rawOpen(file).use { db ->
        val s = schema(v)
        val entities = s.getJSONArray("entities")
        for (i in 0 until entities.length()) entities.getJSONObject(i).let { e ->
            val name = e.getString("tableName")
            db.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", name))
            e.optJSONArray("indices")?.let { ix -> for (k in 0 until ix.length()) db.execSQL(ix.getJSONObject(k).getString("createSql").replace("\${TABLE_NAME}", name)) }
        }
        val setup = s.getJSONArray("setupQueries")
        for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
        fill(db)
        db.version = v
    }

    @Test fun `every published schema opens in the present app`() {
        val versions = schemas.listFiles()!!.map { it.name.removeSuffix(".json").toInt() }.sorted()
        assertEquals("a schema is missing from app/schemas", (1..UserDb.VERSION).toList(), versions)
        for (v in versions) {
            context.deleteDatabase("user.db")
            createOld(v) { it.execSQL("INSERT INTO progress VALUES('kept', 5000, 60000, 1, 9, 1, 9)") }
            val db = openUser()
            io { assertEquals(5000L, db.user().progressOf("kept").first()!!.positionMs) }
            db.close()
        }
        assertEquals(emptyList<Any>(), errors)
    }

    @Test fun `from 1 to 2 - every line of every table is still there, and a card can say that its sentence is wrong`() {
        val tables = schema(1).getJSONArray("entities").let { a -> (0 until a.length()).map(a::getJSONObject) }
        fun columns(e: JSONObject) = e.getJSONArray("fields").let { f -> (0 until f.length()).map(f::getJSONObject) }
        fun lines(read: (String) -> android.database.Cursor) = tables.associate { e ->
            val name = e.getString("tableName")
            name to read("SELECT ${columns(e).joinToString { "`${it.getString("columnName")}`" }} FROM `$name` ORDER BY rowid").use { c ->
                buildList { while (c.moveToNext()) add((0 until c.columnCount).map { if (c.isNull(it)) null else c.getString(it) }) }
            }
        }
        lateinit var before: Map<String, List<List<String?>>>
        createOld(1) { db ->
            // 3 lines in each table, every column filled; the third one keeps its empty columns empty.
            for (e in tables) for (n in 1..3) {
                val fields = columns(e).filter { n < 3 || it.optBoolean("notNull") }
                val values = fields.map { f -> when (f.getString("affinity")) { "TEXT" -> "'${f.getString("columnName")}$n'"; "BLOB" -> "x'0$n'"; "REAL" -> "$n.5"; else -> "$n" } }
                db.execSQL("INSERT INTO `${e.getString("tableName")}`(${fields.joinToString { "`${it.getString("columnName")}`" }}) VALUES(${values.joinToString()})")
            }
            before = lines { db.rawQuery(it, null) }
        }
        assertTrue(before.values.all { it.size == 3 })
        val db = openUser()
        io {
            assertEquals(before, lines { db.openHelper.readableDatabase.query(it) })
            assertEquals(4, db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type = 'trigger' AND (name LIKE 'journal_%' OR name LIKE 'plan_%')").use { it.count })
            val u = db.user()
            val row = u.card("guid1", "")!!
            assertNull(row.fault)
            u.putCard(row.toCard().setAside(SentenceFault.SOUND_CUT).toRow(row.id))
            assertEquals("sound_cut", u.card("guid1", "")!!.fault)
            assertEquals(SentenceFault.SOUND_CUT, u.card("guid1", "")!!.toCard().fault)
            u.putCard(u.card("guid1", "")!!.toCard().restoreSentence().toRow(row.id))
            assertNull(u.card("guid1", "")!!.fault)
        }
        assertEquals("a copy was made before", 1, opener().backup.copies().size)
        assertEquals(emptyList<Any>(), errors)
    }

    @Test fun `from 2 to 3 - every line of every table is still there, and an answer can say where it comes from`() {
        val tables = schema(2).getJSONArray("entities").let { a -> (0 until a.length()).map(a::getJSONObject) }
        fun columns(e: JSONObject) = e.getJSONArray("fields").let { f -> (0 until f.length()).map(f::getJSONObject) }
        fun lines(read: (String) -> android.database.Cursor) = tables.associate { e ->
            val name = e.getString("tableName")
            name to read("SELECT ${columns(e).joinToString { "`${it.getString("columnName")}`" }} FROM `$name` ORDER BY rowid").use { c ->
                buildList { while (c.moveToNext()) add((0 until c.columnCount).map { if (c.isNull(it)) null else c.getString(it) }) }
            }
        }
        lateinit var before: Map<String, List<List<String?>>>
        createOld(2) { db ->
            // 3 lines in each table, every column filled; the third one keeps its empty columns empty.
            for (e in tables) for (n in 1..3) {
                val fields = columns(e).filter { n < 3 || it.optBoolean("notNull") }
                val values = fields.map { f -> when (f.getString("affinity")) { "TEXT" -> "'${f.getString("columnName")}$n'"; "BLOB" -> "x'0$n'"; "REAL" -> "$n.5"; else -> "$n" } }
                db.execSQL("INSERT INTO `${e.getString("tableName")}`(${fields.joinToString { "`${it.getString("columnName")}`" }}) VALUES(${values.joinToString()})")
            }
            before = lines { db.rawQuery(it, null) }
        }
        assertTrue(before.values.all { it.size == 3 })
        val db = openUser()
        io {
            assertEquals(before, lines { db.openHelper.readableDatabase.query(it) })
            assertEquals(4, db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type = 'trigger' AND (name LIKE 'journal_%' OR name LIKE 'plan_%')").use { it.count })
            val u = db.user()
            assertEquals(listOf(null, null, null), u.reviews().first().map { it.origin })
            val card = u.card("guid1", "")!!
            val line = u.answer(card.copy(reps = 9), ReviewLogRow(0, 0, 77, 3, 0, 1, origin = "tap"))
            assertEquals("tap", u.reviews().first().single { it.id == line }.origin)
            u.unanswer(card, line)
            assertEquals(card, u.card("guid1", "")); assertEquals(3, u.reviews().first().size)
        }
        assertEquals("a copy was made before", 1, opener().backup.copies().size)
        assertEquals(emptyList<Any>(), errors)
    }

    /** Table → column → type; a column without a default value must accept null. */
    private fun removed(old: JSONObject, new: JSONObject): List<String> {
        fun tables(s: JSONObject) = s.getJSONArray("entities").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.associate { e ->
            e.getString("tableName") to e.getJSONArray("fields").let { f -> (0 until f.length()).map { f.getJSONObject(it) }.associateBy { it.getString("columnName") } }
        } }
        val now = tables(new)
        val before = tables(old)
        return before.flatMap { (t, columns) -> columns.mapNotNull { (c, f) -> if (now[t]?.get(c)?.getString("affinity") == f.getString("affinity")) null else "$t.$c" } } +
            now.flatMap { (t, columns) -> if (t !in before) emptyList() else columns.filter { (c, f) -> c !in before.getValue(t) && f.optBoolean("notNull") && !f.has("defaultValue") }.map { "$t.${it.key} without a default" } }
    }

    @Test fun `the schema only grows`() {
        for (v in 1 until UserDb.VERSION) assertEquals(emptyList<String>(), removed(schema(v), schema(v + 1)))
        val s = schema(1)
        assertEquals(emptyList<String>(), removed(s, s))
        val cut = JSONObject(s.toString().replace("\"position_ms\"", "\"pos\""))
        assertTrue("the rule sees a renamed column", "progress.position_ms" in removed(s, cut))
        assertTrue("and one that old lines cannot have", "progress.pos without a default" in removed(s, cut))
    }

    @Test fun `a file from a newer version is refused and left alone`() {
        openUser().let { fill(it); it.close() }
        rawOpen(file).use { it.version = 9 }
        val result = io { opener().open() }
        assertTrue(result is Outcome.Fail)
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            assertEquals(9, db.version)
            db.rawQuery("SELECT COUNT(*) FROM progress", null).use { it.moveToFirst(); assertEquals(1, it.getInt(0)) }
        }
    }

    // ---- copies ----

    @Test fun `a copy holds everything, even while the app has the file open`() {
        val db = openUser()
        fill(db)
        val backup = opener().backup
        val copy = io { backup.copy() }
        copy.copyTo(context.getDatabasePath("copy.db"))
        assertEquals(dump(db), dump(openUser("copy.db")))
        io { assertNull("already done today", backup.daily()) }
        repeat(5) { now += 86_400_000; io { assertNotNull(backup.daily()) } }
        assertEquals(UserBackup.KEPT, backup.copies().size)
        fill(db, 2) // the copy has not changed the way the app writes
        assertEquals(emptyList<Any>(), errors)
    }

    @Test fun `copied before a migration, not otherwise`() {
        openUser().close()
        io {
            assertNull(opener().backup.beforeMigration(UserDb.VERSION))
            assertNotNull(opener().backup.beforeMigration(UserDb.VERSION + 1))
        }
    }

    @Test fun `a damaged file is set aside and the last copy comes back`() {
        val db = openUser()
        fill(db)
        val before = dump(db)
        io { opener().backup.copy() }
        db.close()
        val garbage = ByteArray(20_000) { 3 }
        file.writeBytes(garbage)
        assertEquals(before, dump(openUser()))
        assertTrue(errors.toString(), errors.any { it.kind == "user_db_damaged" })
        val aside = file.parentFile!!.listFiles()!!.single { ".aside-" in it.name && !it.name.endsWith("-wal") }
        assertArrayEquals("never deleted", garbage, aside.readBytes())
    }

    @Test fun `damaged without any copy - the app still opens`() {
        file.parentFile!!.mkdirs()
        file.writeBytes(ByteArray(20_000) { 3 })
        fill(openUser())
    }

    // ---- export ----

    @Test fun `export then import on another phone, twice, and with what is already there`() {
        val a = openUser("a.db"); val b = openUser("b.db")
        val (sa, sb) = settings("sa") to settings("sb")
        fill(a, 1); fill(a, 2)
        val media = File(context.filesDir, "media").apply { mkdirs() }
        File(media, "c1.jpg").writeText("image")
        val zip = ByteArrayOutputStream()
        io {
            sa.update { it.copy(theme = ThemeMode.DARK) }
            sa.putText("last_version", "12")
            UserExport(a, sa, media).write(zip, now).value()
        }
        val other = File(context.filesDir, "media2")
        io {
            b.runInTransaction {
                UserMerger(b).merge(UserBundle(
                    progress = listOf(ProgressRow("v1", 80, 100, true, 4, 1, 4), ProgressRow("mine", 5, 100, false, null, 1, 1)),
                    journal = listOf(JournalRow("2026-01-01", "listen", "v", 999, 1)),
                    plan = listOf(PlanRow(videoId = "p1", createdAt = 77)), cards = listOf(card(1, 500)), reviews = emptyList(),
                ))
            }
            val export = UserExport(b, sb, other)
            export.read(zip.toByteArray().inputStream()).value()
            val once = dump(b)
            export.read(zip.toByteArray().inputStream()).value()
            assertEquals("twice = once", once, dump(b))
            val u = b.user()
            val p = u.progress().first().associateBy { it.videoId }
            assertEquals("the furthest, and finished wins", 80L to true, p.getValue("v1").let { it.positionMs to it.done })
            assertEquals(setOf("v1", "v2", "mine"), p.keys)
            assertEquals(999, u.journal().first().single().seconds)
            assertEquals(listOf("p1", "p2"), u.planNow().map { it.videoId })
            assertEquals(77L, u.planNow().first().createdAt)
            assertEquals(u.rulesNow().single().id, u.planNow().last().ruleId)
            assertEquals("reviewed later here", 500L, u.card("g1", "l1")!!.lastReviewAt)
            assertEquals(2, u.reviews().first().size)
            assertEquals(ThemeMode.DARK, sb.current().theme)
            assertNull(sb.text("last_version"))
            assertEquals("image", File(other, "c1.jpg").readText())
        }
    }

    @Test fun `a file that is not an export changes nothing`() {
        val db = openUser()
        fill(db)
        val before = dump(db)
        io {
            val export = UserExport(db, settings(), File(context.filesDir, "m"))
            assertTrue(export.read("hello".byteInputStream()) is Outcome.Fail)
            val zip = ByteArrayOutputStream()
            java.util.zip.ZipOutputStream(zip).use { z ->
                z.putNextEntry(java.util.zip.ZipEntry("media/../../stolen.txt")); z.write(1); z.closeEntry()
                z.putNextEntry(java.util.zip.ZipEntry("user.json")); z.write("{\"format\":99,\"exportedAt\":1,\"user\":{}}".toByteArray())
            }
            assertTrue(export.read(zip.toByteArray().inputStream()) is Outcome.Fail)
        }
        assertFalse(File(context.filesDir.parentFile, "stolen.txt").exists() || File(context.filesDir, "stolen.txt").exists())
        assertEquals(before, dump(db))
    }

    // ---- plan, cards, settings ----

    @Test fun `the functions of Planner on the real table`() {
        val db = openUser()
        val today = LocalDate.of(2026, 12, 24)
        io {
            val u = db.user()
            u.changePlanItems(now) { Planner.keep(Planner.keep(it, "a", 1), "b", 2) }
            u.changePlanItems(now) { Planner.schedule(it, "a", today, today, now) }
            u.changePlanItems(now) { Planner.rollOver(it, today.plusDays(1)) }
            assertEquals(listOf("a" to "2026-12-25", "b" to null), u.planNow().map { it.videoId to it.day })
            u.changePlanItems(now) { Planner.keep(Planner.done(it, "a", today), "a", 3) }
            assertEquals(listOf("done", "todo", "todo"), u.planNow().map { it.state })
        }
    }

    @Test fun `a card goes through the database unchanged`() {
        val db = openUser()
        fill(db)
        io {
            val row = db.user().card("g1", "")!!
            assertEquals(row, row.toCard().toRow(row.id))
            SentenceFault.entries.forEach { assertEquals(it, row.toCard().setAside(it).toRow(row.id).toCard().fault) }
        }
    }

    @Test fun `settings changed at the same time are all kept`() {
        val s = settings()
        io {
            assertEquals("the phone's language until the person chooses", "fr", s.current().titleLanguage)
            assertTrue(s.importOnce("x", mapOf("theme" to "LIGHT")))
            assertFalse(s.importOnce("x", mapOf("theme" to "DARK")))
            coroutineScope {
                launch { s.update { it.copy(audioOnly = true) } }
                launch { s.update { it.copy(titleLanguage = null) } }
                launch { s.update { it.copy(speed = 2f) } }
            }
            val now = s.current()
            assertEquals(listOf(ThemeMode.LIGHT, true, null, 2f), listOf(now.theme, now.audioOnly, now.titleLanguage, now.speed))
        }
    }

    @Test fun `a damaged settings file is kept and the app starts`() {
        val f = File(context.filesDir, "datastore/settings.preferences_pb").apply { parentFile!!.mkdirs(); writeBytes(ByteArray(50) { 9 }) }
        val s = com.durus.app.data.settings.SettingsStore.open(context, scope) { errors += it }
        io { assertTrue(s.importOnce("durus.db", mapOf("theme" to "DARK"))); assertEquals(ThemeMode.DARK, s.current().theme) }
        assertEquals(50L, File(f.path + ".damaged").length())
        assertEquals("settings", errors.single().kind)
    }
}
