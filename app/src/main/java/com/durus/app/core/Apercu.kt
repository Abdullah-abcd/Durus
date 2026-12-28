package com.durus.app.core

import androidx.annotation.VisibleForTesting
import com.durus.app.BuildConfig

/**
 * « Durus essai » (build type `apercu`): the new interface on a real phone, beside the real app. It never updates itself and
 * writes nothing outside the phone: [Telemetry] and the updater ask here first.
 */
object Apercu {
    var on = BuildConfig.APERCU
        @VisibleForTesting set

    /** Its own folder in Download, so that nothing is mixed with the files of the real app. */
    val folder get() = if (on) "Durus essai" else "Durus"

    /** The first start opens the new interface. Afterwards the person's choice stays (« Réglages » leads back to the old one). */
    fun openOnNewInterface() {
        if (!on || AppGraph.kv.get(STARTED) != null) return
        AppGraph.settings.setTrialVersions(true)
        kotlinx.coroutines.runBlocking { AppGraph.settingsStore.update { it.copy(shell = com.durus.app.data.settings.Shell.NEW) } }
        AppGraph.kv.put(STARTED, "1")
    }

    private const val STARTED = "apercu_started"
}
