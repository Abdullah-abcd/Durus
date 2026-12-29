package com.durus.app

import com.durus.app.data.model.QueueItem
import com.durus.app.data.repo.QuranRules
import com.durus.app.data.repo.Reciter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What both pages of the Qur'an decide the same way. */
class QuranRulesTest {
    private val part = Reciter("part", "part", "عبد الرحمن السديس", setOf("c1"), known = setOf(18))
    private val full = Reciter("full", "full", "ماهر المعيقلي", setOf("c2"), known = (1..114).toSet())
    private val all = listOf(part, full)
    private fun item(id: String) = QueueItem(id, "سورة الكهف | ماهر المعيقلي", "قناة", 1500, "c2")

    @Test fun `the chosen one, else the last heard, else the one who has the most`() {
        assertEquals(part, QuranRules.pick(all, "part", "full"))
        assertEquals(part, QuranRules.pick(all, null, "part"))
        assertEquals(full, QuranRules.pick(all, "gone", null))
    }

    @Test fun `who else is asked when he has none`() = runBlocking {
        val asked = ArrayList<String>()
        val instead = QuranRules.instead(all, part, 3)
        assertEquals(full, instead)
        val (who, found) = QuranRules.find(part, instead, 3, { r, _ -> asked += r.key; if (r == full) item("x") else null })
        assertEquals(listOf("part", "full"), asked); assertEquals(full, who); assertEquals("x", found?.videoId)
        assertNull(QuranRules.find(part, null, 3, { _, _ -> null }).second)
    }

    @Test fun `the phone's own recitation, only from his channels and only the sure one`() {
        assertEquals("a", QuranRules.here(listOf(item("a")), full, 18, all) { it }?.videoId)
        assertNull(QuranRules.here(listOf(item("a")), part, 18, all) { it })
        assertNull(QuranRules.here(listOf(item("a")), full, 19, all) { it })
    }
}
