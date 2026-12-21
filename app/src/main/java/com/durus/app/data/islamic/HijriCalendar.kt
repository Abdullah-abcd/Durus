package com.durus.app.data.islamic

import android.icu.util.IslamicCalendar
import java.util.Date

/**
 * Today's Hijri date (Umm al-Qura, the Saudi calendar) and the next important days.
 * Only days with a Sunnah act or a known merit; nothing invented.
 */
object HijriCalendar {
    data class HDate(val day: Int, val month: Int, val year: Int) // month 1..12

    enum class Event { RAMADAN, LAST_TEN, EID_FITR, SHAWWAL_SIX, DHUL_HIJJAH_TEN, ARAFAH, EID_ADHA, TASHRIQ, ASHURA, WHITE_DAYS }

    /** Something happening today, or soon: [inDays] = 0 today. */
    data class Upcoming(val event: Event, val inDays: Int, val dayOf: Int = 0)

    fun of(date: Date = Date()): HDate {
        val cal = IslamicCalendar()
        cal.setCalculationType(IslamicCalendar.CalculationType.ISLAMIC_UMALQURA)
        cal.time = date
        return HDate(cal.get(IslamicCalendar.DAY_OF_MONTH), cal.get(IslamicCalendar.MONTH) + 1, cal.get(IslamicCalendar.YEAR))
    }

    private fun eventsOn(d: HDate): List<Pair<Event, Int>> = buildList {
        if (d.month == 9) { add(Event.RAMADAN to d.day); if (d.day >= 21) add(Event.LAST_TEN to d.day) }
        if (d.month == 10 && d.day == 1) add(Event.EID_FITR to 1)
        if (d.month == 10 && d.day in 2..30) add(Event.SHAWWAL_SIX to d.day)
        if (d.month == 12 && d.day in 1..8) add(Event.DHUL_HIJJAH_TEN to d.day)
        if (d.month == 12 && d.day == 9) add(Event.ARAFAH to 9)
        if (d.month == 12 && d.day == 10) add(Event.EID_ADHA to 10)
        if (d.month == 12 && d.day in 11..13) add(Event.TASHRIQ to d.day)
        if (d.month == 1 && d.day in 9..10) add(Event.ASHURA to d.day)
        if (d.day in 13..15) add(Event.WHITE_DAYS to d.day)
    }

    /** What to show under the date: today's event, else the next big one within 30 days. */
    fun upcoming(today: Date = Date()): Upcoming? {
        val big = setOf(Event.RAMADAN, Event.EID_FITR, Event.DHUL_HIJJAH_TEN, Event.ARAFAH, Event.EID_ADHA, Event.ASHURA)
        val now = eventsOn(of(today))
        // Most important event of today first (e.g. "last ten nights" before "Ramadan").
        val order = listOf(Event.EID_FITR, Event.EID_ADHA, Event.ARAFAH, Event.LAST_TEN, Event.RAMADAN, Event.TASHRIQ,
            Event.DHUL_HIJJAH_TEN, Event.ASHURA, Event.SHAWWAL_SIX, Event.WHITE_DAYS)
        now.minByOrNull { order.indexOf(it.first) }?.let { return Upcoming(it.first, 0, it.second) }
        for (i in 1..30) {
            val date = Date(today.time + i * 86_400_000L)
            val e = eventsOn(of(date)).firstOrNull { it.first in big || (it.first == Event.WHITE_DAYS && i <= 3) }
            if (e != null) return Upcoming(e.first, i, e.second)
        }
        return null
    }
}
