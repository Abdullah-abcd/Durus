package com.durus.core.progress

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The local day of a moment. Never "+ 24 h": a day lasts 23 or 25 hours when the clocks change. */
fun dayOf(ms: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

enum class JournalType(val code: String) {
    LISTEN("listen"),
    LESSON_DONE("lesson_done"),
    CARD_REVIEW("card_review"),
    WORD_KNOWN("word_known"),
    CHAPTER_DONE("chapter_done"),
    BOOK_DONE("book_done");

    companion object {
        fun of(code: String): JournalType? = entries.firstOrNull { it.code == code }
    }
}

/**
 * One line of the append-only journal. [day] is the local day when it was written and is never worked out again:
 * travelling does not move the past. [ref]: video, card, word or book.
 */
data class JournalEntry(val day: LocalDate, val type: JournalType, val ref: String, val seconds: Int = 0, val at: Long = 0)

/** A correction can never take time away. */
internal val JournalEntry.listened: Long get() = if (type == JournalType.LISTEN) seconds.coerceAtLeast(0).toLong() else 0L
