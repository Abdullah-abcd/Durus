package com.durus.app.ui2.cards

import com.durus.app.player2.LocalFile
import com.durus.core.cards.Card
import com.durus.core.cards.CardFace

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
 * Today there are two: the lesson the person downloaded, and the lesson played again through the player of the app. Nothing is
 * recorded, cut out or kept (decision D-029 is still open). Another place, such as a sound whose licence is known, is one more
 * class in the list of [CardKit]; no screen changes.
 */
fun interface ClipSource {
    suspend fun find(card: Card, online: Boolean): Clip?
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

/** What plays a [Clip]. Main thread. */
interface ClipVoice {
    /** Makes [clip] ready without a sound, so that it starts at once later. */
    fun prepare(clip: Clip)

    /**
     * Returns true when the clip was heard to its end (or left by a call), false when it could not be played.
     * [tapped]: the person asked for it now. [onSound]: the voice starts. Cancelled: it is silent at once.
     */
    suspend fun play(clip: Clip, speed: Float, tapped: Boolean, onSound: () -> Unit): Boolean

    fun release()
}

/** The Arabic voice of the phone: a machine that reads, and the screen says so. Never used without a tap. */
interface SpeakVoice {
    /** Is there an Arabic voice that works without internet or not? Asked once. */
    suspend fun exists(): Boolean
    suspend fun speak(text: String, speed: Float, onSound: () -> Unit): Boolean
    fun release()
}
