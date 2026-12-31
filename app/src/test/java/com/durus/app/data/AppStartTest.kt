package com.durus.app.data

import android.os.Looper
import com.durus.app.core.AppGraph
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.core.player.SaveCause
import com.durus.core.player.Sample
import com.durus.testing.LegacyDatabase
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** The real wiring of the app, on the phone of somebody who has used it for months, without any network. */
class AppStartTest : DataTest() {
    /** Nothing leaves this computer, now and for the tests after this one: [AppGraph] lives as long as the process. */
    @Before fun noNetwork() {
        for (kind in listOf("http", "https")) { System.setProperty("$kind.proxyHost", "127.0.0.1"); System.setProperty("$kind.proxyPort", "1") }
        System.setProperty("http.nonProxyHosts", "localhost|127.*|[::1]|" + java.net.InetAddress.getByName("localhost").canonicalHostName)
    }

    private fun until(what: String, test: suspend () -> Boolean) = io {
        try { withTimeout(20_000) { while (!test()) delay(20) } } catch (e: kotlinx.coroutines.TimeoutCancellationException) { throw AssertionError("never: $what", e) }
    }

    @Test fun `the app opens on its old data, and goes over to the new database behind the screens`() {
        val person = LegacyDatabase.person()
        val file = context.getDatabasePath("durus.db")
        rawOpen(file).use { db ->
            val sql = LegacyDatabase.Sql { s, args -> if (args.isEmpty()) db.execSQL(s) else db.execSQL(s, args) }
            LegacyDatabase.migrate(sql, 0, 6); LegacyDatabase.fill(sql, 6, person); db.version = 6
        }
        val channels = person.channels.toList() + (100..160).map { "https://www.youtube.com/channel/x$it" to "x$it" }
        File(context.filesDir, "whitelist.json").writeText(channels.joinToString(",", "[", "]") { (url, id) -> """{"url":"$url","channel_id":"$id","name":"C $id","official":true}""" })

        AppGraph.init(context)
        assertEquals("the settings are there at once", "DARK", AppGraph.settings.current.theme.name)
        until("user.db") { AppGraph.userData.value != null }
        until("lists") { AppGraph.library.usesUserDb && AppGraph.library.continueWatching.value.isNotEmpty() }
        val user = AppGraph.userData.value!!.db.user()
        assertEquals(person.contexts.size, io { user.lists().first() }.size)
        until("downloads looked at") { io { user.downloads().first() }.let { d -> d.size == person.downloads.size && d.none { it.state == "done" } } } // no file here
        until("settings followed") { AppGraph.settingsStore.text("theme") == "DARK" }

        // Offline: the refresh of the opening gives nothing, and breaks nothing.
        assertEquals(0, io { AppGraph.catalog.refresh(auto = true) })
        assertTrue(AppGraph.catalog.rows.value.isNotEmpty())
        until("the catalogue is open, and empty") { AppGraph.published.value?.isHere() != true }

        // The service stops: the last place is on the disk when the call returns.
        val item = QueueItem("last", "Last", "C", 600)
        AppGraph.library.save(Sample("last", 42_000, 600_000, SaveCause.Pause, 5_000, System.currentTimeMillis()), QueueContext.single(item))
        assertTrue(Looper.getMainLooper().isCurrentThread)
        AppGraph.saveNow()
        assertEquals(42_000L, rawOpen(context.getDatabasePath("user.db")).use { db ->
            db.rawQuery("SELECT position_ms FROM progress WHERE video_id = 'last'", null).use { it.moveToFirst(); it.getLong(0) }
        })
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(File(context.filesDir, "reports").listFiles().orEmpty().any { "import" in it.readText() })
    }
}
