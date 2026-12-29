package com.durus.app

import com.durus.app.data.islamic.SurahPick
import com.durus.app.data.islamic.Surahs
import org.junit.Assert.*
import org.junit.Test

class SurahPickTest {
    private val surahs = Surahs.names.map { it.first }
    private val all = listOf("ماهر بن حمد المعيقلي", "عبد الرحمن بن عبد العزيز السديس", "علي بن عبد الرحمن الحذيفي", "أحمد بن علي الحذيفي")
    private fun ok(title: String, n: Int, seconds: Long, reciter: String = all[0], channel: String = "قناة") =
        SurahPick.accepts(title, channel, seconds, n, surahs, reciter, all)

    @Test fun wholeSurahByHim() {
        assertTrue(ok("سورة الكهف كاملة | ماهر المعيقلي", 18, 1500))
        assertTrue(ok("سُورَةُ الْكَهْفِ", 18, 1500, channel = "الشيخ ماهر المعيقلي"))
    }

    @Test fun nothingUncertain() {
        assertFalse(ok("سورة الكهف | ماهر المعيقلي", 18, 200)) // too short for the whole surah
        assertFalse(ok("ما تيسر من سورة الكهف ماهر المعيقلي", 18, 1500))
        assertFalse(ok("سورة الكهف", 18, 1500)) // nobody named
        assertFalse(ok("سورة الكهف عبد الرحمن السديس", 18, 1500, channel = "الشيخ ماهر المعيقلي"))
        assertFalse(ok("سورة البقرة وآل عمران ماهر المعيقلي", 2, 7000))
        // « عبد الرحمن » is a name, not surah 55.
        assertFalse(ok("تلاوة الشيخ عبد الرحمن السديس", 55, 700, reciter = all[1]))
        // Two reciters called الحذيفي.
        assertFalse(ok("سورة الكهف أحمد الحذيفي", 18, 1500, reciter = all[2]))
        // Wrong matches seen on YouTube on 29 Dec 2026.
        assertFalse(ok("سورة يوسف 1 - 57 | تراويح ليلة 16 | ماهر المعيقلي", 12, 1400))
        assertFalse(ok("سورة ق ١ - ٣٠ | ماهر المعيقلي", 50, 580))
        assertFalse(ok("تلاوة مغرب - سورة الضحى، والتين - ماهر المعيقلي", 93, 219))
        assertFalse(ok("سورة القدر | أحمد الحذيفي - ماهر المعيقلي", 97, 37))
        assertFalse(ok("سورة الضحى-الشيخ ماهر المعيقلي-رواية قالون", 93, 63))
        assertFalse(ok("تلاوة فواتح سورة الفتح - ماهر المعيقلي", 48, 412))
        assertFalse(ok("أداء بديع لفـواتح سـورة الحجرات ماهر المعيقلي", 49, 600))
    }

    @Test fun datesAreNotVerses() {
        assertTrue(ok("سورة الأنبياء ماهر المعيقلي 15-11-1438هـ", 21, 1100))
    }
}
