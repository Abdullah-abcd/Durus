package com.durus.app.ui2.data

import com.durus.core.rank.RankedVideo
import com.durus.core.text.TextNorm

/* What Explorer and the pages behind it read, whichever catalogue the phone has: the published one, or the channels followed by RSS. */

data class Subject(val id: String, val fr: String, val en: String, val ar: String, val near: List<String> = emptyList(), val words: List<String> = emptyList()) {
    /** Without what is between brackets: it does not fit in a button. */
    fun label(language: String) = when (language) { "fr" -> fr; "ar" -> ar; else -> en }.substringBefore(" (")
}

/** [channels]: where he speaks; his own first. */
data class ScholarInfo(val id: String, val fr: String?, val en: String?, val ar: String?, val channels: List<String>) {
    fun name(language: String): String = when (language) { "ar" -> ar ?: fr ?: en; "fr" -> fr ?: en ?: ar; else -> en ?: fr ?: ar } ?: id
}

data class ChannelInfo(
    val id: String, val name: String, val translated: String?, val avatar: String?, val official: Boolean, val scholar: String?, val count: Int?,
    /** Address used by « Suivre ». */
    val url: String = "https://www.youtube.com/channel/$id",
) {
    /** Channel names are Arabic: the translated one for those who do not read it. */
    fun label(language: String) = if (language == "ar") name else translated ?: name
}

data class BookInfo(
    val id: String, val ar: String?, val fr: String?, val en: String?, val author: String?, val subject: String?, val level: Int?,
    /** Only the links of the catalogue. Empty: no button. */
    val links: List<BookLink>,
) {
    fun title(language: String): String = when (language) { "ar" -> ar ?: fr ?: en; "fr" -> fr ?: en ?: ar; else -> en ?: fr ?: ar } ?: id
}
data class BookLink(val shop: String, val url: String)

/** One explanation of a book, in one channel. [lessons]: how many there should be, the missing ones included. */
data class SeriesInfo(val id: String, val book: String, val channel: String, val scholar: String?, val playlist: String?, val lessons: Int)

data class CompilationInfo(
    val id: String, val fr: String?, val en: String?, val ar: String?, val subject: String, val words: List<String>, val parts: Int, val seconds: Int, val firstVideo: String?,
) {
    fun title(language: String): String = when (language) { "ar" -> ar ?: fr ?: en; "fr" -> fr ?: en ?: ar; else -> en ?: fr ?: ar } ?: id
}

/** The titles of one video, read only when it is shown. */
data class LessonTitle(val id: String, val channel: String, val title: String, val french: String?, val durationSec: Int?, val publishedSec: Long?)

/**
 * The catalogue in memory. [pool] is not all of it (it can have hundreds of thousands of videos): the best of each channel and
 * what is new, enough to draw, to rank and to count what arrived. The rest is found by [LessonSource.find].
 */
class Catalogue(
    val subjects: List<Subject>, val channels: Map<String, ChannelInfo>, val scholars: Map<String, ScholarInfo>,
    val books: Map<String, BookInfo>, val series: List<SeriesInfo>, val compilations: List<CompilationInfo>, val pool: List<RankedVideo>,
) {
    val near: Map<String, List<String>> = subjects.associate { it.id to it.near }
    val subjectIds: List<String> = subjects.map { it.id }

    fun isEmpty() = pool.isEmpty()
    fun with(compilations: List<CompilationInfo>) = Catalogue(subjects, channels, scholars, books, series, compilations, pool)

    fun scholarName(v: RankedVideo, language: String): String =
        v.scholar?.let { scholars[it]?.name(language) } ?: channels[v.channel]?.label(language).orEmpty()
}

/** Everything is optional: an empty one asks for every lesson. [subject] and the others are cumulated. */
data class Query(
    val text: String = "",
    val subject: String? = null,
    val scholarSeen: Boolean = false,
    /** From, included, to, excluded. */
    val seconds: IntRange? = null,
    /** Null: any. */
    val channels: List<String>? = null,
)

interface LessonSource {
    /** Changes when the content does. */
    val stamp: Any
    suspend fun shelf(): Catalogue
    /** At most [limit], the newest first; [RankedVideo]s not yet ranked. */
    suspend fun find(query: Query, limit: Int): List<RankedVideo>
    /**
     * The lessons whose title says something of every group of [groups]: one word of the group, or several words that go together.
     * May give a few too many ([com.durus.core.search.Answers] checks); [query] without its text, as in [find].
     */
    suspend fun speaking(groups: List<List<List<String>>>, query: Query, limit: Int): List<RankedVideo> {
        if (groups.isEmpty()) return find(query, limit)
        val each = groups.map { group -> group.flatMap { words -> find(query.copy(text = words.joinToString(" ")), limit) }.associateBy { it.id } }
        return each.first().values.filter { v -> each.all { v.id in it } }.take(limit)
    }
    suspend fun byId(ids: Collection<String>): List<RankedVideo>
    suspend fun titles(ids: Collection<String>): Map<String, LessonTitle>
    /** The lessons of [book], each explanation in its order. */
    suspend fun lessonsOf(book: String): List<RankedVideo>
}

/** Do all the words of [text] begin a word of one of [names]? In any language, with or without the Arabic article. */
class NameSearch(text: String) {
    private val words = TextNorm.tokens(text).map(TextNorm::stem).filter { it.isNotEmpty() }.distinct()
    fun isEmpty() = words.isEmpty()
    fun finds(vararg names: String?): Boolean = words.isNotEmpty() && names.filterNotNull().flatMap(TextNorm::tokens).map(TextNorm::stem).let { all ->
        words.all { w -> all.any { it.startsWith(w) } }
    }
}
