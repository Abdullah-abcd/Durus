package com.durus.core.hijri

import java.time.DayOfWeek
import java.time.LocalDate

enum class Fasting { NONE, RECOMMENDED, OBLIGATORY, FORBIDDEN }

/**
 * The occasions of docs/refonte/FAITS-hegire.md §3, checked at their source, and nothing else (see its §3 bis for what is left
 * out on purpose). Names as in that list. [source]: the reference read there.
 */
enum class HijriEvent(
    val nameFr: String,
    val source: String,
    val fasting: Fasting,
    /** Shown this many days before. */
    val daysBefore: Int = 3,
    /** « La date dépend de l'annonce officielle. » */
    val announced: Boolean = false,
    private val kind: Kind = Kind.SHORT,
) {
    EID_FITR("Aïd al-Fitr", "https://sunnah.com/bukhari:1991", Fasting.FORBIDDEN, announced = true),
    EID_ADHA("Aïd al-Adha", "https://sunnah.com/bukhari:1991", Fasting.FORBIDDEN, announced = true),
    ARAFAH("Arafat", "https://sunnah.com/muslim:1162a", Fasting.RECOMMENDED, announced = true),
    ASHURA("Achoura", "https://sunnah.com/muslim:1162a", Fasting.RECOMMENDED),
    TASHRIQ("Tachriq", "https://sunnah.com/muslim:1141a", Fasting.FORBIDDEN, announced = true),
    WHITE_DAYS("Jours blancs", "https://sunnah.com/tirmidhi:761", Fasting.RECOMMENDED),
    LAST_TEN_NIGHTS("Dix dernières nuits", "https://sunnah.com/bukhari:2024", Fasting.OBLIGATORY, announced = true, kind = Kind.LONG),
    RAMADAN("Ramadan", "https://quran.com/2/185", Fasting.OBLIGATORY, daysBefore = 10, announced = true, kind = Kind.LONG),
    TEN_DHUL_HIJJA("Dix de Dhoul-Hijja", "https://sunnah.com/bukhari:969", Fasting.NONE, announced = true, kind = Kind.LONG),
    SIX_SHAWWAL("Six de Chawwal", "https://sunnah.com/muslim:1164a", Fasting.RECOMMENDED, announced = true, kind = Kind.LONG),
    FRIDAY("Vendredi", "https://sunnah.com/muslim:854a", Fasting.NONE, daysBefore = 0, kind = Kind.WEEKLY),
    MONDAY_THURSDAY("Lundi et jeudi", "https://sunnah.com/tirmidhi:747", Fasting.RECOMMENDED, daysBefore = 1, kind = Kind.WEEKLY);

    internal enum class Kind { SHORT, LONG, WEEKLY }

    internal val weekly get() = kind == Kind.WEEKLY

    /** During a long event, a shorter one that comes is shown; a weekly one only when there is nothing else. */
    internal fun place(inDays: Int) = if (weekly) 2 else if (kind == Kind.LONG && inDays == 0) 1 else 0
}

/** One chip: « Jours blancs · dans 2 jours ». [inDays] 0 = today, also in the middle of the event. */
data class EventNotice(val event: HijriEvent, val inDays: Int, val day: LocalDate) {
    /** « dans environ 12 jours » */
    val about: Boolean get() = event.announced && inDays > 0
}

class HijriEvents(private val calendar: HijriCalendar) {
    /** Is [event] on that day? A fast is never proposed on a forbidden day, whatever the event. */
    fun isOn(event: HijriEvent, day: LocalDate): Boolean {
        val d = calendar.of(day) ?: return false
        if (event.fasting == Fasting.RECOMMENDED && !mayFast(day)) return false
        return when (event) {
            HijriEvent.EID_FITR -> d.month == SHAWWAL && d.day == 1
            HijriEvent.EID_ADHA -> d.month == DHUL_HIJJA && d.day == 10
            HijriEvent.ARAFAH -> d.month == DHUL_HIJJA && d.day == 9
            HijriEvent.ASHURA -> d.month == MUHARRAM && d.day in 9..10
            HijriEvent.TASHRIQ -> d.month == DHUL_HIJJA && d.day in 11..13
            // In Ramadan the fast is obligatory already; the 13th of Dhul-Hijja falls with the forbidden days above.
            HijriEvent.WHITE_DAYS -> d.month != RAMADAN_MONTH && d.day in 13..15
            // The night comes before its day: the night of the 21st begins on the evening of the 20th.
            HijriEvent.LAST_TEN_NIGHTS -> d.month == RAMADAN_MONTH && d.day in 20..29
            HijriEvent.RAMADAN -> d.month == RAMADAN_MONTH
            HijriEvent.TEN_DHUL_HIJJA -> d.month == DHUL_HIJJA && d.day in 1..9
            // Allowed from the 2nd. From the 3rd here: where the month began a day later, the 2nd is still the feast.
            HijriEvent.SIX_SHAWWAL -> d.month == SHAWWAL && d.day >= 3
            HijriEvent.FRIDAY -> day.dayOfWeek == DayOfWeek.FRIDAY
            HijriEvent.MONDAY_THURSDAY -> d.month != RAMADAN_MONTH && (day.dayOfWeek == DayOfWeek.MONDAY || day.dayOfWeek == DayOfWeek.THURSDAY)
        }
    }

    /** False on the two feasts and the three days of Tashriq, and when the date is unknown. */
    fun mayFast(day: LocalDate): Boolean {
        val dates = listOf(calendar.of(day) ?: return false, calendar.cautious(day) ?: return false)
        return dates.none { (it.month == SHAWWAL && it.day == 1) || (it.month == DHUL_HIJJA && it.day in 10..13) }
    }

    /** Every event whose window is open, the one to show first: the nearest wins. */
    fun near(today: LocalDate): List<EventNotice> = HijriEvent.entries.mapNotNull { e ->
        (0..e.daysBefore).firstOrNull { isOn(e, today.plusDays(it.toLong())) }?.let { EventNotice(e, it, today.plusDays(it.toLong())) }
    }.sortedWith(compareBy({ it.event.place(it.inDays) }, { it.inDays }, { it.event.ordinal }))

    /** The only chip of the day, or null. */
    fun notice(today: LocalDate): EventNotice? = near(today).firstOrNull()

    private companion object {
        const val MUHARRAM = 1
        const val RAMADAN_MONTH = 9
        const val SHAWWAL = 10
        const val DHUL_HIJJA = 12
    }
}
