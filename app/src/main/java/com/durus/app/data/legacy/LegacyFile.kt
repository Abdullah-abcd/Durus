package com.durus.app.data.legacy

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteException
import com.durus.app.data.backup.keepFile
import java.io.File

/**
 * `durus.db`, the database before the rebuild, any version. Opened read-only, so SQLite cannot change it; and with a handler
 * that does nothing, because Android's own one deletes a file it finds damaged.
 */
internal class LegacyFile private constructor(private val db: SQLiteDatabase, private val copy: File?) : AutoCloseable {
    /** What could not be read, one line each. */
    val problems = ArrayList<String>()

    private fun columns(table: String): Set<String> =
        db.rawQuery("PRAGMA table_info(`$table`)", null).use { c -> buildSet { while (c.moveToNext()) add(c.getString(1)) } }

    /**
     * Reads a table with the columns it really has: a missing one is null (real version 6 files differ, some `ALTER` failed in
     * silence). A damaged page costs the lines that are on it, not the others.
     */
    fun <T> rows(table: String, wanted: List<String>, big: String? = null, read: (Line) -> T?): List<T> {
        val out = ArrayList<T>()
        try {
            val there = columns(table)
            if (there.isEmpty()) return out
            // Very long texts are read in pieces: Android refuses a line of more than 2 MB.
            val select = wanted.filter { it in there }.map { if (it == big) "length(`$it`) AS `$it`" else "`$it`" } + "rowid AS _row"
            db.rawQuery("SELECT ${select.joinToString()} FROM `$table`", null).use { c ->
                while (c.moveToNext()) {
                    val line = Line(c, table, big?.takeIf { it in there })
                    try {
                        read(line)?.let(out::add)
                    } catch (e: SQLiteDatabaseCorruptException) {
                        throw e
                    } catch (e: IllegalArgumentException) {
                        problems += "$table: ${e.message}"
                    }
                }
            }
        } catch (e: SQLiteDatabaseCorruptException) {
            problems += "$table: damaged after ${out.size} lines (${e.message})"
        }
        return out
    }

    inner class Line(private val c: Cursor, private val table: String, private val big: String?) {
        fun text(name: String): String? {
            val i = c.getColumnIndex(name)
            if (i < 0 || c.isNull(i)) return null
            return if (name == big) pieces(name, c.getLong(i), c.getLong(c.getColumnIndexOrThrow("_row"))) else c.getString(i)
        }
        fun long(name: String): Long = c.getColumnIndex(name).let { if (it < 0 || c.isNull(it)) 0 else c.getLong(it) }

        private fun pieces(name: String, length: Long, row: Long): String {
            val out = StringBuilder(length.toInt())
            var from = 1L
            while (from <= length) {
                db.rawQuery("SELECT substr(`$name`, $from, $PIECE) FROM `$table` WHERE rowid = $row", null).use { if (it.moveToFirst()) out.append(it.getString(0)) }
                from += PIECE
            }
            return out.toString()
        }
    }

    override fun close() {
        db.close()
        copy?.parentFile?.deleteRecursively()
    }

    companion object {
        private const val PIECE = 200_000
        private const val FLAGS = SQLiteDatabase.NO_LOCALIZED_COLLATORS

        /** One moment of the old database: everything is read inside one transaction, even if the old screens still write. */
        fun <T> read(file: File, temp: File, block: (LegacyFile) -> T): T = open(file, temp).use { old ->
            // Android turns "BEGIN" into a write transaction; a savepoint alone starts one that only reads.
            old.db.rawQuery("SAVEPOINT one_moment", null).use { it.moveToFirst() }
            block(old) // closing ends it
        }

        private fun open(file: File, temp: File): LegacyFile = try {
            LegacyFile(SQLiteDatabase.openDatabase(file.path, null, FLAGS or SQLiteDatabase.OPEN_READONLY, keepFile).also { it.probe() }, null)
        } catch (e: SQLiteDatabaseCorruptException) {
            throw e
        } catch (e: SQLiteDatabaseLockedException) {
            throw e // someone is writing: next time. Never copy a file in use: closing it would drop SQLite's own locks.
        } catch (e: SQLiteException) {
            // A read-only connection cannot finish a write cut by a power failure: a copy can, and the original stays as it is.
            temp.deleteRecursively()
            check(temp.mkdirs()) { "cannot create $temp" }
            val copy = File(temp, file.name)
            for (end in listOf("", "-wal", "-journal")) File(file.path + end).let { if (it.exists()) it.copyTo(File(copy.path + end)) }
            LegacyFile(SQLiteDatabase.openDatabase(copy.path, null, FLAGS or SQLiteDatabase.OPEN_READWRITE, keepFile).also { it.probe() }, copy)
        }

        private fun SQLiteDatabase.probe() { rawQuery("SELECT COUNT(*) FROM sqlite_master", null).use { it.moveToFirst() } }
    }
}
