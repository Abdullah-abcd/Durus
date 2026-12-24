package com.durus.core.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormTest {
    @Test fun arabicLettersVowelsAndDigitsHaveOneForm() {
        assertEquals("الايمان بالاخره", TextNorm.normalize("الْإِيمَانُ بِالآخِرَةِ"))
        assertEquals("موسي مسايل", TextNorm.normalize("موسى مسائل"))
        assertEquals("درس 23 12", TextNorm.normalize("(درس ٢٣) ۱۲"))
        assertEquals("كتاب علي", TextNorm.normalize("کتاب علی"))
    }

    @Test fun decorationInsideAWordDoesNotCutIt() {
        assertEquals("روايع الدروس", TextNorm.normalize("روائـــع الـــدروس"))
        assertEquals("المعيقلي", TextNorm.normalize("⁧‫المعيقلي‬⁩"))
        assertEquals("النبي محمد", TextNorm.normalize("النبي ﷺ محمد"))
        assertEquals("ماهر المعيقلي", TextNorm.normalize("#ماهر_المعيقلي"))
    }

    @Test fun latinAccentsAndApostrophes() {
        assertEquals("priere a l heure", TextNorm.normalize("Prière à l’heure"))
        assertEquals("quran", TextNorm.normalize("Qur'an"))
        assertEquals("quran", TextNorm.normalize("Qurʾān"))
        assertEquals("qu allah", TextNorm.normalize("qu'Allah"))
        assertEquals("coeur", TextNorm.normalize("cœur"))
    }

    /** The letter rules of `ArabicForm` (core/words): a word touched in the subtitles is found by the search. */
    @Test fun sameLettersAsArabicForm() {
        mapOf('أ' to "ا", 'إ' to "ا", 'آ' to "ا", 'ٱ' to "ا", 'ة' to "ه", 'ى' to "ي", 'ی' to "ي", 'ئ' to "ي", 'ؤ' to "و", 'ک' to "ك", 'ـ' to "", 'ء' to "ء", 'ّ' to "", 'ٰ' to "", 'ﻻ' to "لا")
            .forEach { (letter, expected) -> assertEquals("$letter", "ب${expected}ت", TextNorm.normalize("ب${letter}ت")) }
        assertEquals("الله", TextNorm.normalize("ﷲ"))
        assertEquals("الله", TextNorm.normalize("الله ﷻ"))
    }

    @Test fun punctuationStaysInFold() = assertEquals("شرح {{132}} | (4)", TextNorm.fold("شرح {{١٣٢}} |  (٤)"))

    @Test fun theArticleIsRemovedButNotFromTheNameOfAllah() {
        assertEquals(listOf("زواج", "زواج", "زواج", "حج", "حج"), listOf("الزواج", "للزواج", "والزواج", "الحج", "والحج").map(TextNorm::stem))
        assertEquals(listOf("الله", "والله", "بالله", "الذي", "والدين"), listOf("الله", "والله", "بالله", "الذي", "والدين").map(TextNorm::stem))
    }

    @Test fun transliterationsMeet() {
        assertEquals(TextNorm.keys("At-Tadmuriyyah"), TextNorm.keys("al-Tadmouriya"))
        assertEquals(TextNorm.keys("Riyadh as-Saliheen"), TextNorm.keys("Riyad al-Salihin"))
    }

    @Test fun oneTypingMistake() {
        assertTrue(TextNorm.closeEnough("النووية", "النوويه"))
        assertTrue(TextNorm.closeEnough("bukhari", "bukari"))
        assertFalse(TextNorm.closeEnough("bukhari", "bukar"))
        assertFalse(TextNorm.closeEnough("حكم", "حكمة"))
    }

    @Test fun oddTextIsHarmless() {
        listOf("", " ", "💎", "'", "ـ", "\uD83D", "ﷺ").forEach { assertEquals("", TextNorm.normalize(it)) }
    }
}
