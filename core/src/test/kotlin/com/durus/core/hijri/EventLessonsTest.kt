package com.durus.core.hijri

import com.durus.core.rank.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class EventLessonsTest {
    private fun events(title: String) = EventWords.eventsOf(title)

    @Test fun namesOfScholarsAndDatesAreNotEvents() {
        listOf(
            "محاضرة للشيخ سلطان العيد", "درس الشيخ عرفات المحمدي", "عرفات بن حسن المحمدي - شرح السنة", "درس يوم الجمعة 12 صفر 1445",
            "خطبة الجمعة", "الأسبوع - الاثنين", "الدرس الثالث 5 رمضان 1440", "3 شهر رمضان 1441", "محاضرة شهر رمضان 1441", "أحكام صيام التطوع", "فضل الصيام", "شوال 1439", "",
        ).forEach { assertEquals(it, emptySet<HijriEvent>(), events(it)) }
    }

    @Test fun realSubjects() {
        mapOf(
            "فضل صيام أيام البيض" to HijriEvent.WHITE_DAYS, "الأيّام البِيض" to HijriEvent.WHITE_DAYS, "فضل يوم عرفة" to HijriEvent.ARAFAH,
            "كيف نستقبل شهر رمضان ؟" to HijriEvent.RAMADAN, "تحري ليلة القدر" to HijriEvent.LAST_TEN_NIGHTS,
            "صيام ستة من شوال" to HijriEvent.SIX_SHAWWAL, "فضل عشر ذي الحجة" to HijriEvent.TEN_DHUL_HIJJA, "أحكام عيد الأضحى" to HijriEvent.EID_ADHA,
            "صيام يوم عاشوراء" to HijriEvent.ASHURA, "آداب يوم الجمعة" to HijriEvent.FRIDAY, "Les jours blancs" to HijriEvent.WHITE_DAYS,
        ).forEach { (title, event) -> assertEquals(title, setOf(event), events(title)) }
        assertEquals(setOf(HijriEvent.ASHURA), events("أحكام صيام عاشوراء"))
        assertEquals(setOf(HijriEvent.RAMADAN), events("أحكام الصيام"))
        val start = System.nanoTime()
        repeat(50_000) { events("فضل صيام أيام البيض للشيخ فلان الدرس $it من شرح الكتاب") }
        println("SPEED 50 000 titles: ${(System.nanoTime() - start) / 1_000_000} ms")
        HijriEvent.entries.forEach { e -> EventWords.phrases(e).forEach { assertTrue("$e $it", e in events(it)) } }
    }

    private val title = listOf("فضل يوم عرفة")
    private fun pick(videos: List<RankedVideo>, library: Library = Library(videos), limit: Int = 1, titles: List<String> = title) =
        ids(EventLessons.of(HijriEvent.ARAFAH, videos.map { Titled(it, titles) }, library, Taste(), NOON, PARIS, limit))

    @Test fun choiceOfTheLesson() {
        val videos = listOf(video("long", min = 16), video("nolength", min = null), video("text", "T", min = 5), video("ok", min = 15), video("seen", min = 5))
        val library = Library(videos, listOf(finished("seen")))
        assertEquals(listOf("ok"), pick(videos, library))
        assertEquals(listOf("ok", "text"), pick(videos, library, 2))
        assertEquals(emptyList<String>(), pick(videos, titles = listOf("الشيخ عرفات المحمدي")))
        assertEquals("one copy only", 1, pick(listOf(video("a", group = "a"), video("b", group = "a")), limit = 2).size)
    }

    @Test fun twoCrossesInARow() {
        val day = LocalDate.parse("2027-01-08")
        val lesson = video("x")
        fun closed(d: Long, watched: Boolean = false) = EventAnswer(HijriEvent.FRIDAY, day.toEpochDay() + d, watched)
        fun card(vararg a: EventAnswer, first: Boolean = true, v: RankedVideo? = lesson) = EventLessons.showsCard(HijriEvent.FRIDAY, day, first, v, a.toList())
        assertTrue(card())
        assertFalse("second opening", card(first = false))
        assertFalse("no sure lesson", card(v = null))
        assertTrue(card(closed(-7)))
        assertFalse(card(closed(-14), closed(-7)))
        assertTrue("twice on the same day is once", card(closed(-7), closed(-7)))
        assertTrue("watched in between", card(closed(-21), closed(-14, true), closed(-7)))
        assertTrue("watched later from the chip", card(closed(-14), closed(-7), closed(-7, true)))
        assertTrue("another event", card(closed(-14).copy(event = HijriEvent.RAMADAN), closed(-7).copy(event = HijriEvent.RAMADAN)))
        assertFalse("already closed today", card(closed(0)))
    }
}
