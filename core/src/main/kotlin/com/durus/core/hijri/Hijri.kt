package com.durus.core.hijri

import java.time.DateTimeException
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import kotlinx.serialization.Serializable

/** [month] from 1 (Mouharram) to 12 (Dhoul-Hijja). */
data class HijriDate(val year: Int, val month: Int, val day: Int)

/**
 * « − 1 jour » / « + 1 jour », chosen for one month; later months go back to the calculation by themselves.
 * [offset] 0 is « Calcul »: nothing to keep.
 */
@Serializable
data class HijriShift(val offset: Int, val year: Int, val month: Int)

/**
 * Hijri dates by the Umm al-Qura calculation of Java. The day changes at midnight, not at sunset. Announcements may
 * differ by a day: [shift] is the person's correction.
 */
class HijriCalendar(private val shift: HijriShift? = null) {
    /**
     * Null when the phone cannot tell (a date outside the tables: wrong clock).
     *
     * The shift also covers the edges of its month: with − 1, the first calculated day still belongs to the month before.
     */
    fun of(day: LocalDate): HijriDate? {
        val plain = calculated(day) ?: return null
        if (shift == null || shift.offset == 0) return plain
        val moved = calculated(day.plusDays(shift.offset.toLong())) ?: return plain
        return if (shift.covers(plain) || shift.covers(moved)) moved else plain
    }

    /**
     * The date if the last correction still held, during the first 3 days after the corrected month; otherwise [of].
     * Whoever began Ramadan a day later may also have their feast a day later, and must not be told to fast that day.
     */
    internal fun cautious(day: LocalDate): HijriDate? {
        val shown = of(day) ?: return null
        if (shift == null || shown.day > 3) return shown
        val held = calculated(day.plusDays(shift.offset.toLong())) ?: return shown
        return if (held.year * 12 + held.month - (shift.year * 12 + shift.month) == 1) held else shown
    }

    private fun HijriShift.covers(d: HijriDate) = d.year == year && d.month == month

    companion object {
        /** The three buttons; null = « Calcul ». The month is the one that is beginning when the correction crosses it. */
        fun shift(today: LocalDate, offset: Int): HijriShift? {
            if (offset == 0) return null
            require(offset == 1 || offset == -1) { "only one day" }
            val plain = calculated(today) ?: return null
            val moved = calculated(today.plusDays(offset.toLong())) ?: return null
            val month = maxOf(plain, moved, compareBy({ it.year }, { it.month }))
            return HijriShift(offset, month.year, month.month)
        }

        private fun calculated(day: LocalDate): HijriDate? = try {
            HijrahDate.from(day).let { HijriDate(it.get(ChronoField.YEAR), it.get(ChronoField.MONTH_OF_YEAR), it.get(ChronoField.DAY_OF_MONTH)) }
        } catch (_: DateTimeException) {
            null
        }
    }
}
