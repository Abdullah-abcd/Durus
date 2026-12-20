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
            put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/Durus")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
        resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
    }

    /**
     * Two crashes within a minute of starting = crash loop: delete what can be rebuilt
     * (cached list, video feed, play queues) and keep progress, favorites, subscriptions and settings.
     */
    private fun repairIfCrashLooping(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastStart = prefs.getLong("last_start", 0)
        val quickCrash = File(context.filesDir, "last_crash.txt").let { it.exists() && it.lastModified() - lastStart in 0..60_000 }
        val count = if (quickCrash) prefs.getInt("quick_crashes", 0) + 1 else 0
        prefs.edit().putLong("last_start", now).putInt("quick_crashes", count).apply()
        if (count >= 1) {
            // First quick crash: stop background jobs and the saved play queue (cheap to lose).
            runCatching { androidx.work.WorkManager.getInstance(context).cancelAllWork() }
            runCatching {
                val db = context.openOrCreateDatabase("durus.db", Context.MODE_PRIVATE, null)
                runCatching { db.execSQL("UPDATE downloads SET status = 'FAILED' WHERE status IN ('QUEUED','DOWNLOADING')") }
                db.close()
            }
        }
        if (count >= 3) {
            // Still crashing: forget the "Continue" queues too (favorites, subscriptions, progress stay).
            runCatching {
                val db = context.openOrCreateDatabase("durus.db", Context.MODE_PRIVATE, null)
                runCatching { db.execSQL("DELETE FROM contexts") }
                db.close()
            }
        }
        if (count >= 2) {
            runCatching { File(context.filesDir, "whitelist.json").delete() }
            runCatching {
                val db = context.openOrCreateDatabase("durus.db", Context.MODE_PRIVATE, null)
                db.execSQL("DELETE FROM videos")
                db.execSQL("DELETE FROM contexts WHERE key = 'shorts'")
                db.close()
            }
            if (count >= 3) prefs.edit().putInt("quick_crashes", 0).apply()
        }
    }

    /** Report of the last abnormal stop not shown yet, or null. */
    fun pendingReport(context: Context): String? {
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
        prefs.edit().putLong("reported_until", System.currentTimeMillis()).apply()
        return parts.takeIf { it.isNotEmpty() }?.joinToString("\n\n")
    }
}
