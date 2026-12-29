package com.durus.app.data.repo

import com.durus.app.data.model.QueueItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SurahChainTest {
    private fun item(n: Int) = QueueItem("v$n", "سورة", "قناة", 900, "c1")
    private fun next(n: Int, saved: Set<Int> = emptySet(), asked: MutableList<Int> = ArrayList(), search: ((Int) -> QueueItem?)?) =
        runBlocking { SurahChain.next(n, { m -> item(m).takeIf { m in saved } }, search?.let { s -> { m -> asked += m; s(m) } })?.first }

    @Test fun `the next one in the order of the book, and nothing after the last`() {
        assertEquals(3, next(2) { item(it) }); assertEquals(114, next(113) { item(it) }); assertNull(next(114) { item(it) })
    }
    @Test fun `what is not found is passed over`() {
        assertEquals(5, next(2) { if (it < 5) null else item(it) })
        assertNull(next(112) { null })
    }
    @Test fun `the phone first, and without internet the phone only`() {
        val asked = ArrayList<Int>()
        assertEquals(3, next(2, setOf(3), asked) { item(it) }); assertEquals(emptyList<Int>(), asked)
        assertEquals(36, next(2, setOf(1, 36), search = null)); assertNull(next(36, setOf(1, 36), search = null))
    }
    @Test fun `YouTube does not answer, or nothing for a long time - it stops rather than jump far`() {
        assertNull(next(2, setOf(36)) { throw java.io.IOException("no answer") })
        val asked = ArrayList<Int>()
        assertNull(next(2, asked = asked) { null }); assertEquals((3..10).toList(), asked)
    }
    @Test fun `what he does not have is passed over without asking, however long the gap`() {
        val asked = ArrayList<Int>()
        val found = runBlocking { SurahChain.next(2, { null }, { m -> asked += m; item(m) }, known = setOf(1, 2, 50))?.first }
        assertEquals(50, found); assertEquals(listOf(50), asked)
        assertNull(runBlocking { SurahChain.next(50, { null }, { item(it) }, known = setOf(50)) })
    }
    @Test fun `the name of the list says the surah and the reciter`() {
        val list = SurahChain.list("'Abd ar-Rahmân As-Soudays", 18, item(18))
        assertEquals(18 to "'Abd ar-Rahmân As-Soudays", SurahChain.read(list.key)); assertEquals("v18", list.current!!.videoId)
        for (key in listOf("v:abc", "quran:", "quran:0:x", "quran:115:x", "quran:2:")) assertNull(key, SurahChain.read(key))
    }
}
