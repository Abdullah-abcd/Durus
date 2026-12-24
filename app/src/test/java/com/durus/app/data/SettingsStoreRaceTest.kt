package com.durus.app.data

import androidx.datastore.core.ReadScope
import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import androidx.datastore.core.createSingleProcessCoordinator
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.durus.app.core.BackgroundErrors
import com.durus.app.data.settings.SettingsStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

/** A file whose writing can be held in its middle: the moment that a slow phone gives by chance. */
class SettingsStoreRaceTest {
    private class SlowFile : Storage<Preferences> {
        var held: CompletableDeferred<Unit>? = null
        val writing = CompletableDeferred<Unit>()
        @Volatile private var content: Preferences = emptyPreferences()

        override fun createConnection() = object : StorageConnection<Preferences> {
            override val coordinator = createSingleProcessCoordinator("slow")
            private val reader = object : ReadScope<Preferences> { override suspend fun readData() = content; override fun close() = Unit }
            override suspend fun <R> readScope(block: suspend ReadScope<Preferences>.(locked: Boolean) -> R): R = coordinator.tryLock { reader.block(it) }
            override suspend fun writeScope(block: suspend WriteScope<Preferences>.() -> Unit) = object : WriteScope<Preferences> {
                override suspend fun readData() = content
                override fun close() = Unit
                override suspend fun writeData(value: Preferences) { held?.let { writing.complete(Unit); it.await() }; content = value }
            }.block()
            override fun close() = Unit
        }
    }

    @Test fun `a screen that opens in the middle of a writing sees what was written`() = runBlocking(Dispatchers.IO) {
        val scope = BackgroundErrors.scope(Dispatchers.IO)
        val file = SlowFile(); val store = SettingsStore(PreferenceDataStoreFactory.create(storage = file, scope = scope)) { "fr" }
        store.putText("a", "before")
        val gate = CompletableDeferred<Unit>(); file.held = gate
        val write = async { store.putText("a", "after") }
        file.writing.await()
        val first = CompletableDeferred<String?>()
        val screen = async { store.texts("a").onEach { first.complete(it) }.first { it == "after" } }
        assertEquals("the file is not written yet", "before", withTimeout(5_000) { first.await() })
        gate.complete(Unit); write.await()
        assertEquals("after", withTimeout(5_000) { screen.await() })
        scope.cancel()
    }
}
