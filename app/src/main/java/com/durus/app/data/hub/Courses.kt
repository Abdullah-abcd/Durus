package com.durus.app.data.hub

import com.durus.app.core.AppGraph
import com.durus.app.data.islamic.Book
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueContext
import org.json.JSONArray
import org.json.JSONObject

/** Beginner, intermediate, advanced: so everyone knows where to start and what comes next. */
enum class Level(val title: T, val color: Long) {
    // Quiet, slightly greyed tones (sage, ochre, brick) that sit well with black and gold.
    BEGINNER(T("Débutant", "Beginner", "مبتدئ"), 0xFF8FB38A),
    INTERMEDIATE(T("Intermédiaire", "Intermediate", "متوسط"), 0xFFCFA25E),
    ADVANCED(T("Avancé", "Advanced", "متقدم"), 0xFFC2766B),
}

/** A subject of the official series, found by these YouTube searches (limited to the list). */
class CourseSubject(val id: String, val title: T, val queries: List<String>, val onlyBeginner: Boolean = false,
                    val words: List<String> = emptyList())

/** An official series (a complete course), its subject and its level. */
data class Course(val ref: PlaylistRef, val channel: String, val subject: CourseSubject, val level: Level)

/** Is a playlist a real course by its length? Measured once when the playlist is opened, then kept. */
object CourseCheck {
    data class Info(val count: Int, val totalSec: Long)

    fun long(items: List<com.durus.app.data.model.QueueItem>): Boolean {
        val known = items.filter { it.durationSec > 0 }
        if (known.size < items.size / 2) return items.size >= 3 // durations unknown: do not judge
        val total = known.sumOf { it.durationSec } * items.size / known.size.coerceAtLeast(1)
        val avg = total / items.size.coerceAtLeast(1)
        return items.size >= 3 && total >= 75 * 60 && (avg >= 8 * 60 || (items.size >= 40 && total >= 3 * 3600))
    }

    fun remember(url: String, items: List<com.durus.app.data.model.QueueItem>) {
        runCatching {
            AppGraph.kv.put("plcheck:$url", if (long(items)) "1" else "0")
            val known = items.filter { it.durationSec > 0 }
            if (known.isNotEmpty()) AppGraph.kv.put("plinfo:$url", "${items.size}|${known.sumOf { it.durationSec } / known.size}")
        }
    }

    /** Number of lessons and average length (seconds), once the playlist was opened. */
    fun info(url: String): Pair<Int, Long>? = AppGraph.kv.get("plinfo:$url")?.split('|')?.let { p ->
        p.getOrNull(0)?.toIntOrNull()?.let { n -> n to (p.getOrNull(1)?.toLongOrNull() ?: 0L) }
    }

    /** true / false when known; null when never measured. */
    fun known(url: String): Boolean? = AppGraph.kv.get("plcheck:$url")?.let { it == "1" }

    /** Measures it now (loads the playlist; kept for later). */
    fun verify(url: String): Boolean = known(url) ?: runCatching {
        long(AppGraph.newPipe.playlist(url, max = 300).items)
    }.getOrDefault(false)
}

object Courses {
    val subjects = listOf(
        // The basics everybody needs first (behaviour, leaving the ways of the Jahiliyya) are for beginners.
        CourseSubject("prayer", T("Prière", "Prayer", "الصلاة"), listOf("شرح صفة صلاة النبي", "شرح شروط الصلاة"), words = listOf("صلاة", "الصلاة")),
        CourseSubject("aqida", T("Croyance", "Creed", "العقيدة"), listOf("شرح العقيدة", "شرح التوحيد", "الأسماء والصفات"), words = listOf("توحيد", "التوحيد", "عقيدة", "العقيدة", "الأصول الثلاثة", "الواسطية", "كشف الشبهات", "القواعد الأربع", "نواقض", "الإيمان", "أصول السنة", "الطحاوية", "التدمرية", "الحموية", "لمعة")),
        CourseSubject("akhlaq", T("Comportement", "Character", "الأخلاق والآداب"), listOf("شرح الأخلاق", "مكارم الأخلاق", "شرح الآداب"), onlyBeginner = true, words = listOf("أخلاق", "الأخلاق", "آداب", "الآداب")),
        CourseSubject("jahiliyya", T("Quitter la Jahiliyya", "Leaving the Jahiliyya", "مسائل الجاهلية"), listOf("شرح مسائل الجاهلية"), onlyBeginner = true, words = listOf("الجاهلية")),
        CourseSubject("fiqh", T("Fiqh", "Fiqh", "الفقه"), listOf("شرح أحكام الطهارة", "شرح أحكام الصيام", "شرح منهج السالكين", "شرح زاد المستقنع"), words = listOf("فقه", "الفقه", "الطهارة", "الصيام", "الزكاة", "الحج", "منهج السالكين", "زاد المستقنع", "عمدة الفقه", "البيوع", "الروض")),
        CourseSubject("hadith", T("Hadith", "Hadith", "الحديث"), listOf("شرح الأربعين النووية", "شرح عمدة الأحكام", "شرح بلوغ المرام"), words = listOf("حديث", "الحديث", "الأربعين", "بلوغ المرام", "عمدة الأحكام", "رياض الصالحين", "صحيح البخاري", "صحيح مسلم", "نخبة الفكر")),
        CourseSubject("tafsir", T("Tafsir", "Tafsir", "التفسير"), listOf("تفسير جزء عم", "شرح مقدمة التفسير"), words = listOf("تفسير", "التفسير", "سورة")),
        CourseSubject("sira", T("Sira et biographies", "Sira and biographies", "السيرة والتراجم"), listOf("السيرة النبوية", "قصص الأنبياء", "سير الصحابة"), words = listOf("السيرة", "سيرة", "قصص الأنبياء", "الصحابة")),
        CourseSubject("family", T("Famille", "Family", "الأسرة"), listOf("شرح أحكام النكاح", "تربية الأولاد"), words = listOf("النكاح", "الأسرة", "تربية", "الزواج")),
        CourseSubject("hereafter", T("Au-delà", "The Hereafter", "الآخرة"), listOf("شرح أحوال القبر", "أهوال يوم القيامة"), words = listOf("القبر", "القيامة", "الآخرة", "الجنة والنار")),
        CourseSubject("arabic", T("Langue arabe", "Arabic", "اللغة العربية"), listOf("شرح الآجرومية", "شرح قطر الندى"), words = listOf("الآجرومية", "النحو", "قطر الندى", "الصرف")),
    )

    /** The subjects shown at a level (the first steps are for beginners only). */
    fun subjectsAt(level: Level) = subjects.filter { level == Level.BEGINNER || !it.onlyBeginner }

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

    /**
     * A real course, not any playlist: a book's explanation or a course title, and real length — lessons of
     * ~10 min or more, or very many short parts (200 × 2 min is a course; 30 × 50 s are fatwas, not one).
     */
    fun isCourse(ctx: QueueContext): Boolean {
        if (!CourseCheck.long(ctx.items)) return false
        return Book.of(ctx.title) != null || com.durus.app.ui.components.isCourse(ctx.title, ctx.items.size.toLong()) && ctx.items.size >= 3
    }

    /** A course of several lessons, begun: shown apart from the single videos. */
    fun isSeries(ctx: QueueContext) = ctx.items.size > 1 && isCourse(ctx)

    /** The subject of a course, from the words of its title. */
    fun subjectOf(name: String): CourseSubject? = subjects.firstOrNull { s -> s.words.any { it in name } }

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
                    .filter { (p, _) -> com.durus.app.ui.components.isCourse(p.name, p.count) && Book.of(p.name) == null && "pl:${p.url}" !in started }
                    .take(4).firstOrNull { (p, _) -> CourseCheck.verify(p.url) }
                    ?.let { (p, ch) -> return Course(p, ch, subjects[0], Level.BEGINNER) }
            }
        }
        for (subject in subjects.take(4)) {
            ScholarRank.sort(of(subject).filter { it.level == Level.BEGINNER && Book.of(it.ref.name) == null && "pl:${it.ref.url}" !in started }) { it.channel }
                .take(5).firstOrNull { CourseCheck.verify(it.ref.url) }?.let { return it }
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
 * The courses the user chose as his main ones ("pin"): they stay on top of Home until finished.
 * A book is pinned through the course explaining it (two books at most); other series, one per subject.
 * When full, nothing is replaced by itself: the user is told, and can replace by a long press.
 */
object Pins {
    const val MAX_BOOKS = 2

    /** [subject]: "book:<BOOK>" for a book's explanation, else the subject id ("other" if unknown). */
    data class PinnedSeries(val ref: PlaylistRef, val channel: String, val subject: String) { val key get() = "pl:${ref.url}" }

    enum class Result { PINNED, UNPINNED, FULL }

    fun subjectFor(name: String): String =
        Book.of(name)?.let { "book:${it.name}" } ?: Courses.subjectOf(name)?.id ?: "other"

    fun series(): List<PinnedSeries> = runCatching {
        val a = JSONArray(AppGraph.kv.get("pins_series") ?: "[]")
        (0 until a.length()).map { a.getJSONObject(it) }.map {
            val ref = PlaylistRef(it.getString("url"), it.getString("name"), it.optString("thumb").ifEmpty { null }, it.optLong("count"))
            PinnedSeries(ref, it.optString("ch"), it.optString("subject").ifEmpty { subjectFor(ref.name) })
        }
    }.getOrDefault(emptyList())

    /** Books pinned through one of their explanations. */
    fun books(): List<Book> = series().mapNotNull { p -> p.subject.removePrefix("book:").takeIf { p.subject.startsWith("book:") }
        ?.let { n -> Book.entries.firstOrNull { it.name == n } } }.distinct()

    fun isPinned(url: String) = series().any { it.ref.url == url }

    /** What would have to leave for this one to be pinned (null: there is room). */
    fun conflict(name: String, forced: String? = null): PinnedSeries? {
        val subject = forced ?: subjectFor(name)
        val list = series()
        return if (subject.startsWith("book:")) {
            list.firstOrNull { it.subject == subject } ?: list.filter { it.subject.startsWith("book:") }.takeIf { it.size >= MAX_BOOKS }?.last()
        } else list.firstOrNull { it.subject == subject }
    }

    @Synchronized
    fun toggle(ref: PlaylistRef, channel: String, subject: String? = null): Result {
        val list = series().toMutableList()
        if (list.removeAll { it.ref.url == ref.url }) { save(list); return Result.UNPINNED }
        if (conflict(ref.name, subject) != null) return Result.FULL
        list.add(0, PinnedSeries(ref, channel, subject ?: subjectFor(ref.name))); save(list)
        return Result.PINNED
    }

    /** Long press: this one takes the place of the one in the way. */
    @Synchronized
    fun replace(ref: PlaylistRef, channel: String, subject: String? = null) {
        val list = series().toMutableList()
        conflict(ref.name, subject)?.let { c -> list.removeAll { it.ref.url == c.ref.url } }
        list.removeAll { it.ref.url == ref.url }
        list.add(0, PinnedSeries(ref, channel, subject ?: subjectFor(ref.name))); save(list)
    }

    @Synchronized
    fun unpin(url: String) { save(series().filter { it.ref.url != url }) }

    private fun save(list: List<PinnedSeries>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("url", it.ref.url).put("name", it.ref.name).put("thumb", it.ref.thumbnail ?: "")
            .put("count", it.ref.count).put("ch", it.channel).put("subject", it.subject)) }
        AppGraph.kv.put("pins_series", a.toString())
        synchronized(changed) { changed.value++ }
    }

    /** Bumped on every change, so Home redraws. */
    val changed = kotlinx.coroutines.flow.MutableStateFlow(0)
}

/**
 * The order in which scholars are proposed: the ones the user chose (preferences), then the ones he
 * watches most, then the great scholars first. Never shown as a ranking.
 */
object ScholarRank {
    fun chosen(): List<String> = AppGraph.kv.get("pref_scholars").orEmpty().split('|').filter { it.isNotBlank() }
    fun setChosen(names: List<String>) { AppGraph.kv.put("pref_scholars", names.joinToString("|")); Taste.invalidate() }

    /** Scholars by how much the user watches them (lessons, clips, likes, shares). */
    fun watched(): List<Pair<String, Int>> {
        val channels = AppGraph.catalog.channels.value.associateBy { it.id }
        return runCatching { Signals.watched(300) }.getOrDefault(emptyList())
            .mapNotNull { channels[it.channelId]?.dedicatedTo }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.value }
    }

    /** Lower is proposed first. */
    fun score(scholar: String?): Int {
        if (scholar == null) return 5_000
        val chosen = chosen()
        if (scholar in chosen) return chosen.indexOf(scholar)
        val w = watchedCache.indexOfFirst { it.first == scholar }
        if (w >= 0 && watchedCache[w].second >= 3) return 100 + w
        return 1_000 + AppGraph.scholars.rank(scholar)
    }

    @Volatile private var watchedCache: List<Pair<String, Int>> = emptyList()
    private var watchedAt = 0L

    fun <T> sort(items: List<T>, channelName: (T) -> String): List<T> {
        if (System.currentTimeMillis() - watchedAt > 60_000) { watchedCache = watched(); watchedAt = System.currentTimeMillis() }
        val byName = AppGraph.catalog.channels.value.associateBy { it.name }
        return items.sortedBy { score(byName[channelName(it)]?.dedicatedTo) }
    }
}
