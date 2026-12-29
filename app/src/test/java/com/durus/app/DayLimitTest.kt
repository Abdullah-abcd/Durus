package com.durus.app

import com.durus.app.core.DayLimit
import org.junit.Assert.*
import org.junit.Test

class DayLimitTest {
    @Test fun oncePerCaseAndFivePerDay() {
        var s: String? = null
        for (i in 1..DayLimit.MAX) s = DayLimit.add(s, 10, "case $i")!!
        assertNull(DayLimit.add(s, 10, "case 1"))
        assertNull(DayLimit.add(s, 10, "case 6"))
        assertNotNull(DayLimit.add(s, 11, "case 1"))
    }
}
