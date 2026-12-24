package com.durus.app.ui2

import com.durus.app.data.catalogdb.BookRow
import com.durus.app.data.catalogdb.ChannelRow
import com.durus.app.data.catalogdb.ScholarRow
import com.durus.app.data.catalogdb.SubjectRow
import com.durus.app.data.catalogdb.VideoRow
import com.durus.app.data.model.Download
import com.durus.app.data.userdb.schema.CardRow
import com.durus.app.data.userdb.schema.JournalRow
import com.durus.app.data.userdb.schema.PlanRow
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.Person
import com.durus.app.ui2.data.Shelf
import com.durus.core.util.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** A small catalogue and a person, for the tests only. The evening of Thursday 24 December 2026, 15 Rajab 1448. */
object World {
    val zone: ZoneId = ZoneId.of("Europe/Paris")
    val today: LocalDate = LocalDate.of(2026, 12, 24)
    fun at(day: LocalDate, hour: Int = 20) = day.atTime(LocalTime.of(hour, 0)).atZone(zone).toInstant().toEpochMilli()
    val clock = Clock { at(today) }

    fun video(id: String, channel: String, title: String, fr: String?, seconds: Int, subject: String, book: String? = null, lesson: Int? = null, visual: String = "text", level: Int? = 1) = VideoRow(
        id = id, channelId = channel, title = title, titleFr = fr, durationS = seconds, publishedAt = at(LocalDate.of(2024, 3, 1)) / 1000 + id.hashCode() % 1000, kind = "lesson", visual = visual, bookId = book,
        lessonNo = lesson, level = level, dupGroup = null, subjects = """["$subject"]""", tr = "", humanSubs = null, rulesVer = 1, extra = false, norm = title,
    )

    val videos = (1..12).map { n -> video("t$n", "c1", "الدرس ${ordinals[n - 1]} ــ شرح كتاب التوحيد", "Leçon $n · Explication de « Kitâb at-Tawhîd »", 5_580, "aqida", "tawhid", n) } + listOf(
        video("v6", "c2", "صلاة الاستسقاء", "La prière pour demander la pluie : définition, statut et lieu", 552, "priere", visual = "scholar"),
        video("v7", "c2", "آداب طالب العلم", "Le bon comportement de celui qui étudie", 1_260, "comportement", visual = "scholar"),
        video("v8", "c1", "صيام الأيام البيض", "Le jeûne des jours blancs", 372, "fiqh"),
        video("v10", "c1", "أحكام صلاة الجماعة", "La prière en groupe : règles et erreurs courantes", 1_140, "priere", level = 2),
        video("v11", "c2", "صلاة الخوف", "La prière en cas de peur", 498, "priere", visual = "scholar"),
        video("v9", "c1", "كيف تطلب العلم", "Par où commencer pour apprendre sa religion", 780, "comportement"),
    )
    private val ordinals get() = listOf("الأول", "الثاني", "الثالث", "الرابع", "الخامس", "السادس", "السابع", "الثامن", "التاسع", "العاشر", "الحادي عشر", "الثاني عشر")
    val channels = listOf(
        ChannelRow("c1", "الموقع الرسمي", "Site officiel", null, true, "s1", null, """["ar"]""", 13, null, null),
        ChannelRow("c2", "قناة الدروس", "Chaîne des leçons", null, true, "s2", null, """["ar"]""", 2, null, null),
    )
    private fun scholar(id: String, fr: String, ar: String) = ScholarRow(id, 1, fr, fr, ar, null, null, null, null, null, "[]", null, null, null, null, null)
    val scholars = listOf(scholar("s1", "Ibn ’Outheymine", "ابن عثيمين"), scholar("s2", "’Abdallâh al-Moutlaq", "عبد الله المطلق"))
    val subjects = listOf(
        Triple("aqida", "Croyance", "العقيدة"), Triple("priere", "Prière", "الصلاة"), Triple("fiqh", "Fiqh", "الفقه"), Triple("hadith", "Hadith", "الحديث"),
        Triple("tafsir", "Tafsir", "التفسير"), Triple("comportement", "Comportement", "الآداب"), Triple("arabe", "Langue arabe", "اللغة العربية"),
    ).mapIndexed { i, (id, fr, ar) -> SubjectRow(id, i, fr, fr, ar, "[]", "[]") }
    val books = listOf(BookRow("tawhid", 1, "كتاب التوحيد", "Kitâb at-Tawhîd", "Kitab at-Tawhid", null, "aqida", 1, null, "[]"))

    fun shelf(event: List<String> = emptyList(), welcome: String? = "v9") = Shelf(true, videos, channels, scholars, subjects, books, welcome, event)

    fun day(minus: Long) = today.minusDays(minus).toString()
    fun journal(minus: Long, type: String, ref: String, seconds: Int = 0) = JournalRow(day(minus), type, ref, seconds, at(today.minusDays(minus), 19))
    fun place(id: String, share: Float, minus: Long = 1): ProgressRow {
        val ms = videos.first { it.id == id }.durationS!! * 1000L
        return ProgressRow(id, (ms * share).toLong(), ms, share >= 1f, if (share >= 1f) at(today.minusDays(minus)) else null, at(today.minusDays(minus)), at(today.minusDays(minus)))
    }
    fun plan(id: String, day: LocalDate?, ord: Int = 0) = PlanRow(id = id.hashCode().toLong(), videoId = id, day = day?.toString(), ord = ord, createdAt = 1)
    fun card(n: Int, video: String, due: Long = 1) = CardRow(
        id = n.toLong(), guid = "g$n", lemma = "l$n", surface = "s", senseFr = "sens", senseState = "ok", sentenceAr = "جملة", videoId = video, startMs = 0, endMs = 1, state = "new", dueAt = due, createdAt = 1,
    )

    /** Three days of this week, the second lesson begun, a plan. */
    val person = Person(
        progress = listOf(place("t1", 1f, 2), place("t2", 0.32f)),
        journal = listOf(
            journal(3, "listen", "t1", 1_800), journal(2, "listen", "t1", 3_700), journal(2, "lesson_done", "t1"), journal(1, "listen", "t2", 1_790),
        ),
        plan = listOf(plan("v6", today.plusDays(1)), plan("v7", null)),
        saved = listOf(SavedRow("book:tawhid", "book", "tawhid", 1)),
    )

    fun learning(
        person: Person = this.person, shelf: Shelf = shelf(), choices: Choices = Choices(subjects = setOf("aqida"), subjectsAsked = true),
        downloads: List<Download> = emptyList(), online: Boolean = true, language: String = "fr", today: LocalDate = this.today,
    ) = Learning(person, shelf, choices, downloads, online, language, today, Clock { at(today) }, zone)

    fun saved(id: String) = Download(id, "x", "c1", "Chaîne", null, 600, 0, audioUri = "content://a/$id", status = Download.Status.DONE)
}
