package com.durus.app.core

import android.os.Build
import com.durus.app.BuildConfig
import com.durus.core.util.outcome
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

    private val queue by lazy { ReportQueue(java.io.File(AppGraph.app.filesDir, "reports")) }

    /**
     * [kind]: crash, anr, report, diag. Written on the phone first, removed only once received: without
     * network it leaves later. Runs on the calling thread (call it off the main thread).
     */
    fun send(kind: String, text: String): Boolean = runCatching { keep(kind, text) && flush() }.getOrDefault(false)

    /** Only writes it on the phone. False if that was not possible. */
    fun keep(kind: String, text: String): Boolean {
        android.util.Log.i("Durus", "signalement $kind: " + text.lineSequence().first()) // lu par les essais
        return !Apercu.on && queue.add(kind, message(kind, text))
    }

    /** Sends what is waiting (app start, network back, new report). */
    fun flush(): Boolean = Apercu.on || queue.flush(::post)

    /** A diagnostic, at most [max] a day of the same [tag]. Returns at once, from any thread. */
    fun daily(tag: String, text: String, max: Int = 5) {
        if (Apercu.on) return
        AppGraph.io.launch {
            runCatching {
                // Not in the database: it may be the very thing that fails.
                val prefs = AppGraph.app.getSharedPreferences("reports", android.content.Context.MODE_PRIVATE)
                val day = System.currentTimeMillis() / 86_400_000L
                val allowed = synchronized(this@Telemetry) {
                    val count = if (prefs.getLong("$tag.day", 0) == day) prefs.getInt("$tag.count", 0) else 0
                    if (count < max) prefs.edit().putLong("$tag.day", day).putInt("$tag.count", count + 1).apply()
                    count < max
                }
                if (allowed) send("diag", text)
            }
        }
    }

    /**
     * Something that should have played did not (the person only sees a message): one line per [case] a day,
     * five cases a day at most. Returns at once, from any thread. Kept as seen once it is written for sending.
     */
    fun problem(case: String, what: Problem) {
        if (Apercu.on) return
        AppGraph.io.launch {
            outcome("problem_report") {
                val prefs = AppGraph.app.getSharedPreferences("reports", android.content.Context.MODE_PRIVATE)
                val day = System.currentTimeMillis() / 86_400_000L
                val seen = synchronized(this@Telemetry) {
                    DayLimit.add(prefs.getString("problem_diag", null), day, case)?.also { prefs.edit().putString("problem_diag", it).apply() }
                }
                if (seen != null) send("diag", "$case\n${what.detail}")
            }.orReport()
        }
    }

    private fun message(kind: String, text: String): String {
        val head = "[$kind] v${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}\n"
        // What the person wrote is theirs; what the app adds by itself leaves without address nor file.
        return (head + if (kind == "report") text else Scrub.clean(text)).encodeToByteArray().let { if (it.size > MAX) it.copyOf(MAX).decodeToString() else it.decodeToString() }
    }

    private fun post(kind: String, body: String): ReportQueue.Outcome = if (System.getProperty("durus.noReports") != null) ReportQueue.Outcome.SENT else try {
        val request = okhttp3.Request.Builder()
            .url("https://ntfy.sh/$TOPIC")
            .header("Title", "Durus $kind")
            .post(body.toRequestBody("text/plain; charset=utf-8".toMediaType()))
            .build()
        com.durus.app.net.Http.client.newCall(request).execute().use {
            when {
                it.isSuccessful -> if (queue.isReceipt(it.body?.string().orEmpty())) ReportQueue.Outcome.SENT else ReportQueue.Outcome.LATER
                it.code == 429 || it.code == 408 || it.code >= 500 -> ReportQueue.Outcome.LATER
                else -> ReportQueue.Outcome.REFUSED
            }
        }
    } catch (e: Exception) {
        ReportQueue.Outcome.LATER
    }

    /** Keeps the useful part of a stack trace: the error, our own lines, and every "Caused by". */
    fun shorten(trace: String): String = trace.lines().filterIndexed { i, l ->
        i < 6 || "com.durus" in l || l.startsWith("Caused by") || l.startsWith("Thread") || l.startsWith("Version")
    }.joinToString("\n")
}
