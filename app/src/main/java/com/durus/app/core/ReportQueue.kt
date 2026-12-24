package com.durus.app.core

import java.io.File

/**
 * The outbox: reports wait on the phone and are removed only once received. No network, a refusal, or the
 * app closed loses nothing; only more than [max] waiting reports push the least useful ones out.
 */
class ReportQueue(private val dir: File, private val max: Int = 20) {
    enum class Outcome { SENT, /** Not accepted: keep it, but try the next one. */ REFUSED, /** No network, busy: keep it. */ LATER }

    /** Not the lock of the files: a crash can be written while a slow network sends the others. */
    private val sending = Any()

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
    fun flush(send: (kind: String, text: String) -> Outcome): Boolean = synchronized(sending) {
        for (f in files()) {
            // Unreadable now (or just pushed out by a newer one): not lost for all that.
            val text = try { f.readText() } catch (e: java.io.IOException) { continue }
            when (send(kindOf(f), text)) {
                Outcome.SENT -> f.delete()
                Outcome.REFUSED -> Unit
                Outcome.LATER -> return false
            }
        }
        files().isEmpty()
    }

    /** ntfy's own answer. The sign-in page of a hotel's Wi-Fi also says "200 OK", and has received nothing. */
    fun isReceipt(answer: String): Boolean = RECEIPT.containsMatchIn(answer)

    fun size() = files().size

    private fun kindOf(f: File) = f.name.substringAfter('-').removeSuffix(".txt")
    private fun files(): List<File> = dir.listFiles { f -> f.name.endsWith(".txt") }?.sortedBy { it.name }.orEmpty()

    private companion object {
        val KEEP = setOf("crash", "anr", "report")
        val RECEIPT = Regex(""""event"\s*:\s*"message"""")
    }
}
