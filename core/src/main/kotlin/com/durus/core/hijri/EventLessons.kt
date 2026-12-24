package com.durus.core.hijri

import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Scorer
import com.durus.core.rank.Taste
import com.durus.core.rank.Visual
import com.durus.core.rank.onePerGroup
import com.durus.core.text.TextNorm
import com.durus.core.util.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

/**
 * The fixed table event → words of a title. Whole expressions only: « العيد » and « عرفات » alone are also the names of two
 * scholars, and names of days and months are often dates of recording (FAITS-hegire §4).
 */
object EventWords {
    private val table: Map<HijriEvent, List<String>> = mapOf(
        HijriEvent.WHITE_DAYS to listOf("أيام البيض", "الأيام البيض", "jours blancs", "white days"),
        HijriEvent.RAMADAN to listOf(
            "شهر رمضان", "صيام رمضان", "صوم رمضان", "فضل رمضان", "فضائل رمضان", "استقبال رمضان", "أحكام رمضان", "أحكام الصيام",
            "أحكام الصوم", "مفسدات الصوم", "مفطرات الصائم", "mois de ramadan",
            "jeune de ramadan", "month of ramadan", "fasting ramadan", "virtues of ramadan",
        ),
        HijriEvent.LAST_TEN_NIGHTS to listOf(
            "العشر الأواخر", "ليلة القدر", "أحكام الاعتكاف", "فضل الاعتكاف", "nuit du destin", "laylat al qadr", "laylatul qadr", "last ten nights",
        ),
        HijriEvent.SIX_SHAWWAL to listOf("ست من شوال", "الست من شوال", "صيام الست", "ستة من شوال", "six jours de chawwal", "six days of shawwal"),
        HijriEvent.TEN_DHUL_HIJJA to listOf(
            "عشر ذي الحجة", "العشر من ذي الحجة", "الأيام العشر", "عشر ذو الحجة", "dix jours de dhoul hijja", "ten days of dhul hijjah",
        ),
        HijriEvent.ARAFAH to listOf("يوم عرفة", "jour de arafat", "jour d arafat", "day of arafah", "day of arafat"),
        HijriEvent.EID_FITR to listOf("عيد الفطر", "زكاة الفطر", "صدقة الفطر", "aid al fitr", "eid al fitr", "zakat al fitr"),
        HijriEvent.EID_ADHA to listOf(
            "عيد الأضحى", "أحكام الأضحية", "أحكام الأضاحي", "شروط الأضحية", "فضل الأضحية", "aid al adha", "eid al adha",
        ),
        HijriEvent.TASHRIQ to listOf("أيام التشريق", "ayyam at tashriq", "days of tashriq"),
        HijriEvent.ASHURA to listOf("يوم عاشوراء", "صيام عاشوراء", "صوم عاشوراء", "فضل عاشوراء", "شهر الله المحرم", "jour de achoura", "jour d achoura", "day of ashura"),
        HijriEvent.MONDAY_THURSDAY to listOf("صيام الاثنين", "صيام الخميس", "صيام يوم الاثنين", "صيام يوم الخميس", "صوم الاثنين", "صوم يوم الاثنين"),
        HijriEvent.FRIDAY to listOf(
            "فضل الجمعة", "فضل يوم الجمعة", "فضائل الجمعة", "فضائل يوم الجمعة", "آداب الجمعة", "آداب يوم الجمعة", "أحكام الجمعة",
            "أحكام يوم الجمعة", "سنن الجمعة", "سنن يوم الجمعة", "خصائص يوم الجمعة", "merites du vendredi", "virtues of friday",
        ),
    )

    private val months = listOf("رمضان", "شوال", "ذي الحجة", "ذو الحجة", "المحرم", "ramadan").map { TextNorm.keys(it) }

    private val ramadanKey = TextNorm.keys("رمضان").single()
    private val voluntary = listOf("التطوع", "النفل", "النافلة", "المستحب").flatMap { TextNorm.keys(it) }.toSet()

    private class Phrase(val event: HijriEvent, val keys: List<String>, val hasMonth: Boolean)

    private val byFirst: Map<String, List<Phrase>> = table.flatMap { (event, list) ->
        list.map { p -> TextNorm.keys(p).let { k -> Phrase(event, k, months.any { m -> k.windowed(m.size).any(m::equals) }) } }
    }.groupBy { it.keys.first() }

    /** To look for titles in the index of the phone; every title found must still go through [eventsOf]. */
    fun phrases(event: HijriEvent): List<String> = table.getValue(event)

    fun eventsOf(title: String): Set<HijriEvent> {
        val keys = TextNorm.keys(title)
        val out = HashSet<HijriEvent>()
        for (i in keys.indices) for (p in byFirst[keys[i]].orEmpty()) {
            val end = i + p.keys.size
            if (end > keys.size || keys.subList(i, end) != p.keys) continue
            // « 5 شهر رمضان 1440 » is a date, not a subject.
            if (p.hasMonth && (isNumber(keys.getOrNull(i - 1)) || isNumber(keys.getOrNull(end)))) continue
            out += p.event
        }
        // « أحكام صيام التطوع », « أحكام صيام عاشوراء »: about fasting, but not the one of Ramadan.
        if (HijriEvent.RAMADAN in out && ramadanKey !in keys && "ramadan" !in keys && (out.size > 1 || keys.any(voluntary::contains))) out -= HijriEvent.RAMADAN
        return out
    }

    private fun isNumber(key: String?) = key != null && key.all { it in '0'..'9' }
}

/** A video with its titles (original, French…): the ranking itself does not know titles. */
data class Titled(val video: RankedVideo, val titles: List<String>)

/** What was done with the card of an event. One line per day is enough. */
@Serializable
data class EventAnswer(val event: HijriEvent, val epochDay: Long, val watched: Boolean)

object EventLessons {
    const val MAX_SEC = 15 * 60
    const val IN_BLOCK = 2
    private const val CLOSED_TIMES = 2

    /** Never seen, 15 minutes or less, a title that names the event; the scholar filmed first, then the best score. */
    fun of(
        event: HijriEvent, candidates: List<Titled>, library: Library, taste: Taste, clock: Clock, zone: ZoneId,
        limit: Int = 1, except: Set<String> = emptySet(),
    ): List<RankedVideo> {
        val sure = candidates.filter { c ->
            c.video.length.let { it != null && it <= MAX_SEC } && library.isFresh(c.video) && c.video.key !in except && c.video.id !in except &&
                c.titles.any { event in EventWords.eventsOf(it) }
        }.map { it.video }
        return Scorer(library, taste, clock, zone).sort(onePerGroup(sure), limit = limit) { if (it.visual == Visual.SCHOLAR) 0 else 1 }
    }

    /** The thin card, at the first opening of the day only; otherwise the chip alone. */
    fun showsCard(event: HijriEvent, today: LocalDate, firstOpening: Boolean, lesson: RankedVideo?, answers: List<EventAnswer>): Boolean =
        firstOpening && lesson != null && !chipOnly(event, answers) &&
            answers.none { it.event == event && it.epochDay == today.toEpochDay() }

    /** Two « ✕ » in a row, on two different days: for good, until a lesson of this event is watched from its chip. */
    fun chipOnly(event: HijriEvent, answers: List<EventAnswer>): Boolean {
        val days = answers.filter { it.event == event }.groupBy { it.epochDay }.toSortedMap().values.map { d -> d.any { it.watched } }
        return days.size >= CLOSED_TIMES && days.takeLast(CLOSED_TIMES).none { it }
    }
}
