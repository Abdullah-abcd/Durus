package com.durus.app.ui2.cards

import com.durus.app.player2.LocalFile
import com.durus.core.cards.Card
import com.durus.core.cards.CardFace
import kotlinx.coroutines.delay

/** A sentence to hear: from [startMs] to [endMs] of a lesson. */
data class Clip(
    val videoId: String,
    val startMs: Long,
    val endMs: Long,
    /** The lesson saved on the phone; null: through the internet. */
    val file: LocalFile? = null,
) {
    val lengthMs: Long get() = endMs - startMs
    /** No wait and no internet: the screen says nothing about it. */
    val inPhone: Boolean get() = file != null
}

/**
 * One place where the sentence of a card can be heard. The places are asked one after the other, the best first; null: not here.
 *
 * There are three: the sound of the sentence kept in the phone ([KeptSounds], choice of the owner for the family), the lesson the
 * person downloaded, and the lesson played again through the player of the app. Another place is one more class in the list of
 * [CardKit]; no screen changes.
 */
fun interface ClipSource {
    suspend fun find(card: Card, online: Boolean): Clip?
    /** The player cannot read [clip]. True: it came from here and will not be given again, so the next place may be asked. */
    suspend fun broken(card: Card, clip: Clip): Boolean = false
    /** [clip] was heard to its end: it is good. */
    suspend fun heard(card: Card, clip: Clip) = Unit
}

private val Card.canBeHeard get() = face == CardFace.SENTENCE && videoId.isNotBlank() && endMs > startMs

class SavedLesson(private val saved: suspend (videoId: String) -> LocalFile?) : ClipSource {
    override suspend fun find(card: Card, online: Boolean): Clip? =
        if (card.canBeHeard) saved(card.videoId)?.let { Clip(card.videoId, card.startMs, card.endMs, it) } else null
}

object LessonOnline : ClipSource {
    override suspend fun find(card: Card, online: Boolean): Clip? =
        if (online && card.canBeHeard) Clip(card.videoId, card.startMs, card.endMs) else null
}

enum class Heard {
    /** To its end. */
    YES,
    /** Another app or a call took the sound, or the earphones were taken off. Not a failure, and nothing starts again by itself. */
    LEFT,
    /** Too slow, no answer, another failure: it says nothing about the sound itself. */
    NO,
    /** A file of the phone that the player cannot read. */
    UNREADABLE,
}

/** What plays a [Clip]. Main thread. */
interface ClipVoice {
    /** Makes [clip] ready without a sound, so that it starts at once later. */
    fun prepare(clip: Clip)

    /** Waits until [clip] can start at once. False: it cannot. */
    suspend fun ready(clip: Clip): Boolean = true

    /**
     * [tapped]: the person asked for it now. [onSound]: the voice starts. Cancelled: it is silent at once.
     */
    suspend fun play(clip: Clip, speed: Float, tapped: Boolean, onSound: () -> Unit): Heard

    /** The silence between two rounds of « En boucle ». False: the sound was taken meanwhile, as in [Heard.LEFT]. */
    suspend fun quiet(ms: Long): Boolean { delay(ms); return true }

    fun release()
}

/** The Arabic voice of the phone: a machine that reads, and the screen says so. Never used without a tap. */
interface SpeakVoice {
    /** Is there an Arabic voice that works without internet or not? Asked once. */
    suspend fun exists(): Boolean
    suspend fun speak(text: String, speed: Float, onSound: () -> Unit): Boolean
    fun release()
}
