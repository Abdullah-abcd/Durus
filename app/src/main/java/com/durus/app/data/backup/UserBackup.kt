package com.durus.app.data.backup

import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import com.durus.core.util.Clock
import java.io.File

/** Android deletes a damaged file by itself: with this it stays, and the read simply fails. */
internal val keepFile = DatabaseErrorHandler { }

/**
 * Whole copies of `user.db` on the phone (§4.6): before each migration and once a day, the last [KEPT] kept.
 *
 * Made table by table with `ATTACH`, not with `VACUUM INTO`, which needs SQLite 3.27 (Android 11). The copy sees one moment
 * of the database, even while the app writes in it. It gets its name only once complete and checked.
 */
class UserBackup(private val file: File, private val dir: File, private val clock: Clock) {
    /** The newest first. */
    fun copies(): List<File> = dir.listFiles { f -> NAME.matches(f.name) }.orEmpty().sortedByDescending { NAME.find(it.name)!!.groupValues[1].toLong() }

    /** Call it before Room opens the file. Null: nothing to do. */
    fun beforeMigration(target: Int): File? {
        if (!file.exists()) return null
        val version = SQLiteDatabase.openDatabase(file.path, null, READ, keepFile).use { it.version }
        return if (version in 1 until target) copy() else null
    }

    /** For the daily work. Null: there is one from today already. */
    fun daily(): File? = if (file.exists() && (copies().firstOrNull()?.let { clock.now() - it.time() in 0 until DAY_MS } != true)) copy() else null

    fun copy(): File {
        check(dir.isDirectory || dir.mkdirs()) { "cannot create $dir" }
        val number = maxOf(clock.now(), (copies().firstOrNull()?.time() ?: 0) + 1)
        val part = File(dir, "part.tmp").also { SQLiteDatabase.deleteDatabase(it) }
        SQLiteDatabase.openDatabase(part.path, null, SQLiteDatabase.CREATE_IF_NECESSARY or SQLiteDatabase.NO_LOCALIZED_COLLATORS, keepFile).use { to ->
            to.execSQL("ATTACH DATABASE ? AS src", arrayOf(file.path))
            to.beginTransaction()
            try {
                copyAll(to)
                to.setTransactionSuccessful()
            } finally {
                to.endTransaction()
            }
            to.version = to.text("PRAGMA src.user_version").toInt()
            to.execSQL("DETACH DATABASE src")
        }
        check(isSound(part)) { "the copy is not sound" }
        val done = File(dir, "user-$number.db")
        check(part.renameTo(done)) { "cannot name $done" }
        copies().drop(KEPT).forEach { SQLiteDatabase.deleteDatabase(it) }
        return done
    }

    private fun copyAll(to: SQLiteDatabase) {
        val made = to.rawQuery("SELECT type, name, sql FROM src.sqlite_master WHERE name NOT LIKE 'sqlite_%' AND name <> 'android_metadata' AND sql IS NOT NULL", null).use { c ->
            buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.getString(2))) }
        }
        made.filter { it.first == "table" }.forEach { (_, name, sql) ->
            to.execSQL(sql)
            to.execSQL("INSERT INTO main.`$name` SELECT * FROM src.`$name`")
        }
        // The counters of the automatic ids, or a deleted id would be given again.
        if (to.text("SELECT COUNT(*) FROM src.sqlite_master WHERE name = 'sqlite_sequence'") != "0") {
            to.execSQL("DELETE FROM main.sqlite_sequence")
            to.execSQL("INSERT INTO main.sqlite_sequence SELECT * FROM src.sqlite_sequence")
        }
        // Triggers last: they would speak during the copy.
        for (type in listOf("index", "trigger")) made.filter { it.first == type }.forEach { to.execSQL(it.third) }
    }

    /**
     * Puts the newest sound copy that this version of the app can read at the place of [target], which must not exist.
     * The copy itself stays. Null when there is none.
     */
    fun restoreInto(target: File, version: Int): File? {
        check(!target.exists()) { "$target is still there" }
        val copy = copies().firstOrNull { isSound(it) && versionOf(it) in 1..version } ?: return null
        val part = File(target.path + ".tmp")
        copy.copyTo(part, overwrite = true)
        check(part.renameTo(target)) { "cannot put $copy back" }
        return copy
    }

    private fun versionOf(f: File) = SQLiteDatabase.openDatabase(f.path, null, READ, keepFile).use { it.version }

    private fun isSound(f: File): Boolean = try {
        SQLiteDatabase.openDatabase(f.path, null, READ, keepFile).use { it.text("PRAGMA quick_check(1)") == "ok" }
    } catch (e: SQLiteException) {
        false
    }

    private fun File.time() = NAME.find(name)!!.groupValues[1].toLong()
    private fun SQLiteDatabase.text(sql: String) = rawQuery(sql, null).use { it.moveToFirst(); it.getString(0) }

    companion object {
        const val KEPT = 3
        private const val DAY_MS = 86_400_000L
        private const val READ = SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
        private val NAME = Regex("user-(\\d+)\\.db")
    }
}
