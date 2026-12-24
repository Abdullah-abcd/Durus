package com.durus.core.search

import com.durus.core.rank.RankedVideo
import com.durus.core.text.TextNorm
import kotlin.math.ln

/** A lesson that may answer. [titles]: as shown and as published. [bookNames]: names of its book. */
class Candidate(val video: RankedVideo, titles: List<String>, bookNames: List<String> = emptyList()) {
    internal val title = titles.map(::TitleWords)
    internal val book = bookNames.map(::TitleWords)
}

/** The words of a title, ready to be compared. */
internal class TitleWords(text: String) {
    private val tokens = TextNorm.tokens(text).filterNot(EmptyWords::has)
    val roots: List<List<String>> = tokens.map(WordRoot::all)

    fun says(word: String) = roots.any { forms -> forms.any { WordRoot.says(it, word) } }
    fun begins(word: String) = roots.any { forms -> forms.any { it == word || (word.length > 2 && it.startsWith(word)) } }
    fun says(phrase: List<String>) = (0..roots.size - phrase.size).any { i -> phrase.indices.all { phrase[it] in roots[i + it] } }

    /** Most of a title that only names a recitation or a prayer filmed that day says « صلاة » or « سورة » without speaking of it. */
    val onlyRecited: Boolean = tokens.any { it in RECITED } && tokens.none { it in TAUGHT }

    private companion object {
        val RECITED = TextNorm.tokens("سورة سورتي سور تلاوة تلاوات بصوت تيسر مرتل مكررة murattal salaah surah surat فجريات القارئ").toHashSet()
        val TAUGHT = TextNorm.tokens("تفسير شرح فضل معاني معنى قصة موعظة ختم tafsir interpretation explanation").toHashSet()
    }
}

/** [points]: how well the lesson answers, before any taste. */
data class Hit(val video: RankedVideo, val points: Int)

/** « Parle des deux : jeûne + Hajj », then « Parle de : jeûne »… Never empty. */
data class Section(val topics: List<Topic>, val hits: List<Hit>, val whole: Boolean)

object Answers {
    /** Said in the title, by the book, or only by the subject. */
    private const val TITLE = 6
    private const val BOOK = 4
    private const val SUBJECT = 2

    /** 0: does not speak of it. */
    fun points(c: Candidate, topic: Topic): Int = when (topic) {
        is Topic.Theme -> {
            val t = topic.theme
            fun List<TitleWords>.say() = any { w -> t.words.any(w::says) || t.phrases.any(w::says) }
            val typed = topic.typed.flatMap(TextNorm::tokens).map(WordRoot::of).filterNot(EmptyWords::has)
            when {
                // The very word that was typed is a little better than a linked one.
                c.title.say() -> TITLE - (if (c.title.any { it.onlyRecited }) 3 else 0) + (if (typed.any { w -> c.title.any { it.says(w) } }) 1 else 0) +
                    // « Mecque et Médine »: a title that names both.
                    (if (topic.typed.size > 1 && c.title.any { w -> t.words.map(WordRoot::of).distinct().count(w::says) > 1 }) 1 else 0)
                c.book.say() -> BOOK
                t.subject != null && t.subject in c.video.subjects -> SUBJECT
                else -> 0
            }
        }
        is Topic.Word -> when {
            c.title.any { it.begins(topic.root) } -> TITLE
            c.book.any { it.begins(topic.root) } -> BOOK
            else -> 0
        }
        is Topic.Scholar -> when {
            c.video.scholar == topic.scholar.id -> TITLE
            topic.scholar.names.any { n -> c.title.any { it.says(TextNorm.tokens(n).filterNot(EmptyWords::has).map(WordRoot::of)) } } -> TITLE
            else -> 0
        }
    }

    /**
     * The lessons that speak of everything, then of some of the topics, then of each one; every lesson once, in the best place.
     * Inside a section: the best answer, then the easiest for the person ([ease], smallest first), then the order of [found],
     * which is the usual one. Nothing is left out because it is difficult.
     */
    fun sections(found: List<Candidate>, asked: Understood, ease: (String) -> Int = { 0 }): List<Section> {
        val topics = asked.topics
        if (topics.isEmpty()) return emptyList()
        class Row(val c: Candidate, val each: List<Int>, val place: Int) {
            val said = each.indices.filter { each[it] > 0 }
            val hints = asked.hints.count { h -> c.title.any { it.begins(h) } }
        }
        val rows = found.mapIndexed { i, c -> Row(c, topics.map { points(c, it) }, i) }.filter { it.said.isNotEmpty() }.distinctBy { it.c.video.key }
        fun section(at: List<Int>, of: List<Row>) = Section(
            at.map(topics::get),
            of.map { it to at.sumOf { n -> it.each[n] } * 4 + minOf(it.hints, 3) }
                .sortedWith(compareByDescending<Pair<Row, Int>> { it.second }.thenBy { ease(it.first.c.video.id) }.thenBy { it.first.place })
                .map { (row, points) -> Hit(row.c.video, points) },
            at.size == topics.size,
        )
        val out = ArrayList<Section>()
        // Most topics first. Then a much rarer topic before a common one (« prier l'istikhâra »); else the order of the sentence.
        val groups = rows.groupBy { it.said }.entries
            .sortedWith(compareByDescending<Map.Entry<List<Int>, List<Row>>> { it.key.size }.thenBy { ln(it.value.size.toDouble()).toInt() }.thenBy { it.key.joinToString("") { n -> "$n " } })
        for ((at, of) in groups) out += section(at, of)
        return out
    }

    /** What to colour in a title: the ranges of the words that made it an answer. */
    fun highlights(title: String, topics: List<Topic>): List<IntRange> {
        val out = ArrayList<IntRange>()
        val words = Regex("[\\p{L}\\p{N}\\p{M}’'ʿʾـ]+").findAll(title).map { it.range to TitleWords(it.value) }.filter { it.second.roots.isNotEmpty() }.toList()
        for (topic in topics) when (topic) {
            is Topic.Theme -> {
                for ((range, w) in words) if (topic.theme.words.any(w::says)) out += range
                for (p in topic.theme.phrases) for (i in 0..words.size - p.size) {
                    if (p.indices.all { k -> words[i + k].second.roots.any { p[k] in it } }) out += words[i].first.first..words[i + p.size - 1].first.last
                }
            }
            is Topic.Word -> for ((range, w) in words) if (w.begins(topic.root)) out += range
            is Topic.Scholar -> Unit
        }
        // Two topics may colour the same words.
        val merged = ArrayList<IntRange>()
        for (r in out.sortedBy { it.first }) if (merged.isNotEmpty() && r.first <= merged.last().last + 1) merged[merged.size - 1] = merged.last().first..maxOf(merged.last().last, r.last) else merged += r
        return merged
    }

    /** « Essayer avec un seul mot »: the topic with most answers; null when none has any, or when there is only one. */
    fun bestAlone(found: List<Candidate>, asked: Understood): Topic? =
        asked.topics.takeIf { it.size > 1 }?.map { t -> t to found.count { points(it, t) > 0 } }?.filter { it.second > 0 }?.maxByOrNull { it.second }?.first
}
