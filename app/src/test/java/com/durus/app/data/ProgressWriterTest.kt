package com.durus.app.data

import android.database.sqlite.SQLiteConstraintException
import com.durus.app.data.userdb.PlayingList
import com.durus.app.data.userdb.ProgressRule
import com.durus.app.data.userdb.ProgressWriter
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.schema.ListKind
import com.durus.app.data.userdb.schema.PlanRow
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.core.player.PlayableVideo
import com.durus.core.player.PlaybackSession
import com.durus.core.player.QueueKind
import com.durus.core.player.SaveCause
import com.durus.core.player.SavedPosition
import com.durus.core.player.Sample
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** D3 and the data half of D4. */
class ProgressWriterTest : DataTest() {
    private data class V(override val videoId: String) : PlayableVideo {
        override val channelId = "UC1"; override val title = "Leçon $videoId"; override val durationSec = 100
    }

    private fun writer(db: UserDb) = ProgressWriter(db, scope, { errors += it }, { ZoneId.of("Europe/Paris") })
    private fun tick(id: String, pos: Long, cause: SaveCause = SaveCause.Tick, listened: Long = 0, dur: Long = 100_000) = Sample(id, pos, dur, cause, listened, now++)
    private fun session(vararg ids: String, index: Int = 0) = PlaybackSession(ids.map(::V), index, QueueKind.Plain, 42, 1.5f)
    private val list = PlayingList("pl:a", ListKind.PLAYLIST, "Liste")

    @Test fun `a thousand samples in disorder end in the exact state`() {
        val db = openUser()
        val writer = writer(db)
        val random = Random(3)
        val causes = listOf(SaveCause.Tick, SaveCause.Tick, SaveCause.Tick, SaveCause.Pause, SaveCause.Seek, SaveCause.Restart, SaveCause.Done)
        val samples = List(1000) {
            val dur = if (random.nextInt(9) == 0) 0L else random.nextLong(1_000, 200_000)
            Sample("v${random.nextInt(8)}", random.nextLong(-50, 200_000), dur, causes.random(random), random.nextLong(0, 12_000), now + random.nextLong(0, 5_000_000))
        }
        val expected = HashMap<String, ProgressRow>()
        samples.forEach { writer.save(it); expected[it.videoId] = ProgressRule.apply(expected[it.videoId], it) }
        io {
            assertEquals(0, writer.flush())
            assertEquals(expected, db.user().progress().first().associateBy { it.videoId })
            val listened = db.user().journal().first().filter { it.type == "listen" }.sumOf { it.seconds }.toLong()
            assertEquals("no second is lost between two lines", samples.sumOf { it.listenedMs } / 1000, listened)
        }
        assertEquals(emptyList<Any>(), errors)
    }

    @Test fun `from many threads, each video keeps its order and the journal only grows`() {
        val db = openUser()
        val writer = writer(db)
        io {
            val seen = ArrayList<Int>()
            val watch = launch { db.user().journal().collect { j -> seen += j.sumOf { it.seconds } } }
            (0 until 10).map { v -> launch { for (i in 1..100) writer.save(Sample("v$v", i * 500L, 100_000, SaveCause.Tick, 500, 1_790_000_000_000 + i)) } }.forEach { it.join() }
            writer.flush()
            db.user().progress().first().forEach { assertEquals(50_000L, it.positionMs) }
            assertEquals(500, db.user().journal().first().sumOf { it.seconds })
            watch.cancel()
            assertEquals(seen.sorted(), seen)
        }
    }

    @Test fun `the place does not go back by itself, and finished stays finished`() {
        val db = openUser()
        val writer = writer(db)
        suspend fun after(s: Sample): SavedPosition { writer.save(s); return writer.load(s.videoId)!! }
        io {
            assertNull(writer.load("a"))
            assertEquals(SavedPosition(50_000, false), after(tick("a", 50_000)))
            assertEquals("a late or false 0:00", SavedPosition(50_000, false), after(tick("a", 0)))
            assertEquals("the small step back of a pause", SavedPosition(45_000, false), after(tick("a", 45_000, SaveCause.Pause)))
            assertEquals(SavedPosition(5_000, false), after(tick("a", 5_000, SaveCause.Seek)))
            assertEquals(SavedPosition(90_000, true), after(tick("a", 90_000)))
            val doneAt = db.user().progressOf("a").first()!!.doneAt
            assertEquals(SavedPosition(100_000, true), after(tick("a", 100_000, SaveCause.Done)))
            assertEquals(SavedPosition(20_000, true), after(tick("a", 20_000, SaveCause.Seek)))
            assertEquals("the first time counts", doneAt, db.user().progressOf("a").first()!!.doneAt)
            assertEquals(SavedPosition(0, false), after(tick("a", 0, SaveCause.Restart)))
            assertEquals("an unknown length changes nothing", 100_000L, after(tick("a", 1_000, dur = 0)).let { db.user().progressOf("a").first()!!.durationMs })
            assertEquals(1, db.user().journal().first().count { it.type == "lesson_done" })
        }
    }

    @Test fun `the end of a lesson moves the list, the plan and the journal together`() {
        val db = openUser()
        val writer = writer(db)
        io {
            db.user().insertPlan(PlanRow(videoId = "a", createdAt = 1))
            writer.saveSession(list, session("a", "b", "c"), now)
            writer.save(tick("a", 1_000))
            writer.flush()
            assertEquals("a", db.user().toContinue(9).first().single().videoId)
            assertEquals("Leçon a", db.user().toContinue(9).first().single().videoTitle)
            writer.save(tick("a", 100_000, SaveCause.Done))
            writer.saveSession(list, session("a", "b", "c", index = 0), now) // the session of a player still on the finished lesson
            writer.flush()
            assertEquals("b", db.user().toContinue(9).first().single().videoId)
            assertEquals("done", db.user().planNow().single().state)
            writer.saveSession(list, session("a", "b", "c", index = 2), now)
            writer.save(tick("c", 100_000, SaveCause.Done))
            writer.saveSession(list, session("a", "b", "c", index = 2), now)
            writer.flush()
            assertEquals("finished: never back in Continue (A8)", emptyList<Any>(), db.user().toContinue(9).first())
            writer.save(tick("c", 0, SaveCause.Restart))
            writer.flush()
            assertEquals("started again on purpose", "c", db.user().toContinue(9).first().single().videoId)
            val saved = writer.loadSession()!!
            assertEquals(listOf(listOf("a", "b", "c"), 2, 42L, 1.5f, list), listOf(saved.videoIds, saved.index, saved.lastPlayId, saved.speed, saved.list))
        }
        assertEquals(emptyList<Any>(), errors)
    }

    @Test fun `SQLite itself refuses to shorten the journal or to plan a video twice`() {
        val db = openUser()
        val writer = writer(db)
        io {
            writer.save(tick("a", 9_000, listened = 9_000)); writer.flush()
            val sql = db.openHelper.writableDatabase
            for (bad in listOf("UPDATE journal SET seconds = 1", "DELETE FROM journal", "UPDATE journal SET day = '2020-01-01'")) assertThrows(bad, SQLiteConstraintException::class.java) { sql.execSQL(bad) }
            sql.execSQL("UPDATE journal SET seconds = seconds + 1")
            db.user().insertPlan(PlanRow(videoId = "a", createdAt = 1))
            assertThrows(SQLiteConstraintException::class.java) { db.user().insertPlan(PlanRow(videoId = "a", createdAt = 2)) }
            db.user().insertPlan(PlanRow(videoId = "a", createdAt = 2, state = "done"))
        }
    }

    @Test fun `phone full - no crash, the person is told, nothing is lost`() {
        val db = openUser()
        val writer = writer(db)
        io {
            writer.save(tick("a", 5_000)); writer.flush()
            val sql = db.openHelper.writableDatabase
            fun pages(max: Int) { sql.beginTransaction(); sql.query("PRAGMA max_page_count = $max").use { it.moveToFirst() }; sql.endTransaction() } // on the connection that writes
            pages(1)
            var n = 0
            while (errors.isEmpty() && n < 3000) { writer.save(tick("video-with-a-rather-long-name-${n++}", 1_000, listened = 2_000)); if (n % 50 == 0) writer.flush() }
            assertTrue("the disk never got full", errors.isNotEmpty())
            assertTrue(errors.toString(), errors.all { com.durus.app.core.BackgroundErrors.isStorageFull(it.error!!) })
            for (i in 1..30) writer.save(tick("a", 5_000 + i * 10_000L / 5, listened = 2_000))
            assertTrue(writer.flush() > 0)
            assertEquals("read from what waits", 65_000L, writer.load("a")!!.posMs)
            pages(1_000_000)
            assertEquals(0, writer.flush())
            assertEquals(65_000L, db.user().progressOf("a").first()!!.positionMs)
            assertEquals(n + 1, db.user().progress().first().size)
            assertEquals((n + 30) * 2, db.user().journal().first().filter { it.type == "listen" }.sumOf { it.seconds })
        }
    }

    @Test fun `a stopped writer makes nobody wait`() {
        val db = openUser()
        val writer = writer(db)
        io { writer.flush() }
        scope.cancel()
        assertThrows(kotlinx.coroutines.CancellationException::class.java) { io { kotlinx.coroutines.withTimeout(5_000) { writer.load("a") } } }
        writer.save(tick("a", 1))
    }

    @Test fun `Room refuses the main thread`() {
        val db = openUser()
        assertThrows(IllegalStateException::class.java) { db.user().planNow() }
        assertFalse(db.isMainThreadAllowed())
    }

    private fun UserDb.isMainThreadAllowed() = runCatching { user().session() }.isSuccess
}
