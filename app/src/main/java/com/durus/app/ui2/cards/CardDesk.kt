package com.durus.app.ui2.cards

import com.durus.app.data.userdb.UserDao
import com.durus.app.data.userdb.schema.CardRow
import com.durus.app.data.userdb.schema.WordKnownRow
import com.durus.app.data.userdb.toCard
import com.durus.app.data.userdb.toEntry
import com.durus.app.data.userdb.toRow
import com.durus.core.cards.Card
import com.durus.core.cards.CardSession
import com.durus.core.cards.CardState
import com.durus.core.cards.Evening
import com.durus.core.cards.Fsrs6
import com.durus.core.cards.ReviewOrigin
import com.durus.core.cards.Reviewed
import com.durus.core.cards.SentenceFault
import com.durus.core.cards.SessionRules
import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.progress.Progress
import com.durus.core.progress.Week
import com.durus.core.progress.dayOf
import com.durus.core.util.Clock
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/** All that the person kept, as it is saved now. */
class Deck(
    val cards: List<Card>,
    /** Times of the first review of each word. */
    val firstReviews: List<Long>,
    /** Known words, the last one first, also those that never were a card. */
    val known: List<Known>,
    val journal: List<JournalEntry>,
    /** Frequency of the new words, when the list has them. */
    private val ranks: Map<String, Int>,
) {
    data class Known(val lemma: String, val at: Long, val card: Card?)

    /** « À apprendre »: what can really come in a session. */
    val toLearn: List<Card> = cards.filter { it.hasSense && (it.state == CardState.NEW || it.state == CardState.REVIEW) }.sortedByDescending { it.createdAt }
    fun rank(lemma: String): Int? = ranks[lemma]
    fun card(guid: String): Card? = cards.firstOrNull { it.guid == guid }
}

/** What a word was before a gesture, for « Annuler ». */
class Before internal constructor(internal val card: Card?, internal val lemma: String, internal val known: WordKnownRow?)

/** The cards of `user.db`, for the screens. Every function can be called from the main thread. */
class CardDesk(
    private val user: UserDao,
    /** Frequency of a word in the published list; null: not in it, or no list yet. */
    private val rankOf: suspend (lemma: String) -> Int?,
    val clock: Clock = Clock.System,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    val deck: Flow<Deck> = combine(user.cards(), user.reviews(), user.words(), user.journal()) { cards, reviews, words, journal ->
        val all = cards.map { it.toCard() }
        val byLemma = all.associateBy { it.lemma }
        Deck(
            all,
            reviews.filter { it.sBefore == null }.map { it.at },
            words.filter { it.state == KNOWN }.sortedByDescending { it.at }.map { Deck.Known(it.lemma, it.at, byLemma[it.lemma]) },
            journal.mapNotNull { it.toEntry() },
            all.filter { it.state == CardState.NEW && !it.isPhrase }.mapNotNull { c -> rankOf(c.lemma)?.let { c.lemma to it } }.toMap(),
        )
    }.conflate().flowOn(io)

    suspend fun now(): Deck = deck.first()

    private fun evening(newPerDay: Int) = Evening(Fsrs6(), clock, zone(), SessionRules(newPerDay))

    fun start(deck: Deck, newPerDay: Int, videoId: String?): CardSession? = evening(newPerDay).let {
        if (videoId == null) it.start(deck.cards, deck.firstReviews, deck::rank) else it.startLesson(videoId, deck.cards, deck.firstReviews, deck::rank)
    }
    fun more(deck: Deck, newPerDay: Int): CardSession? = evening(newPerDay).more(deck.cards, deck.firstReviews, deck::rank)
    fun waiting(deck: Deck, newPerDay: Int): Int = evening(newPerDay).available(deck.cards, deck.firstReviews)
    fun rate(card: Card, answer: com.durus.core.cards.Answer, origin: ReviewOrigin? = null): Reviewed = evening(SessionRules().newPerDay).answer(card, answer, origin)

    fun week(deck: Deck): Week = Progress(deck.journal).week(dayOf(clock.now(), zone()))
    /** A card was answered today. */
    fun reviewedToday(deck: Deck): Boolean = dayOf(clock.now(), zone()).let { today -> deck.journal.any { it.type == JournalType.CARD_REVIEW && it.day == today } }

    /** What an answer replaced, for [unsave]. */
    class Saved internal constructor(internal val before: CardRow, internal val review: Long)

    /**
     * The answer, its line in the history, and the day that counts. [day] false: nobody may be there, [reviewed] says it later.
     * That line of the day is never taken back (the journal only grows): it says that the person was there with this card.
     */
    suspend fun save(reviewed: Reviewed, day: Boolean = true): Saved? = withContext(io) {
        val old = user.card(reviewed.card.guid, reviewed.card.lemma) ?: return@withContext null
        // The sentence may have been put aside a moment ago: that is kept.
        val line = user.answer(reviewed.card.copy(fault = old.toCard().fault).toRow(old.id), reviewed.log.toRow(old.id))
        if (day) reviewed(reviewed.card.guid)
        Saved(old, line)
    }

    /** « Reculer »: the card and its history as before the answer. */
    suspend fun unsave(saved: Saved) = withContext(io) { user.unanswer(saved.before, saved.review) }

    suspend fun reviewed(guid: String) = withContext(io) { user.addToJournal(line(JournalType.CARD_REVIEW, guid)) }

    suspend fun save(card: Card) = withContext(io) { user.card(card.guid, card.lemma)?.let { user.putCard(card.toRow(it.id)) } ?: Unit }

    /**
     * « La phrase est fausse »: the sentence is put aside, the word stays. A kept sentence has nothing else: the whole card waits
     * aside. Null: « Annuler ». The rest of the line is not touched: the card may have been answered in between.
     */
    suspend fun fault(card: Card, fault: SentenceFault?) = withContext(io) {
        val old = user.card(card.guid, card.lemma) ?: return@withContext
        val now = old.toCard()
        val changed = when {
            fault == null && now.isPhrase -> back(now.restoreSentence())
            fault == null -> now.restoreSentence()
            now.isPhrase -> now.setAside(fault).copy(state = CardState.SUSPENDED)
            else -> now.setAside(fault)
        }
        user.putCard(changed.toRow(old.id))
    }

    /** Is there, for this lesson, a text in [lang] written by somebody? Unknown counts as no. */
    suspend fun translatedByPerson(videoId: String, lang: String): Boolean = withContext(io) { user.subTracks(videoId).any { !it.auto && it.lang == lang } }

    private fun line(type: JournalType, ref: String) = clock.now().let { JournalEntry(dayOf(it, zone()), type, ref, at = it).toRow() }

    enum class Kept { NOW, ALREADY }

    /** « Garder ». A word that was « connu » or put away comes back, with its history. */
    suspend fun keep(card: Card): Kept = withContext(io) {
        val old = user.card(card.guid, card.lemma)?.let { it.id to it.toCard() }
        user.forgetWord(card.lemma)
        when {
            old == null -> { user.insertCard(card.toRow()); Kept.NOW }
            old.second.state == CardState.NEW || old.second.state == CardState.REVIEW -> Kept.ALREADY
            else -> { user.putCard(back(old.second).toRow(old.first)); Kept.NOW }
        }
    }

    /** « Je le connais »: out of the sessions, for ever in the known words. */
    suspend fun know(lemma: String): Before = withContext(io) {
        val before = before(lemma)
        before.card?.let { save(it.known()) }
        user.putWord(WordKnownRow(lemma, KNOWN, clock.now()))
        user.addToJournal(line(JournalType.WORD_KNOWN, lemma))
        before
    }

    /** « Le revoir »: a known word becomes a card to learn again. */
    suspend fun relearn(lemma: String): Before = withContext(io) {
        val before = before(lemma)
        user.forgetWord(lemma)
        before.card?.let { save(back(it)) }
        before
    }

    suspend fun undo(before: Before) = withContext(io) {
        if (before.known == null) user.forgetWord(before.lemma) else user.putWord(before.known)
        before.card?.let { save(it) } ?: Unit
    }

    private suspend fun before(lemma: String) =
        Before(user.card(Card.guidOf(lemma), lemma)?.toCard(), lemma, user.words().first().firstOrNull { it.lemma == lemma })

    private fun back(card: Card) = card.copy(state = if (card.memory == null) CardState.NEW else CardState.REVIEW, dueAt = minOf(card.dueAt, clock.now()))

    suspend fun has(lemma: String): Boolean = withContext(io) { user.card(Card.guidOf(lemma), lemma)?.toCard()?.let { it.state == CardState.NEW || it.state == CardState.REVIEW } == true }
    suspend fun knows(lemma: String): Boolean = withContext(io) { user.words().first().any { it.lemma == lemma && it.state == KNOWN } }

    private companion object { const val KNOWN = "known" }
}
