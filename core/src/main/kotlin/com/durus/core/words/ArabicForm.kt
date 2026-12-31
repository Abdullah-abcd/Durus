package com.durus.core.words

import java.text.Normalizer

/** The bare form of an Arabic word, used as a key: no vowels, unified letters (same letter rules as `TextNorm`). */
object ArabicForm {
    fun of(word: String): String {
        val decomposed = Normalizer.normalize(word, Normalizer.Form.NFKD)
        val sb = StringBuilder(decomposed.length)
        for (c in decomposed) {
            when (c) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى', 'ی', 'ئ' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ک' -> sb.append('ك')
                TATWEEL -> Unit
                else -> if (c.isLetter()) sb.append(c) // vowels, invisible marks and punctuation go
            }
        }
        return sb.toString()
    }

    internal const val TATWEEL = '\u0640'

    /** Whole phrases written as one sign (ﷺ, ﷲ is a word, ﷽): only the phrases are left out. */
    private fun isPhraseSign(c: Char) = c in '\uFDF0'..'\uFDFD' && c != '\uFDF2'

    internal fun isArabicLetter(c: Char): Boolean = c != TATWEEL && c.isLetter() && !isPhraseSign(c) &&
        (c in '\u0600'..'\u06FF' || c in '\u0750'..'\u077F' || c in '\uFB50'..'\uFDFF' || c in '\uFE70'..'\uFEFC')

    /** Can be inside a word without being a letter: vowels, tatweel, joiners and direction marks. */
    internal fun isInsideWord(c: Char): Boolean =
        c == TATWEEL || c.category == CharCategory.NON_SPACING_MARK || c.category == CharCategory.FORMAT
}
