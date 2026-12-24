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

    /** [videos] and what goes with them, as the app receives them: a real file. Not on the main thread. */
    fun publish(context: android.content.Context): com.durus.app.data.catalogdb.CatalogDb {
        val db = com.durus.app.data.catalogdb.CatalogDb.build(context)
        val w = db.openHelper.writableDatabase
        fun put(table: String, vararg v: Pair<String, Any?>) = w.insert(table, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, android.content.ContentValues().apply {
            v.forEach { (k, x) -> when (x) { null -> putNull(k); is Int -> put(k, x); is Long -> put(k, x); is Boolean -> put(k, x); else -> put(k, x.toString()) } }
        })
        scholars.forEach { put("scholar", "id" to it.id, "ord" to 1, "name_fr" to it.nameFr, "name_en" to it.nameEn, "name_ar" to it.nameAr, "specialties" to "[]") }
        subjects.forEach { put("subject", "id" to it.id, "ord" to it.ord, "fr" to it.fr, "en" to it.en, "ar" to it.ar, "near" to it.near, "picks" to "[]") }
        channels.forEach { put("channel", "id" to it.id, "name" to it.name, "name_tr" to it.nameTr, "official" to true, "scholar_id" to it.scholarId, "langs" to it.langs) }
        videos.forEach {
            put("video", "id" to it.id, "channel_id" to it.channelId, "title" to it.title, "title_fr" to it.titleFr, "duration_s" to it.durationS, "published_at" to it.publishedAt, "visual" to it.visual,
                "book_id" to it.bookId, "lesson_no" to it.lessonNo, "level" to it.level, "subjects" to it.subjects, "tr" to "[]", "extra" to false, "norm" to it.title)
        }
        books.forEach { put("book", "id" to it.id, "ord" to 1, "title_fr" to it.titleFr, "title_ar" to it.titleAr, "links" to "[]", "subject" to it.subject, "level" to it.level) }
        put("series", "id" to "c1:tawhid", "book_id" to "tawhid", "channel_id" to "c1", "scholar_id" to "s1", "lessons" to 12)
        (1..12).forEach { put("series_item", "series_id" to "c1:tawhid", "lesson_no" to it, "video_id" to "t$it") }
        put("meta", "key" to com.durus.app.data.catalogdb.CatalogStore.VERSION, "value" to "1")
        put("meta", "key" to com.durus.app.data.catalogdb.CatalogStore.WELCOME, "value" to "v9")
        return db
    }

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

/** A French title as the screens write it. */
fun written(french: String): String = com.durus.app.ui2.data.TitleBook("fr").of(com.durus.app.ui2.data.RawTitle("x", french)).title
