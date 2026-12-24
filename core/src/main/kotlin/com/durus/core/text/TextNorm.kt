package com.durus.core.text

import java.text.Normalizer

/** Makes Arabic and Latin text comparable. Every function is pure; the results are for comparing, never for display. */
object TextNorm {
    private val nonWord = Regex("[^\\p{L}\\p{N}]+")
    private val spaces = Regex("\\s+")
    private const val ELIDING = "ldjnscmt"

    /** Lower case, one form for each letter and digit, no vowels nor accents. Punctuation stays ("(درس ٢٣)" → "(درس 23)"). */
    fun fold(text: String): String {
        // The honorifics written as one sign (U+FDFA, U+FDFB) would otherwise unfold into several words.
        val decomposed = Normalizer.normalize(text.replace('\uFDFA', ' ').replace('\uFDFB', ' ').lowercase(), Normalizer.Form.NFKD)
        val sb = StringBuilder(decomposed.length)
        for (i in decomposed.indices) {
            val c = decomposed[i]
            when (Character.getType(c).toByte()) {
                Character.NON_SPACING_MARK, Character.ENCLOSING_MARK, Character.FORMAT -> continue // vowels, accents, invisible direction marks
                Character.DECIMAL_DIGIT_NUMBER -> { sb.append(Character.digit(c, 10)); continue }
                else -> Unit
            }
            when (c) {
                'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى', 'ی' -> sb.append('ي')
                'ک' -> sb.append('ك')
                'ـ', 'ʿ', 'ʾ', 'ʻ', 'ʼ' -> Unit // tatweel and transliteration signs are inside words
                'œ' -> sb.append("oe")
                'æ' -> sb.append("ae")
                '\'', '’', '‘', '`' -> if (splitsWord(decomposed, i)) sb.append(' ')
                else -> sb.append(c)
            }
        }
        return spaces.replace(sb, " ").trim()
    }

    /** "l'islam" is two words, "Qur'an" is one. */
    private fun splitsWord(s: String, i: Int): Boolean {
        if (i == 0 || i == s.lastIndex || !s[i - 1].isLetter() || !s[i + 1].isLetter()) return true
        var start = i
        while (start > 0 && s[start - 1].isLetter()) start--
        val before = s.substring(start, i)
        return before.length == 1 && before[0] in ELIDING || before.endsWith("qu")
    }

    /** [fold] with only letters, digits and single spaces. */
    fun normalize(text: String): String = nonWord.replace(fold(text), " ").trim()

    fun tokens(text: String): List<String> = normalize(text).split(' ').filter { it.isNotEmpty() }

    private val allah = Regex("[وبفتك]?الله(م)?")
    private val keepWhole = setOf("التي", "الذي", "الذين", "الان", "والد", "والده", "والدي", "والدين", "والدها")
    private val articles = listOf("وال", "بال", "فال", "كال", "ال", "لل")

    /** Arabic article removed, so that "الزواج", "للزواج" and "زواج" match. */
    fun stem(token: String): String {
        if (token in keepWhole || allah.matches(token)) return token
        val article = articles.firstOrNull { token.startsWith(it) && token.length - it.length >= 2 } ?: return token
        return token.substring(article.length)
    }

    private val latinArticles = setOf("al", "as", "ash", "an", "ar", "at", "ad", "az", "adh", "ath", "el")
    private val doubled = Regex("(.)\\1")

    /** One spelling for the many transliterations: "Tadmuriyyah" and "at-Tadmouriya" give the same key. */
    private fun latinKey(token: String): String = doubled.replace(
        token.replace("ee", "i").replace("oo", "u").replace("ou", "u").replace("dh", "d").replace("th", "t"), "$1",
    ).let { if (it.length > 3 && it.endsWith("ah")) it.dropLast(1) else it }

    /** The words of a text reduced to what identifies them, in order: the form in which names of books are compared. */
    fun keys(text: String): List<String> = tokens(text).mapNotNull {
        when {
            it[0] in 'a'..'z' -> if (it in latinArticles) null else latinKey(it)
            else -> stem(it)
        }
    }

    /** True if a and b differ by at most one letter (typing mistake). */
    fun closeEnough(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.length < 4 || b.length < 4 || kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            if (++edits > 1) return false
            if (a.length >= b.length) i++
            if (a.length <= b.length) j++
        }
        return edits + (a.length - i) + (b.length - j) <= 1
    }
}
