package com.durus.core.cards

/** What a card remembers of its past reviews. [stability] = days until the recall probability falls to 90 %. */
data class Memory(val stability: Double, val difficulty: Double)

/** The four ratings of FSRS. Durus only shows two of them: see [Answer]. */
enum class Rating(val value: Int) { AGAIN(1), HARD(2), GOOD(3), EASY(4) }

data class Scheduled(val memory: Memory, val intervalDays: Int)

/** Decides when a card comes back. The rest of the app does not know which algorithm does it. */
interface Scheduler {
    /** [memory] is null for the very first review. [elapsedDays] = whole days since the last review. */
    fun review(memory: Memory?, rating: Rating, elapsedDays: Int): Scheduled

    /** Probability (0 to 1) that the word is still known after [elapsedDays]. */
    fun retrievability(memory: Memory, elapsedDays: Int): Double
}
