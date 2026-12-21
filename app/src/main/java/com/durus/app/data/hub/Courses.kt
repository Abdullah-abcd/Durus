package com.durus.app.data.hub

import com.durus.app.core.AppGraph
import com.durus.app.data.islamic.Book
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueContext
import org.json.JSONArray
import org.json.JSONObject

/** Beginner, intermediate, advanced: so everyone knows where to start and what comes next. */
enum class Level(val title: T) {
    BEGINNER(T("Débutant", "Beginner", "مبتدئ")),
    INTERMEDIATE(T("Intermédiaire", "Intermediate", "متوسط")),
    ADVANCED(T("Avancé", "Advanced", "متقدم")),
}

/** A subject of the official series, found by these YouTube searches (limited to the list). */
class CourseSubject(val id: String, val title: T, val queries: List<String>, val onlyBeginner: Boolean = false)

/** An official series (a complete course), its subject and its level. */
data class Course(val ref: PlaylistRef, val channel: String, val subject: CourseSubject, val level: Level)

object Courses {
    val subjects = listOf(
        // The basics everybody needs first (behaviour, leaving the ways of the Jahiliyya) are for beginners.
        CourseSubject("prayer", T("La prière", "Prayer", "الصلاة"), listOf("شرح صفة صلاة النبي", "شرح شروط الصلاة")),
        CourseSubject("aqida", T("Croyance", "Creed", "العقيدة"), listOf("شرح العقيدة", "شرح التوحيد", "الأسماء والصفات")),
        CourseSubject("akhlaq", T("Comportement", "Character", "الأخلاق والآداب"), listOf("شرح الأخلاق", "مكارم الأخلاق", "شرح الآداب"), onlyBeginner = true),
        CourseSubject("jahiliyya", T("Quitter la Jahiliyya", "Leaving the Jahiliyya", "مسائل الجاهلية"), listOf("شرح مسائل الجاهلية"), onlyBeginner = true),
        CourseSubject("fiqh", T("Fiqh", "Fiqh", "الفقه"), listOf("شرح أحكام الطهارة", "شرح أحكام الصيام", "شرح منهج السالكين", "شرح زاد المستقنع")),
        CourseSubject("hadith", T("Hadith", "Hadith", "الحديث"), listOf("شرح الأربعين النووية", "شرح عمدة الأحكام", "شرح بلوغ المرام")),
        CourseSubject("tafsir", T("Tafsir", "Tafsir", "التفسير"), listOf("تفسير جزء عم", "شرح مقدمة التفسير")),
        CourseSubject("sira", T("Sira et biographies", "Sira and biographies", "السيرة والتراجم"), listOf("السيرة النبوية", "قصص الأنبياء", "سير الصحابة")),
        CourseSubject("family", T("Famille", "Family", "الأسرة"), listOf("شرح أحكام النكاح", "تربية الأولاد")),
        CourseSubject("hereafter", T("L'au-delà", "The Hereafter", "الآخرة"), listOf("شرح أحوال القبر", "أهوال يوم القيامة")),
        CourseSubject("arabic", T("Langue arabe", "Arabic", "اللغة العربية"), listOf("شرح الآجرومية", "شرح قطر الندى")),
    )

    private val beginnerWords = listOf("للمبتدئين", "مبادئ", "المبادئ", "الأصول الثلاثة", "القواعد الأربع", "نواقض", "الأربعين",
        "آداب", "أخلاق", "الأخلاق", "الجاهلية", "صفة الصلاة", "صفة صلاة", "شروط الصلاة", "الدروس المهمة", "تيسير", "مختصر",
        "الطهارة", "قصص الأنبياء", "جزء عم", "الآجرومية")
    private val intermediateWords = listOf("كتاب التوحيد", "كشف الشبهات", "الواسطية", "عمدة", "لمعة الاعتقاد", "منهج السالكين",
        "الورقات", "رياض الصالحين", "أصول السنة", "نخبة الفكر", "قطر الندى", "السيرة النبوية")
    private val advancedWords = listOf("بلوغ المرام", "زاد المستقنع", "الروض المربع", "التدمرية", "الحموية", "الطحاوية",
        "فتح الباري", "صحيح البخاري", "صحيح مسلم", "القواعد الفقهية", "أصول الفقه", "ألفية", "شرح السنة للبربهاري")

    fun levelOf(name: String, count: Long, subject: CourseSubject? = null): Level {
        if (subject?.onlyBeginner == true) return Level.BEGINNER
        Book.of(name)?.let { return it.level }
        return when {
            advancedWords.any { it in name } -> Level.ADVANCED
            intermediateWords.any { it in name } -> Level.INTERMEDIATE
            beginnerWords.any { it in name } -> Level.BEGINNER
            count in 1..12 -> Level.BEGINNER
            count in 13..45 -> Level.INTERMEDIATE
            else -> Level.ADVANCED
        }
    }

    /** A real course, not any playlist (a playlist found by itself from 4 videos is not one). */
    fun isCourse(ctx: QueueContext): Boolean =
        Book.of(ctx.title) != null || com.durus.app.ui.components.isCourse(ctx.title, ctx.items.size.toLong()) && ctx.items.size >= 5

    /** The official series of a subject (searches kept a week on the phone). */
    fun of(subject: CourseSubject): List<Course> = subject.queries.flatMap { q ->
        runCatching { HubRepository.playlists(Section(subject.title, q, emptyList())) }.getOrDefault(emptyList())
    }.distinctBy { it.first.url }
        .filter { (p, _) -> com.durus.app.ui.components.isCourse(p.name, p.count) && p.count >= 3 }
        .map { (p, ch) -> Course(p, ch, subject, levelOf(p.name, p.count, subject)) }

    /**
     * The one series we would give a beginner now: the season's (Ramadan, Hajj) when it is close, else the
     * first beginner course of the basic subjects that is not started — never a book (books have their place).
     */
    fun suggestion(started: Set<String>): Course? {
        val season = runCatching { com.durus.app.data.islamic.HijriCalendar.upcoming() }.getOrNull()?.takeIf { it.inDays <= 10 }
        if (season != null) {
            val hub = Hub.of(season.event)
            hub.sections.take(2).forEach { s ->
                runCatching { HubRepository.playlists(s) }.getOrDefault(emptyList())
                    .firstOrNull { (p, _) -> com.durus.app.ui.components.isCourse(p.name, p.count) && Book.of(p.name) == null && "pl:${p.url}" !in started }
                    ?.let { (p, ch) -> return Course(p, ch, subjects[0], Level.BEGINNER) }
            }
        }
        for (subject in subjects.take(4)) {
            of(subject).filter { it.level == Level.BEGINNER && Book.of(it.ref.name) == null && "pl:${it.ref.url}" !in started }
                .sortedBy { kotlin.math.abs(it.ref.count - 15) }
                .firstOrNull()?.let { return it }
        }
        return null
    }

    /** The book to propose: the season's if any, else the first beginner book not started. */
    fun bookSuggestion(started: Set<Book>): Book {
        val season = runCatching { com.durus.app.data.islamic.HijriCalendar.upcoming() }.getOrNull()?.takeIf { it.inDays <= 10 }
        season?.let { s -> Book.entries.firstOrNull { s.event in it.season }?.let { return it } }
        return Book.entries.firstOrNull { it.level == Level.BEGINNER && it.season.isEmpty() && it !in started } ?: Book.THALATHA
    }
}

/**
 * The series and books the user chose as his main ones ("pin"): they stay at the top of Home until they
 * are finished. Three series and two books at most.
 */
object Pins {
    const val MAX_SERIES = 3
    const val MAX_BOOKS = 2

    data class PinnedSeries(val ref: PlaylistRef, val channel: String) { val key get() = "pl:${ref.url}" }

    fun series(): List<PinnedSeries> = runCatching {
        val a = JSONArray(AppGraph.kv.get("pins_series") ?: "[]")
        (0 until a.length()).map { a.getJSONObject(it) }.map {
            PinnedSeries(PlaylistRef(it.getString("url"), it.getString("name"), it.optString("thumb").ifEmpty { null }, it.optLong("count")),
                it.optString("ch"))
        }
    }.getOrDefault(emptyList())

    fun books(): List<Book> = AppGraph.kv.get("pins_books").orEmpty().split(',')
        .mapNotNull { n -> Book.entries.firstOrNull { it.name == n } }

    fun isPinned(url: String) = series().any { it.ref.url == url }
    fun isPinned(book: Book) = book in books()

    /** Pins (or unpins) a series; returns false when it was unpinned. The oldest leaves when full. */
    fun toggle(ref: PlaylistRef, channel: String): Boolean {
        val list = series().toMutableList()
        val had = list.removeAll { it.ref.url == ref.url }
        if (!had) { list.add(0, PinnedSeries(ref, channel)); while (list.size > MAX_SERIES) list.removeAt(list.lastIndex) }
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("url", it.ref.url).put("name", it.ref.name).put("thumb", it.ref.thumbnail ?: "")
            .put("count", it.ref.count).put("ch", it.channel)) }
        AppGraph.kv.put("pins_series", a.toString())
        changed.value++
        return !had
    }

    fun toggle(book: Book): Boolean {
        val list = books().toMutableList()
        val had = list.remove(book)
        if (!had) { list.add(0, book); while (list.size > MAX_BOOKS) list.removeAt(list.lastIndex) }
        AppGraph.kv.put("pins_books", list.joinToString(",") { it.name })
        changed.value++
        return !had
    }

    /** Bumped on every change, so Home redraws. */
    val changed = kotlinx.coroutines.flow.MutableStateFlow(0)
}
