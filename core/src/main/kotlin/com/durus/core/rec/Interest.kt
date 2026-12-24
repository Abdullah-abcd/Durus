package com.durus.core.rec

import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow

/** The private profile (EXPERIENCE §7.1), worked out again from the journal each time. */
object Interest {
    const val DAILY_DECAY = 0.97
    const val START_DURATION_SEC = 15 * 60
    private const val SESSIONS = 10
    private const val SHORTEST_SESSION_SEC = 60
    private const val LIKED_FROM_MINUTES = 5.0
    private const val LIKED_AT_MOST = 3

    /** Minutes watched per subject, each worth 3 % less every day. Two subjects: both get the minutes. */
    fun bySubject(journal: List<JournalEntry>, today: LocalDate, subjectsOf: (String) -> List<String>): Map<String, Double> {
        val out = HashMap<String, Double>()
        for (e in journal) {
            if (e.type != JournalType.LISTEN || e.seconds <= 0) continue
            // A day "after today" (the phone's date was wrong) counts as today, never more.
            val age = ChronoUnit.DAYS.between(e.day, today).coerceAtLeast(0)
            val worth = e.seconds / 60.0 * DAILY_DECAY.pow(age.toDouble())
            subjectsOf(e.ref).distinct().forEach { out.merge(it, worth, Double::plus) }
        }
        return out
    }

    /** What the person chose after the first video, plus the 3 strongest subjects worth at least 5 minutes today. */
    fun liked(interest: Map<String, Double>, chosen: Set<String> = emptySet()): Set<String> =
        chosen + interest.entries.filter { it.value >= LIKED_FROM_MINUTES }
            .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .take(LIKED_AT_MOST).map { it.key }

    /** Median of the last 10 sessions; 15 minutes at first. Openings of less than a minute are not sessions. */
    fun usualDurationSec(sessionsNewestFirst: List<Int>): Int {
        val last = sessionsNewestFirst.filter { it >= SHORTEST_SESSION_SEC }.take(SESSIONS).sorted()
        if (last.isEmpty()) return START_DURATION_SEC
        val mid = last.size / 2
        return if (last.size % 2 == 1) last[mid] else ((last[mid - 1].toLong() + last[mid]) / 2).toInt()
    }
}
