package com.durus.core.words

/** The colour of the badge: « Facile pour toi », « Avec les sous-titres », « Avec la traduction ». */
enum class Ease { EASY, SUBTITLES, TRANSLATION }

/**
 * The words of one lesson, by bare form, with how many times each is said. Depends on the text alone: it stays true when
 * the list of words or the known words change.
 */
data class LessonWords(val counts: Map<String, Int>) {
    val said: Int get() = counts.values.sum()

    companion object {
        fun of(lines: Iterable<String>): LessonWords {
            val counts = LinkedHashMap<String, Int>()
            for (line in lines) for (piece in SubtitleWords.words(line)) {
                val form = ArabicForm.of(piece.text)
                if (form.isNotEmpty()) counts.merge(form, 1, Int::plus)
            }
            return LessonWords(counts)
        }
    }
}

/**
 * A lesson crossed with the list of words, once: what is kept on the phone, never the text itself. The known words may then change
 * as often as they like, nothing is looked up again. [stamp]: the list of words that was used; another one means [again].
 */
class ReadWords internal constructor(val stamp: String, internal val words: List<Word>) {
    /**
     * [key]: names the word in the list ([WordLookup.key]); null: not recognised. That is also said of a word that was only guessed, or
     * that can be read as several words: nobody can say that the person knows it.
     */
    internal class Word(val form: String, val said: Int, val key: String?, val name: Boolean)

    fun again(stamp: String, finder: WordFinder): ReadWords = of(LessonWords(words.associate { it.form to it.said }), stamp, finder)

    fun encode(): String = buildString {
        append(HEAD).append(stamp)
        for (w in words) append('\n').append(w.form).append('\t').append(w.said).append('\t').append(if (w.name) "!" else "").append(w.key.orEmpty())
    }

    companion object {
        private const val HEAD = "words 2 "
        /** The words in doubt had a key: every form is looked up again. */
        private const val OLD_HEAD = "words 1 "

        /** Looks every form up: not on the main thread. */
        fun of(text: LessonWords, stamp: String, finder: WordFinder) = ReadWords(stamp, text.counts.map { (form, n) ->
            val found = finder.find(form)
            if (found.link == Link.NONE || found.link == Link.GUESS || found.lemmas.size > 1) Word(form, n, null, false) else Word(form, n, found.key, found.lemmas.single().isName)
        })

        /** Null: not a file of ours, or cut short. */
        fun decode(text: String): ReadWords? {
            val lines = text.split('\n')
            val old = lines[0].startsWith(OLD_HEAD)
            if (!old && !lines[0].startsWith(HEAD)) return null
            return ReadWords(if (old) "" else lines[0].substring(HEAD.length), lines.drop(1).map { line ->
                val part = line.split('\t')
                val said = part.getOrNull(1)?.toIntOrNull() ?: return null
                if (part.size != 3) return null
                val name = part[2].startsWith("!")
                if (old) Word(part[0], said, null, false) else Word(part[0], said, part[2].removePrefix("!").ifEmpty { null }, name)
            })
        }
    }
}

/**
 * How much of a lesson the person already knows (EXPERIENCE-3 §5.1): known ÷ recognised, every repetition counted, names left
 * out of both. Words that the list does not hold, or that are in doubt, count for nothing, and when they are too many the number is not reliable.
 */
data class KnownShare(
    /** « Compté sur 1 240 mots » : without the names. */
    val words: Int,
    val recognised: Int,
    val known: Int,
    /** Words known in all by the person, not in this lesson. */
    val knownInAll: Int,
) {
    /** Never rounded up: 89.9 is not 90. */
    val percent: Int get() = if (recognised == 0) 0 else (known * 100L / recognised).toInt()
    /** « 9 % n'ont pas été reconnus » */
    val unrecognisedPercent: Int get() = if (words == 0) 0 else ((words - recognised) * 100L / words).toInt()

    /** False: say nothing at all, no number and no order. */
    val reliable: Boolean get() = words >= MIN_WORDS && recognised * 100L >= words * MIN_RECOGNISED_PERCENT

    val ease: Ease get() = when { percent >= EASY_FROM -> Ease.EASY; percent >= SUBTITLES_FROM -> Ease.SUBTITLES; else -> Ease.TRANSLATION }

    /** What the badge shows; null = no badge. */
    val badge: Badge? get() = if (reliable && knownInAll >= MIN_KNOWN) Badge(percent, ease, words, unrecognisedPercent) else null

    /** The place among the lessons of one subject, the smallest first; null = [UNKNOWN_PLACE]. */
    val place: Int? get() = when {
        !reliable -> null
        // Everything would be red: the easiest first, without a number and without sending anything to the end.
        knownInAll < MIN_KNOWN -> (100 - percent) / 10
        else -> when (ease) { Ease.EASY -> 0; Ease.SUBTITLES -> 10; Ease.TRANSLATION -> UNKNOWN_PLACE + 1 }
    }

    data class Badge(val percent: Int, val ease: Ease, val words: Int, val unrecognisedPercent: Int)

    companion object {
        const val MIN_WORDS = 150
        const val MIN_RECOGNISED_PERCENT = 85
        const val MIN_KNOWN = 300
        const val EASY_FROM = 90
        const val SUBTITLES_FROM = 75

        /** No reliable number: after orange, before red. */
        const val UNKNOWN_PLACE = 20

        /**
         * [known]: the keys of the known words ([WordLookup.key]). [names]: bare forms of proper names that the list may lack
         * (the scholars, for example).
         */
        fun of(text: ReadWords, known: Set<String>, names: Set<String> = emptySet()): KnownShare {
            var words = 0
            var recognised = 0
            var mine = 0
            for (w in text.words) {
                if (w.name || (w.key == null && w.form in names)) continue
                words += w.said
                if (w.key == null) continue
                recognised += w.said
                if (w.key in known) mine += w.said
            }
            return KnownShare(words, recognised, mine, known.size)
        }

        fun of(text: LessonWords, finder: WordFinder, known: Set<String>, names: Set<String> = emptySet()) = of(ReadWords.of(text, "", finder), known, names)
    }
}

/** The class written by the list of words for a proper name. */
val Lemma.isName: Boolean get() = cls?.lowercase()?.let { it in NAMES || it.startsWith("prop") } == true
private val NAMES = setOf("pn", "np", "nprop", "noun_prop", "name")
