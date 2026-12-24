package com.durus.app.player

import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.player2.NewPipeEngine
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** What joins the new player to the old data until lots B6 and B8. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class OldDataAdaptersTest {
    @get:Rule val folder = TemporaryFolder()

    private var asked = 0
    private var answer: Outcome<NewPipeEngine.About> = Outcome.Ok(NewPipeEngine.About(STRANGER, "Song", 200))
    private val saved = mutableMapOf<String, String>()
    private val seen = mutableMapOf<String, String>()
    private val catalog = LegacyCatalog({ mapOf(SCHOLAR to "Sheikh One") }, { seen[it] }, { saved[it] }, { asked++; answer })

    private fun allowed(item: QueueItem, tapped: Boolean = true) = runBlocking { catalog.authorize(item, tapped) } is Outcome.Ok

    @Test fun `a lesson of the white list plays without asking YouTube`() {
        assertTrue(allowed(lesson("aaaaaaaaaaa", channelId = SCHOLAR)))
        assertTrue("known by its name only", allowed(lesson("bbbbbbbbbbb", name = " sheikh one ")))
        seen["ccccccccccc"] = SCHOLAR
        assertTrue("seen in a list", allowed(lesson("ccccccccccc")))
        assertEquals(0, asked)
    }

    @Test fun `a video of another channel never plays`() {
        assertFalse(allowed(lesson("aaaaaaaaaaa", channelId = STRANGER)))
        assertFalse("the name does not help a known other channel", allowed(lesson("ddddddddddd", name = "Sheikh One", channelId = STRANGER)))
        assertFalse("shared link", allowed(lesson("bbbbbbbbbbb")))
        assertEquals(1, asked)
        assertFalse("not tapped: refused without a request", allowed(lesson("ccccccccccc"), tapped = false))
        assertEquals(1, asked)
    }

    @Test fun `no answer is not a refusal for ever`() {
        answer = Outcome.Fail(Failure("net", "no network"))
        assertFalse(allowed(lesson("aaaaaaaaaaa")))
        answer = Outcome.Ok(NewPipeEngine.About(SCHOLAR, "Lesson", 200))
        assertTrue(allowed(lesson("aaaaaaaaaaa")))
    }

    @Test fun `a lesson saved on the phone still plays when its channel leaves the list`() {
        saved["aaaaaaaaaaa"] = STRANGER; saved["bbbbbbbbbbb"] = ""
        assertTrue(allowed(lesson("aaaaaaaaaaa")))
        assertTrue("saved by an old version", allowed(lesson("bbbbbbbbbbb")))
        assertFalse("it does not open the whole channel", allowed(lesson("ccccccccccc")))
    }

    @Test fun `a lesson almost finished starts again at the beginning`() = runBlocking {
        var place: Pair<Long, Long>? = 40_000L to 60_000L
        val progress = LegacyProgress({ _, _, _, _ -> }, { place }, { null })
        assertFalse(progress.load("a")!!.done)
        place = 58_000L to 60_000L; assertTrue(progress.load("a")!!.done)
        place = 5_000L to 0L; assertFalse("length unknown", progress.load("a")!!.done)
        place = null; assertNull(progress.load("a"))
    }

    @Test fun `the list comes back after the app was closed, and a broken file is not a crash`() {
        val file = File(folder.root, "player_session.json")
        val session = SessionFile(file, CoroutineScope(Dispatchers.Unconfined))
        assertNull(session.load())
        session.save(QueueContext("pl:x", "Series", listOf(lesson("aaaaaaaaaaa"), lesson("bbbbbbbbbbb")), 1), 7)
        val kept = session.load()
        assertNotNull(kept)
        assertEquals("bbbbbbbbbbb", kept!!.list.current!!.videoId); assertEquals(7L, kept.lastPlayId)
        file.writeText("{\"key\":")
        assertNull(session.load())
    }

    @Test fun `after a single lesson, its series, looked for once, else the best recommendation`() = runBlocking {
        val one = lesson("aaaaaaaaaaa"); val two = lesson("bbbbbbbbbbb"); val other = lesson("ccccccccccc")
        var looks = 0
        var found: Outcome<QueueContext?> = Outcome.Fail(Failure("net", "no network"))
        val after = AfterLesson { looks++; found }
        after.recommended = listOf(one, other)
        assertEquals("ccccccccccc", after.next(AfterLesson.single(one))!!.ctx.current!!.videoId)
        found = Outcome.Ok(QueueContext("pl:x", "Series", listOf(one, two), 1))
        val next = after.next(AfterLesson.single(one))!!
        assertEquals(Playback.UpNextKind.SERIES, next.kind); assertEquals("bbbbbbbbbbb", next.ctx.current!!.videoId)
        after.next(AfterLesson.single(one))
        assertEquals("the failure was not remembered, the answer was", 2, looks)
    }

    private fun lesson(id: String, name: String = "", channelId: String = "") = QueueItem(id, "Lesson", name, 60, channelId)

    private companion object { const val SCHOLAR = "UCscholar"; const val STRANGER = "UCstranger" }
}
