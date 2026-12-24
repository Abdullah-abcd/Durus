package com.durus.app.ui2.data

import com.durus.core.rank.RankedVideo
import com.durus.core.rank.rank
import com.durus.core.search.Answers
import com.durus.core.search.Candidate
import com.durus.core.search.LinkedWords
import com.durus.core.search.PhraseReader
import com.durus.core.search.ScholarName
import com.durus.core.search.Section
import com.durus.core.search.Topic
import com.durus.core.search.Understood
import com.durus.core.text.TextNorm
import com.durus.core.util.Clock
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [sections] empty: « Rien trouvé pour ces mots », with [alone] for « Essayer avec un seul mot ». */
class Answered(val asked: Understood, val sections: List<Section>, val alone: Topic?)

/**
 * « Écris ta question ou un sujet » (EXPERIENCE-3 §7), in the whole catalogue and inside the phone: nothing leaves it, no AI.
 * One per catalogue: made again when [shelf] changes.
 */
class PhraseFinder(
    private val lessons: LessonSource, private val shelf: Catalogue, private val clock: Clock, private val zone: () -> ZoneId, private val work: CoroutineDispatcher = Dispatchers.Default,
    table: LinkedWords = LinkedWords.table,
) {
    private val reader = PhraseReader(
        table, shelf.scholars.values.map { s -> ScholarName(s.id, listOfNotNull(s.fr, s.en, s.ar)) },
        shelf.books.values.flatMap { listOfNotNull(it.fr, it.en, it.ar) } + shelf.subjects.flatMap { listOf(it.fr, it.en, it.ar) },
    )

    /** [filter]: what « Affiner » chose; its text is not read. [easy]: « Facile pour moi ». */
    suspend fun search(w: Crossed, text: String, filter: Query = Query(), easy: ((String) -> Boolean)? = null): Answered = withContext(work) {
        val asked = reader.read(text) { word -> lessons.find(Query(word), 1).isNotEmpty() }
        val topics = asked.topics
        if (topics.isEmpty()) return@withContext Answered(asked, emptyList(), null)
        val found = LinkedHashMap<String, RankedVideo>()
        suspend fun look(of: List<Topic>, limit: Int) = speaking(of, filter, limit).forEach { found.putIfAbsent(it.id, it) }
        // Every group of topics has its own question: the few lessons that say everything must not be lost behind the many that say one.
        for (group in groups(topics)) look(group, if (group.size == 1) EACH else TOGETHER)
        for (t in topics) {
            books(t).forEach { b -> lessons.lessonsOf(b).filter { fits(it, filter) }.take(PER_BOOK).forEach { found.putIfAbsent(it.id, it) } }
            val subject = (t as? Topic.Theme)?.theme?.subject
            if (subject != null && found.size < ENOUGH && (filter.subject == null || filter.subject == subject)) lessons.find(filter.copy(text = "", subject = subject), EACH).forEach { found.putIfAbsent(it.id, it) }
        }
        val library = w.marks.library(found.values.toList(), w.person)
        val ranked = rank(library, w.taste, clock, zone()) { !library.isDismissed(it) && easy?.invoke(it.id) != false }
        val titles = lessons.titles(ranked.map { it.id })
        val candidates = ranked.mapNotNull { v ->
            titles[v.id]?.let { t -> Candidate(v, listOfNotNull(t.title, t.french), v.book?.let(shelf.books::get)?.let { listOfNotNull(it.fr, it.en, it.ar) }.orEmpty()) }
        }
        Answered(asked, Answers.sections(candidates, asked, w.taste::ease), Answers.bestAlone(candidates, asked))
    }

    /** All together, then those that can be two, then each one. */
    private fun groups(topics: List<Topic>): List<List<Topic>> = buildList {
        if (topics.size > 1) add(topics)
        if (topics.size in 3..MOST_PAIRED) for (i in topics.indices) for (j in i + 1 until topics.size) add(listOf(topics[i], topics[j]))
        topics.forEach { add(listOf(it)) }
    }

    private suspend fun speaking(of: List<Topic>, filter: Query, limit: Int): List<RankedVideo> {
        val scholar = of.filterIsInstance<Topic.Scholar>().firstOrNull()?.scholar
        val words = of.filter { it !is Topic.Scholar }.map { t ->
            when (t) {
                is Topic.Theme -> (t.theme.words.map(::listOf) + t.theme.phrases)
                is Topic.Word -> listOf(listOf(t.root))
                is Topic.Scholar -> emptyList()
            }
        }
        val where = scholar?.let { s -> (shelf.scholars[s.id]?.channels.orEmpty() + shelf.channels.values.filter { it.scholar == s.id }.map { it.id }).distinct() }
        val channels = if (where == null) filter.channels else filter.channels?.intersect(where.toSet())?.toList() ?: where
        val his = if (scholar == null || channels!!.isNotEmpty()) lessons.speaking(words, filter.copy(text = "", channels = channels), limit) else emptyList()
        if (scholar == null) return his
        // Also where a title names him, in the channel of somebody else.
        val name = of.first { it is Topic.Scholar }.typed.flatMap(TextNorm::tokens).map(TextNorm::stem).filter { it.length > 2 }
        return if (name.isEmpty()) his else his + lessons.speaking(words + listOf(listOf(name)), filter.copy(text = ""), limit)
    }

    private fun books(t: Topic): List<String> = when (t) {
        is Topic.Scholar -> emptyList()
        else -> shelf.books.values.filter { b -> Answers.points(Candidate(RankedVideo("", ""), listOfNotNull(b.fr, b.en, b.ar)), t) > 0 }.take(MOST_BOOKS).map { it.id }
    }

    private fun fits(v: RankedVideo, f: Query) = (f.subject == null || f.subject in v.subjects) && (!f.scholarSeen || v.visual == com.durus.core.rank.Visual.SCHOLAR) &&
        (f.seconds == null || v.length?.let { it in f.seconds } == true) && (f.channels == null || v.channel in f.channels)

    private companion object {
        const val EACH = 150
        const val TOGETHER = 300
        const val ENOUGH = 20
        const val PER_BOOK = 60
        const val MOST_BOOKS = 3
        const val MOST_PAIRED = 4
    }
}
