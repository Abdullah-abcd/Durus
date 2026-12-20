package com.durus.app.data.search

import java.text.Normalizer

/** Makes text comparable: lower case, no accents, no Arabic diacritics, unified Arabic letters. */
object TextNorm {
    private val nonWord = Regex("[^\\p{L}\\p{N}]+")

    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (c in decomposed) {
            if (Character.getType(c) == Character.NON_SPACING_MARK.toInt()) continue // accents, tashkeel
            sb.append(
                when (c) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ة' -> 'ه'
                    'ى' -> 'ي'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    'ـ' -> ' ' // tatweel
                    else -> c
                }
            )
        }
        return nonWord.replace(sb, " ").trim()
    }

    fun tokens(text: String): List<String> = normalize(text).split(' ').filter { it.isNotEmpty() }

    /** Arabic article removed so "الزواج" and "زواج" match. */
    fun stem(token: String): String =
        if (token.length > 4 && (token.startsWith("وال") || token.startsWith("بال"))) token.substring(3)
        else if (token.length > 4 && token.startsWith("ال")) token.substring(2)
        else token

    /** True if a and b differ by at most one letter (typo). */
    fun closeEnough(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.length < 4 || b.length < 4 || kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            if (++edits > 1) return false
            when {
                a.length > b.length -> i++
                a.length < b.length -> j++
                else -> { i++; j++ }
            }
        }
        return edits + (a.length - i) + (b.length - j) <= 1
    }
}
