package com.durus.core.search

import com.durus.core.text.TextNorm

/** One chip of « Compris : jeûne ✕ Hajj ✕ ». */
sealed interface Topic {
    /** What was typed for it, as it was typed. */
    val typed: List<String>
    fun label(language: String): String

    /** A theme of the table. [corrected]: a typing mistake was repaired. */
    data class Theme(val theme: LinkedTheme, override val typed: List<String>, val corrected: Boolean = false) : Topic {
        override fun label(language: String) = theme.label(language)
    }

    /** A word that only the titles hold: nobody claims to know what it means, or who it names ([Understood.inTitles]). */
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

/** What was understood of a sentence. The screen says « Compris » of [understood] only, and « Dans les titres » of [inTitles]. */
data class Understood(
    val topics: List<Topic>,
    /** « islam », « Prophète », numbers: they only decide between equals. */
    val hints: Set<String> = emptySet(),
    /** Typed words that were not taken into account: never hidden from the person. */
    val notFound: List<String> = emptyList(),
    /** The text was too long: only its beginning was read, and the person is told. */
    val cut: Boolean = false,
    /**
     * « Lequel ? »: a name that several scholars of the list bear, or that says too little to be sure of one; never more than
     * [PhraseReader.MOST_MAYBE], never one of today for somebody of the past. Then no scholar is in [topics].
     */
    val maybe: List<ScholarName> = emptyList(),
    /** The words that [maybe] is about, as they were typed. */
    val maybeTyped: List<String> = emptyList(),
) {
    val understood: List<Topic> get() = topics.filter { it !is Topic.Word }
    val inTitles: List<Topic.Word> get() = topics.filterIsInstance<Topic.Word>()

    /** « ✕ » on a chip: what the field then holds. */
    fun without(topic: Topic): String = topics.filter { it !== topic }.flatMap { it.typed }.joinToString(" ")

    /** « Lequel ? » was answered: what the field then holds, his whole name in place of [maybeTyped]. */
    fun choosing(scholar: ScholarName, language: String): String =
        (listOf(Topic.Scholar(scholar, emptyList()).label(language).substringBefore(" (")) + topics.filter { t -> t.typed.any { it !in maybeTyped } }.flatMap { it.typed }).joinToString(" ")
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
    private val scholars = ScholarNames(scholars)
    private val byWord = HashMap<String, LinkedTheme>().also { m -> table.themes.forEach { t -> (t.forms + t.typedOnly).forEach { m.putIfAbsent(it, t) } } }
    private val phrases = table.themes.flatMap { t -> t.phrases.map { it to t } }.sortedByDescending { it.first.size }
    private val otherWords = others.flatMap(TextNorm::tokens).map(WordRoot::of).filterTo(LinkedHashSet()) { it.length > 3 }

    /** [link]: the word to look for in the table, null when it means something else there. */
    private class Typed(val token: String, val raw: String, val link: String?, val chunk: String) { val root = WordRoot.of(token); var used = false }

    /** [inTitles]: does a word of a title begin with this one? Asked at most [MOST_WORDS] times, twice for a word with a mistake. */
    suspend fun read(text: String, inTitles: suspend (String) -> Boolean): Understood {
        val (all, cut) = typed(text)
        val found = ArrayList<Pair<Int, Topic>>()
        val lost = ArrayList<String>()
        fun add(at: Int, topic: Topic) {
            val same = found.indexOfFirst { (_, t) -> t is Topic.Theme && topic is Topic.Theme && t.theme === topic.theme || t is Topic.Word && topic is Topic.Word && t.root == topic.root }
            if (same < 0) { if (found.size < MOST_TOPICS) found += at to topic else lost += topic.typed; return }
            val (first, old) = found[same]
            found[same] = first to when (old) {
                is Topic.Theme -> old.copy(typed = old.typed + topic.typed)
                is Topic.Word -> old.copy(typed = old.typed + topic.typed)
                is Topic.Scholar -> old
            }
        }

        // On every word: « al » and « ibn » are a part of a name.
        val name = this.scholars.find(all.map { it.token }, { i -> theme(all[i]) != null }) { i -> all[i].let { EmptyWords.has(it.token) || WideWords.has(it.root) || it.token[0].isDigit() } }
        if (name?.scholar != null) {
            val words = all.slice(name.at)
            words.forEach { it.used = true }
            add(name.at.first, Topic.Scholar(name.scholar, words.map { it.chunk }.distinct()))
        }
        // « règles » alone: rules or menses. Told, not chosen.
        all.filter { !it.used && it.link == Homographs.UNSURE }.forEach { it.used = true; lost += it.chunk }
        val full = all.filterNot { it.used || EmptyWords.has(it.token) && (it.link == null || it.link == it.token) }.ifEmpty { if (found.isEmpty() && lost.isEmpty()) all else emptyList() }
        for ((words, theme) in phrases) for (i in 0..full.size - words.size) {
            val here = full.subList(i, i + words.size)
            if (here.none { it.used } && here.indices.all { here[it].root == words[it] }) {
                here.forEach { it.used = true }
                add(all.indexOf(here[0]), Topic.Theme(theme, here.map { it.chunk }.distinct()))
            }
        }
        val hints = LinkedHashSet<String>()
        // « ibn », « Abou », « 'Abd Allah »: shown with the name that follows.
        val parts = ArrayList<String>()
        for (w in full) {
            if (w.used) continue
            val at = all.indexOf(w)
            // « أبو بكر الصديق » is one name.
            if (w.link == null && w.token == "الصديق" && at > 0) {
                val i = found.indexOfFirst { (_, t) -> t is Topic.Word && t.root == all[at - 1].root }
                if (i >= 0) { found[i] = found[i].first to (found[i].second as Topic.Word).let { it.copy(typed = it.typed + w.chunk) }; continue }
            }
            val theme = theme(w)
            if (theme != null) { add(at, Topic.Theme(theme, listOf(w.chunk))); lost += parts; parts.clear(); continue }
            if (WideWords.has(w.root) || w.token.all { it.isDigit() }) { if (parts.isEmpty()) hints += w.root else parts += w.chunk; continue }
            if (w.token in TITLES && full.size > 1) continue
            if (w.token in NAME_PARTS && w !== full.last()) { parts += w.chunk; continue }
            val chunks = (parts + w.chunk).distinct()
            parts.clear()
            if (inTitles(w.root)) add(at, Topic.Word(w.root, chunks))
            else repaired(w, inTitles)?.let { add(at, it) } ?: run { lost += chunks.joinToString(" ") }
        }
        lost += parts
        // « l'islam » alone is a search like another.
        if (found.isEmpty()) full.filter { it.root in hints }.forEach { w -> add(all.indexOf(w), Topic.Word(w.root, listOf(w.chunk))) }
        return Understood(found.sortedBy { it.first }.map { it.second }, if (found.isEmpty()) emptySet() else hints, lost.distinct(), cut, name?.maybe.orEmpty(), if (name?.scholar != null) emptyList() else name?.at?.map { all[it].chunk }.orEmpty().distinct())
    }

    private fun theme(w: Typed): LinkedTheme? = w.link?.let { l -> WordRoot.forms(l, w.raw).firstNotNullOfOrNull(byWord::get) }

    /** The words of the beginning of the text, and whether there was more. */
    private fun typed(text: String): Pair<List<Typed>, Boolean> {
        val start = text.trimStart()
        // A cut word would be another word.
        val part = if (start.length <= MOST_LETTERS) start else start.take(MOST_LETTERS).let { s -> s.indexOfLast { it.isWhitespace() }.let { if (it > 0) s.take(it) else s } }
        val every = part.split(SPACES).filter { it.isNotEmpty() }.flatMap { chunk -> TextNorm.tokens(chunk).map { it to chunk } }
        val first = every.take(MOST_WORDS)
        val formulas = Formulas.places(first.map { it.first }, first.map { Homographs.raw(it.second) })
        // « عليه السلام » alone is what is looked for.
        val read = first.filterIndexed { i, _ -> i !in formulas }.takeIf { l -> l.any { !EmptyWords.has(it.first) } } ?: first
        val raws = read.map { Homographs.raw(it.second) }
        val links = Homographs.of(read.map { it.first }, raws)
        return read.mapIndexed { i, (token, chunk) -> Typed(token, raws[i], links[i], chunk.trim { !it.isLetterOrDigit() }) } to (part.length < start.trimEnd().length || every.size > MOST_WORDS)
    }

    /**
     * One wrong letter in a word that nobody knows, and only when it cannot be another word: a short one, or one that only ends
     * differently (« marin », « mari »), is left as it is.
     */
    private suspend fun repaired(w: Typed, inTitles: suspend (String) -> Boolean): Topic? {
        if (w.root.length < 5 || w.link == null || w.token in RIGHT) return null
        val themes = table.themes.filter { t -> t.words.any { mistaken(w.root, it) } || t.typedOnly.any { mistaken(w.root, it) } }
        if (themes.size == 1) return Topic.Theme(themes.single(), listOf(w.chunk), corrected = true)
        if (themes.isNotEmpty()) return null
        val word = otherWords.filter { mistaken(w.root, it) }.singleOrNull() ?: return null
        return if (inTitles(word)) Topic.Word(word, listOf(w.chunk), corrected = true) else null
    }

    private fun mistaken(typed: String, word: String): Boolean {
        // « ville » is a word, not a wrong « fille »: the first letter is trusted.
        if (word.length < 4 || word[0] != typed[0] || distance(typed, word, 1) != 1) return false
        // Two letters in the wrong order, or one said twice or once.
        val slip = typed.length == word.length && typed.toList().sorted() == word.toList().sorted() || typed.length != word.length && DOUBLED.replace(typed, "$1") == DOUBLED.replace(word, "$1")
        return slip || typed.length > 5 && !typed.startsWith(word.dropLast(1)) && !word.startsWith(typed.dropLast(1)) && typed[0] in 'a'..'z'
    }

    companion object {
        /** A sentence, even a long one. Beyond, a pasted text says too many things to be a question. */
        const val MOST_LETTERS = 400
        const val MOST_WORDS = 40
        const val MOST_TOPICS = 5
        const val MOST_MAYBE = 5
        private val SPACES = Regex("\\s+")
        private val DOUBLED = Regex("(.)\\1+")
        private val TITLES = setOf("cheikh", "chaykh", "sheikh", "shaykh", "الشيخ", "شيخ")
        private val NAME_PARTS = setOf("ibn", "ben", "bin", "bint", "abd", "abou", "abu", "oum", "umm", "ابن", "بن", "بنت", "عبد", "ابو", "ابي", "ام", "ال", "el")
        /** Right words that one letter separates from a word of the table. */
        private val RIGHT = setOf("manager", "sermon", "sermons", "fumier", "campagne", "campagnon", "servant")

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
