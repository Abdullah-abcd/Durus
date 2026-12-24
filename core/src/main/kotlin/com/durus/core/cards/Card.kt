package com.durus.core.cards

import com.durus.core.words.ArabicForm
import com.durus.core.words.Sentence
import com.durus.core.words.SenseState
import com.durus.core.words.SubtitleWords
import com.durus.core.words.WordLookup
import java.util.UUID

enum class CardState { NEW, REVIEW, KNOWN, SUSPENDED }

/** One kept word. Same content as the `card` table of docs/refonte/ARCHITECTURE.md §4.2. */
data class Card(
    val guid: String,
    val lemma: String,
    /** The word as it was written in the subtitle. */
    val surface: String,
    val senseEn: String? = null,
    val senseFr: String? = null,
    val senseState: SenseState = SenseState.MISSING,
    val sentenceAr: String,
    val sentenceTr: String? = null,
    val videoId: String,
    val startMs: Long,
    val endMs: Long,
    val imagePath: String? = null,
    val audioPath: String? = null,
    val state: CardState = CardState.NEW,
    val memory: Memory? = null,
    val dueAt: Long,
    val lastReviewAt: Long? = null,
    val reps: Int = 0,
    val lapses: Int = 0,
    val createdAt: Long,
    /** « La phrase est fausse »: the sentence is put aside, the word stays. The sentence itself is kept, for « Annuler ». */
    val fault: SentenceFault? = null,
) {
    /** A card without any sense is never shown: nothing could be answered. */
    val hasSense: Boolean get() = senseState != SenseState.MISSING && (!senseEn.isNullOrBlank() || !senseFr.isNullOrBlank())

    val face: CardFace get() = if (fault != null || sentenceAr.isBlank()) CardFace.WORD_ONLY else CardFace.SENTENCE

    /** The whole sentence was kept, not one of its words: nothing is underlined, and the answer is the translation. */
    val isPhrase: Boolean get() = lemma.startsWith(PHRASE)

    fun setAside(fault: SentenceFault): Card = copy(fault = fault)
    fun restoreSentence(): Card = copy(fault = null)

    /** "Je le connais": the word leaves the evening sessions. */
    fun known(): Card = copy(state = CardState.KNOWN)

    companion object {
        /** No word of a subtitle can start like this: [com.durus.core.words.ArabicForm] keeps only letters. */
        private const val PHRASE = "phrase:"

        fun phraseKey(sentence: String): String = PHRASE + SubtitleWords.words(sentence).joinToString(" ") { ArabicForm.of(it.text) }

        /** « Garder la phrase ». [translation] is in French when [french], else in English. Without it, no card: nothing to answer. */
        fun ofSentence(sentence: Sentence, videoId: String, now: Long, translation: String, french: Boolean): Card? {
            val key = phraseKey(sentence.text)
            if (translation.isBlank() || key == PHRASE) return null
            return Card(
                guid = guidOf(key),
                lemma = key,
                surface = sentence.text,
                senseEn = translation.takeIf { !french },
                senseFr = translation.takeIf { french },
                // Never OK: nobody has checked this translation.
                senseState = SenseState.POSSIBLE,
                sentenceAr = sentence.text,
                sentenceTr = translation,
                videoId = videoId,
                startMs = sentence.soundStartMs,
                endMs = sentence.soundEndMs,
                dueAt = now,
                createdAt = now,
            )
        }

        /** Same word, same identifier, on every phone and after every import. */
        fun guidOf(lemma: String): String = UUID.nameUUIDFromBytes("durus:$lemma".toByteArray()).toString()

        /**
         * The card made when a word is touched and kept. It exists at once: image and sound come later.
         * With several possible words, the most frequent one names the card,
         * its state is POSSIBLE and all the senses are kept.
         */
        fun of(word: WordLookup, sentence: Sentence, videoId: String, now: Long, sentenceTr: String? = null) = Card(
            guid = guidOf(word.key),
            lemma = word.key,
            surface = word.surface,
            senseEn = word.sensesEn.joinToString(" / ").ifEmpty { null },
            senseFr = word.sensesFr.joinToString(" / ").ifEmpty { null },
            senseState = word.senseState,
            sentenceAr = sentence.text,
            sentenceTr = sentenceTr,
            videoId = videoId,
            startMs = sentence.soundStartMs,
            endMs = sentence.soundEndMs,
            dueAt = now,
            createdAt = now,
        )
    }
}

/** One line per press, kept for ever: another algorithm can start again from it. */
data class ReviewLog(
    val guid: String,
    val at: Long,
    val rating: Rating,
    val elapsedDays: Int,
    val scheduledDays: Int,
    /** Null for the first review of a word. */
    val before: Memory?,
    /** Null: the two buttons of the card. */
    val origin: ReviewOrigin? = null,
)

/** « Sans regarder »: how the answer was given. A new way (the voice) is one more line here. */
enum class ReviewOrigin {
    /** A touch in the middle: « Je sais ». */
    TAP,
    /** Nobody touched in time: « À revoir ». */
    SILENCE,
}
