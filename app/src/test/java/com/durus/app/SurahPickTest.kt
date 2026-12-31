package com.durus.app

import com.durus.app.data.islamic.SurahPick
import org.junit.Assert.*
import org.junit.Test

class SurahPickTest {
    private val all = listOf("ماهر بن حمد المعيقلي", "عبد الرحمن بن عبد العزيز السديس", "علي بن عبد الرحمن الحذيفي", "أحمد بن علي الحذيفي")
    private fun ok(title: String, n: Int, seconds: Long, reciter: String = all[0], channel: String = "قناة") =
        SurahPick.accepts(title, channel, seconds, n, reciter, all)

    /** A length that is right for the whole surah. */
    private fun seconds(n: Int) = mapOf(2 to 7_000L, 14 to 900L, 18 to 1_800L, 25 to 1_000L, 36 to 900L, 47 to 700L, 48 to 700L, 50 to 500L, 59 to 500L, 67 to 420L, 75 to 200L)[n] ?: 900L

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

    /** Praise in a title is not a piece: this whole surah was found on 29 Dec 2026. */
    @Test fun praiseIsNotAPiece() {
        assertTrue(ok("سـورة يُوسُف كاملة | من الشيخ د. ماهر المعيقلي بتدبُر", 12, 1747))
        assertFalse(ok("سورة الفتح ، الحجرات ، ق كاملة ماهر المعيقلي", 48, 1306))
    }

    @Test fun datesAreNotVerses() {
        assertTrue(ok("سورة الأنبياء ماهر المعيقلي 15-11-1438هـ", 21, 1100))
    }

    /** Titles the former filter was built against: a long video, his name on it, and still not the surah. */
    @Test fun trickyTitles() {
        val him = " | ماهر المعيقلي"
        val yes = listOf("سورة الكهف" to 18, "سُورَةُ الْكَهْفِ كاملة" to 18, "سورة الملك (67)" to 67, "سورة البقرة كاملة 286 آية" to 2, "سورة ق 1445/9/21" to 50, "سورة محمد" to 47)
        for ((title, n) in yes) assertTrue(title, ok(title + him, n, seconds(n)))
        val no = listOf(
            "سورة الكهف | الشيخ ابراهيم الأخضر" to 14, "سورة محمد - محمد السبيل" to 48,
            "سورة الكهف من آية 1 إلى 10" to 18, "ما تيسر من سورة الكهف" to 18, "من سورة الكهف" to 18, "مقطع مؤثر من سورة الكهف" to 18, "أواخر سورة الكهف" to 18,
            "آخر سورة الحشر" to 59, "سورة البقرة آية الكرسي" to 2, "سورة الكهف الآيات 1-10" to 18, "خواتيم سورة البقرة" to 2,
            "سورة الكهف و مريم" to 18, "سورة الملك و الكهف" to 18, "سورة الملك والقلم" to 67, "سورة الفرقان، الشعراء" to 25, "سورة يس و سورة الرحمن" to 36, "سور الملك" to 67,
            "تفسير سورة الكهف" to 18, "فضل سورة الكهف" to 18, "خطبة الجمعة: سورة القيامة" to 75, "سورة الكهف مكررة للحفظ" to 18, "المصحف المعلم سورة الملك للأطفال" to 67,
            "سورة البقرة 1-141" to 2, "سورة الكهف ١-٥٠" to 18, "سورة الكهف من 1 الى 50" to 18, "سورة البقرة الجزء الأول" to 2, "سورة البقرة (1)" to 2,
            "سورة الملك - القلم" to 67, "سورة الفرقان | الشعراء" to 25, "سورة الكهف part 2" to 18,
        )
        for ((title, n) in no) assertFalse(title, ok(title + him, n, seconds(n)))
    }

    /** A tester's titles of 29 Dec 2026: each was taken, and preferred when longest. */
    @Test fun repeatedPartialOrSeveral() {
        val him = " | ماهر المعيقلي"
        val no = listOf(
            "سورة الإخلاص ١٠ مرات" to 112, "سورة الإخلاص (100 مرة)" to 112, "سورة الإخلاص عشر مرات" to 112, "سورة الفاتحة وأول البقرة" to 1, "سورة الفاتحة مع أواخر البقرة" to 1,
            "سورة البقرة ج1" to 2, "سورة البقرة جـ ٢" to 2, "سورة البقرة 1/2" to 2, "سورة البقرة (الأول)" to 2, "سورة الكهف الحلقة الأولى" to 18,
            "سورة يس الرحمن الواقعة الملك" to 36, "سورة الملك القلم" to 67, "سورة البقرة آل عمران" to 2,
        )
        val length = mapOf(1 to 60L, 112 to 600L, 67 to 420L)
        for ((title, n) in no) assertFalse(title, ok(title + him, n, length[n] ?: seconds(n)))
    }

    @Test fun legitimateStill() {
        val him = " | ماهر المعيقلي"
        val yes = listOf("سورة الكهف (18)", "سورة الكهف 1/9/1440", "سورة الكهف مسجد الملك خالد", "سورة الكهف تنشر لأول مرة", "سورة الكهف ربيع الأول 1445",
            "سورة الكهف ربيع الآخر 1445", "سورة الكهف عبد الرحمن", "سورة الكهف الملك فهد")
        for (title in yes) assertTrue(title, ok(title + him, 18, 1500))
        assertTrue(ok("سورة محمد محمد أيوب", 47, 700, reciter = "محمد أيوب"))
        assertTrue(ok("سورة يوسف محمد اللحيدان", 12, 1700, reciter = "محمد اللحيدان"))
        assertTrue(ok("سورة الرحمن عبد الرحمن السديس", 55, 700, reciter = all[1]))
    }

    @Test fun completeFirstThenTheLongest() {
        val videos = listOf("سورة الكهف" to 1_900L, "سورة الكهف كاملة" to 1_500L, "سورة مريم" to 3_000L)
        fun best(n: Int) = SurahPick.longest(videos, n, null, all, { it.first }, { "" }, { it.second })?.second
        assertEquals(1_500L, best(18)); assertNull(best(2))
    }

    /** Another man of the same family, who is not in the app: the family name alone proves nothing there. */
    @Test fun anotherManOfTheSameFamily() {
        val khalid = "خالد بن علي الغامدي"
        val list = all + khalid
        fun k(title: String, channel: String = "") = SurahPick.accepts(title, channel, 1500, 18, khalid, list)
        for (title in listOf("سورة الكهف سعد الغامدي", "سورة الكهف الشيخ سعد الغامدي", "سورة الكهف سعد بن سعيد الغامدي", "سورة الكهف سعد بن علي الغامدي"))
            assertFalse(title, k(title))
        assertFalse("channel", k("سورة الكهف", "القارئ سعد الغامدي"))
        for (title in listOf("سورة الكهف خالد الغامدي", "سورة الكهف خالد بن علي الغامدي", "سورة الكهف الشيخ الغامدي", "سورة الكهف | الغامدي", "سورة الكهف الغامدي",
            "سورة الكهف كاملة للقارئ الغامدي")) assertTrue(title, k(title))
        assertTrue("channel", k("سورة الكهف", "خالد الغامدي"))
    }

    /** The screen once took the longest video by itself, so « complete first » had no effect in the app. */
    @Test fun theScreenUsesThisChoice() {
        val screen = "src/main/java/com/durus/app/ui/quran/QuranScreen.kt"
        val code = listOf(screen, "app/$screen").map { java.io.File(it) }.first { it.exists() }.readText()
        assertFalse("picks by length alone", "maxByOrNull { it.durationSec }" in code)
        assertTrue("SurahPick.longest(" in code)
    }
}
