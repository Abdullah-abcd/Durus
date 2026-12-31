package com.durus.core.words

/** How a written word was linked to the list. */
enum class Link {
    /** This very form is in the list. */
    EXACT,

    /** Found after taking off the article ال, alone or behind a glued و ف ب ك ل. */
    ARTICLE,

    /** Found after taking off letters that could also belong to the word: the sense is only possible. */
    GUESS,

    /** Not in the list. */
    NONE,
}

data class WordLookup(
    val surface: String,
    val form: String,
    /** Possible words, the most frequent first. Empty if unknown. */
    val lemmas: List<Lemma>,
    val link: Link,
) {
    /** Names the card: the most frequent possible word, or the bare form of an unknown word. */
    val key: String get() = lemmas.firstOrNull()?.key ?: form

    val sensesEn: List<String> get() = lemmas.mapNotNull { it.senseEn?.ifBlank { null } }.distinct()
    val sensesFr: List<String> get() = lemmas.mapNotNull { it.senseFr?.ifBlank { null } }.distinct()

    val senseState: SenseState
        get() = when {
            sensesEn.isEmpty() && sensesFr.isEmpty() -> SenseState.MISSING
            lemmas.size > 1 || link == Link.GUESS || !lemmas.first().sure -> SenseState.POSSIBLE
            else -> SenseState.OK
        }
}

class WordFinder(private val lexicon: Lexicon) {
    fun find(surface: String): WordLookup {
        val form = ArabicForm.of(surface)
        val exact = lexicon.lemmasOf(form)
        if (exact.isNotEmpty()) return lookup(surface, form, exact, Link.EXACT)
        // Fewest letters taken off first; at the same cost, every reading is kept.
        val levels = stripped(form).groupBy { it.cost }.toSortedMap().values
            .map { level -> level.map { stem -> stem to lexicon.lemmasOf(stem.form).filter(stem::allows) }.filter { it.second.isNotEmpty() } }
            .filter { it.isNotEmpty() }
        if (levels.isNotEmpty()) {
            val best = levels.first()
            val lemmas = best.flatMap { it.second }
            // والدين: « and the religion » or « parents ». Another way to cut the word means doubt.
            val sameWord = levels.drop(1).flatten().flatMap { it.second }.all { it in lemmas }
            val link = if (sameWord && best.all { it.first.article }) Link.ARTICLE else Link.GUESS
            return lookup(surface, form, lemmas, link)
        }
        return WordLookup(surface, form, emptyList(), Link.NONE)
    }

    private fun lookup(surface: String, form: String, lemmas: List<Lemma>, link: Link) =
        WordLookup(surface, form, lemmas.distinctBy { it.key }.sortedWith(compareBy({ it.rank }, { it.key })), link)

    /** [verb]: true = only a verb can be here (after س), false = no verb can (the article was taken off), null = both. */
    private data class Stem(val form: String, val cost: Int, val article: Boolean, val verb: Boolean?) {
        /** الجمعة (Friday) is not ال + جمع (to gather). A word of unknown class is allowed. */
        fun allows(lemma: Lemma): Boolean = verb == null || lemma.cls == null || lemma.cls.startsWith("v", ignoreCase = true) == verb
    }

    private fun stripped(form: String): List<Stem> {
        val out = LinkedHashSet<Stem>()
        fun add(stem: String, article: Boolean, verb: Boolean?) {
            // Two letters left are too few to guess from, except behind the article.
            if (stem.length >= 3 && stem != form) out += Stem(stem, form.length - stem.length, article, verb)
        }
        for (prefix in PREFIXES) {
            if (!form.startsWith(prefix.text)) continue
            val rest = form.substring(prefix.text.length)
            val verb = if (prefix.verb) true else if (prefix.article) false else null
            if (prefix.verb && (rest.isEmpty() || rest[0] !in "يتنا")) continue
            // و + العلم, when the list has the form العلم itself, is no guess either.
            add(rest, prefix.article || (prefix.text.isNotEmpty() && !prefix.verb && rest.startsWith("ال")), verb)
            // لل = ل + ال: the form with its article may itself be in the list. Before a third ل, one is not written
            // (لله = ل + الله, لليل = ل + الليل).
            if (prefix.text.endsWith("لل")) {
                add("ال$rest", true, null)
                add("الل$rest", true, null)
            }
            for (suffix in if (prefix.article) NOUN_ENDINGS else ALL_ENDINGS) {
                if (!rest.endsWith(suffix)) continue
                val stem = rest.dropLast(suffix.length)
                add(stem, false, verb)
                // صلاتها = صلاة + ها
                if (suffix in PRONOUNS && stem.endsWith('ت')) add(stem.dropLast(1) + "ه", false, verb)
                if (suffix == "ات") add(stem + "ه", false, verb)
            }
        }
        return out.toList()
    }

    private class Prefix(val text: String, val article: Boolean = false, val verb: Boolean = false)

    private companion object {
        /** Bare forms: here ه is also the ة of the end of words. */
        val PRONOUNS = listOf("ه", "ها", "هم", "هن", "هما", "ك", "كم", "كما", "ي", "نا", "ني")
        val NOUN_ENDINGS = listOf("ه", "ات", "ون", "ين", "ان")
        val ALL_ENDINGS = PRONOUNS + listOf("ات", "ون", "ين", "ان", "وا", "ا", "ت", "تم", "ن")

        val PREFIXES: List<Prefix> = listOf("", "و", "ف").flatMap { and ->
            listOf(Prefix(and), Prefix(and + "س", verb = true)) +
                listOf("ب", "ك", "ل").map { Prefix(and + it) } +
                listOf("ال", "بال", "كال", "لل").map { Prefix(and + it, article = true) }
        }
    }
}
