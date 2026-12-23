package com.durus.app.data.search

/** Search inside a list already on the phone: every word typed must be in one of the texts of the line. */
object ListFilter {
    fun matches(query: String, texts: List<String>): Boolean {
        val wanted = TextNorm.tokens(query)
        if (wanted.isEmpty()) return true
        val words = texts.flatMap(TextNorm::tokens)
        return wanted.all { q ->
            val stem = TextNorm.stem(q)
            words.any { w -> w.startsWith(q) || TextNorm.stem(w).startsWith(stem) || (q.length >= 4 && (q in w || TextNorm.closeEnough(w, q))) }
        }
    }
}
