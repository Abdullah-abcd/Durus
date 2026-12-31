package com.durus.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val APP = "com.durus.app"

/** Opens the app and moves its first list: what every start does, whatever the first screen is. */
private fun MacrobenchmarkScope.open() {
    pressHome()
    startActivityAndWait()
}

private fun MacrobenchmarkScope.move() {
    val list = device.findObject(androidx.test.uiautomator.By.scrollable(true)) ?: return
    list.setGestureMargin(device.displayWidth / 5)
    list.fling(Direction.DOWN)
    device.waitForIdle()
}

/** Writes baseline-prof.txt and startup-prof.txt, to put in app/src/main/baselineProfiles/. */
@RunWith(AndroidJUnit4::class)
class ProfileTest {
    @get:Rule val rule = BaselineProfileRule()

    @Test fun start() = rule.collect(packageName = APP, includeInStartupProfile = true) { open(); move() }
}

/** The time of a cold start, without and with the profile. */
@RunWith(AndroidJUnit4::class)
class StartTest {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun nothingPrepared() = cold(CompilationMode.None())
    @Test fun withTheProfile() = cold(CompilationMode.Partial())

    private fun cold(mode: CompilationMode) = rule.measureRepeated(
        packageName = APP, metrics = listOf(StartupTimingMetric()), compilationMode = mode,
        startupMode = StartupMode.COLD, iterations = 8,
    ) { open() }
}
