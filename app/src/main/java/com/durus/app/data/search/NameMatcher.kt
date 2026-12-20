package com.durus.app.data.search

/**
 * Matches scholar names however they are written: Uthaymin, Outhaymine, Othaimeen, العثيمين...
 * No accents, apostrophes, "al-", "ibn", "cheikh" needed; one or two letters wrong is fine.
 */
object NameMatcher {
    private val skipWords = setOf("al", "el", "ibn", "bin", "ben", "abu", "abou", "abi", "cheikh", "chaykh", "shaykh",
        "sheikh", "shaikh", "shiekh", "imam", "dr", "ال", "بن", "ابن", "ابو", "الشيخ", "شيخ", "العلامه", "الامام")

    /** Sound-alike key for Latin text; normalized text for Arabic. */
    fun words(text: String): List<String> =
        TextNorm.tokens(text).flatMap { it.split('-') }.filter { it.isNotEmpty() && it !in skipWords }
            .map { if (it.first().code < 0x0600) phonetic(it) else TextNorm.stem(it) }
            .filter { it.length >= 2 }

    private fun phonetic(word: String): String {
        var w = word
        listOf("ou" to "u", "oo" to "u", "ee" to "i", "ei" to "i", "ie" to "i", "ai" to "i", "ay" to "i",
            "aa" to "a", "sch" to "s", "sh" to "s", "ch" to "s", "kh" to "k", "dh" to "d", "th" to "t",
            "gh" to "g", "q" to "k", "y" to "i", "w" to "u", "e" to "i", "o" to "u", "j" to "g", "z" to "s")
            .forEach { (a, b) -> w = w.replace(a, b) }
        val sb = StringBuilder()
        for (c in w) if (sb.isEmpty() || sb.last() != c) sb.append(c) // no double letters
        return sb.toString().trimEnd('i').ifEmpty { sb.toString() }
    }

    /** Every word of the query must look like a word of one of the names. */
    fun matches(query: String, names: List<String>): Boolean {
        val q = words(query)
        if (q.isEmpty()) return true
        val nameWords = names.flatMap(::words).toSet()
        return q.all { w -> nameWords.any { n -> n.startsWith(w) || close(n, w) } }
    }

    private fun close(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 2 || minOf(a.length, b.length) < 4) return false
        val maxEdits = if (minOf(a.length, b.length) >= 7) 2 else 1
        // Levenshtein distance with early stop
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            var rowMin = cur[0]
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                rowMin = minOf(rowMin, cur[j])
            }
            if (rowMin > maxEdits) return false
            prev = cur
        }
        return prev[b.length] <= maxEdits
    }
}
