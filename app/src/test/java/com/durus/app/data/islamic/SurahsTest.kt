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
    @Test fun `only a title that says the whole surah is taken`() {
        val yes = mapOf(
            "سورة الكهف" to 18, "سُورَةُ الْكَهْفِ كاملة" to 18, "سورة الكهف | الشيخ ابراهيم الأخضر" to 18, "الكهف - ماهر المعيقلي" to 18, "018 الكهف" to 18,
            "تلاوة خاشعة لسورة الملك" to 0, "سورة الكهف، محمد صديق المنشاوي" to 18, "سورة الكهف - محمد ايوب" to 18, "سورة الملك (67)" to 67, "سورة البقرة كاملة 286 آية" to 2, "سورة ق 1445/9/21" to 50, "سورة محمد" to 47,
        )
        for ((title, n) in yes) if (n != 0) assertEquals(title, true, Surahs.whole(title, n))
        val no = listOf(
            // The name of the reciter is not the name of a surah.
            "سورة الكهف | الشيخ ابراهيم الأخضر" to 14, "تلاوة للشيخ إبراهيم الأخضر" to 14, "سورة محمد - محمد السبيل" to 48,
            // A piece.
            "سورة الكهف من آية 1 إلى 10" to 18, "ما تيسر من سورة الكهف" to 18, "من سورة الكهف" to 18, "مقطع مؤثر من سورة الكهف" to 18, "أواخر سورة الكهف" to 18,
            "آخر سورة الحشر" to 59, "سورة البقرة آية الكرسي" to 2, "سورة الكهف الآيات 1-10" to 18, "خواتيم سورة البقرة" to 2,
            // Several surahs in one video.
            "سورة الكهف و مريم" to 18, "سورة الملك و الكهف" to 18, "سورة الملك والقلم" to 67, "سورة الفرقان، الشعراء" to 25, "سورة يس و سورة الرحمن" to 36, "سور الملك" to 67,
            // Not a recitation.
            "تفسير سورة الكهف" to 18, "فضل سورة الكهف" to 18, "خطبة الجمعة: القيامة وأهوالها" to 75, "أهوال يوم القيامة" to 75, "القيامة وأهوالها" to 75, "ليلة الإسراء والمعراج" to 17,
            "سورة الكهف مكررة للحفظ" to 18, "المصحف المعلم سورة الملك للأطفال" to 67,
        )
        for ((title, n) in no) assertEquals(title, false, Surahs.whole(title, n))
        // A part by verses or by number, and two surahs split by a dash or a bar.
        for ((title, n) in listOf("سورة البقرة 1-141" to 2, "سورة الكهف ١-٥٠" to 18, "سورة البقرة الجزء الأول" to 2, "سورة البقرة (1)" to 2, "سورة الملك - القلم" to 67, "سورة الفرقان | الشعراء" to 25))
            assertEquals(title, false, Surahs.whole(title, n))
    }
    @Test fun `complete first, then the longest`() {
        val videos = listOf("سورة الكهف" to 3_000L, "سورة الكهف كاملة" to 1_800L)
        assertEquals(1_800L, Surahs.longest(videos, 18, { it.first }, { it.second })?.second)
    }
    @Test fun `the whole surah rather than a passage`() {
        val videos = listOf("سورة الكهف" to 90L, "سورة الكهف كاملة" to 1_800L, "سورة مريم" to 3_000L)
        assertEquals(1_800L, Surahs.longest(videos, 18, { it.first }, { it.second })?.second); assertEquals(null, Surahs.longest(videos, 2, { it.first }, { it.second }))
    }
}
