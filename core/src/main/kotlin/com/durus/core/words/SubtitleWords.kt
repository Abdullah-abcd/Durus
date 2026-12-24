package com.durus.core.words

/** A piece of a subtitle, `text.substring(start, end)`. Only words can be touched. */
data class Piece(val text: String, val start: Int, val end: Int, val isWord: Boolean)

object SubtitleWords {
    /** Cuts [text] into pieces. Put end to end, the pieces give back the exact text. */
    fun split(text: String): List<Piece> {
        val pieces = mutableListOf<Piece>()
        var gap = 0
        var i = 0
        fun flush(until: Int) {
            if (until > gap) pieces += Piece(text.substring(gap, until), gap, until, false)
        }
        while (i < text.length) {
            // [موسيقى], [تصفيق]: one-word notes of the automatic subtitles, not words of the lesson.
            if (text[i] == '[') {
                val close = text.indexOf(']', i)
                if (close > 0 && text.substring(i + 1, close).trim().none { it.isWhitespace() }) {
                    i = close + 1
                    continue
                }
            }
            if (!ArabicForm.isArabicLetter(text[i])) { i++; continue }
            val start = i
            var end = i + 1
            while (i < text.length && (ArabicForm.isArabicLetter(text[i]) || ArabicForm.isInsideWord(text[i]))) {
                if (text[i].category != CharCategory.FORMAT) end = i + 1
                i++
            }
            flush(start)
            pieces += Piece(text.substring(start, end), start, end, true)
            gap = end
        }
        flush(text.length)
        return pieces
    }

    fun words(text: String): List<Piece> = split(text).filter { it.isWord }
}
