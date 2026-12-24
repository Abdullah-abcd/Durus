package com.durus.app.work

/** The decisions of a download, without Android: never a mixed, cut or "finished but incomplete" file. */
object DownloadRules {
    /**
     * Where to continue. [onDisk]: real size of the file. Sizes [oldTotal] (when it was begun) and [total]
     * (now) differ when YouTube gives another sound: going on would mix two recordings, so from zero.
     */
    fun startAt(onDisk: Long, oldTotal: Long, total: Long): Long = when {
        onDisk <= 0 || oldTotal != total -> 0
        total > 0 && onDisk > total -> 0
        else -> onDisk
    }

    enum class Next { CONTINUE, DONE, BROKEN }

    /** After a piece of [read] bytes, [pos] bytes in all. An empty piece before the end is a failure, not an end. */
    fun afterPiece(pos: Long, total: Long, read: Long): Next = when {
        total > 0 -> if (pos >= total) Next.DONE else if (read > 0) Next.CONTINUE else Next.BROKEN
        read > 0 -> Next.CONTINUE
        else -> if (pos > 0) Next.DONE else Next.BROKEN
    }

    /** The last check, on the file itself. [size] null: this storage does not tell. */
    fun complete(size: Long?, pos: Long, total: Long): Boolean = (total <= 0 || pos == total) && (size == null || size == pos)

    enum class Queue { KEEP, APPEND, REPLACE }

    /**
     * Adding while a job runs never cuts it: another one follows (it finds nothing left to do, or what was
     * added at the last second). A job only waiting for its next try is replaced, to start at once.
     */
    fun queue(running: Boolean, others: Boolean): Queue = when {
        !running -> Queue.REPLACE
        others -> Queue.KEEP
        else -> Queue.APPEND
    }
}
