package com.durus.app.core

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import java.io.File

/**
 * Knows why the app stopped last time (crash or freeze), so the report can be shared,
 * and repairs the app if it keeps crashing at start.
 */
object CrashReporter {
    private const val PREFS = "crash"

    /** Called first thing at start: catches crashes in the app's own code. */
    fun install(context: Context) {
        val crashFile = File(context.filesDir, "last_crash.txt")
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // Work behind the screens (coroutine pool): reported, but the lesson goes on.
            if (error is Exception && thread.name.startsWith("DefaultDispatcher-worker")) {
                runCatching { BackgroundErrors.note("background", error) }
                return@setDefaultUncaughtExceptionHandler
            }
            val text = "Version ${com.durus.app.BuildConfig.VERSION_NAME} · Android ${Build.VERSION.SDK_INT} · ${Build.MODEL}\n" +
                "Thread: ${thread.name}\n${error.stackTraceToString().take(20_000)}"
            runCatching { crashFile.writeText(text) }
            runCatching { writePublicCopy(context, text) }
            previous?.uncaughtException(thread, error)
        }
        repairIfCrashLooping(context)
    }

    /**
     * Copy in Download/Durus, readable with the phone's Files app even when Durus no longer opens.
     */
    private fun writePublicCopy(context: Context, text: String) {
        if (Build.VERSION.SDK_INT < 29) return
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.ROOT).format(java.util.Date())
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Downloads.DISPLAY_NAME, "durus-crash-$stamp.txt")
            put(android.provider.MediaStore.Downloads.MIME_TYPE, "text/plain")
            put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/" + Apercu.folder)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
        resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
    }

    /** See [CrashRepair]. */
    private fun repairIfCrashLooping(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val crashAt = File(context.filesDir, "last_crash.txt").takeIf { it.exists() }?.lastModified()
        val count = CrashRepair.quickCrashes(prefs.getInt("quick_crashes", 0), prefs.getLong("last_start", 0), crashAt)
        prefs.edit().putLong("last_start", System.currentTimeMillis()).putInt("quick_crashes", count).apply()
        if (!CrashRepair.mustRepair(count)) return
        runCatching { androidx.work.WorkManager.getInstance(context).cancelAllWork() }
        runCatching { File(context.filesDir, "whitelist.json").delete() }
        runCatching {
            val db = context.openOrCreateDatabase("durus.db", Context.MODE_PRIVATE, null)
            // Paused, not lost: "retry" goes on from the part already on the phone.
            runCatching { db.execSQL("UPDATE downloads SET status = 'FAILED' WHERE status IN ('QUEUED','DOWNLOADING')") }
            runCatching { db.execSQL("DELETE FROM videos") }
            runCatching { db.execSQL("DELETE FROM contexts WHERE key = 'shorts'") }
            db.close()
        }
    }

    /**
     * Puts the last crash or freeze among the reports to send. Marked as done only once it is safely
     * written there. Off the main thread.
     */
    fun collect(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val since = prefs.getLong("reported_until", 0)
        val parts = ArrayList<String>()
        File(context.filesDir, "last_crash.txt").takeIf { it.exists() && it.lastModified() > since }?.let {
            parts += "CRASH\n" + it.readText()
        }
        if (Build.VERSION.SDK_INT >= 30) {
            val am = context.getSystemService(ActivityManager::class.java)
            am.getHistoricalProcessExitReasons(context.packageName, 0, 5)
                .filter { it.timestamp > since && it.reason == ApplicationExitInfo.REASON_ANR }
                .take(1).forEach { info ->
                    val trace = runCatching { info.traceInputStream?.bufferedReader()?.use { it.readText() } }.getOrNull()
                    parts += "FREEZE (ANR): ${info.description}\n" + trace.orEmpty().take(15_000)
                }
        }
        val until = System.currentTimeMillis()
        if (parts.isNotEmpty()) {
            val report = parts.joinToString("\n\n")
            if (!Telemetry.keep(if (report.startsWith("CRASH")) "crash" else "anr", Telemetry.shorten(report))) return
        }
        prefs.edit().putLong("reported_until", until).apply()
    }
}
