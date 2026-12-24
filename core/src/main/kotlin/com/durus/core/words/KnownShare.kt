package com.durus.core.words

/** The colour of the badge: « Facile pour toi », « Avec les sous-titres », « Avec la traduction ». */
enum class Ease { EASY, SUBTITLES, TRANSLATION }

/**
 * The words of one lesson, by bare form, with how many times each is said. Depends on the text alone: it stays true when
 * the list of words or the known words change, and it is all that is kept of a text.
 */
data class LessonWords(val counts: Map<String, Int>) {
    val said: Int get() = counts.values.sum()

    /** One line for each word: `form count`. */
    fun encode(): String = counts.entries.joinToString("\n") { "${it.key} ${it.value}" }

    companion object {
        fun of(lines: Iterable<String>): LessonWords {
            val counts = LinkedHashMap<String, Int>()
            for (line in lines) for (piece in SubtitleWords.words(line)) {
                val form = ArabicForm.of(piece.text)
                if (form.isNotEmpty()) counts.merge(form, 1, Int::plus)
            }
            return LessonWords(counts)
        }

        /** Null: not a file of ours, or cut short. */
        fun decode(text: String): LessonWords? {
            if (text.isEmpty()) return LessonWords(emptyMap())
            val counts = LinkedHashMap<String, Int>()
            for (line in text.split('\n')) {
                val n = line.substringAfter(' ', "").toIntOrNull()?.takeIf { it > 0 } ?: return null
                counts[line.substringBefore(' ')] = n
            }
            return LessonWords(counts)
        }
    }
}

/**
 * How much of a lesson the person already knows (EXPERIENCE-3 §5.1): known ÷ recognised, every repetition counted, names left
 * out of both. Words that the list does not hold count for nothing, and when they are too many the number is not reliable.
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
         * (the scholars, for example). Looks every form up: not on the main thread.
         */
        fun of(text: LessonWords, finder: WordFinder, known: Set<String>, names: Set<String> = emptySet()): KnownShare {
            var words = 0
            var recognised = 0
            var mine = 0
            for ((form, n) in text.counts) {
                val found = finder.find(form)
                if (found.link == Link.NONE) { if (form !in names) words += n; continue }
                if (found.lemmas.first().isName) continue
                words += n
                recognised += n
                if (found.key in known) mine += n
            }
            return KnownShare(words, recognised, mine, known.size)
        }
    }
}

/** The class written by the list of words for a proper name. */
val Lemma.isName: Boolean get() = cls?.lowercase()?.let { it in NAMES || it.startsWith("prop") } == true
private val NAMES = setOf("pn", "np", "nprop", "noun_prop", "name")
