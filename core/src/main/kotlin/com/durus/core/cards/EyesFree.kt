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
    /** A voice that has not begun after that does not answer. */
    val voiceStarts: Long = 3_000,
    /** A finger down for longer is not a click. */
    val click: Long = 500,
    /** So many cards in a row touched before the answer and not after: the second touch is told again. */
    val halfTouched: Int = 3,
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
    data object ToHear : Saying
    data object IfRight : Saying
    data object IfNot : Saying
    data object ToGoBack : Saying
    /** « Tu avais juste ? Touche encore après la réponse. » */
    data object TouchAfter : Saying
    data object Paused : Saying
    data object StillThere : Saying
    data object NoInternet : Saying
    data class Done(val known: Int, val of: Int) : Saying
    data class Waiting(val cards: Int) : Saying
}

/** What the phone has for one card. [offline]: there would be a sound if the internet answered. */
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
    /** Say this, instead of anything else: answer with [EyesFree.sounding] when it is really heard, then [EyesFree.heard] at the real end, or [EyesFree.lost]. */
    fun play(turn: Int, card: Card?, lines: List<Line>)
    fun beep(beep: Beep)
    /** Silence, now. */
    fun hush()
    /** Call [EyesFree.tick] at [at]; null: not needed any more. */
    fun wake(at: Long?)
    /** Somebody can hear us, and no other app plays. False: a call is going on, the volume is at zero, or another page is in front. */
    fun takeSound(): Boolean
    fun rate(card: Card, answer: Answer, origin: ReviewOrigin): Reviewed
    /** Write this answer, now. */
    fun keep(note: EyesFree.Note)
    /** Take this answer back, really. */
    fun undo(note: EyesFree.Note)
    /** Somebody is there: what was done until now was done by somebody. */
    fun present()
    /** The lesson of the first time was heard to its end. */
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
    /** 1 to 4 during [Phase.LESSON]: hear the answer, touch again, do nothing, go back. */
    val lesson: Int = 0,
    /** The screen must stay on. */
    val awake: Boolean = true,
    /** With [Phase.OVER]: the voice of the phone does not answer any more. */
    val broken: Boolean = false,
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
    arabicVoice: Boolean,
    /** There is a voice for the sense of this card. */
    private val canSay: (Card) -> Boolean = { true },
    firstTime: Boolean = false,
    private val talkBack: () -> Boolean = { false },
    private val timing: EyesFreeTiming = EyesFreeTiming(),
) {
    /** An answer given here, and all that was there before it. */
    class Note internal constructor(val before: Card, val reviewed: Reviewed, internal val session: CardSession, internal val aside: List<CardSession.Aside>)

    private enum class Step(val lesson: Int = 0) {
        /** The lesson of the first time, on a card of the session that gets no answer. */
        TEACH_LOOK(1), TEACH_ASK(1), TEACH_ASKED(1), TEACH_ANSWER(2), TEACH_ANSWERED(2), TEACH_GOOD(2), TEACH_IF_NOT(3), TEACH_MISSED(3), TEACH_BACK(4),
        ENTRY, NOTICE, QUESTION, THINK, ANSWER, WAIT, BEEP, HINT, BACK, PAUSED, STILL_THERE, ENDING, ENDED, OVER,
    }

    private var session = session
    private var aside = emptyList<CardSession.Aside>()
    private val notes = ArrayList<Note>()
    private var step = if (firstTime) Step.TEACH_LOOK else Step.ENTRY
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
    /** The last answers, by silence, on cards that nobody touched. */
    private var silences = 0
    /** A finger was put down during this card; before its answer. */
    private var touched = false
    private var early = false
    /** Cards in a row touched before their answer and not after. */
    private var halves = 0
    private var hinted = false
    /** Somebody touched, at least once since the mode is open. */
    private var anybody = false
    /** When a finger was put down in the middle, while it stays there. */
    private var pressed: Long? = null
    /** The time is over: only that finger is waited for. */
    private var overtime = false
    /** Since when what plays is really heard. */
    private var soundAt: Long? = null
    private var arabicVoice = arabicVoice
    /** The Arabic voice did not answer, so many times in a row. */
    private var mute = 0
    /** The question of this card says the word. */
    private var worded = false
    private var broken = false
    private var pausedAt = 0L
    private var mayDim = false
    /** The sound was only lowered for a moment: the card starts again by itself. */
    private var lowered = false
    private var told = false

    /** The session as the screen of the cards goes on with it. */
    val resting: CardSession get() = session.rejoined(aside)
    val state: EyesFreeState
        get() = EyesFreeState(
            if (step.lesson > 0) EyesFreeState.Phase.LESSON else when (step) {
                Step.NOTICE, Step.HINT -> EyesFreeState.Phase.ENTRY
                Step.QUESTION -> EyesFreeState.Phase.QUESTION
                Step.THINK -> EyesFreeState.Phase.THINK
                Step.ANSWER -> EyesFreeState.Phase.ANSWER
                Step.WAIT -> EyesFreeState.Phase.WAIT
                Step.BEEP -> EyesFreeState.Phase.BEEP
                Step.BACK -> EyesFreeState.Phase.BACK
                Step.PAUSED, Step.STILL_THERE -> EyesFreeState.Phase.PAUSED
                Step.ENDING, Step.ENDED -> EyesFreeState.Phase.ENDING
                Step.OVER -> EyesFreeState.Phase.OVER
                else -> EyesFreeState.Phase.ENTRY
            },
            card, resting, open = step in OPEN, good = good && (step == Step.BEEP || step == Step.TEACH_GOOD),
            canGoBack = notes.isNotEmpty() && !teaching, waitMs = if (step == Step.WAIT) deadline!! - since else 0,
            lesson = step.lesson, awake = !mayDim && step != Step.OVER, broken = broken,
        )

    fun start() { if (hands.takeSound()) go() else pause() }

    // ---- What the person does ----

    /** Any finger on the glass, even one that means nothing. */
    fun touched() {
        if (step == Step.STILL_THERE || step == Step.OVER) return // a click, not a brush of the hand, answers « Tu es là ? »
        silences = 0
        touched = true
        somebody()
    }
    private fun somebody() { anybody = true; hands.present() }

    /** A finger is put down in the middle: it is a click if [tap] follows, not if [release] does. Down in time is in time. */
    fun press() { catchUp(); pressed = clock.now(); overtime = false }
    fun release() { if (pressed != null && overtime) deadline = clock.now(); pressed = null; catchUp() }

    /** A click in the middle. */
    fun tap() {
        val at = pressed ?: clock.now()
        val counts = oneTouch()
        pressed = null
        if (!counts) return
        val spent = at - since
        when (step) {
            Step.PAUSED -> resume()
            Step.STILL_THERE -> here()
            Step.TEACH_ASK -> if (spent >= timing.deafQuestion) teachAnswer()
            Step.TEACH_ASKED -> teachAnswer()
            Step.TEACH_ANSWER -> if (answerHeard(at)) teachGood()
            Step.TEACH_ANSWERED -> teachGood()
            Step.QUESTION -> if (spent >= timing.deafQuestion) { early = true; answer() }
            Step.THINK -> { early = true; answer() }
            Step.ANSWER -> if (answerHeard(at)) note(Answer.KNOW, ReviewOrigin.TAP)
            Step.WAIT -> note(Answer.KNOW, ReviewOrigin.TAP)
            else -> Unit
        }
    }

    /** Nobody can say « I was right » before the answer is really heard: the order to say it is not enough, a voice can be slow. */
    private fun answerHeard(at: Long) = soundAt.let { it != null && at - it >= timing.deafAnswer }

    /** A click at the bottom. */
    fun back() {
        if (!oneTouch()) return
        if (step == Step.STILL_THERE) return here()
        if (teaching || step == Step.PAUSED || step == Step.OVER) return
        val last = notes.removeLastOrNull() ?: return
        hands.hush()
        hands.beep(Beep.BACK)
        takeBack(last)
        halves = 0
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
            else -> { touched(); pause(); say(null, Line.Said(Saying.Paused)) }
        }
    }

    /** « ✕ »: the card being heard keeps no answer. */
    fun leave(): CardSession {
        if (step != Step.OVER) { anybody = true; over() }
        return resting
    }

    /** The screen is gone, and nobody closed it. « Tu es là ? » without an answer: the answers that wait for it never were. */
    fun gone() { if (step == Step.STILL_THERE) takeBackSilences(); if (step != Step.OVER) over() }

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
    fun raise() { if (lowered && step == Step.PAUSED && hands.takeSound()) go() }

    // ---- What the hands answer ----

    fun ready(turn: Int, hearing: Hearing) {
        if (turn != this.turn || step != Step.ENTRY && step != Step.TEACH_LOOK) return
        this.hearing = hearing
        // Never a wait longer than needed, never a card before its short silence.
        if (clock.now() - since >= timing.entry) looked() else wakeAt(since + timing.entry)
    }
    private fun looked() = if (step == Step.TEACH_LOOK) teachAsk() else ask()

    /** Now something is really heard. */
    fun sounding(turn: Int) { if (turn == this.turn && soundAt == null) { soundAt = clock.now(); if (step == Step.QUESTION && worded) mute = 0 } }

    fun heard(turn: Int) {
        if (turn != this.turn) return
        when (step) {
            Step.TEACH_ASK -> to(Step.TEACH_ASKED, timing.screenOff)
            Step.TEACH_ANSWER -> to(Step.TEACH_ANSWERED, timing.screenOff)
            Step.TEACH_IF_NOT -> { hands.beep(Beep.MISSED); to(Step.TEACH_MISSED, Beep.MISSED.ms + timing.afterBeep) }
            Step.TEACH_BACK -> { teaching = false; hands.taught(); go() }
            Step.NOTICE -> ask()
            Step.HINT -> go()
            Step.QUESTION -> to(Step.THINK, timing.think)
            Step.ANSWER -> to(Step.WAIT, if (talkBack()) timing.answerTalkBack else timing.answer)
            Step.STILL_THERE -> toldStillThere()
            Step.ENDING -> to(Step.ENDED, timing.beforeEnd)
            else -> Unit
        }
    }

    /** [line] could not be heard, whatever was tried. Never an answer because of that. */
    fun lost(turn: Int, line: Line) {
        if (turn != this.turn) return
        val card = card
        if (line == Line.Word && ++mute >= 2) arabicVoice = false // it would be silent for seconds at each card
        when {
            step == Step.QUESTION && card != null -> {
                // The other way to ask, if there is one.
                val left = when (line) {
                    Line.Sound -> questionOf(card, false, arabicVoice, timing)?.also { sound = false }
                    Line.Word -> if (sound) listOf(Line.Sound).also { worded = false } else null
                    else -> null
                }
                if (left == null) skip() else say(card, left)
            }
            // The lesson goes on without its example.
            step == Step.TEACH_ASK && line !is Line.Said -> say(null, Line.Said(Saying.ToHear))
            step.lesson > 0 || step == Step.ANSWER && line == Line.Sense -> broke()
            else -> heard(turn)
        }
    }

    /** Without its voice the mode is nothing: back to the screen, on this card. */
    private fun broke() { broken = true; over() }

    fun tick() {
        val at = deadline ?: return
        val now = clock.now()
        if (now < at) return hands.wake(at)
        // The finger is already on the glass: it was there in time.
        pressed?.let { if ((step == Step.WAIT || step == Step.STILL_THERE) && now < it + timing.click) { overtime = true; return wakeAt(it + timing.click) } }
        when (step) {
            Step.TEACH_ASKED, Step.TEACH_ANSWERED, Step.PAUSED -> { wakeAt(null); mayDim = true; changed() }
            Step.TEACH_GOOD -> teach(Step.TEACH_IF_NOT, Saying.IfNot)
            Step.TEACH_MISSED -> teach(Step.TEACH_BACK, Saying.ToGoBack)
            Step.ENTRY, Step.TEACH_LOOK -> looked()
            Step.THINK -> answer()
            Step.WAIT -> note(Answer.REVIEW_AGAIN, ReviewOrigin.SILENCE)
            Step.BEEP -> when {
                silences >= timing.silences -> askStillThere()
                halves >= timing.halfTouched && !hinted -> { hinted = true; teach(Step.HINT, Saying.TouchAfter) }
                else -> go()
            }
            Step.BACK -> go()
            Step.STILL_THERE -> nobody()
            Step.ENDED -> over()
            else -> wakeAt(null)
        }
    }

    /** The phone slept, or was busy: what is late happens before a touch is understood. */
    private fun catchUp() { deadline?.let { if (clock.now() >= it) tick() } }

    // ---- The first time ----

    private fun say(card: Card?, lines: List<Line>) { soundAt = null; hands.play(++turn, card, lines) }
    private fun say(card: Card?, line: Line) = say(card, listOf(line))
    private fun teach(step: Step, what: Saying) { to(step); say(null, Line.Said(what)) }

    /** The example is the last card: it comes back long after, and what was heard here does not help to answer it. */
    private fun teachLook() {
        card = session.queue.lastOrNull(canSay) ?: session.current
        hearing = null
        to(Step.TEACH_LOOK, timing.soundReady)
        card?.let { hands.look(++turn, it, session.current) }
    }
    private fun teachAsk() {
        val question = card?.let { questionOf(it, hearing?.sound == true, arabicVoice, timing) }
        to(Step.TEACH_ASK)
        say(card, question.orEmpty() + (if (question == null) emptyList() else listOf(Line.Silence(timing.wordThenSentence))) + Line.Said(Saying.ToHear))
    }
    private fun teachAnswer() {
        hands.hush()
        to(Step.TEACH_ANSWER)
        say(card, listOf(Line.Sense, Line.Silence(timing.wordThenSentence), Line.Said(Saying.IfRight)))
    }
    private fun teachGood() { hands.hush(); hands.beep(Beep.GOOD); good = true; to(Step.TEACH_GOOD, Beep.GOOD.ms + timing.afterBeep) }

    // ---- One card ----

    /** What comes now: the first lesson, a card from its start, or the end. */
    private fun go() {
        lowered = false; good = false; touched = false; early = false
        if (teaching) return teachLook()
        // Asleep on the last cards: the question comes before their answers are kept, and before the end.
        val now = session.current ?: return if (silences > 0) askStillThere() else end()
        card = now; hearing = null; sound = false
        if (!canSay(now)) return skip()
        to(Step.ENTRY, timing.soundReady)
        hands.look(++turn, now, session.queue.getOrNull(1))
    }

    private fun ask() {
        val card = card ?: return
        // No answer in time: as without the internet.
        val heard = hearing ?: Hearing(sound = false, offline = true)
        val question = questionOf(card, heard.sound, arabicVoice, timing)
        // Said only when a card will really wait.
        if (question == null && heard.offline && !saidOffline) { saidOffline = true; hearing = heard.copy(offline = false); return teach(Step.NOTICE, Saying.NoInternet) }
        sound = heard.sound
        worded = question != null && Line.Word in question
        if (question == null) return skip()
        to(Step.QUESTION)
        say(card, question)
    }

    /** Nothing to hear: no sound, no answer, the card waits for the screen. */
    private fun skip() {
        hands.hush()
        val card = session.current ?: return go()
        aside = aside + CardSession.Aside(card, session.isAgain)
        session = session.aside()
        go()
    }

    private fun answer() {
        val card = card ?: return
        hands.hush()
        to(Step.ANSWER)
        say(card, answerOf(card, sound, worded, timing))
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
        val silent = origin == ReviewOrigin.SILENCE
        silences = if (silent && !touched) silences + 1 else 0
        halves = if (silent && early) halves + 1 else 0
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
    private fun here() { silences = 0; somebody(); resume().also { if (step == Step.STILL_THERE) pause() } }
    /** Asleep, or the phone was put down: these answers never were. */
    private fun nobody() {
        takeBackSilences()
        hands.hush()
        turn++
        to(Step.PAUSED)
        wakeAt(maxOf(clock.now(), pausedAt + timing.screenOff))
    }

    private fun takeBackSilences() { repeat(minOf(silences, notes.size)) { takeBack(notes.removeLast()) }; silences = 0 }

    // ---- The end ----

    private fun end() {
        card = null
        val first = notes.distinctBy { it.before.guid }
        val lines = listOfNotNull(
            Saying.Done(first.count { it.reviewed.log.rating != Rating.AGAIN }, first.size).takeIf { first.isNotEmpty() },
            Saying.Waiting(aside.size).takeIf { aside.isNotEmpty() },
        )
        to(Step.ENDING)
        say(null, lines.map { Line.Said(it) })
    }

    private fun over() {
        hands.hush()
        turn++
        if (anybody) hands.present() // else nobody worked today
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

    private companion object { val OPEN = setOf(Step.ANSWER, Step.WAIT, Step.BEEP, Step.TEACH_ANSWER, Step.TEACH_ANSWERED, Step.TEACH_GOOD) }
}
