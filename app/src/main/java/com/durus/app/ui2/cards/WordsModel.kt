package com.durus.app.ui2.cards

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.core.orReport
import com.durus.core.cards.Card
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import com.durus.core.words.ArabicForm
import com.durus.core.words.SenseState
import com.durus.core.words.WordFinder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** A word, or a kept sentence, ready to draw. [key] is the same as long as the word exists. */
@Immutable
data class WordUi(
    val key: String,
    val arabic: String,
    val sense: String,
    /** « vient de … »: the word of the dictionary, when it is not the one that was read. */
    val from: String? = null,
    /** A guess, or several senses: « Sens possible ». */
    val possible: Boolean = false,
    val phrase: Boolean = false,
    val sentence: String? = null,
    val translation: String? = null,
) {
    companion object {
        fun of(card: Card, lang: String) = WordUi(
            card.lemma, card.surface, card.sense(lang), origin(card), !card.isPhrase && card.senseState == SenseState.POSSIBLE, card.isPhrase,
            card.sentenceAr.takeIf { !card.isPhrase && card.fault == null && it.isNotBlank() }, card.sentenceTr.takeIf { !card.isPhrase && card.fault == null },
        )
    }
}

/** The dictionary word behind [card], when it is written another way. */
fun origin(card: Card): String? = card.lemma.takeIf { !card.isPhrase && ArabicForm.of(it) != ArabicForm.of(card.surface) }

@Immutable
data class WordsUi(
    val phase: Phase = Phase.LOADING,
    /** Cards that « Réviser » would show: 10 at most, never what waits behind. */
    val tonight: Int = 0,
    val minutes: Int = 0,
    val doneToday: Boolean = false,
    val learn: List<WordUi> = emptyList(),
    val known: List<WordUi> = emptyList(),
) { enum class Phase { LOADING, FAILED, READY } }

class WordsModel(private val kit: CardKit, private val lang: String) : ViewModel() {
    private val _state = MutableStateFlow(WordsUi())
    val state: StateFlow<WordsUi> = _state.asStateFlow()
    private var following: Job? = null
    private var desk: CardDesk? = null
    /** Read again when the screen comes back: the evening may be another one, Réglages may have changed the number of new words. */
    private val again = MutableStateFlow(0)

    init { retry() }

    fun retry() {
        following?.cancel()
        _state.update { it.copy(phase = WordsUi.Phase.LOADING) }
        following = viewModelScope.launch {
            val end = outcome("words_open") {
                val d = withTimeoutOrNull(10_000) { kit.desk.filterNotNull().first() }
                desk = d
                if (d != null) combine(d.deck, again) { deck, _ -> read(d, deck) }.flowOn(Dispatchers.Default).collect { _state.value = it }
            }
            if (end is Outcome.Fail) end.orReport()
            _state.update { it.copy(phase = WordsUi.Phase.FAILED) }
        }
    }

    fun refresh() { again.update { it + 1 } }

    private suspend fun read(desk: CardDesk, deck: Deck): WordsUi {
        val n = desk.waiting(deck, kit.options.values().newPerDay)
        val words = if (deck.known.any { it.card == null }) kit.words() else WordFinder { emptyList() }
        return WordsUi(
            WordsUi.Phase.READY, n, (n * com.durus.core.cards.CardSession.SECONDS_PER_CARD + 59) / 60, desk.reviewedToday(deck),
            deck.toLearn.map { WordUi.of(it, lang) },
            deck.known.map { k -> k.card?.let { WordUi.of(it, lang) } ?: words.find(k.lemma).let { w -> WordUi(k.lemma, k.lemma, (if (lang == "fr") w.sensesFr.ifEmpty { w.sensesEn } else w.sensesEn.ifEmpty { w.sensesFr }).joinToString(" / ")) } },
        )
    }

    /** « Je le connais ». [undo] is given back once it is done. */
    fun know(word: WordUi, done: (undo: () -> Unit) -> Unit) = change(done) { it.know(word.key) }
    /** « Le revoir ». */
    fun relearn(word: WordUi, done: (undo: () -> Unit) -> Unit) = change(done) { it.relearn(word.key) }

    private fun change(done: (undo: () -> Unit) -> Unit, work: suspend (CardDesk) -> Before) {
        val d = desk ?: return
        kit.writes.launch { val before = outcome("words_save") { work(d) }.orReport() ?: return@launch
            viewModelScope.launch { done { kit.writes.launch { outcome("words_undo") { d.undo(before) }.orReport() } } } }
    }
}
