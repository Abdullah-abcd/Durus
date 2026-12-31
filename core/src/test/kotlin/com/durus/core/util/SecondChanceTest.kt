package com.durus.core.util

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SecondChanceTest {
    /** Virtual phone, 24 December: YouTube's feeds answered 503 most of the time, and one reciter out of eighteen was shown. */
    @Test fun onlyWhatFailedIsAskedAgainAndOnlyOnce() = runTest {
        val asked = ArrayList<List<Int>>()
        val lost = secondChance(listOf(1, 2, 3, 4), 5_000) { asked += it; if (asked.size == 1) listOf(2, 4) else listOf(4) }
        assertEquals(listOf(listOf(1, 2, 3, 4), listOf(2, 4)), asked)
        assertEquals(listOf(4), lost)
        assertEquals(5_000, currentTime)
    }

    @Test fun nothingFailed() = runTest {
        assertEquals(emptyList<Int>(), secondChance(listOf(1), 5_000) { emptyList() })
        assertEquals(0, currentTime)
    }
}
