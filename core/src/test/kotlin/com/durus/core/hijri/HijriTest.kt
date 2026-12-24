package com.durus.core.hijri

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

private fun d(s: String) = LocalDate.parse(s)

class HijriTest {
    private val plain = HijriCalendar()
    private val events = HijriEvents(plain)
    private fun id(y: Int, m: Int, day: Int) = HijriDate(y, m, day)

    /** The table of FAITS-hegire §1, checked there against van Gent and the dates of SPA. */
    @Test fun knownDates() {
        mapOf(
            "2026-12-24" to id(1448, 7, 15), "2026-06-16" to id(1448, 1, 1), "2027-02-08" to id(1448, 9, 1), "2027-03-09" to id(1448, 10, 1),
            "2027-05-07" to id(1448, 12, 1), "2027-05-16" to id(1448, 12, 10), "2027-06-06" to id(1449, 1, 1), "2028-01-28" to id(1449, 9, 1),
            "2028-02-26" to id(1449, 10, 1), "2028-04-26" to id(1449, 12, 1),
        ).forEach { (day, date) -> assertEquals(day, date, plain.of(d(day))) }
    }

    @Test fun aWrongClockShowsNothing() {
        listOf("1500-01-01", "2400-01-01").forEach {
            assertNull(plain.of(d(it)))
            assertNull(events.notice(d(it)))
            assertNull(HijriCalendar.shift(d(it), 1))
            assertFalse(events.mayFast(d(it)))
        }
    }

    @Test fun shiftHoldsForTheMonthThenGoesBack() {
        // On the first calculated day of Ramadan: « not yet ».
        val shift = HijriCalendar.shift(d("2027-02-08"), -1)!!
        assertEquals(HijriShift(-1, 1448, 9), shift)
        val c = HijriCalendar(shift)
        assertEquals("30 or 29 Cha'ban", 8, c.of(d("2027-02-08"))!!.month)
        assertEquals(id(1448, 9, 1), c.of(d("2027-02-09")))
        assertEquals("calculated feast, still Ramadan here", id(1448, 9, 29), c.of(d("2027-03-09")))
        assertEquals("back to the calculation", plain.of(d("2027-03-15")), c.of(d("2027-03-15")))
        assertEquals("before the month nothing moves", plain.of(d("2027-01-20")), c.of(d("2027-01-20")))

        val early = HijriCalendar.shift(d("2027-02-07"), 1)!!
        assertEquals("the month that begins, not the one that ends", HijriShift(1, 1448, 9), early)
        assertEquals(id(1448, 9, 1), HijriCalendar(early).of(d("2027-02-07")))
        assertNull(HijriCalendar.shift(d("2027-02-07"), 0))
    }

    @Test fun whiteDays() {
        fun on(day: String) = events.isOn(HijriEvent.WHITE_DAYS, d(day))
        assertTrue(on("2026-12-24"))
        assertFalse(on("2026-12-25"))
        assertTrue(listOf("2027-01-21", "2027-01-22", "2027-01-23", "2027-05-20", "2027-05-21", "2027-06-18").all(::on))
        assertFalse("13 Dhoul-Hijja", on("2027-05-19"))
        assertFalse("Ramadan", on("2027-02-20"))
        assertEquals(EventNotice(HijriEvent.WHITE_DAYS, 0, d("2026-12-24")), events.notice(d("2026-12-24")))
        assertEquals(EventNotice(HijriEvent.WHITE_DAYS, 2, d("2027-01-21")), events.notice(d("2027-01-19")))
    }

    @Test fun windows() {
        fun notice(day: String) = events.notice(d(day))
        assertEquals(EventNotice(HijriEvent.RAMADAN, 10, d("2027-02-08")), notice("2027-01-29"))
        assertTrue("dans environ 10 jours", notice("2027-01-29")!!.about)
        assertNull("Wednesday, 12 days before", notice("2027-01-27")?.takeIf { it.event == HijriEvent.RAMADAN })
        assertEquals(HijriEvent.RAMADAN to 0, notice("2027-02-15")!!.let { it.event to it.inDays })
        assertEquals(HijriEvent.LAST_TEN_NIGHTS, notice("2027-02-27")!!.event)
        assertEquals("the feast is coming", HijriEvent.EID_FITR to 2, notice("2027-03-07")!!.let { it.event to it.inDays })
        assertEquals(HijriEvent.EID_FITR to 0, notice("2027-03-09")!!.let { it.event to it.inDays })
        assertEquals("not hidden by the ten days in progress", HijriEvent.ARAFAH to 1, notice("2027-05-14")!!.let { it.event to it.inDays })
        assertEquals(HijriEvent.ARAFAH, notice("2027-05-15")!!.event)
        assertEquals(HijriEvent.EID_ADHA, notice("2027-05-16")!!.event)
        assertEquals(HijriEvent.TASHRIQ, notice("2027-05-19")!!.event)
        assertEquals(HijriEvent.ASHURA, notice("2027-06-14")!!.event)
        assertEquals("a Friday far from everything", HijriEvent.FRIDAY, notice("2027-01-08")!!.event)
        assertNull("a Tuesday far from everything", notice("2027-01-05"))
    }

    /** Twelve years, every correction: whatever is shown, no fast on the two feasts nor on Tashriq. */
    @Test fun neverAFastOnAForbiddenDay() {
        var day = d("2026-01-01")
        while (day < d("2038-01-01")) {
            for (offset in -1..1) {
                val calendar = HijriCalendar(HijriCalendar.shift(day, offset))
                val e = HijriEvents(calendar)
                val date = calendar.of(day)!!
                val forbidden = (date.month == 10 && date.day == 1) || (date.month == 12 && date.day in 10..13)
                val on = HijriEvent.entries.filter { e.isOn(it, day) }
                if (forbidden) assertTrue("$day $on", on.none { it.fasting == Fasting.RECOMMENDED || it.fasting == Fasting.OBLIGATORY })
                if (date.month == 9) assertTrue("$day $on", on.none { it.fasting == Fasting.RECOMMENDED })
                assertEquals(!forbidden, e.mayFast(day))
                e.near(day).forEach { n -> if (n.event.fasting == Fasting.RECOMMENDED) assertTrue("$day $n", e.mayFast(n.day)) }
            }
            day = day.plusDays(1)
        }
    }

    @Test fun afterALateRamadanTheNextDaysStayCareful() {
        val e = HijriEvents(HijriCalendar(HijriCalendar.shift(d("2027-02-08"), -1)))
        val feastHere = d("2027-03-10") // the calculation says 2 Chawwal
        assertFalse(e.mayFast(feastHere))
        assertTrue(HijriEvent.entries.none { e.isOn(it, feastHere) && it.fasting == Fasting.RECOMMENDED })
        assertTrue(e.isOn(HijriEvent.SIX_SHAWWAL, d("2027-03-11")))
    }

    @Test fun arafahIsNotLostWhenAnEarlierMonthWasCorrected() {
        for (offset in listOf(-1, 1)) {
            val e = HijriEvents(HijriCalendar(HijriCalendar.shift(d("2027-04-20"), offset)))
            assertTrue(e.isOn(HijriEvent.ARAFAH, d("2027-05-15")))
        }
    }

    @Test fun mondaysAndThursdays() {
        assertEquals(DayOfWeek.MONDAY, d("2027-05-17").dayOfWeek)
        assertFalse("Tashriq", events.isOn(HijriEvent.MONDAY_THURSDAY, d("2027-05-17")))
        assertTrue(events.isOn(HijriEvent.MONDAY_THURSDAY, d("2027-01-07")))
        assertEquals(HijriEvent.MONDAY_THURSDAY to 1, events.notice(d("2027-01-06"))!!.let { it.event to it.inDays })
    }
}
