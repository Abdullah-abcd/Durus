package com.durus.core.search

import com.durus.core.rank.RankedVideo
import com.durus.core.text.TextNorm
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The search on real titles: 300 lessons drawn by chance from the catalogue (docs/refonte/echantillon.csv). */
class PhraseSearchTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "docs/refonte/echantillon.csv").exists() }
    private val lessons: List<Candidate> = File(root, "docs/refonte/echantillon.csv").readLines().drop(1).map(::cells).map { c ->
        Candidate(RankedVideo(c[0], c[2], durationSec = c[5].toIntOrNull()), listOf(c[4]))
    }
    private val scholars = Json.parseToJsonElement(File(root, "data/scholars.json").readText()).jsonArray.map { s ->
        ScholarName(s.jsonObject["name"]!!.jsonPrimitive.content, s.jsonObject["names"]!!.jsonArray.map { it.jsonPrimitive.content })
    }
    private val reader = PhraseReader(LinkedWords.table, scholars)

    private fun cells(line: String): List<String> {
        val out = ArrayList<String>(); val now = StringBuilder(); var quoted = false
        for (c in line) when { c == '"' -> quoted = !quoted; c == ',' && !quoted -> { out += now.toString(); now.clear() }; else -> now.append(c) }
        return out + now.toString()
    }
    private fun read(text: String) = runBlocking { reader.read(text) { w -> lessons.any { c -> c.title.any { it.begins(w) } } } }
    private fun find(text: String): List<Section> = Answers.sections(lessons, read(text))
    private fun first(text: String, n: Int = 5) = find(text).flatMap { it.hits }.take(n).map { it.video.id }
    private fun names(text: String) = read(text).topics.map { it.label("fr") }

    /** The sentence, then the lessons that answer it: one of them must be among the first five. */
    private val sentences: List<Pair<String, String>> = listOf(
        "une vidéo sur le jeûne quand tu es au Hajj" to "102",
        "est-ce que je peux faire une piqûre quand je jeûne ?" to "189",
        "can I take an injection while fasting" to "189",
        "comment faire le hajj comme le prophète" to "91",
        "quelle invocation faire le jour de arafat" to "153",
        "tawaf à l'intérieur du hijr" to "297",
        "faut-il prier deux rakaat pour l'ihram" to "181",
        "prière pour demander la pluie" to "130 253",
        "صلاة الاستسقاء" to "130 253",
        "les bienfaits de l'aumône" to "133",
        "pourquoi c'est grave de répandre des rumeurs sur les réseaux sociaux" to "134",
        "comment faire la prière de consultation istikhara" to "184",
        "how to pray istikhara" to "184",
        "est-ce que je peux prier l'isha derrière un imam qui fait tarawih" to "187",
        "la nuit du destin" to "235",
        "quand est laylat al qadr" to "235",
        "je veux divorcer" to "3 174",
        "mon mari ne me donne pas d'argent" to "188",
        "zakat pour aider quelqu'un à se marier" to "180",
        "raccourcir la prière en voyage" to "138",
        "peut-on regrouper les prières quand il pleut" to "246",
        "joining prayers because of rain" to "246",
        "je suis malade et je ne peux pas me prosterner" to "183",
        "ce qui annule les ablutions" to "280",
        "comment se laver après les toilettes" to "281",
        "comment faire le ghusl" to "282",
        "une femme qui a ses règles" to "284 139",
        "bleeding before period menses" to "139 284",
        "tafsir de sourate al ikhlas" to "216",
        "شرح كتاب التوحيد لابن عثيمين" to "215 217 218 219",
        "différence entre islam et foi" to "18",
        "cours de grammaire arabe nahw" to "50 51 52 53 54",
        "partage de l'héritage" to "117",
        "invoquer contre ses enfants" to "62",
        "j'ai des mauvaises pensées waswas" to "63",
        "superstition et mauvais présage" to "64",
        "la médisance" to "154",
        "je n'arrive pas à me lever pour prier la nuit" to "152",
        "invocation du voyage" to "286",
        "que dire après la prière, les dhikr" to "28",
        "qui entre au paradis sans jugement" to "135",
        "comment soigner la magie" to "136",
        "fêter l'anniversaire du prophète mawlid" to "299",
        "viande dont on ne sait pas si on a dit bismillah" to "101",
        "prier sur un mort déjà enterré" to "237",
        "est-ce que la contraception est permise" to "238",
        "le muezzin peut-il être payé un salaire" to "48",
        "itikaf dans toutes les mosquées" to "46",
        "la nuit du 27 rajab" to "104",
        "que faire le jour de achoura" to "1 4",
        "profiter du ramadan" to "29",
        "les horreurs du jour du jugement" to "7 125",
        "nous allons tous mourir" to "9",
        "faire un vœu qu'on ne peut pas tenir" to "95 99",
        "the ruling of visiting a fortune teller" to "26",
        "évolution de l'athéisme" to "0",
        "chirurgie esthétique" to "60",
        "comment aider mes enfants pendant les examens" to "186",
        "pleurer par crainte d'Allah" to "132",
        "la femme peut-elle appeler à l'islam" to "115",
        "les attentats ne sont pas du jihad" to "222",
        "peut-on faire la grève de la faim" to "45",
        "différence entre la dawa et ordonner le bien" to "177",
        "les histoires des prophètes dans le coran" to "178",
        "haut-parleur à la mosquée innovation" to "236",
        "quelle ville est la meilleure entre la mecque et médine" to "295",
        "هل يجوز الجمع في المطر" to "246",
        "حكم الطلاق" to "3 174",
        "أحكام الحيض" to "284 139",
    )

    @Test fun `one good lesson among the first five`() {
        val missed = sentences.filter { (text, good) -> first(text).none { it in good.split(' ') } }
        println("search: ${sentences.size - missed.size} of ${sentences.size}")
        missed.forEach { (t, g) -> println("  missed: $t -> ${read(t).topics.map { it.label("fr") }} lost ${read(t).notFound}; first ${first(t)}, wanted $g") }
        assertTrue(sentences.size >= 40)
        assertTrue("$missed", missed.isEmpty())
    }

    /** Written once the table was finished, which was not changed for them: closer to what will be felt. 8 of 10 is the aim (FAITS-3 D). */
    @Test fun `sentences the table was not made for`() {
        val new = listOf(
            "mon frère est décédé, puis-je prier pour lui après l'enterrement" to "237", "ma femme refuse de coucher avec moi" to "171", "combien de km pour raccourcir la prière" to "138",
            "est-ce que les anges sont meilleurs que les hommes" to "15", "est-ce que le prophète est vivant dans sa tombe" to "93", "verra-t-on Allah au paradis" to "116",
            "comment protéger sa maison du diable" to "137", "je passe trop de temps devant la télé" to "185", "se lécher les doigts après manger" to "173",
            "travailler comme imam contre de l'argent" to "48", "mon associé refuse de payer" to "100", "how should muslims deal with fear and hope" to "61",
            "c'est quoi le salafisme" to "92", "la baraka dans la science" to "150", "peut-on dire inshallah en parlant de sa foi" to "16", "why do we fast three days in hajj" to "102",
            "le consensus des savants" to "70 72 73 74", "les invocations du qounout" to "264", "takbirs de l'aïd" to "86", "comment prier la prière du voyageur" to "138",
            "I lost blessings because of my sins" to "90", "kitab at tawhid leçon 1" to "217", "الفرق بين المسلم والمؤمن" to "18", "يوم عاشوراء" to "1", "كيف أتوب من الذنوب" to "90",
        )
        val good = new.filter { (t, g) -> first(t).any { it in g.split(' ') } }
        println("new sentences: ${good.size} of ${new.size}")
        (new - good.toSet()).forEach { (t, g) -> println("  missed: $t -> ${names(t)} lost ${read(t).notFound}; first ${first(t)}, wanted $g") }
        assertTrue("${good.size}", good.size >= GOOD_NEW)
    }

    private companion object { /** As first measured, 24/12/2026. */ const val GOOD_NEW = 20 }

    @Test fun `a right word is not repaired into another`() {
        for (t in listOf("travailler" to "travail", "payer" to "argent", "ville médine" to "La Mecque et Médine")) assertEquals(listOf(t.second), names(t.first))
        assertEquals(emptyList<Topic>(), read("comme un imam jeûne").topics.filterIsInstance<Topic.Scholar>())
    }

    /** One or two wrong letters; a repaired word says so. */
    @Test fun `typing mistakes`() {
        for ((text, good) in listOf(
            "istikahra" to "184", "tarawhi" to "187 8", "ramadna" to "29", "piqure jeune hajj" to "189 102", "divroce" to "3 174", "abblution" to "280", "contraceptoin" to "238",
            "itikkaf" to "46", "الاستسقاااء" to "", "ohtaymine tawhid" to "",
        )) if (good.isNotEmpty()) assertTrue("$text -> ${names(text)} ${first(text)}", first(text).any { it in good.split(' ') })
        assertEquals(listOf("divorce"), names("divroce"))
        assertTrue((read("divroce").topics.single() as Topic.Theme).corrected)
        assertFalse((read("divorce").topics.single() as Topic.Theme).corrected)
    }

    @Test fun `understood`() {
        assertEquals(listOf("jeûne", "Hajj"), names("une vidéo sur le jeûne quand tu es au Hajj"))
        assertEquals(listOf("jeûne", "Hajj"), names("fasting during hajj"))
        assertEquals(listOf("jeûne", "Hajj"), names("الصيام في الحج"))
        assertEquals(listOf("jeûne"), names("règles du jeûne"))
        assertEquals(listOf("jeûne"), names("jeune"))
        assertEquals(listOf("jeûne"), names("les jeûnes"))
        assertEquals(listOf("jeunes"), names("conseils aux jeunes"))
        assertEquals(listOf("jeunes"), names("une jeune fille"))
        assertEquals(listOf("règles des femmes"), names("j'ai mes règles"))
        assertEquals("the typed word and its double are one", 1, names("prier la prière").size)
        val u = read("jeûne hajj")
        assertEquals("hajj", u.without(u.topics[0]))
        assertEquals(emptyList<Topic>(), read("   ").topics)
        assertEquals(listOf("islam"), names("l'islam").map { it.substringAfter("'").substringAfter("’") })
    }

    @Test fun `scholars`() {
        fun scholar(text: String) = read(text).topics.filterIsInstance<Topic.Scholar>().map { it.scholar.id }
        val uthaymin = scholars.single { s -> s.id.contains("Outhaymîn") }.id
        for (t in listOf("ibn uthaymeen", "ibn outhaymine jeûne", "ابن عثيمين", "العثيمين التوحيد")) assertEquals(t, listOf(uthaymin), scholar(t))
        assertTrue(scholar("ibn baz").single().contains("Bâz"))
        assertTrue(scholar("صالح الفوزان").single().contains("Fawz"))
        assertEquals("a first name does not say who", emptyList<String>(), scholar("mohammed"))
        assertEquals(emptyList<String>(), scholar("le prophète mohammed et le hajj"))
        val s = find("ibn uthaymeen divorce")
        assertTrue(s[0].whole)
        assertTrue("174" in s[0].hits.map { it.video.id })
    }

    @Test fun `sections say why`() {
        val s = find("une vidéo sur le jeûne quand tu es au Hajj")
        assertEquals(listOf(listOf("jeûne", "Hajj"), listOf("jeûne"), listOf("Hajj")), s.map { x -> x.topics.map { it.label("fr") } })
        assertEquals(listOf("102"), s[0].hits.map { it.video.id })
        assertTrue(s[0].whole && !s[1].whole)
        val all = s.flatMap { x -> x.hits.map { it.video.id } }
        assertEquals("each lesson once", all.size, all.toSet().size)
        val three = find("enfants examens jeûne hajj piqûre")
        assertTrue("two topics before one", three.map { it.topics.size }.zipWithNext().all { (a, b) -> a >= b })
    }

    @Test fun `honest when nothing answers`() {
        for (t in listOf("recette de couscous", "football", "bitcoin", "كرة القدم في البرازيل", "xyzxyz")) assertEquals("$t -> ${names(t)}", emptyList<Section>(), find(t))
        assertEquals(listOf("couscous"), read("recette de couscous et jeûne").notFound.filter { it == "couscous" })
        // A name that neither the table nor the list of scholars holds: told, not hidden (a limit of the table, 24/12/2026).
        assertTrue("étudiants" in read("les étudiants du cheikh mohammed ibn abdelwahhab").notFound)
        assertEquals("an unknown word does not hide the rest", listOf("jeûne"), names("bitcoin et jeûne"))
        val two = read("contraception ramadan")
        assertTrue(Answers.sections(lessons, two).none { it.whole })
        assertEquals("Ramadan", Answers.bestAlone(lessons, two)!!.label("fr"))
        assertEquals(null, Answers.bestAlone(lessons, read("ramadan")))
    }

    @Test fun `the easiest first between two answers as good`() {
        val asked = read("divorce")
        fun order(easy: String) = Answers.sections(lessons, asked) { if (it == easy) 0 else 20 }.single().hits.map { it.video.id }
        assertEquals("3", order("3").first())
        assertEquals("174", order("174").first())
        assertEquals("nothing is left out", order("3").toSet(), order("174").toSet())
    }

    @Test fun `words found are coloured`() {
        fun coloured(title: String, text: String) = Answers.highlights(title, read(text).topics).map { title.substring(it) }
        assertEquals(listOf("صيام", "الحجّ"), coloured("هل يشرع صيام 3 أيام التي في الحجّ", "jeûne hajj"))
        assertEquals(listOf("ليلة القدر"), coloured("ليلة القدر .. الشيخ عبدالكريم", "la nuit du destin"))
        assertEquals(listOf("Prière"), coloured("La Prière et l'ordre", "prier"))
        assertEquals(emptyList<String>(), coloured("La Prière", "zakat"))
    }

    @Test fun `the table is sound`() {
        val t = LinkedWords.table.themes
        assertEquals(t.size, t.map { it.fr }.toSet().size)
        t.forEach { assertTrue(it.fr, (it.words + it.phrases).isNotEmpty() && it.ar.any { c -> c in '\u0600'..'\u06FF' } && it.en.isNotEmpty()) }
        // One word in two themes: the first one of the table would always win, and nobody would know.
        val twice = t.flatMap { x -> x.words.map { it to x.fr } }.groupBy({ it.first }, { it.second }).filter { it.value.toSet().size > 1 }
        assertEquals("$twice", setOf(TextNorm.normalize("استسقاء")), twice.keys)
        t.forEach { x -> x.words.forEach { assertFalse("${x.fr}: $it is an empty word", EmptyWords.has(it)) } }
    }
}
