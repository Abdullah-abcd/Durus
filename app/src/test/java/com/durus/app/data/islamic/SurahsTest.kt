package com.durus.app.data.islamic

import org.junit.Assert.assertEquals
import org.junit.Test

class SurahsTest {
    private fun first(text: String) = Surahs.find(text).firstOrNull()

    @Test fun `a surah is found however its name is written`() {
        val all = mapOf(
            "fatiha" to 1, "Al-Fâtiha" to 1, "sourate al fatiha" to 1, "baqarah" to 2, "imran" to 3, "imrane" to 3, "Yassine" to 36, "ya sin" to 36, "yasin" to 36, "moulk" to 67, "al-Moulk" to 67,
            "kahf" to 18, "joumoua" to 62, "Joumou'a" to 62, "rahmane" to 55, "ar-Rahman" to 55, "al-rahman" to 55, "ikhlas" to 112, "nas" to 114, "taha" to 20, "ta-ha" to 20, "kawthar" to 108, "kaouthar" to 108,
            "chams" to 91, "duha" to 93, "douha" to 93, "waqia" to 56, "abasa" to 80, "ankabout" to 29, "sad" to 38, "18" to 18, "sourate 36" to 36, "١٨" to 18,
            "الكهف" to 18, "كهف" to 18, "سورة الملك" to 67, "يس" to 36, "ص" to 38, "ق" to 50, "الأعراف" to 7, "الاعراف" to 7,
        )
        assertEquals(all, all.mapValues { first(it.key) })
    }
    @Test fun `each surah is found first by its own name`() {
        for ((i, n) in Surahs.names.withIndex()) { assertEquals(n.second, i + 1, first(n.second)); assertEquals(n.first, i + 1, first(n.first)) }
    }
    @Test fun `nothing for what is not a surah`() {
        for (t in listOf("", " ", "-", "0", "115", "sourate", "zzz", "99999999999999")) assertEquals(t, emptyList<Int>(), Surahs.find(t))
    }
    @Test fun `in Explorer, only the beginning of a name`() {
        assertEquals(18, Surahs.named("kahf").first()); assertEquals(emptyList<Int>(), Surahs.named("ka")); assertEquals(emptyList<Int>(), Surahs.named("ahf")); assertEquals(emptyList<Int>(), Surahs.named("tawhid"))
    }
    @Test fun `the whole surah rather than a passage`() {
        val videos = listOf("سورة الكهف" to 90L, "سورة الكهف كاملة" to 1_800L, "سورة مريم" to 3_000L)
        assertEquals(1_800L, Surahs.longest(videos, 18, { it.first }, { it.second })?.second); assertEquals(null, Surahs.longest(videos, 2, { it.first }, { it.second }))
    }
}
