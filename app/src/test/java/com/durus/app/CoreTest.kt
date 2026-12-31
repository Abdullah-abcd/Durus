package com.durus.app

import com.durus.app.core.*
import com.durus.app.core.LinkState.Link
import com.durus.app.data.db.TextStore
import com.durus.app.data.db.VideoColumns
import com.durus.app.data.model.Video
import com.durus.app.data.repo.PlaylistMemory
import com.durus.app.data.repo.SeenClips
import com.durus.app.data.source.WhitelistGuard
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SerialWriterTest {
    @Test fun orderIsKeptAndAFailureStopsNothing() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val errors = ArrayList<Throwable>()
        val w = SerialWriter(scope) { errors += it }
        var saved = ""
        repeat(500) { w.submit { saved = "playing" }; w.submit { if (it == 3) error("disk") ; saved = "finished" } }
        assertEquals("finished", w.read { saved })
        assertEquals(1, errors.size)
        assertNull(w.read<String> { error("x") })
        assertEquals("finished", w.read { saved })
        scope.cancel()
    }
}

class StorageTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun reportsStayUntilReceived() {
        val dir = tmp.newFolder()
        val q = ReportQueue(dir)
        assertTrue(q.add("crash", "one")); assertTrue(q.add("diag", "two"))
        assertFalse(q.flush { _, _ -> ReportQueue.Outcome.LATER })
        val seen = ArrayList<String>()
        // The app was closed meanwhile.
        assertTrue(ReportQueue(dir).flush { k, t -> seen += "$k:$t"; ReportQueue.Outcome.SENT })
        assertEquals(listOf("crash:one", "diag:two"), seen)
        assertEquals(0, q.size())
    }

    @Test fun refusedReportNeverBlocksTheOthers() {
        val q = ReportQueue(tmp.newFolder())
        q.add("diag", "bad"); q.add("diag", "good")
        val sent = ArrayList<String>()
        q.flush { _, t -> if (t == "bad") ReportQueue.Outcome.REFUSED else { sent += t; ReportQueue.Outcome.SENT } }
        assertEquals(listOf("good"), sent)
        assertEquals(1, q.size()) // removed only once received
    }

    @Test fun aCrashIsWrittenWhileTheNetworkIsSlow() {
        val q = ReportQueue(tmp.newFolder()); q.add("diag", "slow")
        val sending = java.util.concurrent.CountDownLatch(1); val end = java.util.concurrent.CountDownLatch(1)
        val t = Thread { q.flush { _, _ -> sending.countDown(); end.await(); ReportQueue.Outcome.SENT } }.apply { start() }
        sending.await()
        val writer = Thread { q.add("crash", "now") }.apply { start(); join(5_000) }
        assertFalse(writer.isAlive); end.countDown(); t.join()
        val left = ArrayList<String>(); q.flush { _, x -> left += x; ReportQueue.Outcome.SENT }
        assertEquals(listOf("now"), left)
    }

    @Test fun onlyTheRealServerCountsAsReceived() {
        val q = ReportQueue(tmp.newFolder())
        assertTrue(q.isReceipt("""{"id":"x","time":1,"event":"message","topic":"t","message":"hi"}"""))
        assertFalse(q.isReceipt("<html>Wi-Fi login</html>")); assertFalse(q.isReceipt(""))
    }

    @Test fun tooManyReportsKeepTheCrash() {
        val q = ReportQueue(tmp.newFolder(), max = 5)
        q.add("crash", "important"); repeat(30) { q.add("diag", "$it") }
        val got = ArrayList<String>()
        q.flush { _, t -> got += t; ReportQueue.Outcome.SENT }
        assertEquals(listOf("important", "26", "27", "28", "29"), got)
    }

    @Test fun twoWritersLoseNothing() {
        val map = java.util.concurrent.ConcurrentHashMap<String, String>()
        val s = TextStore({ map[it] }, { k, v -> map[k] = v })
        List(8) { Thread { repeat(1000) { s.update("n") { ((it?.toInt() ?: 0) + 1).toString() } } }.apply { start() } }.forEach { it.join() }
        assertEquals("8000", s.get("n"))
        s.update("n") { null }; assertEquals("8000", s.get("n"))
    }

    @Test fun seenClipsStayBounded() {
        var l: String? = null
        repeat(700) { l = SeenClips.with(l, "id$it") }
        l = SeenClips.with(l, "id650")
        val ids = l.split(',')
        assertEquals(600, ids.size); assertEquals("id650", ids.last()); assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun boundedMapForgetsTheLeastUsed() {
        val m = BoundedMap<String, Int>(2)
        m["a"] = 1; m["b"] = 2; m["a"]; m["c"] = 3
        assertEquals(1, m["a"]); assertNull(m["b"]); assertEquals(2, m.size)
    }
}

class CrashRepairTest {
    @Test fun oneCrashChangesNothing() {
        val one = CrashRepair.quickCrashes(0, lastStart = 1_000, crashAt = 5_000)
        assertFalse(CrashRepair.mustRepair(one))
        assertTrue(CrashRepair.mustRepair(CrashRepair.quickCrashes(one, 10_000, 12_000)))
        assertEquals(0, CrashRepair.quickCrashes(1, 10_000, 5_000)) // an old crash, the last run went well
        assertEquals(0, CrashRepair.quickCrashes(1, 10_000, 100_000)) // long after the start
        assertEquals(0, CrashRepair.quickCrashes(1, 10_000, null))
    }
}

class LinkStateTest {
    @Test fun aShortCutIsNotShown() {
        val s = LinkState(true)
        s.onLink(Link.VERIFIED); s.onLink(Link.NONE)
        assertTrue(s.online); assertTrue(s.mustCheck)
        assertTrue("the same network is back", s.onLink(Link.VERIFIED))
        assertFalse(s.afterGrace(false)); assertTrue(s.online)
    }

    @Test fun hotelWifiIsOfflineUntilItWorks() {
        val s = LinkState(true)
        s.onLink(Link.UNVERIFIED); s.afterGrace(answers = false); assertFalse(s.online)
        assertTrue(s.onLink(Link.VERIFIED)); assertTrue(s.online)
    }

    @Test fun androidUnsureButItWorks() {
        val s = LinkState(true)
        s.onLink(Link.UNVERIFIED)
        assertTrue(s.afterGrace(answers = true)); assertTrue(s.online); assertFalse(s.mustCheck)
        s.onLink(Link.NONE); assertFalse(s.afterGrace(answers = true)); assertFalse(s.online)
    }
}

class DataRulesTest {
    private val list = List(334) { "UC$it" }

    @Test fun badListIsRefused() {
        assertFalse(WhitelistGuard.accepts(list, emptyList()))
        assertFalse(WhitelistGuard.accepts(emptyList(), emptyList()))
        assertFalse(WhitelistGuard.accepts(list, list.take(200)))
        assertFalse("other channels", WhitelistGuard.accepts(list, List(334) { "XX$it" }))
        assertFalse("repeated", WhitelistGuard.accepts(emptyList(), List(300) { "same" }))
        assertTrue(WhitelistGuard.accepts(list, list.take(320)))
        assertTrue(WhitelistGuard.accepts(list, list + "new"))
        assertTrue("first list", WhitelistGuard.accepts(emptyList(), list))
    }

    @Test fun aVideoOnlyLearnsWhatIsKnown() {
        val poor = VideoColumns.toUpdate(Video("a", "Title", "UC1", "Name", publishedAt = 0, durationSec = 0))
        assertFalse("published" in poor); assertFalse("duration" in poor); assertFalse("short" in poor)
        val rich = VideoColumns.toUpdate(Video("a", "", "", "", publishedAt = 5, durationSec = 60, isShort = true))
        assertEquals(mapOf<String, Any>("published" to 5L, "duration" to 60L, "short" to 1), rich)
    }

    @Test fun noPlaylistIsAskedAgainAfterAWeek() {
        val day = 86_400_000L
        val none = PlaylistMemory.write(null, null, 100 * day)
        assertEquals(PlaylistMemory.Known.None, PlaylistMemory.read(none, 106 * day))
        assertNull(PlaylistMemory.read(none, 108 * day))
        assertNull("old note without date", PlaylistMemory.read("-", 100 * day))
        assertNull(PlaylistMemory.read(null, 0))
        assertEquals(PlaylistMemory.Known.Found("u", "n"), PlaylistMemory.read(PlaylistMemory.write("u", "n", 0), 999 * day))
    }

    @Test fun links() {
        assertEquals(LinkGate.Answer.PLAY, LinkGate.check("UC1", list.toSet()))
        assertEquals(LinkGate.Answer.NOT_IN_DURUS, LinkGate.check("UCother", list.toSet()))
        assertEquals(LinkGate.Answer.UNKNOWN, LinkGate.check("", list.toSet()))
        assertEquals(LinkGate.Answer.UNKNOWN, LinkGate.check("UC1", emptySet()))
        assertEquals("the published catalogue knows this lesson", LinkGate.Answer.PLAY, LinkGate.check("UCnew", list.toSet(), published = true))
        assertTrue(LinkGate.isNew(false, false)); assertFalse(LinkGate.isNew(true, false)); assertFalse(LinkGate.isNew(false, true))
    }

    @Test fun fullPhoneIsRecognised() {
        assertTrue(BackgroundErrors.isStorageFull(RuntimeException(java.io.IOException("write failed: ENOSPC (No space left on device)"))))
        assertFalse(BackgroundErrors.isStorageFull(java.io.IOException("timeout")))
    }
}
