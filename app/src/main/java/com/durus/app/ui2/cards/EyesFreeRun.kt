package com.durus.app.ui2.cards

import com.durus.core.cards.Answer
import com.durus.core.cards.Beep
import com.durus.core.cards.Card
import com.durus.core.cards.CardFace
import com.durus.core.cards.CardSession
import com.durus.core.cards.EyesFree
import com.durus.core.cards.EyesFreeHands
import com.durus.core.cards.EyesFreeState
import com.durus.core.cards.Hearing
import com.durus.core.cards.Line
import com.durus.core.cards.ReviewOrigin
import com.durus.core.cards.Saying
import com.durus.core.cards.questionOf
import com.durus.core.cards.spokenWord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the app says by itself. */
interface EyesFreeWords {
    /** The interface is in Arabic: it speaks Arabic too, if the phone can. */
    val arabic: Boolean
    fun text(what: Saying, lang: String): String
}

/** « Sans regarder » for real: does what [EyesFree] decides, and nothing else. Main thread. */
class EyesFreeRun private constructor(
    private val sounds: EyesFreeSounds, session: CardSession, private val lang: String, voices: Set<String>, first: Boolean, private val words: EyesFreeWords,
    private val kit: CardKit, private val scope: CoroutineScope, talkBack: () -> Boolean, private val write: (suspend () -> Unit) -> Unit, private val desk: CardDesk, private val show: (EyesFreeState) -> Unit,
) : EyesFreeHands, EyesFreeSounds.Cuts {
    private val mode = EyesFree(session, this, kit.ticks, "ar" in voices, { it.senseLang(lang) in voices }, first, talkBack)
    /** The app speaks the language of the sense; in an Arabic interface, Arabic when there is a voice. */
    private val own = if (words.arabic && "ar" in voices) "ar" else lang
    /** The person closed it, it did not come to its end. */
    var left = false
        private set
    private var gone = false

    // ---- The screen ----

    fun start() = mode.start()
    fun touched() = mode.touched()
    fun tap() = mode.tap()
    fun back() = mode.back()
    fun pause() = mode.pauseButton()
    fun leave() { left = true; mode.leave() }
    /** The screen goes off, another app comes in front, the player opens: a pause. */
    override fun cut() = mode.cut()
    override fun lower() = mode.lower()
    override fun raise() = mode.raise()

    // ---- What the mode orders ----

    private var looking: Job? = null
    private var playing: Job? = null
    private var waking: Job? = null
    private var clip: Clip? = null

    override fun look(turn: Int, card: Card, next: Card?) {
        looking?.cancel()
        clip = null
        looking = scope.launch(Dispatchers.Main) {
            val online = kit.online.value
            val found = sounds.find(card, online)
            val good = found != null && sounds.ready(found)
            if (good) clip = found
            mode.ready(turn, Hearing(good, offline = found == null && !online && card.face == CardFace.SENTENCE && card.endMs > card.startMs))
            next?.let { sounds.find(it, online) }?.let(sounds::prepare)
        }
    }

    override fun play(turn: Int, card: Card?, lines: List<Line>) {
        val before = playing
        before?.cancel()
        playing = scope.launch(Dispatchers.Main) {
            before?.join() // it is silent before the new one speaks: one sound at a time
            for (line in lines) if (!say(line, card)) return@launch mode.lost(turn, line)
            mode.heard(turn)
        }
    }

    private suspend fun say(line: Line, card: Card?): Boolean = when (line) {
        is Line.Silence -> { delay(line.ms); true }
        is Line.Said -> sounds.say(words.text(line.what, own), own)
        Line.Sound -> clip?.let { sounds.play(card!!, it) } == true
        Line.Word -> sounds.say(card!!.spokenWord, "ar")
        Line.Sense -> sounds.say(card!!.sense(lang), card.senseLang(lang))
        Line.Translation -> sounds.say(card!!.sentenceTr.orEmpty(), card.senseLang(lang))
    }

    override fun hush() { playing?.cancel(); sounds.hushBeeps() }
    override fun beep(beep: Beep) = sounds.beep(beep)
    override fun wake(at: Long?) {
        waking?.cancel()
        waking = at?.let { scope.launch(Dispatchers.Main) { delay(it - kit.ticks.now()); waking = null; mode.tick() } }
    }
    override fun takeSound() = sounds.take(this)

    // ---- The answers ----

    /** For « Reculer »: what each answer replaced, once it is written. */
    private val saved = HashMap<EyesFree.Note, CardDesk.Saved?>()
    /** Missed in silence: not yet said to be work of this day. */
    private val maybe = ArrayList<EyesFree.Note>()

    override fun rate(card: Card, answer: Answer, origin: ReviewOrigin) = desk.rate(card, answer, origin)
    override fun keep(note: EyesFree.Note) {
        val sure = note.reviewed.log.origin != ReviewOrigin.SILENCE
        if (!sure) maybe += note
        write { val s = desk.save(note.reviewed, sure); synchronized(saved) { saved[note] = s } }
    }
    /** The writes follow each other: this one waits for the answer it takes back. */
    override fun undo(note: EyesFree.Note) {
        maybe -= note
        write { synchronized(saved) { saved.remove(note) }?.let { desk.unsave(it) } }
    }
    override fun present() {
        if (maybe.isEmpty()) return
        val now = maybe.map { it.reviewed.card.guid }
        maybe.clear()
        write { now.forEach { desk.reviewed(it) } }
    }
    override fun taught() = write { kit.options.eyesFreeKnown() }
    override fun changed(state: EyesFreeState) { if (!gone) show(state) }

    fun release() { looking?.cancel(); playing?.cancel(); waking?.cancel(); sounds.release() }
    /** The screen is gone for good. */
    fun close() { gone = true; mode.leave(); release() }

    sealed interface Prepared {
        class Yes(val run: EyesFreeRun) : Prepared
        class No(val why: CardsUi.NoEyesFree) : Prepared
    }

    companion object {
        /** The two questions before the first sound: is there a voice for the sense, and one card at least to hear? */
        suspend fun prepare(
            sounds: EyesFreeSounds, session: CardSession, lang: String, words: EyesFreeWords, kit: CardKit, scope: CoroutineScope, talkBack: () -> Boolean,
            write: (suspend () -> Unit) -> Unit, desk: CardDesk, show: (EyesFreeState) -> Unit,
        ): Prepared {
            if (!sounds.speaks(lang)) return Prepared.No(CardsUi.NoEyesFree.VOICE)
            // A few cards only have their sense in the other language.
            val voices = (session.queue.map { it.senseLang(lang) } + "ar").distinct().filter { it != lang && sounds.speaks(it) }.toSet() + lang
            val any = session.queue.any { it.senseLang(lang) in voices && questionOf(it, sounds.find(it, kit.online.value) != null, "ar" in voices) != null }
            if (!any) return Prepared.No(CardsUi.NoEyesFree.SOUND)
            return Prepared.Yes(EyesFreeRun(sounds, session, lang, voices, !kit.options.knowsEyesFree(), words, kit, scope, talkBack, write, desk, show))
        }
    }
}

/** The language of what [sense] gives. */
fun Card.senseLang(lang: String): String = when {
    lang == "fr" -> if (senseFr != null) "fr" else "en"
    else -> if (senseEn != null) "en" else "fr"
}
