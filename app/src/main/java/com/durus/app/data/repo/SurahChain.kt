package com.durus.app.data.repo

import com.durus.app.data.islamic.Surahs
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.core.util.Outcome
import com.durus.core.util.outcome

/**
 * A recitation that goes on: the list of one surah, whose name says which surah and by whom. When it ends, the player asks
 * here what follows, in the order of the book, by the same reciter.
 */
object SurahChain {
    const val PREFIX = "quran:"
    /** Where the phone keeps the reciter chosen last, and the recitation heard last. */
    const val RECITER = "ui2_quran_reciter"
    const val LAST = "ui2_quran_last"
    /** Surahs in a row that are not found before giving up: each one is a question to YouTube. */
    private const val MISSES = 8

    fun list(reciter: String, n: Int, item: QueueItem) = QueueContext("$PREFIX$n:$reciter", item.title, listOf(item))

    /** The number of the surah and the key of the reciter; null: another list. */
    fun read(key: String): Pair<Int, String>? {
        if (!key.startsWith(PREFIX)) return null
        val rest = key.removePrefix(PREFIX)
        val n = rest.substringBefore(':').toIntOrNull()?.takeIf { it in 1..Surahs.names.size } ?: return null
        return rest.substringAfter(':', "").takeIf { it.isNotEmpty() }?.let { n to it }
    }

    /**
     * The first surah after [n] that can be played; null after the last one. [saved]: the one of the phone. [search]: asks
     * YouTube, null without Internet (then only the phone). A surah that is not found is passed over; a search that fails
     * stops the chain rather than jumping far ahead. [known]: those this reciter has, when we know it; the others are
     * passed over without asking.
     */
    suspend fun next(n: Int, saved: (Int) -> QueueItem?, search: (suspend (Int) -> QueueItem?)?, known: Set<Int>? = null): Pair<Int, QueueItem>? {
        var misses = 0
        for (m in n + 1..Surahs.names.size) {
            saved(m)?.let { return m to it }
            if (search == null || known != null && m !in known) continue
            when (val found = outcome("surah_next") { search(m) }) {
                is Outcome.Ok -> found.value?.let { return m to it } ?: if (++misses >= MISSES) return null else Unit
                is Outcome.Fail -> return null
            }
        }
        return null
    }
}
