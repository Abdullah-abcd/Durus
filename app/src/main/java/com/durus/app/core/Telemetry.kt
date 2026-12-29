package com.durus.app.core

import android.os.Build
import com.durus.app.BuildConfig
import kotlinx.coroutines.launch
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
        android.util.Log.i("Durus", "signalement $kind: " + text.lineSequence().first()) // lu par les essais
        val head = "[$kind] v${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}\n"
        // What the person wrote is theirs; what the app adds by itself leaves without address nor file.
        val body = (head + if (kind == "report") text else Scrub.clean(text)).encodeToByteArray().let { if (it.size > MAX) it.copyOf(MAX).decodeToString() else it.decodeToString() }
        val request = okhttp3.Request.Builder()
            .url("https://ntfy.sh/$TOPIC")
            .header("Title", "Durus $kind")
            .post(body.toRequestBody("text/plain; charset=utf-8".toMediaType()))
            .build()
        Http.client.newCall(request).execute().use { it.isSuccessful }
    }.getOrDefault(false)

    /**
     * Something that should have played did not (the person only sees a message): one line per [case] a day,
     * five cases a day at most. Never on the calling thread. Kept as seen only once it has been sent.
     */
    fun problem(case: String, what: Problem) {
        AppGraph.io.launch {
            runCatching {
                val day = System.currentTimeMillis() / 86_400_000L
                val seen = DayLimit.add(AppGraph.kv.get("problem_diag"), day, case) ?: return@runCatching
                if (send("diag", "$case\n${what.detail}")) AppGraph.kv.put("problem_diag", seen)
            }
        }
    }

    /** Keeps the useful part of a stack trace: the error, our own lines, and every "Caused by". */
    fun shorten(trace: String): String = trace.lines().filterIndexed { i, l ->
        i < 6 || "com.durus" in l || l.startsWith("Caused by") || l.startsWith("Thread") || l.startsWith("Version")
    }.joinToString("\n")
}
