package com.durus.app.core

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.durus.app.R
import kotlinx.coroutines.CoroutineExceptionHandler

/**
 * Errors of work done behind the screens (saving, refreshing…). They are reported, never fatal: a lesson
 * must not stop because one save failed. A full phone is told to the user, the only one who can act.
 */
object BackgroundErrors {
    val handler = CoroutineExceptionHandler { _, e -> note("background", e) }

    fun note(where: String, e: Throwable) {
        if (e is kotlinx.coroutines.CancellationException) return
        if (isStorageFull(e)) { tellStorageFull(); return }
        // The report itself uses the disk: never let it fail here.
        runCatching { Telemetry.daily("bg", "$where failed\n" + Telemetry.shorten(e.stackTraceToString()).take(2500)) }
    }

    fun isStorageFull(e: Throwable): Boolean = generateSequence(e) { it.cause }.take(8).any {
        it.javaClass.simpleName == "SQLiteFullException" || it.message.orEmpty().let { m -> "ENOSPC" in m || "No space left" in m }
    }

    @Volatile private var toldAt = 0L
    private fun tellStorageFull() {
        val now = System.currentTimeMillis()
        if (!AppVisibility.foreground || now - toldAt < 10 * 60_000L) return
        toldAt = now
        Handler(Looper.getMainLooper()).post {
            runCatching { Toast.makeText(AppGraph.app, R.string.storage_full, Toast.LENGTH_LONG).show() }
        }
    }
}
