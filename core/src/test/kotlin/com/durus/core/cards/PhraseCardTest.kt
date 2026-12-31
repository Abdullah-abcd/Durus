package com.durus.core.cards

import com.durus.core.words.Sentence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhraseCardTest {
    private val sentence = Sentence("هَذَا كِتَابٌ جَدِيدٌ", 1000, 3000, 700, 3300)

    @Test fun `a kept sentence is a card with its translation as the answer`() {
        val card = Card.ofSentence(sentence, "v", 5, "C’est un livre neuf", french = true)!!
        assertTrue(card.isPhrase && card.hasSense)
        assertEquals("C’est un livre neuf", card.senseFr)
        assertNull(card.senseEn)
        assertEquals(700L to 3300L, card.startMs to card.endMs)
        assertEquals("the same sentence with or without vowels is one card", card.guid, Card.ofSentence(sentence.copy(text = "هذا كتاب جديد."), "w", 9, "x", false)!!.guid)
    }

    @Test fun `nothing to answer, no card`() {
        assertNull(Card.ofSentence(sentence, "v", 5, " ", true))
        assertNull(Card.ofSentence(sentence.copy(text = "..."), "v", 5, "x", true))
    }

    @Test fun `a word is not a sentence`() {
        val word = Card(guid = "g", lemma = "كتاب", surface = "كتاب", sentenceAr = "", videoId = "v", startMs = 0, endMs = 0, dueAt = 0, createdAt = 0)
        assertFalse(word.isPhrase)
    }
}
