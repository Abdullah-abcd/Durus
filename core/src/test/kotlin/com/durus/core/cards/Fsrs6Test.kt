package com.durus.core.cards

import java.util.Locale
import kotlin.math.abs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class Fsrs6Test {
    private val reference = Json.parseToJsonElement(
        checkNotNull(javaClass.getResource("/cards/fsrs6-reference.json")).readText(),
    ).jsonObject

    private fun JsonArray.number(i: Int) = this[i].jsonPrimitive.double

    @Test
    fun `200 sequences give the values of py-fsrs`() {
        assertEquals(reference.getValue("parameters").jsonArray.map { it.jsonPrimitive.double }, Fsrs6.DEFAULT_PARAMETERS)
        val sequences = reference.getValue("sequences").jsonArray
        assertEquals(200, sequences.size)
        val fsrs = Fsrs6()
        var worst = 0.0
        sequences.forEachIndexed { n, sequence ->
            var memory: Memory? = null
            sequence.jsonArray.map { it.jsonArray }.forEachIndexed { i, step ->
                val where = "sequence $n, review $i"
                val elapsed = step[1].jsonPrimitive.int
                memory?.let { assertEquals(where, step.number(5), fsrs.retrievability(it, elapsed), 1e-6) }
                val rating = Rating.entries.first { it.value == step[0].jsonPrimitive.int }
                val next = fsrs.review(memory, rating, elapsed)
                worst = maxOf(worst, abs(step.number(2) - next.memory.stability))
                assertEquals(where, step.number(2), next.memory.stability, 0.01)
                assertEquals(where, step.number(3), next.memory.difficulty, 1e-6)
                assertEquals(where, step[4].jsonPrimitive.int, next.intervalDays)
                memory = next.memory
            }
        }
        println("FSRS-6: worst stability gap = $worst day")
    }

    @Test
    fun `works on a phone set to French or Arabic`() {
        val before = Locale.getDefault()
        try {
            for (tag in listOf("fr-FR", "ar-SA-u-nu-arab")) {
                Locale.setDefault(Locale.forLanguageTag(tag))
                assertEquals(2.3065, Fsrs6().review(null, Rating.GOOD, 0).memory.stability, 1e-9)
            }
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun `extreme values stay in bounds`() {
        val fsrs = Fsrs6()
        for (s in listOf(0.001, 1.0, 36500.0, 1e7)) for (d in listOf(1.0, 10.0)) for (t in listOf(-3, 0, 1, 36500)) {
            for (rating in Rating.entries) {
                val next = fsrs.review(Memory(s, d), rating, t)
                assertTrue(next.memory.stability.isFinite() && next.memory.stability >= 0.001)
                assertTrue(next.memory.difficulty in 1.0..10.0)
                assertTrue(next.intervalDays in 1..36500)
            }
        }
        assertThrows(IllegalArgumentException::class.java) { Fsrs6(params = listOf(1.0)) }
    }
}
