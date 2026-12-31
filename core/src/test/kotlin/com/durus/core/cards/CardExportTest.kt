package com.durus.core.cards

import com.durus.core.words.Cue
import com.durus.core.words.MiniLexicon
import com.durus.core.words.SenseState
import com.durus.core.words.Sentences
import com.durus.core.words.WordFinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CardExportTest {
    private val finder = WordFinder(MiniLexicon.lexicon)
    private val sentence = Sentences.around(listOf(Cue(61_000, 64_000, "طلب العلم فريضة.")), 0, 5)
    private fun card(word: String, at: Long = 5) = Card.of(finder.find(word), sentence, "abc", at)

    @Test
    fun `a card from a touched word`() {
        val card = card("العِلْم")
        assertEquals("عِلْم", card.lemma)
        assertEquals("العِلْم", card.surface)
        assertEquals("knowledge", card.senseEn)
        assertEquals(SenseState.OK, card.senseState)
        assertEquals(60_700L to 64_300L, card.startMs to card.endMs)
        assertEquals(CardState.NEW, card.state)
    }

    @Test
    fun `the identifier is stable, whatever the form, the day or the lesson`() {
        assertEquals(card("العِلْم").guid, card("والعلم", 99).guid)
        assertNotEquals(card("العلم").guid, card("كتاب").guid)
        assertEquals("ae81c6e7-3f45-37e1-9cef-a8aa7650ecd5", card("العلم").guid) // must never change: see Card.guidOf
    }

    @Test
    fun `notes for AnkiDroid`() {
        val note = AnkiExport.notes(listOf(card("العلم"), card("والعلم")), "possible sense", "no sense").single()
        assertEquals(AnkiExport.FIELDS.size, note.fields.size)
        assertEquals("the first field is the key of AnkiDroid", card("العلم").guid, note.id)
        assertEquals("https://youtu.be/abc?t=60", note.fields[6])
        assertEquals("Image" to "Audio", AnkiExport.FIELDS[AnkiExport.IMAGE_FIELD] to AnkiExport.FIELDS[AnkiExport.AUDIO_FIELD])

        fun sense(word: String) = AnkiExport.notes(listOf(card(word)), "possible sense", "no sense").single().fields[3]
        assertEquals("knowledge", sense("العلم"))
        assertEquals("to go / gold (possible sense)", sense("ذهب"))
        assertEquals("no sense", sense("زقزوق"))
        val html = AnkiExport.notes(listOf(card("كتاب").copy(sentenceTr = "<b>a & b")), "", "").single()
        assertEquals("&lt;b&gt;a &amp; b", html.fields[5])
    }
}
