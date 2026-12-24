package com.durus.app.core

import android.os.StrictMode

/**
 * Trial builds only (`-Pstrict=true` or a debug build), never in a published APK: Android writes in its log
 * each disk or network access on the screen's thread, and each file or listener never closed.
 * The present screens still read the database on that thread: `penaltyDeath` comes when they are gone (step B16).
 */
object StrictChecks {
    fun install() {
        StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder().detectActivityLeaks().detectLeakedClosableObjects()
                .detectLeakedRegistrationObjects().penaltyLog().build()
        )
    }
}
