package com.durus.app.ui2.cards

import androidx.compose.runtime.Immutable
import com.durus.app.core.orReport
import com.durus.core.cards.Card
import com.durus.core.util.outcome
import com.durus.core.words.Cue
import com.durus.core.words.Piece
import com.durus.core.words.SenseState
import com.durus.core.words.Sentence
import com.durus.core.words.Sentences
import com.durus.core.words.SubtitleWords
import com.durus.core.words.WordFinder
import com.durus.core.words.WordLookup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@Immutable
data class AddUi(
    val phase: Phase = Phase.LOADING,
    val pieces: List<PieceUi> = emptyList(),
    /** Index in [pieces] of the touched word. */
    val chosen: Int? = null,
    val translation: String? = null,
    val translating: Boolean = false,
    val byPerson: Boolean = false,
    val first: Boolean = false,
    val last: Boolean = false,
    /** The chosen word, or the sentence when no word is chosen, is already among the cards. */
    val kept: Boolean = false,
    val known: Boolean = false,
) {
    enum class Phase { LOADING, /** This lesson has no Arabic text. */ NONE, OFFLINE, FAILED, READY }
    @Immutable data class PieceUi(val piece: Piece, val word: WordLookup?) { val hasSense get() = word != null && word.senseState != SenseState.MISSING }

    val word: WordLookup? get() = chosen?.let { pieces.getOrNull(it)?.word }
    val anySense: Boolean get() = pieces.any { it.hasSense }
}

/** Behind the sheet « Garder »: the sentence heard at one moment of a lesson, its words, and what is kept of it. */
class AddCard(
    private val kit: CardKit, private val scope: CoroutineScope, private val videoId: String, private val positionMs: Long,
    /** A word already touched in the subtitles. */
    private val touched: String?, private val lang: String,
) {
    private val _state = MutableStateFlow(AddUi())
    val state: StateFlow<AddUi> = _state.asStateFlow()

    private class At(val index: Int, val offset: Int, val sentence: Sentence)
    private var cues: List<Cue> = emptyList()
    private var at: At? = null
    private lateinit var desk: CardDesk
    private lateinit var finder: WordFinder
    private var work: Job? = null
    private var checking: Job? = null

    init { load() }

    fun load() {
        work?.cancel()
        _state.value = AddUi()
        work = scope.launch {
            val phase = outcome("add_card") {
                desk = withTimeoutOrNull(10_000) { kit.desk.filterNotNull().first() } ?: return@outcome AddUi.Phase.FAILED
                finder = kit.words()
                when (val text = kit.text.arabic(videoId)) {
                    is LessonText.Answer.Found -> {
                        cues = text.cues
                        show(withContext(Dispatchers.Default) { place() }, touched)
                        AddUi.Phase.READY
                    }
                    LessonText.Answer.None -> AddUi.Phase.NONE
                    LessonText.Answer.Unreachable -> if (kit.online.value) AddUi.Phase.FAILED else AddUi.Phase.OFFLINE
                }
            }.orReport() ?: AddUi.Phase.FAILED
            _state.update { it.copy(phase = phase) }
        }
    }

    /** The line said at [positionMs], and the place in it. */
    private fun place(): At {
        val i = cues.indexOfLast { it.startMs <= positionMs }.coerceAtLeast(0)
        val cue = cues[i]
        // The word that was touched may be a little before: the finger comes after the voice.
        if (touched != null) for (j in listOf(i, i - 1, i + 1, i - 2)) {
            val offset = cues.getOrNull(j)?.text?.indexOf(touched) ?: -1
            if (offset >= 0) return at(j, offset)
        }
        val part = ((positionMs - cue.startMs).toDouble() / (cue.endMs - cue.startMs).coerceAtLeast(1)).coerceIn(0.0, 1.0)
        return at(i, (part * (cue.text.length - 1)).toInt().coerceAtLeast(0))
    }

    private fun at(index: Int, offset: Int) = At(index, offset, Sentences.around(cues, index, offset))

    /** The next sentence ([step] = 1) or the one before (-1); null at the end. */
    private fun beside(from: At, step: Int): At? {
        var i = from.index
        while (i in cues.indices) {
            val words = SubtitleWords.words(cues[i].text).map { it.start }.filter { i != from.index || if (step > 0) it > from.offset else it < from.offset }
            for (offset in if (step > 0) words else words.asReversed()) at(i, offset).let { if (it.sentence.text != from.sentence.text && it.sentence.text.isNotBlank()) return it }
            i += step
        }
        return null
    }

    fun move(step: Int) {
        val from = at ?: return
        work?.cancel()
        work = scope.launch { outcome("add_card_move") { withContext(Dispatchers.Default) { beside(from, step) }?.let { show(it, null) } }.orReport() }
    }

    private suspend fun show(to: At, word: String?) {
        val s = to.sentence
        // The list of words is read in the database.
        val pieces = withContext(Dispatchers.IO) { SubtitleWords.split(s.text).map { AddUi.PieceUi(it, if (it.isWord) finder.find(it.text) else null) } }
        val (first, last) = withContext(Dispatchers.Default) { (beside(to, -1) == null) to (beside(to, 1) == null) }
        at = to
        _state.value = AddUi(AddUi.Phase.READY, pieces, word?.let { w -> pieces.indexOfFirst { it.piece.text == w }.takeIf { it >= 0 } }, translating = true, first = first, last = last)
        check()
        val t = kit.text.translate(videoId, s.text, s.startMs, s.endMs, lang)
        if (at === to) _state.update { it.copy(translation = t?.text, byPerson = t?.byPerson == true, translating = false) }
    }

    /** Touched again: back to the whole sentence. */
    fun choose(index: Int) {
        _state.update { it.copy(chosen = if (it.chosen == index) null else index) }
        check()
    }

    private fun check() {
        checking?.cancel()
        val s = _state.value
        val word = s.word?.key
        // What the full button would keep: the word, or the sentence when the word has no known sense.
        val key = word?.takeIf { canKeepWord } ?: Card.phraseKey(at?.sentence?.text ?: return)
        _state.update { it.copy(kept = false, known = false) }
        checking = scope.launch {
            val (kept, known) = outcome("add_card_check") { desk.has(key) to (word != null && desk.knows(word)) }.orReport() ?: return@launch
            _state.update { if (it.chosen == s.chosen) it.copy(kept = kept, known = known) else it }
        }
    }

    val canKeepWord: Boolean get() = _state.value.let { s -> s.chosen != null && s.pieces.getOrNull(s.chosen)?.hasSense == true }

    /** « Garder ». [done] is called once it is really saved. */
    fun keepWord(done: () -> Unit) {
        val s = at?.sentence ?: return
        val word = _state.value.word ?: return
        val card = Card.of(word, s, videoId, kit.clock.now(), _state.value.translation)
        if (card.hasSense) save(done) { desk.keep(card) }
    }

    /** « Garder la phrase »: only with its translation, or there would be nothing to answer. */
    fun keepSentence(done: () -> Unit) {
        val card = Card.ofSentence(at?.sentence ?: return, videoId, kit.clock.now(), _state.value.translation ?: return, french = lang == "fr") ?: return
        save(done) { desk.keep(card) }
    }

    /** « Je le connais ». */
    fun know(done: () -> Unit) { val key = _state.value.word?.key ?: return; save(done) { desk.know(key) } }

    fun retranslate() { val now = at ?: return; work?.cancel(); work = scope.launch { outcome("add_card_text") { show(now, _state.value.word?.surface) }.orReport() } }

    private fun save(done: () -> Unit, work: suspend () -> Unit) {
        kit.writes.launch { outcome("add_card_save") { work() }.also { r -> if (r.orReport() != null) scope.launch { done() } } }
    }
}
