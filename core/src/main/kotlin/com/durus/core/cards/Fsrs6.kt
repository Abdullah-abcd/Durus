/*
 * FSRS-6, adapted from FSRS-Kotlin:
 *   https://github.com/open-spaced-repetition/FSRS-Kotlin
 *   commit 670f2f895f316a9f78dfd19b991d9bc523c9b037 (FSRS.kt), "provided under the MIT License" (its README).
 *
 * That commit does not follow FSRS-6 in several places. They are corrected here from the official Python library
 * py-fsrs 6.3.4 (https://github.com/open-spaced-repetition/py-fsrs, MIT License):
 *   - forgetting curve: a power curve, not exp(-t/S);
 *   - first stability: w[G-1], not "at most 0.1";
 *   - difficulty damping: delta * (10 - D) / 9, not delta * (10 - D / 9);
 *   - mean reversion goes towards the unclamped first difficulty of "Easy";
 *   - no rounding to two decimals (through String.format, it also crashes on a phone set to French or Arabic);
 *   - same-day stability never falls after "Hard" either; intervals of the four ratings do not limit each other;
 *   - no random fuzz, no colours, no texts, no Android.
 *
 * MIT License
 *
 * Copyright (c) 2022 Open Spaced Repetition
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.durus.core.cards

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round

class Fsrs6(
    private val requestRetention: Double = 0.90,
    private val params: List<Double> = DEFAULT_PARAMETERS,
    private val maxInterval: Int = 36500,
) : Scheduler {
    init {
        require(params.size == 21) { "FSRS-6 needs 21 parameters, got ${params.size}" }
        require(requestRetention > 0 && requestRetention < 1) { "retention must be between 0 and 1" }
    }

    private val decay = -params[20]
    private val factor = 0.9.pow(1.0 / decay) - 1

    override fun review(memory: Memory?, rating: Rating, elapsedDays: Int): Scheduled {
        val next = when {
            memory == null -> Memory(initStability(rating), initDifficulty(rating).coerceIn(1.0, 10.0))
            else -> Memory(
                stability = when {
                    elapsedDays < 1 -> nextShortTermStability(memory.stability, rating)
                    rating == Rating.AGAIN -> nextForgetStability(memory, retrievability(memory, elapsedDays))
                    else -> nextRecallStability(memory, retrievability(memory, elapsedDays), rating)
                }.coerceAtLeast(MIN_STABILITY),
                difficulty = nextDifficulty(memory.difficulty, rating),
            )
        }
        return Scheduled(next, nextInterval(next.stability))
    }

    override fun retrievability(memory: Memory, elapsedDays: Int): Double =
        (1 + factor * max(0, elapsedDays) / memory.stability).pow(decay)

    private fun initStability(rating: Rating) = params[rating.value - 1].coerceAtLeast(MIN_STABILITY)

    private fun initDifficulty(rating: Rating) = params[4] - exp(params[5] * (rating.value - 1)) + 1

    private fun linearDamping(delta: Double, oldD: Double) = delta * (10 - oldD) / 9

    private fun meanReversion(initD: Double, nextD: Double) = params[7] * initD + (1 - params[7]) * nextD

    private fun nextInterval(stability: Double): Int {
        val days = stability / factor * (requestRetention.pow(1 / decay) - 1)
        return round(days).coerceIn(1.0, maxInterval.toDouble()).toInt()
    }

    private fun nextDifficulty(currentD: Double, rating: Rating): Double {
        val deltaD = -params[6] * (rating.value - 3)
        val nextD = currentD + linearDamping(deltaD, currentD)
        return meanReversion(initDifficulty(Rating.EASY), nextD).coerceIn(1.0, 10.0)
    }

    private fun nextShortTermStability(currentS: Double, rating: Rating): Double {
        val sinc = exp(params[17] * (rating.value - 3 + params[18])) * currentS.pow(-params[19])
        return currentS * if (rating == Rating.AGAIN) sinc else max(sinc, 1.0)
    }

    private fun nextForgetStability(memory: Memory, retrievability: Double): Double {
        val sMin = memory.stability / exp(params[17] * params[18])
        val result = params[11] *
            memory.difficulty.pow(-params[12]) *
            ((memory.stability + 1).pow(params[13]) - 1) *
            exp((1 - retrievability) * params[14])
        return min(result, sMin)
    }

    private fun nextRecallStability(memory: Memory, retrievability: Double, rating: Rating): Double {
        val hardPenalty = if (rating == Rating.HARD) params[15] else 1.0
        val easyBonus = if (rating == Rating.EASY) params[16] else 1.0
        return memory.stability * (
            1 + exp(params[8]) *
                (11 - memory.difficulty) *
                memory.stability.pow(-params[9]) *
                (exp((1 - retrievability) * params[10]) - 1) *
                hardPenalty *
                easyBonus
            )
    }

    companion object {
        const val MIN_STABILITY = 0.001

        val DEFAULT_PARAMETERS = listOf(
            0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796,
            1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542,
        )
    }
}
