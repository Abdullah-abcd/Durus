package com.durus.core.words

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordsTest {
    private val finder = WordFinder(MiniLexicon.lexicon)

    private fun words(text: String) = SubtitleWords.words(text).map { it.text }
    private fun keys(word: String) = finder.find(word).lemmas.map { it.key }

    @Test
    fun `cuts a subtitle without losing a sign`() {
        val texts = listOf(
            "", " ", "قال: «الْعِلْمُ» نور!", "[موسيقى] قال الشيخ (12) Durus قال\nنعم", "قال ﷺ لهم، ثم", "العـــلم\u200F.", "[ قال", "\u200Fقال",
        )
        for (t in texts) {
            val pieces = SubtitleWords.split(t)
            assertEquals(t, pieces.joinToString("") { it.text })
            pieces.forEach { assertEquals(it.text, t.substring(it.start, it.end)) }
        }
        assertEquals(listOf("قال", "الْعِلْمُ", "نور"), words(texts[2]))
        assertEquals("sound notes, digits and Latin words cannot be touched", listOf("قال", "الشيخ", "قال", "نعم"), words(texts[3]))
        assertEquals(listOf("قال", "لهم", "ثم"), words(texts[4]))
        assertEquals(listOf("العـــلم"), words(texts[5]))
        assertEquals("a real passage in brackets stays", listOf("سورة", "البقرة"), words("[سورة البقرة]"))
    }

    @Test
    fun `bare form`() {
        assertEquals("العلم", ArabicForm.of("ٱلْعِـلْمُ"))
        assertEquals("هذا", ArabicForm.of("هٰذا"))
        assertEquals("ايمان", ArabicForm.of("إيمان"))
        assertEquals("مسوول", ArabicForm.of("مسؤول"))
        assertEquals("another keyboard", "كبير", ArabicForm.of("کبیر"))
        assertEquals("صلاه", ArabicForm.of("ﺻﻼة"))
    }

    @Test
    fun `finds the dictionary word behind the written word`() {
        assertEquals(Link.EXACT, finder.find("كِتَابٌ").link)
        assertEquals(listOf("قال"), keys("يقول"))
        for (w in listOf("العلم", "والعلم", "بالعلم", "للعلم", "وللعلم", "كالعلم")) {
            assertEquals(w, listOf("عِلْم"), keys(w))
            assertEquals(w, Link.ARTICLE, finder.find(w).link)
            assertEquals(w, SenseState.OK, finder.find(w).senseState)
        }
        for (w in listOf("كتابه", "وكتابهم", "بكتابنا", "لكتابي")) assertEquals(w, listOf("كِتاب"), keys(w))
        assertEquals(listOf("صَلاة"), keys("صلاتها"))
        assertEquals(listOf("صَلاة"), keys("وصلاتهم"))
        assertEquals(listOf("مُسْلِم"), keys("المسلمين"))
        assertEquals(listOf("مُسْلِم"), keys("مسلمات"))
        assertEquals(listOf("قال"), keys("سيقول"))
        assertEquals("no verb behind the article (Friday is not « to gather »)", emptyList<String>(), keys("الجمعة"))
        assertEquals("only a verb after س (the name Sami)", emptyList<String>(), keys("سامي"))
        for (w in listOf("لله", "بالله", "والله", "ﷲ")) assertEquals(w, listOf("الله"), keys(w))
    }

    @Test
    fun `several senses, doubt and no sense are said`() {
        val gold = finder.find("ذهب")
        assertEquals("the most frequent first", listOf("ذَهَبَ", "ذَهَب"), gold.lemmas.map { it.key })
        assertEquals(SenseState.POSSIBLE, gold.senseState)
        assertEquals("a word is not cut when it exists whole", listOf("فَهِمَ"), keys("فهم"))
        assertEquals("letters taken off are a guess", SenseState.POSSIBLE, finder.find("كتابه").senseState)
        assertEquals("and the religion, or parents", SenseState.POSSIBLE, finder.find("والدين").senseState)
        assertEquals("the list itself is not sure", SenseState.POSSIBLE, finder.find("سر").senseState)
        assertEquals("word known, sense missing", SenseState.MISSING, finder.find("طلب").senseState)

        val unknown = finder.find("الزَّقْزوق")
        assertEquals(Link.NONE, unknown.link)
        assertEquals(SenseState.MISSING, unknown.senseState)
        assertEquals("الزقزوق", unknown.key)
        assertTrue(finder.find("و").lemmas.isEmpty())
        assertTrue(finder.find("").lemmas.isEmpty())
    }

    @Test
    fun `one new word per sentence`() {
        val rule = OneNewWord(finder)
        val met = setOf("قال", "شَيْخ")
        assertEquals("عِلْم", rule.of("قال الشيخ: العلم، والعلم!") { it in met }?.key)
        assertNull("two new words", rule.of("قال الشيخ في العلم") { it in met })
        assertNull("nothing new", rule.of("قال الشيخ") { it in met })
        assertNull("an unknown word counts as new", rule.of("قال زقزوق العلم") { it in met })
    }
}
