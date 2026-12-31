package com.durus.core.util

import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class OutcomeTest {
    @Test fun value() = assertEquals(3, outcome("x") { 3 }.orNull())
    @Test fun failure() = assertTrue(outcome("x") { error("no") } is Outcome.Fail)
    @Test fun cancellationIsNotSwallowed() {
        assertThrows(CancellationException::class.java) { outcome("x") { throw CancellationException("stop") } }
    }
}
