package com.durus.app.core

import android.os.Build
import com.durus.app.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Sends crash reports, user reports and small diagnostics to the developer, automatically.
 *
 * Channel: a public ntfy.sh topic (free, no account, no key in the app). A GitHub workflow collects
 * the messages every hour into the "inbox" branch of the repo, where Claude reads them.
 * Content: app version, Android version, phone model and the error or report. No personal data.
 */
object Telemetry {
    private const val TOPIC = "durus-inbox-02de390d56c4"
    private const val MAX = 3800 // ntfy keeps messages under 4 KB as plain text

    /** [kind]: crash, anr, report, diag. Runs on the calling thread (call it off the main thread). */
    fun send(kind: String, text: String): Boolean = runCatching {
        val head = "[$kind] v${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}\n"
        val body = (head + text).encodeToByteArray().let { if (it.size > MAX) it.copyOf(MAX).decodeToString() else it.decodeToString() }
        val request = okhttp3.Request.Builder()
            .url("https://ntfy.sh/$TOPIC")
            .header("Title", "Durus $kind")
            .post(body.toRequestBody("text/plain; charset=utf-8".toMediaType()))
            .build()
        Http.client.newCall(request).execute().use { it.isSuccessful }
    }.getOrDefault(false)

    /** Keeps the useful part of a stack trace: the error, our own lines, and every "Caused by". */
    fun shorten(trace: String): String = trace.lines().filterIndexed { i, l ->
        i < 6 || "com.durus" in l || l.startsWith("Caused by") || l.startsWith("Thread") || l.startsWith("Version")
    }.joinToString("\n")
}
