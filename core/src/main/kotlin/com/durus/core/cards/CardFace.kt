package com.durus.core.cards

/** What the front of a card is about. */
enum class CardFace { SENTENCE, WORD_ONLY }

/** The 3 choices of « La phrase est fausse ». */
enum class SentenceFault { ARABIC_NOT_AS_SAID, WRONG_TRANSLATION, SOUND_CUT }

/** Where the sentence can be heard from (EXPERIENCE-2 §1.3). */
enum class SoundSource {
    /** In the phone: at once, also without Internet. */
    FILE,

    /** From the video, with Internet. */
    PLAYER,

    /** Nothing to hear. On a [CardFace.WORD_ONLY] card, show no line at all: it is not a lack of Internet. */
    NONE,
}

/** [fileExists] looks at the disk: a path alone proves nothing. */
fun soundOf(card: Card, online: Boolean, fileExists: (String) -> Boolean): SoundSource = when {
    card.face == CardFace.WORD_ONLY -> SoundSource.NONE
    card.audioPath?.let { it.isNotBlank() && fileExists(it) } == true -> SoundSource.FILE
    online && card.videoId.isNotBlank() && card.endMs > card.startMs -> SoundSource.PLAYER
    else -> SoundSource.NONE
}

/** « Ce que montre la carte », for every card. Sound and written sentence are never both off. */
data class CardShow(val image: Boolean = true, val sound: Boolean = true, val sentence: Boolean = true, val autoPlay: Boolean = true) {
    /** The other one comes back on: then say « Il faut le son ou la phrase. » */
    fun withSound(on: Boolean): CardShow = copy(sound = on, sentence = sentence || !on)
    fun withSentence(on: Boolean): CardShow = copy(sentence = on, sound = sound || !on)
}
