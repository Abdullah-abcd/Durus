package com.durus.app.net

import com.durus.app.core.orReport
import com.durus.core.gate.GateState
import com.durus.core.gate.GateStore
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** The gate survives a restart, so closing the app does not reopen it. Written behind, newest state only. */
class GateFile(private val file: File, private val io: CoroutineScope) : GateStore {
    private val latest = AtomicReference<GateState?>()
    private val writing = AtomicBoolean()

    override fun load(): GateState? =
        if (!file.exists()) null else outcome("gate file") { Json.decodeFromString<GateState>(file.readText()) }.orNull()

    override fun save(state: GateState) {
        latest.set(state)
        if (writing.compareAndSet(false, true)) io.launch { write() }
    }

    private fun write() {
        writing.set(false) // before reading: a state saved from now on starts another write
        val state = latest.getAndSet(null) ?: return
        synchronized(this) {
            outcome("gate file") {
                val temp = File(file.path + ".tmp")
                temp.writeText(Json.encodeToString(GateState.serializer(), state))
                check(temp.renameTo(file)) { "could not write ${file.name}" }
            }.orReport()
        }
    }
}
