package com.durus.app

import org.junit.Assert.assertNotNull
import org.junit.Test

/** The tests run with the switch that keeps their errors out of the real box of problem reports (build.gradle.kts). */
class NoRealReportTest {
    @Test fun `the switch is set`() = assertNotNull(System.getProperty("durus.noReports"))
}
