package com.durus.app.ui2.cards

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.core.orReport
import com.durus.core.cards.Answer
import com.durus.core.cards.Card
import com.durus.core.cards.CardSession
import com.durus.core.cards.CardShow
import com.durus.core.cards.EyesFreeState
import com.durus.core.cards.SentenceFault
import com.durus.core.progress.Week
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Immutable
data class CardsUi(
    val phase: Phase = Phase.LOADING,
    val session: CardSession? = null,
    /** The answer is on the screen. */
    val open: Boolean = false,
    val show: CardShow = CardShow(),
    val scholarAr: String? = null,
    /** The translation was written by somebody: no « Traduction automatique ». */
    val byPerson: Boolean = false,
    /** « Écoute, puis répète pendant le silence. » */
    val loopHelp: Boolean = false,
    val end: End? = null,
    /** « Sans regarder » is on the screen. */
    val eyesFree: EyesFreeState? = null,
    /** It is being made ready, without a sound yet. */
    val entering: Boolean = false,
    /** Why it did not start, waits, or stopped. */
    val noEyesFree: NoEyesFree? = null,
) {
    enum class NoEyesFree { /** No voice for the sense. */ VOICE, /** Nothing in the cards can be heard. */ SOUND, /** The volume is at zero: it starts by itself once raised. */ QUIET, /** The voice stopped answering. */ BROKEN }

    enum class Phase { LOADING, FAILED, /** Nothing was ever kept. */ EMPTY, CARD, END }
    /** [cards] = 0: there was nothing to see this time. */
    @Immutable data class End(val cards: Int, val new: List<Card>, val week: Week, val more: Boolean)

    val card: Card? get() = session?.current
}

/** One visit to the screen Cartes. Every answer is saved at once: leaving, or losing the app, loses nothing. */
class CardsModel(
    private val kit: CardKit,
    /** Null: the cards of the evening. Else « les mots de cette leçon ». */
    private val videoId: String?,
    /** "fr" or "en": the language of the answers. */
    private val lang: String,
    saved: String? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(CardsUi())
    val state: StateFlow<CardsUi> = _state.asStateFlow()
    private val lazySound = lazy { kit.newSound(viewModelScope) }
    val sound: CardSound by lazySound
    val soundOn: Boolean get() = _state.value.show.sound

    private val writing = Mutex()
    private lateinit var desk: CardDesk
    private var options = CardOptions.Values()

    init {
        load(saved)
        viewModelScope.launch { kit.online.drop(1).collect { on -> _state.value.card?.takeIf { soundOn }?.takeIf { run == null }?.let { sound.network(it, on) } } }
    }

    fun retry() = load(null)

    private fun load(saved: String?) {
        _state.update { it.copy(phase = CardsUi.Phase.LOADING) }
        viewModelScope.launch {
            val done = outcome("cards_open") {
                desk = withTimeoutOrNull(OPEN_MS) { kit.desk.filterNotNull().first() } ?: return@outcome false
                options = kit.options.values()
                val deck = desk.now()
                _state.update { it.copy(show = options.show) }
                val before = saved?.let { Saved.read(it) }
                val kept = before?.session(deck)
                when {
                    kept != null && !kept.over -> { _state.update { it.copy(phase = CardsUi.Phase.CARD, session = kept, open = before.open) }; arrive(start = false) }
                    kept != null -> { _state.update { it.copy(session = kept) }; finish() }
                    else -> begin(desk.start(deck, options.newPerDay, videoId), deck)
                }
                true
            }
            if ((done as? Outcome.Ok)?.value != true) {
                done.orReport()
                _state.update { it.copy(phase = CardsUi.Phase.FAILED) }
            }
        }
    }

    private suspend fun begin(session: CardSession?, deck: Deck) {
        _state.update { it.copy(session = session, open = false, end = null) }
        when {
            session != null -> { _state.update { it.copy(phase = CardsUi.Phase.CARD) }; arrive() }
            deck.toLearn.isEmpty() && deck.known.isEmpty() -> _state.update { it.copy(phase = CardsUi.Phase.EMPTY) }
            else -> finish()
        }
    }

    /** A card comes on the screen: its sound, and what is written around it. */
    private fun arrive(start: Boolean = true) {
        val session = _state.value.session ?: return
        val card = session.current ?: return
        if (soundOn) {
            if (sound.state.value.slow != options.slow) sound.setSlow(options.slow)
            sound.show(card, session.queue.getOrNull(1), kit.online.value, start && options.show.autoPlay && !_state.value.open)
        } else sound.show(null, null, false, false)
        _state.update { it.copy(scholarAr = null, byPerson = false, loopHelp = false) }
        viewModelScope.launch {
            val name = kit.scholarAr(card.videoId)
            val person = outcome("card_track") { desk.translatedByPerson(card.videoId, lang) }.orReport() == true
            _state.update { if (it.card?.guid == card.guid) it.copy(scholarAr = name, byPerson = person) else it }
        }
    }

    /** « Voir le sens ». */
    fun open() {
        if (_state.value.phase != CardsUi.Phase.CARD || _state.value.open) return
        if (sound.state.value.loop) sound.stop()
        _state.update { it.copy(open = true, loopHelp = false) }
    }

    /** [guid]: the card the finger was on. A second touch, late, changes nothing. */
    fun answer(guid: String, answer: Answer) {
        val now = _state.value
        val session = now.session ?: return
        val card = session.current?.takeIf { it.guid == guid && now.open } ?: return
        val reviewed = desk.rate(card, answer)
        write { desk.save(reviewed) }
        go(session.answered(reviewed))
    }

    private fun go(next: CardSession) {
        _state.update { it.copy(session = next, open = false) }
        if (next.over) { sound.show(null, null, false, false); viewModelScope.launch { finish() } } else arrive()
    }

    private suspend fun finish() {
        outcome("cards_end") {
            writing.withLock { }
            val deck = desk.now()
            val session = _state.value.session
            _state.update {
                it.copy(phase = CardsUi.Phase.END, end = CardsUi.End(session?.size ?: 0, session?.newWords.orEmpty(), desk.week(deck), desk.more(deck, options.newPerDay) != null))
            }
        }.also { if (it is Outcome.Fail) _state.update { s -> s.copy(phase = CardsUi.Phase.FAILED) } }.orReport()
    }

    /** « Encore 5 ». */
    fun more() {
        viewModelScope.launch {
            outcome("cards_more") { writing.withLock { }; desk.now().let { begin(desk.more(it, options.newPerDay), it) } }.orReport()
        }
    }

    /** « La phrase est fausse ». Gives back what « Annuler » must do. */
    fun fault(fault: SentenceFault): () -> Unit {
        val before = _state.value
        val session = before.session ?: return {}
        val card = session.current ?: return {}
        sound.stop()
        write { desk.fault(card, fault) }
        val after = if (card.isPhrase) session.skipped() else session.changed(card.setAside(fault))
        if (card.isPhrase) go(after) else { _state.update { it.copy(session = after) }; arrive(start = false) }
        return {
            write { desk.fault(card, null) }
            val now = _state.value.session
            when {
                // Nothing happened since: the card comes back as it was.
                card.isPhrase && now == after -> { _state.update { it.copy(phase = CardsUi.Phase.CARD, session = session, open = true, end = null) }; arrive(start = false) }
                !card.isPhrase && now != null && now.queue.any { it.guid == card.guid } -> {
                    _state.update { it.copy(session = now.changed(now.queue.first { c -> c.guid == card.guid }.restoreSentence())) }
                    if (now.current?.guid == card.guid) arrive(start = false)
                }
            }
        }
    }

    /** « Ce que montre la carte ». False: the other one came back on (« Il faut le son ou la phrase. »). */
    fun show(change: (CardShow) -> CardShow): Boolean {
        val before = options.show
        val after = change(before)
        options = options.copy(show = after)
        _state.update { it.copy(show = after) }
        write { kit.options.save(after) }
        if (before.sound != after.sound) arrive(start = false)
        val turned = listOf(before.image != after.image, before.sound != after.sound, before.sentence != after.sentence, before.autoPlay != after.autoPlay).count { it }
        return turned < 2
    }

    fun slow() {
        sound.slow()
        options = options.copy(slow = sound.state.value.slow)
        val on = options.slow
        write { kit.options.saveSlow(on) }
    }

    fun loop() {
        sound.loop()
        if (!sound.state.value.loop) _state.update { it.copy(loopHelp = false) }
        if (sound.state.value.loop && !options.loopKnown) {
            options = options.copy(loopKnown = true)
            _state.update { it.copy(loopHelp = true) }
            write { kit.options.loopKnown() }
        }
    }

    // ---- « Sans regarder » ----

    private var run: EyesFreeRun? = null
    private var entering: Job? = null
    private var front = true

    /** The same session, from the card on the screen. [talkBack]: asked at each card. */
    fun withoutLooking(words: EyesFreeWords, talkBack: () -> Boolean = { false }) {
        val session = _state.value.session ?: return
        if (_state.value.phase != CardsUi.Phase.CARD || _state.value.open || run != null || entering?.isActive == true || !front) return
        sound.stop()
        _state.update { it.copy(entering = true, noEyesFree = null) }
        entering = viewModelScope.launch {
            val sounds = kit.newEyesFree()
            var used = false
            try {
                val made = outcome("eyes_free_open") { EyesFreeRun.prepare(sounds, session, lang, words, kit, viewModelScope, talkBack, ::write, desk) { eyesFree(it) } }.orReport()
                // Meanwhile the person did something else.
                fun same() = _state.value.let { it.session === session && !it.open && it.phase == CardsUi.Phase.CARD }
                if (!same()) return@launch
                if (made !is EyesFreeRun.Prepared.Yes) return@launch _state.update { it.copy(noEyesFree = (made as? EyesFreeRun.Prepared.No)?.why ?: CardsUi.NoEyesFree.VOICE) }
                if (!sounds.loud()) {
                    _state.update { it.copy(entering = false, noEyesFree = CardsUi.NoEyesFree.QUIET) }
                    while (!sounds.loud()) delay(VOLUME_MS)
                    if (!same()) return@launch
                }
                sound.show(null, null, false, false)
                used = true; run = made.run
                made.run.start()
            } finally {
                if (!used) sounds.release()
                _state.update { it.copy(entering = false, noEyesFree = it.noEyesFree.takeIf { why -> why != CardsUi.NoEyesFree.QUIET }) }
            }
        }
    }
    /** The sheet is closed: the person does not wait for the volume any more. */
    fun noEyesFreeSeen() { entering?.cancel(); _state.update { it.copy(noEyesFree = null) } }
    /** The page is in front of the person, on a lit screen. If not, nothing starts and nothing is answered. */
    fun inFront(on: Boolean) {
        front = on
        if (!on) entering?.cancel()
        run?.inFront(on)
    }

    val eyesFree: EyesFreeRun? get() = run

    private fun eyesFree(now: EyesFreeState) {
        val over = now.phase == EyesFreeState.Phase.OVER
        _state.update { it.copy(eyesFree = now.takeIf { !over }, session = now.session, open = false) }
        if (!over) return
        val left = run?.left == true
        run?.release(); run = null
        // The person was listening, not looking: it is written there when they look.
        if (now.broken) _state.update { it.copy(noEyesFree = CardsUi.NoEyesFree.BROKEN) }
        if (now.session.over) viewModelScope.launch { finish() } else arrive(start = !left && !now.broken)
    }

    fun openLesson() { _state.value.card?.let { sound.stop(); kit.openLesson(it) } }

    /**
     * In order, and even if the screen is left. It takes its turn at once, on the main thread, then really leaves it: started like
     * that, the coroutine believes it is already on IO, and the database would be read here (refused by Room: the answer was lost).
     */
    private fun write(work: suspend () -> Unit) { kit.writes.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { writing.withLock { outcome("cards_save") { withContext(Dispatchers.Default) { work() } }.orReport() } } }

    /** To come back to the same card when Android has closed the app. */
    fun save(): String? = _state.value.let { s ->
        s.session?.let { Saved(it.queue.map { c -> c.guid }, it.size, it.done, it.again, it.newWords.map { c -> c.guid }, s.open) }?.let { Saved.json.encodeToString(Saved.serializer(), it) }
    }

    @Serializable
    private class Saved(val queue: List<String>, val size: Int, val done: Int, val again: Int, val new: List<String>, val open: Boolean) {
        /** Null when a card is not there any more (the data was replaced): a new session is better than a wrong one. */
        fun session(deck: Deck): CardSession? {
            val cards = queue.map { deck.card(it) ?: return null }
            return CardSession(cards, size, done, again, new.mapNotNull(deck::card))
        }

        companion object {
            val json = Json { ignoreUnknownKeys = true }
            fun read(text: String): Saved? = try { json.decodeFromString(serializer(), text) } catch (_: SerializationException) { null } catch (_: IllegalArgumentException) { null }
        }
    }

    override fun onCleared() { run?.let { run = null; it.close() }; if (lazySound.isInitialized()) sound.release() }

    private companion object { const val OPEN_MS = 10_000L; const val VOLUME_MS = 250L }
}

/** The answer of a card in the language of the person, else in the other one. */
fun Card.sense(lang: String): String = (if (lang == "fr") senseFr ?: senseEn else senseEn ?: senseFr).orEmpty()
