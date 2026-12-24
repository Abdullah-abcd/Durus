package com.durus.app.ui2.cards

import com.durus.core.cards.Card
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SoundStep {
    IDLE,
    /** Asked for, not heard yet. */
    WAITING,
    PLAYING,
    /** « En boucle »: the time to repeat aloud. */
    SILENCE,
    /** « Le son ne répond pas. » */
    FAILED,
}

data class SoundUi(
    /** Where the sentence can be heard; null while it is looked for, and when there is nothing. */
    val clip: Clip? = null,
    val looked: Boolean = false,
    val step: SoundStep = SoundStep.IDLE,
    val slow: Boolean = false,
    val loop: Boolean = false,
    /** 1 to [CardSound.ROUNDS] during a loop. */
    val round: Int = 0,
    /** The voice of the phone is the one speaking. */
    val phone: Boolean = false,
    /** There is an Arabic voice in this phone. */
    val phoneExists: Boolean = false,
)

/** The three sound buttons of a card (EXPERIENCE-2 §1.1). One sound at a time. Main thread. */
class CardSound(
    private val scope: CoroutineScope,
    private val sources: List<ClipSource>,
    private val lesson: ClipVoice,
    private val phone: SpeakVoice,
) {
    private val _state = MutableStateFlow(SoundUi())
    val state: StateFlow<SoundUi> = _state.asStateFlow()
    private var looking: Job? = null
    private var playing: Job? = null
    private var text = ""
    private var shown: Card? = null
    /** The internet changed during a sound: looked at again when it ends. */
    private var later: (() -> Unit)? = null
    private var online = false

    /** Another card, or the same one after a change of network. [start]: the sound starts by itself. */
    fun show(card: Card?, next: Card?, online: Boolean, start: Boolean) {
        later = null
        this.online = online
        stop()
        looking?.cancel()
        shown = card
        text = card?.let { if (it.fault != null || it.sentenceAr.isBlank()) it.surface else it.sentenceAr }.orEmpty()
        _state.update { SoundUi(slow = it.slow, phoneExists = it.phoneExists) }
        if (card == null) return
        looking = scope.launch {
            val clip = find(card, online)
            _state.update { it.copy(clip = clip, looked = true) }
            if (start && clip != null) hear(tapped = false)
            if (!_state.value.phoneExists && phone.exists()) _state.update { it.copy(phoneExists = true) }
            next?.let { find(it, online) }?.let(lesson::prepare)
        }
    }

    private suspend fun find(card: Card, online: Boolean): Clip? {
        for (s in sources) s.find(card, online)?.let { return it }
        return null
    }

    /** The internet came back or left. What is being heard goes on. */
    fun network(card: Card, online: Boolean) {
        later = null
        this.online = online
        val now = _state.value
        if (now.clip?.inPhone == true || (now.clip != null) == online && now.step != SoundStep.FAILED) return
        if (now.step == SoundStep.PLAYING || now.step == SoundStep.SILENCE) { later = { network(card, online) }; return }
        looking?.cancel()
        looking = scope.launch {
            val clip = find(card, online)
            if (clip == null) stop()
            _state.update { it.copy(clip = clip, looked = true, step = if (it.step == SoundStep.FAILED) SoundStep.IDLE else it.step) }
        }
    }

    /** « Réécouter »: as often as wanted, from the start. */
    fun replay() = hear(tapped = true)

    /** « Lent » stays for the next cards. */
    fun slow() = setSlow(!_state.value.slow, again = _state.value.step.let { it == SoundStep.PLAYING || it == SoundStep.WAITING })
    fun setSlow(on: Boolean, again: Boolean = false) {
        _state.update { it.copy(slow = on) }
        if (again && !_state.value.loop) if (_state.value.phone) speak() else hear(tapped = true)
    }

    /** « En boucle »: the sentence, a silence as long to repeat it, and again, 10 times at most. */
    fun loop() {
        if (_state.value.loop) { stop(); return }
        val clip = _state.value.clip ?: return
        start {
            _state.update { it.copy(loop = true) }
            for (round in 1..ROUNDS) {
                // A damaged sound may have been replaced by another place.
                val clip = _state.value.clip ?: clip
                _state.update { it.copy(round = round) }
                if (!sound(clip, tapped = round == 1)) return@start
                _state.update { it.copy(step = SoundStep.SILENCE) }
                // Somebody else speaks, or the earphones are off: the loop is over, nothing is said aloud by itself.
                if (!lesson.quiet((clip.lengthMs / speed).toLong())) return@start
            }
        }
    }

    /** « Voix du téléphone ». */
    fun speak() = start {
        _state.update { it.copy(phone = true, step = SoundStep.WAITING) }
        if (!phone.speak(text, speed) { _state.update { it.copy(step = SoundStep.PLAYING) } }) _state.update { it.copy(step = SoundStep.FAILED) }
    }

    fun stop() {
        playing?.cancel()
        _state.update { if (it.step == SoundStep.FAILED) it.copy(loop = false, round = 0) else it.copy(step = SoundStep.IDLE, loop = false, round = 0, phone = false) }
        later?.invoke()
    }

    private val speed get() = if (_state.value.slow) SLOW else 1f

    private fun hear(tapped: Boolean) { val clip = _state.value.clip ?: return; start { sound(clip, tapped) } }

    private fun start(work: suspend () -> Unit) {
        val before = playing
        before?.cancel()
        _state.update { it.copy(step = SoundStep.IDLE, loop = false, round = 0, phone = false) }
        playing = scope.launch {
            before?.join() // it silences the player as it goes: never the new sound
            work()
            _state.update { it.copy(step = if (it.step == SoundStep.FAILED) it.step else SoundStep.IDLE, loop = false, round = 0, phone = it.phone && it.step == SoundStep.FAILED) }
            later?.invoke()
        }
    }

    private suspend fun sound(clip: Clip, tapped: Boolean): Boolean {
        _state.update { it.copy(step = SoundStep.WAITING) }
        val card = shown
        val heard = lesson.play(clip, speed, tapped) { _state.update { it.copy(step = SoundStep.PLAYING) } }
        // Only a sound that cannot be read is taken away. A call, a pause or a slow phone says nothing against it.
        if (heard == Heard.UNREADABLE && card != null && sources.any { it.broken(card, clip) }) {
            val other = find(card, online)
            _state.update { it.copy(clip = other, step = if (other == null) SoundStep.IDLE else SoundStep.WAITING) }
            if (other != null) return sound(other, tapped)
        }
        if (heard == Heard.YES && card != null) sources.forEach { it.heard(card, clip) }
        if (heard == Heard.NO || heard == Heard.UNREADABLE) _state.update { it.copy(step = SoundStep.FAILED) }
        return heard == Heard.YES
    }

    fun release() { stop(); looking?.cancel(); lesson.release(); phone.release() }

    companion object {
        const val SLOW = 0.75f
        const val ROUNDS = 10
    }
}
