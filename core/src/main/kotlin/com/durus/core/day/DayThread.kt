package com.durus.core.day

import com.durus.core.rank.Library
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

@Serializable
enum class StepKind { SHORT, LONG, WORDS }

/** One step of « Le fil d'aujourd'hui ». A lesson ([videoId]) or cards ([cards]). */
@Serializable
data class DayStep(
    val kind: StepKind,
    val videoId: String? = null,
    /** Duplicate group of the lesson. */
    val group: String? = null,
    /** What was promised, at least 1. */
    val minutes: Int,
    /** Where the lesson was when the day began. */
    val fromMs: Long = 0,
    /** « 20 min de la Leçon 2 »: done when the lesson reaches this moment. Null = the whole lesson. */
    val untilMs: Long? = null,
    val cards: Int = 0,
    /** Once done, done for the day: going back in the lesson takes nothing away. */
    val done: Boolean = false,
) {
    val piece: Boolean get() = untilMs != null
}

/** What the person asked for the day. Another answer makes the thread again; nothing else does. */
@Serializable
data class DayAsk(
    /** « Temps par jour »: 5, 15, 30 or 60. */
    val minutes: Int = 15,
    /** Chosen by the person (« Qu'est-ce qui t'intéresse ? »). */
    val subjects: Set<String> = emptySet(),
    /** « Petit jour · 5 min » was touched today. */
    val small: Boolean = false,
    /** « Le fil complet » was touched today: wins over the small day of a return. */
    val full: Boolean = false,
)

/** The thread of one day, as it is kept on the phone. Made once, then frozen. */
@Serializable
data class DayThread(
    /** Days since 1970. */
    val day: Long,
    val ask: DayAsk,
    /** 5 minutes today, asked or because of a return. */
    val small: Boolean,
    /** « Bon retour. » */
    val comesBack: Boolean,
    val firstDay: Boolean,
    val steps: List<DayStep>,
    /** « 20 min de ta leçon, si tu as le temps »: under the steps, counts for nothing. */
    val bonus: String? = null,
    /** Made without Internet, from what the phone held: completed once, when Internet is back. */
    val offline: Boolean = false,
    /** Lessons not finished that « Petit jour » took away: they come back with « Le fil complet », and what was watched of them counts. */
    val aside: List<DayStep> = emptyList(),
) {
    val minutes: Int get() = if (small) SMALL_MINUTES else ask.minutes
    val total: Int get() = steps.sumOf { it.minutes }
    val finished: Boolean get() = steps.isNotEmpty() && steps.all { it.done }
    val lessons: List<DayStep> get() = steps.filter { it.kind != StepKind.WORDS }

    /** The step of the big button. Without Internet, first what works: [playable]. */
    fun next(playable: (String) -> Boolean = { true }): DayStep? {
        val left = steps.filter { !it.done }
        return left.firstOrNull { it.videoId == null || playable(it.videoId) } ?: left.firstOrNull()
    }

    companion object { const val SMALL_MINUTES = 5 }
}

/** [waiting]: cards a session would show now, due and new. [reviewed]: different cards seen today. */
data class DayCards(val waiting: Int = 0, val reviewed: Int = 0) {
    companion object {
        const val SECONDS = 8
        fun minutes(cards: Int): Int = ((cards * SECONDS + 59) / 60).coerceAtLeast(1)
    }
}

internal fun DayStep.nowDone(library: Library, cards: DayCards): Boolean = done || when (kind) {
    StepKind.WORDS -> cards.reviewed >= this.cards || (cards.reviewed > 0 && cards.waiting <= 0)
    else -> {
        val v = videoId?.let(library::find)
        (v != null && library.isDone(v)) || library.watched.any { it.videoId == videoId && (it.done || (untilMs != null && it.positionMs >= untilMs)) }
    }
}

/** Minutes still to do in this step: the number of the button. 0 when done. */
fun DayStep.minutesLeft(library: Library, cards: DayCards): Int = when {
    nowDone(library, cards) -> 0
    kind == StepKind.WORDS -> DayCards.minutes((this.cards - cards.reviewed).coerceAtLeast(1))
    else -> {
        val at = library.watched.firstOrNull { it.videoId == videoId }?.positionMs ?: 0
        val end = untilMs ?: videoId?.let(library::find)?.length?.times(1000L)
        if (end == null) minutes else ((end - at) / 60_000.0).roundToInt().coerceIn(1, maxOf(1, ((end - fromMs) / 60_000.0).roundToInt()))
    }
}
