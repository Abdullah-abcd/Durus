package com.durus.app

import androidx.test.core.app.ApplicationProvider
import com.durus.app.core.Apercu
import com.durus.app.core.Telemetry
import com.durus.app.update.Updater
import com.durus.core.util.Outcome
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** « Durus essai » writes nothing outside the phone and never updates itself. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ApercuTest {
    @Before fun on() { Apercu.on = true }
    @After fun off() { Apercu.on = false }

    /** AppGraph is not started here: anything that reached for the outbox, the settings or the network would throw. */
    @Test fun `no report is written or sent`() {
        for (kind in listOf("crash", "anr", "report", "diag", "version", "update")) {
            assertFalse(Telemetry.send(kind, "x"))
            assertFalse(Telemetry.keep(kind, "x"))
        }
        assertTrue(Telemetry.flush())
        Telemetry.daily("tag", "x")
    }

    @Test fun `no update is looked for or installed`() = runBlocking {
        assertEquals(Outcome.Ok(null), Updater.look())
        val update = Updater.Update(Int.MAX_VALUE, "9", "https://example.invalid/x.apk")
        Updater.prefetch(ApplicationProvider.getApplicationContext(), update)
        Updater.downloadAndInstall(ApplicationProvider.getApplicationContext(), update)
    }

    /** The only places that write to another machine stay behind the two doors above. A new one must be looked at here. */
    @Test fun `the report channel has a single door`() {
        val sources = File("src/main/java").walk().filter { it.extension == "kt" || it.extension == "java" }.toList()
        assertEquals(listOf("Telemetry.kt"), sources.filter { "ntfy.sh/" in it.readText() }.map { it.name })
        assertTrue(sources.none { "api.github.com" in it.readText() && it.name != "Updater.kt" })
    }

    @Test fun `its files stay apart from the real app's`() = assertEquals("Durus essai", Apercu.folder)

    /** The trial manifest copies the activity of the real one: every attribute must still be there. */
    @Test fun `its activity is the real one, without the YouTube links`() {
        fun activity(file: String) = Regex("<activity[^>]*>", RegexOption.DOT_MATCHES_ALL).find(File(file).readText())!!.value
            .lines().map { it.trim().removeSuffix(">") }.filter { it.startsWith("android:") }.toSet()
        assertEquals(activity("src/main/AndroidManifest.xml"), activity("src/apercu/AndroidManifest.xml"))
        val trial = File("src/apercu/AndroidManifest.xml").readText()
        assertFalse("youtu" in trial.substringAfter("<application"))
    }
}
