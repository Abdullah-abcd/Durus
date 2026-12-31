package com.durus.core.words

/** OK: one known sense. POSSIBLE: a guess or several senses. MISSING: « sens non disponible ». */
enum class SenseState { OK, POSSIBLE, MISSING }

/** A dictionary word. [key] is unique (vowels kept when they tell two words apart), [rank] 1 = most frequent. */
data class Lemma(
    val key: String,
    val rank: Int = Int.MAX_VALUE,
    val root: String? = null,
    val cls: String? = null,
    val senseEn: String? = null,
    val senseFr: String? = null,
    /** False when the list itself is not sure of the sense. */
    val sure: Boolean = true,
)

/** The list of words. In memory here, in `catalog.db` on the phone. */
fun interface Lexicon {
    /** Words that can be written [form] ([ArabicForm.of]); several without vowels, for example ذهب. */
    fun lemmasOf(form: String): List<Lemma>
}

/** [forms]: written form to the keys of its words. The bare form of each lemma is always added. */
class MemoryLexicon(lemmas: List<Lemma>, forms: Map<String, List<String>> = emptyMap()) : Lexicon {
    private val byForm: Map<String, List<Lemma>>

    init {
        val byKey = lemmas.associateBy { it.key }
        val index = HashMap<String, LinkedHashSet<Lemma>>()
        fun add(form: String, lemma: Lemma) {
            val bare = ArabicForm.of(form)
            if (bare.isNotEmpty()) index.getOrPut(bare) { LinkedHashSet() } += lemma
        }
        lemmas.forEach { add(it.key, it) }
        forms.forEach { (form, keys) -> keys.forEach { key -> byKey[key]?.let { add(form, it) } } }
        byForm = index.mapValues { it.value.toList() }
    }

    override fun lemmasOf(form: String): List<Lemma> = byForm[form].orEmpty()
}
