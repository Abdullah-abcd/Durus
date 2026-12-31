package com.durus.core.rec

import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class InterestTest {
    private val today = LocalDate.parse("2026-12-24")
    private val subjects = mapOf("a" to listOf("fiqh"), "b" to listOf("fiqh", "tafsir"))
    private fun listen(ref: String, daysAgo: Long, min: Int) = JournalEntry(today.minusDays(daysAgo), JournalType.LISTEN, ref, min * 60)

    @Test fun minutesFadeByThreePercentADay() {
        val i = Interest.bySubject(listOf(listen("a", 0, 10), listen("b", 1, 10), listen("a", 30, 100), listen("?", 0, 99)), today) { subjects[it].orEmpty() }
        assertEquals(setOf("fiqh", "tafsir"), i.keys)
        assertEquals(10 + 9.7 + 100 * Math.pow(0.97, 30.0), i.getValue("fiqh"), 1e-9)
        assertEquals(9.7, i.getValue("tafsir"), 1e-9)
    }

    @Test fun aWrongFutureDateIsWorthTodayAtMost() =
        assertEquals(10.0, Interest.bySubject(listOf(listen("a", -400, 10)), today) { listOf("x") }.getValue("x"), 0.0)

    @Test fun likedIsChosenPlusTheThreeStrongest() {
        val i = mapOf("a" to 50.0, "b" to 40.0, "c" to 30.0, "d" to 20.0, "e" to 1.0)
        assertEquals(setOf("z", "a", "b", "c"), Interest.liked(i, setOf("z")))
        assertEquals(emptySet<String>(), Interest.liked(mapOf("e" to 4.9)))
    }

    @Test fun usualDurationIsTheMedianOfTheLastTen() {
        assertEquals(900, Interest.usualDurationSec(emptyList()))
        assertEquals("opened by mistake", 900, Interest.usualDurationSec(listOf(5, 59)))
        assertEquals(600, Interest.usualDurationSec(listOf(300, 600, 3000)))
        assertEquals(450, Interest.usualDurationSec(listOf(300, 600)))
        assertEquals(300, Interest.usualDurationSec(List(10) { 300 } + List(50) { 3000 }))
    }
}
