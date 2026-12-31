package com.durus.core.words

import kotlin.math.max
import kotlin.math.min

/** One timed line of subtitles. */
data class Cue(val startMs: Long, val endMs: Long, val text: String)

/** The sentence around a word, and the piece of sound to cut out of the lesson. */
data class Sentence(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val soundStartMs: Long,
    val soundEndMs: Long,
)

object Sentences {
    const val MAX_MS = 12_000L
    const val MARGIN_MS = 300L
    const val MAX_SOUND_MS = 15_000L

    /** A silence this long ends a sentence: automatic subtitles have no punctuation. */
    const val PAUSE_MS = 1_500L

    /**
     * The touched line and its neighbours, up to a strong punctuation mark or a pause, 12 s at most.
     * [cues] are in order; [offset] is the place of the word in the text of line [index].
     * [videoMs] = length of the video if known.
     */
    fun around(cues: List<Cue>, index: Int, offset: Int, videoMs: Long? = null): Sentence {
        val touched = cues[index]
        val at = offset.coerceIn(0, max(0, touched.text.length - 1))
        val from = lastStop(touched.text, at)
        val to = nextStop(touched.text, at)
        var first = index
        var last = index
        var firstFrom = from ?: 0
        var lastTo = to ?: touched.text.length
        var openBefore = from == null
        var openAfter = to == null
        fun fits(a: Int, b: Int) = endOf(cues, b) - cues[a].startMs <= MAX_MS

        // One line after, one line before, and so on: the word stays near the middle.
        while (openBefore || openAfter) {
            if (openAfter) {
                val next = last + 1
                if (next > cues.lastIndex || cues[next].startMs - endOf(cues, last) >= PAUSE_MS || !fits(first, next)) {
                    openAfter = false
                } else {
                    last = next
                    val stop = nextStop(cues[next].text, 0)
                    lastTo = stop ?: cues[next].text.length
                    openAfter = stop == null
                }
            }
            if (openBefore) {
                val previous = first - 1
                val text = cues.getOrNull(previous)?.text
                val stop = text?.let { lastStop(it, it.length) }
                if (text == null || cues[first].startMs - endOf(cues, previous) >= PAUSE_MS ||
                    (stop != null && text.substring(stop).isBlank()) || !fits(previous, last)
                ) {
                    openBefore = false
                } else {
                    first = previous
                    firstFrom = stop ?: 0
                    openBefore = stop == null
                }
            }
        }

        val text = (first..last).joinToString(" ") { i ->
            val line = cues[i].text
            line.substring(if (i == first) firstFrom else 0, if (i == last) lastTo else line.length)
        }.replace(SPACES, " ").trim()

        val start = cues[first].startMs
        val end = max(start, endOf(cues, last))
        var soundStart = max(0, start - MARGIN_MS)
        var soundEnd = end + MARGIN_MS
        if (videoMs != null) soundEnd = min(soundEnd, videoMs)
        if (soundEnd - soundStart > MAX_SOUND_MS) {
            // One very long line: keep the 15 s around the word, whose time is estimated from its place in the text.
            val wordMs = touched.startMs + (endOf(cues, index) - touched.startMs) * at / max(1, touched.text.length)
            soundStart = (wordMs - MAX_SOUND_MS / 2).coerceIn(soundStart, soundEnd - MAX_SOUND_MS)
            soundEnd = soundStart + MAX_SOUND_MS
        }
        return Sentence(text, start, end, soundStart, max(soundStart, soundEnd))
    }

    /** Automatic subtitles stay on screen while the next line is already spoken: the next line ends this one. */
    private fun endOf(cues: List<Cue>, i: Int): Long {
        val next = cues.getOrNull(i + 1)?.startMs
        val end = cues[i].endMs
        return if (next != null && next > cues[i].startMs) min(end, next) else end
    }

    private fun isStop(text: String, i: Int): Boolean = when (text[i]) {
        '!', '?', '؟', '…', '۔', '؛', ';' -> true
        // Not the point of 3.5 or of د.عبد: a full stop is followed by a space, a closing mark or nothing.
        '.' -> i == text.lastIndex || !text[i + 1].isLetterOrDigit()
        else -> false
    }

    /** Place just after the last stop before [at], or null. */
    private fun lastStop(text: String, at: Int): Int? = (min(at, text.length) - 1 downTo 0).firstOrNull { isStop(text, it) }?.plus(1)

    /** Place just after the first stop from [at], with the marks that follow it (?!, closing quote), or null. */
    private fun nextStop(text: String, at: Int): Int? {
        var i = (at until text.length).firstOrNull { isStop(text, it) } ?: return null
        while (i + 1 < text.length && (isStop(text, i + 1) || text[i + 1] in "\"»”)")) i++
        return i + 1
    }

    private val SPACES = Regex("\\s+")
}

/** « Un seul mot nouveau par phrase » : a card is proposed only when all the other words are already met. */
class OneNewWord(private val finder: WordFinder) {
    /** [isMet]: is this lemma known, ignored, or already a card? Returns the only new word, null if 0 or several. */
    fun of(sentence: String, isMet: (String) -> Boolean): WordLookup? =
        SubtitleWords.words(sentence).map { finder.find(it.text) }.distinctBy { it.key }
            .filterNot { isMet(it.key) }.singleOrNull()
}
