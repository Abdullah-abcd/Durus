package com.durus.core.search

import com.durus.core.text.TextNorm

/** A scholar as the search knows him: every way his name is written. */
data class ScholarName(val id: String, val names: List<String>)

/** One chip of « Compris : jeûne ✕ Hajj ✕ ». */
sealed interface Topic {
    /** What was typed for it, as it was typed. */
    val typed: List<String>
    fun label(language: String): String

    /** A theme of the table. [corrected]: a typing mistake was repaired. */
    data class Theme(val theme: LinkedTheme, override val typed: List<String>, val corrected: Boolean = false) : Topic {
        override fun label(language: String) = theme.label(language)
    }

    /** A word of the titles that no theme holds. */
    data class Word(val root: String, override val typed: List<String>, val corrected: Boolean = false) : Topic {
        override fun label(language: String) = if (corrected) root else typed.joinToString(" ")
    }

    data class Scholar(val scholar: ScholarName, override val typed: List<String>) : Topic {
        override fun label(language: String): String {
            val arabic = { s: String -> s.any { it in '\u0600'..'\u06FF' } }
            return scholar.names.firstOrNull { arabic(it) == (language == "ar") } ?: scholar.names.firstOrNull().orEmpty()
        }
    }
}

/** What was understood of a sentence. */
data class Understood(
    val topics: List<Topic>,
    /** « islam », « Prophète », numbers: they only decide between equals. */
    val hints: Set<String> = emptySet(),
    /** Typed words that no title and no table know: never hidden from the person. */
    val notFound: List<String> = emptyList(),
) {
    /** « ✕ » on a chip: what the field then holds. */
    fun without(topic: Topic): String = topics.filter { it !== topic }.flatMap { it.typed }.joinToString(" ")
}

/**
 * Turns a sentence into topics, without any AI and without Internet (EXPERIENCE-3 §7.1): empty words out, linked words together,
 * a typing mistake repaired only when nobody knows the word as it was typed.
 */
class PhraseReader(
    private val table: LinkedWords,
    scholars: List<ScholarName> = emptyList(),
    /** More words that a mistake may be repaired to: names of books, of subjects. */
    others: Collection<String> = emptyList(),
) {
    private class Known(val scholar: ScholarName, val names: List<List<String>>)
    private val scholars = scholars.map { s -> Known(s, s.names.map(::nameWords).filter { it.isNotEmpty() }) }
    private val byWord = HashMap<String, LinkedTheme>().also { m -> table.themes.forEach { t -> (t.words + t.typedOnly).forEach { m.putIfAbsent(it, t) } } }
    private val phrases = table.themes.flatMap { t -> t.phrases.map { it to t } }.sortedByDescending { it.first.size }
    private val knownNames = this.scholars.flatMapTo(LinkedHashSet()) { it.names.flatten() }.filterTo(LinkedHashSet()) { it.length > 3 }
    private val otherWords = others.flatMap(TextNorm::tokens).map(WordRoot::of).filterTo(LinkedHashSet()) { it.length > 3 }

    private class Typed(val raw: String, val root: String, val chunk: String) { var used = false }

    /** [inTitles]: does a word of a title begin with this one? */
    suspend fun read(text: String, inTitles: suspend (String) -> Boolean): Understood {
        val all = typed(text)
        val full = all.filterNot { EmptyWords.has(it.raw) }.ifEmpty { all }
        val found = ArrayList<Pair<Int, Topic>>()
        val lost = ArrayList<String>()
        fun add(at: Int, topic: Topic) {
            val same = found.indexOfFirst { (_, t) -> t is Topic.Theme && topic is Topic.Theme && t.theme === topic.theme || t is Topic.Word && topic is Topic.Word && t.root == topic.root }
            if (same < 0) { found += at to topic; return }
            val (first, old) = found[same]
            found[same] = first to when (old) {
                is Topic.Theme -> old.copy(typed = old.typed + topic.typed)
                is Topic.Word -> old.copy(typed = old.typed + topic.typed)
                is Topic.Scholar -> old
            }
        }

        for ((words, theme) in phrases) for (i in 0..full.size - words.size) {
            val here = full.subList(i, i + words.size)
            if (here.none { it.used } && here.indices.all { here[it].root == words[it] }) {
                here.forEach { it.used = true }
                add(i, Topic.Theme(theme, here.map { it.chunk }.distinct()))
            }
        }
        scholar(full)?.let { (known, words) ->
            words.forEach { it.used = true }
            add(full.indexOf(words.first()), Topic.Scholar(known.scholar, words.map { it.chunk }.distinct()))
        }
        val hints = HashSet<String>()
        for ((i, w) in full.withIndex()) {
            if (w.used) continue
            val theme = byWord[w.raw] ?: byWord[w.root]
            if (theme == null && (WideWords.has(w.root) || w.raw.all { it.isDigit() })) { hints += w.root; continue }
            if (theme == null && w.raw in NAME_PARTS && full.size > 1) continue
            val near = theme ?: byWord.entries.filter { (k, _) -> WordRoot.says(w.root, k) }.maxByOrNull { it.key.length }?.value
            when {
                near != null -> add(i, Topic.Theme(near, listOf(w.chunk)))
                inTitles(w.root) || isName(w.root) -> add(i, Topic.Word(w.root, listOf(w.chunk)))
                else -> repaired(w)?.let { add(i, it) } ?: run { lost += w.chunk }
            }
        }
        // « l'islam » alone is a search like another.
        if (found.isEmpty()) full.filter { it.root in hints }.forEachIndexed { i, w -> add(i, Topic.Word(w.root, listOf(w.chunk))) }
        return Understood(found.sortedBy { it.first }.map { it.second }, if (found.isEmpty()) emptySet() else hints, lost.distinct())
    }

    private fun typed(text: String): List<Typed> {
        val out = ArrayList<Typed>()
        var before = ""
        for (chunk in text.split(Regex("\\s+")).filter { it.isNotEmpty() }) for (token in TextNorm.tokens(chunk)) {
            val word = when {
                // Without its accent, « les jeûnes » would be the young.
                token == "jeunes" && chunk.contains('û') -> "jeuner"
                // « ses règles » is not « les règles du jeûne ».
                token == "regles" && before in HERS -> "menstruation"
                else -> token
            }
            before = token
            out += Typed(word, WordRoot.of(word), chunk.trim { !it.isLetterOrDigit() })
        }
        return out
    }

    /** A name said in two words or more (« ibn baz », « صالح الفوزان »), or in one word that only one scholar bears. */
    private fun scholar(full: List<Typed>): Pair<Known, List<Typed>>? {
        var best: Triple<Double, Known, List<Typed>>? = null
        for (k in scholars) for (name in k.names) {
            val said = full.filter { w -> !w.used && name.any { sameName(it, w) } }.distinctBy { it.root }
            if (said.size < 2 || said.all { it.raw in NAME_PARTS || it.raw in FIRST_NAMES }) continue
            // One after the other, as names are said.
            if (full.indexOf(said.last()) - full.indexOf(said.first()) >= said.size + 1) continue
            val points = said.size + said.size.toDouble() / name.size
            if (best == null || points > best.first) best = Triple(points, k, said)
        }
        best?.let { return it.second to it.third }
        for (w in full) {
            if (w.used || w.root.length < 4 || w.raw in NAME_PARTS || w.raw in FIRST_NAMES || WideWords.has(w.root) || w.raw in byWord || w.root in byWord) continue
            val bearers = scholars.filter { k -> k.names.any { n -> n.any { sameName(it, w) } } }
            bearers.singleOrNull()?.let { return it to listOf(w) }
        }
        return null
    }

    private fun isName(root: String) = root.length > 2 && scholars.any { k -> k.names.any { n -> n.any { it.startsWith(root) } } }

    private fun sameName(name: String, typed: Typed): Boolean {
        val said = nameWord(typed.raw)
        return name == said || (name.length > 4 && said.length > 4 && name[0] == said[0] && distance(name, said, 1) <= 1)
    }

    private fun repaired(w: Typed): Topic? {
        val most = if (w.root.length > 6) 2 else if (w.root.length > 3) 1 else return null
        var best: Triple<Int, String, LinkedTheme?>? = null
        fun look(word: String, theme: LinkedTheme?) {
            // « ville » is a word, not a wrong « fille »: the first letter is trusted.
            if (word.length <= 3 || word[0] != w.root[0]) return
            val d = distance(w.root, word, most)
            if (d <= most && (best == null || d < best!!.first)) best = Triple(d, word, theme)
        }
        for (t in table.themes) (t.words + t.typedOnly).forEach { look(it, t) }
        knownNames.forEach { look(it, null) }
        otherWords.forEach { look(it, null) }
        val (_, word, theme) = best ?: return null
        return if (theme != null) Topic.Theme(theme, listOf(w.chunk), corrected = true) else Topic.Word(word, listOf(w.chunk), corrected = true)
    }

    companion object {
        private val HERS = setOf("ses", "mes", "tes", "leurs")
        private val NAME_PARTS = setOf("ibn", "ben", "bin", "abd", "abou", "abu", "cheikh", "chaykh", "sheikh", "shaykh", "الشيخ", "شيخ", "ابن", "بن", "عبد", "ابو", "ال", "al", "el")
        /** Alone or together, they do not say who. */
        private val FIRST_NAMES = listOf("محمد", "عبد الله", "عبدالله", "أحمد", "صالح", "عبد الرحمن", "عبدالرحمن", "علي", "إبراهيم", "سليمان", "خالد", "سعد", "ناصر", "عبد العزيز", "عبدالعزيز",
            "mohammed muhammad mouhammad mohamed abdallah abdullah ahmad ahmed salih saleh abdurrahman abderrahmane ali ibrahim sulayman khalid saad nasir abdulaziz rahman aziz")
            .flatMap(TextNorm::tokens).toHashSet()

        private fun nameWord(token: String) = TextNorm.keys(token).firstOrNull() ?: token
        private fun nameWords(name: String) = TextNorm.tokens(name).map(::nameWord)

        /** Letters missing, added, changed or swapped; more than [most] is told as [most] + 1. */
        fun distance(a: String, b: String, most: Int): Int {
            if (kotlin.math.abs(a.length - b.length) > most) return most + 1
            var before = IntArray(0)
            var last = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                val now = IntArray(b.length + 1)
                now[0] = i
                for (j in 1..b.length) {
                    now[j] = minOf(last[j] + 1, now[j - 1] + 1, last[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) now[j] = minOf(now[j], before[j - 2] + 1)
                }
                if (now.min() > most) return most + 1
                before = last
                last = now
            }
            return minOf(last[b.length], most + 1)
        }
    }
}
