package com.durus.app.core

import java.io.File

/** Reports waiting on the phone until they really left: no network, or the app closed, loses nothing. */
class ReportQueue(private val dir: File, private val max: Int = 20) {
    enum class Outcome { SENT, /** Will never be accepted: forget it. */ REFUSED, /** No network, busy: keep it. */ LATER }

    /** False if it could not be written (full phone). */
    @Synchronized
    fun add(kind: String, text: String, now: Long = System.currentTimeMillis()): Boolean = try {
        dir.mkdirs()
        val files = files()
        val number = (files.lastOrNull()?.name?.substringBefore('-')?.toLongOrNull() ?: 0L).plus(1).coerceAtLeast(now)
        val safeKind = kind.filter { it.isLetterOrDigit() }.ifEmpty { "diag" }
        val part = File(dir, "$number.part")
        part.writeText(text)
        val ok = part.renameTo(File(dir, "$number-$safeKind.txt"))
        // Too many: the small diagnostics leave first, crashes and the user's own words last.
        val all = files()
        repeat(all.size - max) {
            (files().firstOrNull { f -> kindOf(f) !in KEEP } ?: files().firstOrNull())?.delete()
        }
        ok
    } catch (e: java.io.IOException) {
        false
    }

    /** Sends the oldest first; stops at the first one that must wait. True when nothing is left. */
    @Synchronized
    fun flush(send: (kind: String, text: String) -> Outcome): Boolean {
        for (f in files()) {
            val text = try { f.readText() } catch (e: java.io.IOException) { f.delete(); continue }
            if (send(kindOf(f), text) == Outcome.LATER) return false
            f.delete()
        }
        return true
    }

    fun size() = files().size

    private fun kindOf(f: File) = f.name.substringAfter('-').removeSuffix(".txt")
    private fun files(): List<File> = dir.listFiles { f -> f.name.endsWith(".txt") }?.sortedBy { it.name }.orEmpty()

    private companion object { val KEEP = setOf("crash", "anr", "report") }
}
