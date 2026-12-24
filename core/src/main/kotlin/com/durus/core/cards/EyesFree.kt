package com.durus.core.cards

import com.durus.core.util.Clock

/** All the times of « Sans regarder » (docs/refonte/SANS-REGARDER.md §2.2), in milliseconds. */
data class EyesFreeTiming(
    val entry: Long = 300,
    /** From the start of a card: after that, a sound that is still not there is done without. */
    val soundReady: Long = 1_500,
    /** Touches that arrive a little too late for what came before. */
    val deafQuestion: Long = 400,
    val deafAnswer: Long = 300,
    /** To think, after the question. */
    val think: Long = 4_000,
    /** To touch, after the answer. */
    val answer: Long = 2_000,
    val answerTalkBack: Long = 4_000,
    val afterBeep: Long = 300,
    /** Two touches nearer than this are one. */
    val doubleTouch: Long = 400,
    val wordThenSentence: Long = 400,
    val wordTwice: Long = 700,
    val senseThenTranslation: Long = 300,
    /** So many « Raté » without anybody: « Tu es là ? » */
    val silences: Int = 4,
    val stillThere: Long = 20_000,
    /** After this long without anybody, the screen may go off. */
    val screenOff: Long = 120_000,
    val beforeEnd: Long = 1_500,
)

/** One thing to be heard. */
sealed interface Line {
    /** The word alone, by the Arabic voice of the phone. */
    data object Word : Line
    /** The sound of the sentence. */
    data object Sound : Line
    data class Silence(val ms: Long) : Line
    data object Sense : Line
    data object Translation : Line
    data class Said(val what: Saying) : Line
}

/** What the app says by itself (texts T1 to T9). */
sealed interface Saying {
    data object IfYouKnow : Saying
    data object IfNot : Saying
    data object ToGoBack : Saying
    data object Paused : Saying
    data object StillThere : Saying
    data object NoInternet : Saying
    data class Done(val known: Int, val of: Int) : Saying
    data class Waiting(val cards: Int) : Saying
}

/** What the phone has for one card. [offline]: there would be a sound with the internet. */
data class Hearing(val sound: Boolean, val offline: Boolean = false)

/** The word as the voice must read it: with its vowels when they are known. */
val Card.spokenWord: String get() = if (surface.hasVowels() || !lemma.hasVowels()) surface else lemma
private fun String.hasVowels() = any { it in '\u064B'..'\u0652' }

/**
 * What asks the question, or null: nothing of this card can be heard (cases A to D of §2.1). The Arabic voice never reads a sentence:
 * without its vowels, it would be read wrong.
 */
fun questionOf(card: Card, sound: Boolean, arabicVoice: Boolean, timing: EyesFreeTiming = EyesFreeTiming()): List<Line>? {
    val word = arabicVoice && !card.isPhrase
    return when {
        // The sound of a word alone already says the word.
        sound && word && card.face == CardFace.SENTENCE -> listOf(Line.Word, Line.Silence(timing.wordThenSentence), Line.Sound)
        sound -> listOf(Line.Sound)
        word -> listOf(Line.Word, Line.Silence(timing.wordTwice), Line.Word)
        else -> null
    }
}

fun answerOf(card: Card, sound: Boolean, arabicVoice: Boolean, timing: EyesFreeTiming = EyesFreeTiming()): List<Line> =
    // The sentence was all the question: its translation is part of the answer. A kept sentence has it as its sense.
    if (sound && !arabicVoice && !card.isPhrase && card.face == CardFace.SENTENCE && !card.sentenceTr.isNullOrBlank())
        listOf(Line.Sense, Line.Silence(timing.senseThenTranslation), Line.Translation)
    else listOf(Line.Sense)

/** What [EyesFree] orders. Nothing here may call it back before returning. */
interface EyesFreeHands {
    /** Look for the sound of [card] and make it ready, then of [next]: answer with [EyesFree.ready]. */
    fun look(turn: Int, card: Card, next: Card?)
    /** Say this, instead of anything else: answer with [EyesFree.heard] at the real end, or [EyesFree.lost]. */
    fun play(turn: Int, card: Card?, lines: List<Line>)
    fun beep(beep: Beep)
    /** Silence, now. */
    fun hush()
    /** Call [EyesFree.tick] at [at]; null: not needed any more. */
    fun wake(at: Long?)
    /** No other app plays, and none is heard under us. False: refused, a call is going on. */
    fun takeSound(): Boolean
    fun rate(card: Card, answer: Answer, origin: ReviewOrigin): Reviewed
    /** Write this answer, now. */
    fun keep(note: EyesFree.Note)
    /** Take this answer back, really. */
    fun undo(note: EyesFree.Note)
    /** Somebody is there: what was done until now was done by somebody. */
    fun present()
    /** The three phrases of the first time were heard to their end. */
    fun taught()
    fun changed(state: EyesFreeState)
}

data class EyesFreeState(
    val phase: Phase,
    /** The card being heard; after its answer, still itself until the next one starts. */
    val card: Card?,
    /** As the screen of the cards must find it: every answer given is in it, no other. */
    val session: CardSession,
    /** The answer may be read. */
    val open: Boolean = false,
    /** The last answer, during [Phase.BEEP]. */
    val good: Boolean = false,
    /** « Reculer » does something. */
    val canGoBack: Boolean = false,
    /** Length of [Phase.WAIT]. */
    val waitMs: Long = 0,
    /** 1 to 3 during [Phase.LESSON]. */
    val lesson: Int = 0,
    /** The screen must stay on. */
    val awake: Boolean = true,
) {
    enum class Phase { LESSON, ENTRY, QUESTION, THINK, ANSWER, WAIT, BEEP, BACK, PAUSED, ENDING, OVER }
}

/**
 * « Sans regarder »: the phases, the touches, « Reculer », the pauses and the guard against sleep. No Android, no sound and no wait of
 * its own: it orders [EyesFreeHands] and is told what happens. One thread.
 *
 * An answer exists only when phase 3 or 4 ended normally, or was touched. Whatever cuts in ends in a pause without an answer.
 */
class EyesFree(
    session: CardSession,
    private val hands: EyesFreeHands,
    /** Never goes back, even if the person sets the clock of the phone. */
    private val clock: Clock,
    private val arabicVoice: Boolean,
    /** There is a voice for the sense of this card. */
    private val canSay: (Card) -> Boolean = { true },
    firstTime: Boolean = false,
    private val talkBack: () -> Boolean = { false },
    private val timing: EyesFreeTiming = EyesFreeTiming(),
) {
    /** An answer given here, and all that was there before it. */
    class Note internal constructor(val before: Card, val reviewed: Reviewed, internal val session: CardSession, internal val aside: List<CardSession.Aside>)

    private enum class Step { TEACH, TEACH_TOUCH, TEACH_GOOD, TEACH_IF_NOT, TEACH_MISSED, TEACH_BACK, ENTRY, NOTICE, QUESTION, THINK, ANSWER, WAIT, BEEP, BACK, PAUSED, STILL_THERE, ENDING, ENDED, OVER }

    private var session = session
    private var aside = emptyList<CardSession.Aside>()
    private val notes = ArrayList<Note>()
    private var step = if (firstTime) Step.TEACH else Step.ENTRY
    private var teaching = firstTime
    private var turn = 0
    private var since = 0L
    private var deadline: Long? = null
    private var lastTouch: Long? = null
    private var card: Card? = session.current
    private var hearing: Hearing? = null
    private var sound = false
    private var good = false
    private var saidOffline = false
    private var silences = 0
    private var pausedAt = 0L
    private var mayDim = false
    /** The sound was only lowered for a moment: the card starts again by itself. */
    private var lowered = false
    private var told = false

    /** The session as the screen of the cards goes on with it. */
    val resting: CardSession get() = session.rejoined(aside)
    val state: EyesFreeState
        get() = EyesFreeState(
            when (step) {
                Step.TEACH, Step.TEACH_TOUCH, Step.TEACH_GOOD, Step.TEACH_IF_NOT, Step.TEACH_MISSED, Step.TEACH_BACK -> EyesFreeState.Phase.LESSON
                Step.ENTRY, Step.NOTICE -> EyesFreeState.Phase.ENTRY
                Step.QUESTION -> EyesFreeState.Phase.QUESTION
                Step.THINK -> EyesFreeState.Phase.THINK
                Step.ANSWER -> EyesFreeState.Phase.ANSWER
                Step.WAIT -> EyesFreeState.Phase.WAIT
                Step.BEEP -> EyesFreeState.Phase.BEEP
                Step.BACK -> EyesFreeState.Phase.BACK
                Step.PAUSED, Step.STILL_THERE -> EyesFreeState.Phase.PAUSED
                Step.ENDING, Step.ENDED -> EyesFreeState.Phase.ENDING
                Step.OVER -> EyesFreeState.Phase.OVER
            },
            card.takeIf { !teaching }, resting, open = step == Step.ANSWER || step == Step.WAIT || step == Step.BEEP, good = good && step == Step.BEEP,
            canGoBack = notes.isNotEmpty() && !teaching, waitMs = if (step == Step.WAIT) deadline!! - since else 0,
            lesson = when (step) { Step.TEACH, Step.TEACH_TOUCH, Step.TEACH_GOOD -> 1; Step.TEACH_IF_NOT, Step.TEACH_MISSED -> 2; Step.TEACH_BACK -> 3; else -> 0 },
            awake = !mayDim && step != Step.OVER,
        )

    fun start() { if (hands.takeSound()) go() else pause() }

    // ---- What the person does ----

    /** Any finger on the glass, even one that means nothing. */
    fun touched() {
        if (step == Step.STILL_THERE || step == Step.OVER) return // a click, not a brush of the hand, answers « Tu es là ? »
        silences = 0
        hands.present()
    }

    /** A click in the middle. */
    fun tap() {
        if (!oneTouch()) return
        val spent = clock.now() - since
        when (step) {
            Step.PAUSED -> resume()
            Step.STILL_THERE -> here()
            Step.TEACH -> if (spent >= timing.deafQuestion) teachGood()
            Step.TEACH_TOUCH -> teachGood()
            Step.QUESTION -> if (spent >= timing.deafQuestion) answer()
            Step.THINK -> answer()
            Step.ANSWER -> if (spent >= timing.deafAnswer) note(Answer.KNOW, ReviewOrigin.TAP)
            Step.WAIT -> note(Answer.KNOW, ReviewOrigin.TAP)
            else -> Unit
        }
    }

    /** A click at the bottom. */
    fun back() {
        if (!oneTouch()) return
        if (step == Step.STILL_THERE) return here()
        if (teaching || step == Step.PAUSED || step == Step.OVER) return
        val last = notes.removeLastOrNull() ?: return
        hands.hush()
        hands.beep(Beep.BACK)
        takeBack(last)
        to(Step.BACK, Beep.BACK.ms.toLong())
    }

    /** « ⏸ », and « ⏸ » again. */
    fun pauseButton() {
        catchUp()
        when (step) {
            Step.OVER -> Unit
            Step.PAUSED -> resume()
            Step.STILL_THERE -> here()
            Step.ENDING, Step.ENDED -> over()
            else -> { touched(); pause(); hands.play(++turn, null, listOf(Line.Said(Saying.Paused))) }
        }
    }

    /** « ✕ »: the card being heard keeps no answer. */
    fun leave(): CardSession {
        if (step != Step.OVER) { hands.present(); over() }
        return resting
    }

    /** False for the second of two quick touches. */
    private fun oneTouch(): Boolean {
        catchUp()
        touched()
        val now = clock.now()
        val quick = lastTouch.let { it != null && now - it < timing.doubleTouch }
        lastTouch = now
        return !quick
    }

    // ---- What cuts in ----

    /** A call, the earphones, the screen off, the player over us: a pause, at once and without a word. Only a click goes on. */
    fun cut() {
        lowered = false
        when (step) {
            Step.OVER, Step.PAUSED -> hands.hush()
            Step.STILL_THERE -> { hands.hush(); if (!told) toldStillThere() }
            Step.ENDING, Step.ENDED -> over()
            else -> pause()
        }
    }

    /** The sound is lowered for a moment (a notification). */
    fun lower() {
        if (step == Step.PAUSED || step == Step.STILL_THERE || step == Step.OVER) return
        cut()
        lowered = step == Step.PAUSED
    }

    /** The sound is ours again. */
    fun raise() { if (lowered && step == Step.PAUSED) go() }

    // ---- What the hands answer ----

    fun ready(turn: Int, hearing: Hearing) {
        if (turn != this.turn || step != Step.ENTRY) return
        this.hearing = hearing
        // Never a wait longer than needed, never a card before its short silence.
        if (clock.now() - since >= timing.entry) ask() else wakeAt(since + timing.entry)
    }

    fun heard(turn: Int) {
        if (turn != this.turn) return
        when (step) {
            Step.TEACH -> to(Step.TEACH_TOUCH, timing.screenOff)
            Step.TEACH_IF_NOT -> { hands.beep(Beep.MISSED); to(Step.TEACH_MISSED, Beep.MISSED.ms + timing.afterBeep) }
            Step.TEACH_BACK -> { teaching = false; hands.taught(); go() }
            Step.NOTICE -> ask()
            Step.QUESTION -> to(Step.THINK, timing.think)
            Step.ANSWER -> to(Step.WAIT, if (talkBack()) timing.answerTalkBack else timing.answer)
            Step.STILL_THERE -> toldStillThere()
            Step.ENDING -> to(Step.ENDED, timing.beforeEnd)
            else -> Unit
        }
    }

    /** [line] could not be heard. Never an answer because of that. */
    fun lost(turn: Int, line: Line) {
        if (turn != this.turn) return
        val card = card
        when {
            step == Step.QUESTION && card != null -> {
                // The other way to ask, if there is one.
                val left = when (line) {
                    Line.Sound -> questionOf(card, false, arabicVoice, timing)?.also { sound = false }
                    Line.Word -> if (sound) listOf(Line.Sound) else null
                    else -> null
                }
                if (left == null) skip() else hands.play(++this.turn, card, left)
            }
            step == Step.ANSWER && line == Line.Sense -> pause()
            else -> heard(turn)
        }
    }

    fun tick() {
        val at = deadline ?: return
        val now = clock.now()
        if (now < at) return hands.wake(at)
        when (step) {
            Step.TEACH_TOUCH, Step.PAUSED -> { wakeAt(null); mayDim = true; changed() }
            Step.TEACH_GOOD -> teach(Step.TEACH_IF_NOT, Saying.IfNot)
            Step.TEACH_MISSED -> teach(Step.TEACH_BACK, Saying.ToGoBack)
            Step.ENTRY -> ask()
            Step.THINK -> answer()
            Step.WAIT -> note(Answer.REVIEW_AGAIN, ReviewOrigin.SILENCE)
            Step.BEEP -> if (silences >= timing.silences) askStillThere() else go()
            Step.BACK -> go()
            Step.STILL_THERE -> nobody()
            Step.ENDED -> over()
            else -> wakeAt(null)
        }
    }

    /** The phone slept, or was busy: what is late happens before a touch is understood. */
    private fun catchUp() { deadline?.let { if (clock.now() >= it) tick() } }

    // ---- The first time ----

    private fun teach(step: Step, what: Saying) { to(step); hands.play(++turn, null, listOf(Line.Said(what))) }
    private fun teachGood() { hands.hush(); hands.beep(Beep.GOOD); to(Step.TEACH_GOOD, Beep.GOOD.ms + timing.afterBeep) }

    // ---- One card ----

    /** What comes now: the first lesson, a card from its start, or the end. */
    private fun go() {
        lowered = false; good = false
        if (teaching) return teach(Step.TEACH, Saying.IfYouKnow)
        val now = session.current ?: return end()
        card = now; hearing = null; sound = false
        if (!canSay(now)) return skip()
        to(Step.ENTRY, timing.soundReady)
        hands.look(++turn, now, session.queue.getOrNull(1))
    }

    private fun ask() {
        val card = card ?: return
        val heard = hearing ?: Hearing(sound = false)
        if (heard.offline && !saidOffline) { saidOffline = true; hearing = heard.copy(offline = false); return teach(Step.NOTICE, Saying.NoInternet) }
        sound = heard.sound
        val question = questionOf(card, sound, arabicVoice, timing) ?: return skip()
        to(Step.QUESTION)
        hands.play(++turn, card, question)
    }

    /** Nothing to hear: no sound, no answer, the card waits for the screen. */
    private fun skip() {
        hands.hush()
        val card = session.current ?: return end()
        aside = aside + CardSession.Aside(card, session.isAgain)
        session = session.aside()
        go()
    }

    private fun answer() {
        val card = card ?: return
        hands.hush()
        to(Step.ANSWER)
        hands.play(++turn, card, answerOf(card, sound, arabicVoice, timing))
    }

    private fun note(answer: Answer, origin: ReviewOrigin) {
        val before = card ?: return
        val note = Note(before, hands.rate(before, answer, origin), session, aside)
        good = answer == Answer.KNOW
        val beep = if (good) Beep.GOOD else Beep.MISSED
        hands.hush()
        hands.beep(beep)
        notes += note
        hands.keep(note)
        session = session.answered(note.reviewed)
        silences = if (origin == ReviewOrigin.SILENCE) silences + 1 else 0
        to(Step.BEEP, beep.ms + timing.afterBeep)
    }

    /** The card, the counter and the cards set aside meanwhile are as they were before [note]. */
    private fun takeBack(note: Note) {
        hands.undo(note)
        session = note.session; aside = note.aside; card = note.before
    }

    // ---- Pauses ----

    private fun pause() {
        hands.hush()
        turn++
        pausedAt = clock.now()
        to(Step.PAUSED, timing.screenOff)
    }

    private fun resume() { if (hands.takeSound()) go() }

    private fun askStillThere() {
        told = false
        pausedAt = clock.now()
        teach(Step.STILL_THERE, Saying.StillThere)
    }
    /** The 20 seconds start once the question was heard. */
    private fun toldStillThere() { told = true; turn++; wakeAt(clock.now() + timing.stillThere) }
    /** Somebody was there: these answers were true, and they stay. */
    private fun here() { silences = 0; hands.present(); resume().also { if (step == Step.STILL_THERE) pause() } }
    /** Asleep, or the phone was put down: these answers never were. */
    private fun nobody() {
        repeat(minOf(silences, notes.size)) { takeBack(notes.removeLast()) }
        silences = 0
        hands.hush()
        turn++
        to(Step.PAUSED)
        wakeAt(maxOf(clock.now(), pausedAt + timing.screenOff))
    }

    // ---- The end ----

    private fun end() {
        card = null
        val first = notes.distinctBy { it.before.guid }
        val lines = listOfNotNull(
            Saying.Done(first.count { it.reviewed.log.rating != Rating.AGAIN }, first.size).takeIf { first.isNotEmpty() },
            Saying.Waiting(aside.size).takeIf { aside.isNotEmpty() },
        )
        to(Step.ENDING)
        hands.play(++turn, null, lines.map { Line.Said(it) })
    }

    private fun over() {
        hands.hush()
        turn++
        hands.present()
        to(Step.OVER)
    }

    // ----

    private fun to(step: Step, ms: Long? = null) {
        this.step = step
        mayDim = false
        since = clock.now()
        wakeAt(ms?.let { since + it })
        changed()
    }
    private fun wakeAt(at: Long?) { deadline = at; hands.wake(at) }
    private fun changed() = hands.changed(state)
}
