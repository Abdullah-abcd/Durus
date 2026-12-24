package com.durus.app.data.userdb

import android.content.Context
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteException
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.durus.app.data.backup.UserBackup
import com.durus.app.data.userdb.schema.*
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Everything the person did. Precious: strict migrations, never made again from nothing (invariant I7).
 * Open it with [UserDbOpener]. Its functions that are not `suspend` must be called away from the main thread: Room refuses.
 */
@Database(
    version = UserDb.VERSION,
    exportSchema = true,
    entities = [
        VideoRefRow::class, ProgressRow::class, JournalRow::class, ListCtxRow::class, ListItemRow::class, PlanRow::class,
        PlanRuleRow::class, SavedRow::class, DownloadRow::class, CardRow::class, ReviewLogRow::class, WordKnownRow::class,
        SignalRow::class, SubTrackRow::class, OutboxRow::class, PlaybackSessionRow::class, ImportStateRow::class,
    ],
)
abstract class UserDb : RoomDatabase() {
    /** ProgressWriter and UserMerger only (ArchitectureTest). To read, use [user]. */
    internal abstract fun progressDao(): ProgressDao
    abstract fun user(): UserDao

    companion object {
        const val VERSION = 3
        const val NAME = "user.db"

        /** One per version, additive only. */
        val MIGRATIONS: Array<Migration> = arrayOf(
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) = db.execSQL("ALTER TABLE `card` ADD COLUMN `fault` TEXT")
            },
            object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) = db.execSQL("ALTER TABLE `review_log` ADD COLUMN `origin` TEXT")
            },
        )
    }
}

/**
 * Rules that SQLite itself keeps, whatever the code does. Room does not know these triggers: they are put back at each
 * opening, so a migration that makes a table again cannot lose them.
 */
internal object Guards : RoomDatabase.Callback() {
    private val triggers = listOf(
        """CREATE TRIGGER IF NOT EXISTS journal_never_less BEFORE UPDATE ON journal
           WHEN NEW.seconds < OLD.seconds OR NEW.day <> OLD.day OR NEW.type <> OLD.type OR NEW.ref <> OLD.ref
           BEGIN SELECT RAISE(ABORT, 'journal: append only'); END""",
        """CREATE TRIGGER IF NOT EXISTS journal_never_deleted BEFORE DELETE ON journal
           BEGIN SELECT RAISE(ABORT, 'journal: append only'); END""",
        """CREATE TRIGGER IF NOT EXISTS plan_one_todo_insert BEFORE INSERT ON plan
           WHEN NEW.state = 'todo' AND EXISTS (SELECT 1 FROM plan WHERE video_id = NEW.video_id AND state = 'todo' AND id <> NEW.id)
           BEGIN SELECT RAISE(ABORT, 'plan: already to do'); END""",
        """CREATE TRIGGER IF NOT EXISTS plan_one_todo_update BEFORE UPDATE ON plan
           WHEN NEW.state = 'todo' AND EXISTS (SELECT 1 FROM plan WHERE video_id = NEW.video_id AND state = 'todo' AND id <> NEW.id)
           BEGIN SELECT RAISE(ABORT, 'plan: already to do'); END""",
    )

    override fun onOpen(db: SupportSQLiteDatabase) = triggers.forEach(db::execSQL)
}

/**
 * `runInTransaction` that keeps the real error. On a full phone SQLite undoes the transaction by itself; Android then tries to
 * undo it again, and that second error ("no transaction is active") hides the first one.
 */
internal fun RoomDatabase.transaction(block: () -> Unit) {
    var first: SQLiteException? = null
    try {
        runInTransaction { try { block() } catch (e: SQLiteException) { first = e; throw e } }
    } catch (e: SQLiteException) {
        throw first ?: e
    }
}

/** Android's own answer to a damaged database is to delete it. Here it is only noted: [UserDbOpener] sets the file aside. */
private class KeepDamagedFile(private val damaged: File) : SupportSQLiteOpenHelper.Factory {
    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val room = configuration.callback
        val callback = object : SupportSQLiteOpenHelper.Callback(room.version) {
            override fun onConfigure(db: SupportSQLiteDatabase) = room.onConfigure(db)
            override fun onCreate(db: SupportSQLiteDatabase) = room.onCreate(db)
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = room.onUpgrade(db, oldVersion, newVersion)
            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = room.onDowngrade(db, oldVersion, newVersion)
            override fun onOpen(db: SupportSQLiteDatabase) = room.onOpen(db)
            override fun onCorruption(db: SupportSQLiteDatabase) { damaged.createNewFile() }
        }
        return FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(configuration.context).name(configuration.name).callback(callback).build(),
        )
    }
}

/**
 * Opens `user.db`: copy before a migration, then the migration; a damaged file is set aside (never deleted) and the newest
 * good copy takes its place. Without any copy the database starts empty and LegacyImporter fills it again.
 */
class UserDbOpener(
    private val context: Context,
    private val clock: Clock,
    private val onError: (Failure) -> Unit,
    private val name: String = UserDb.NAME,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val migrations: Array<Migration> = UserDb.MIGRATIONS,
) {
    private val file: File = context.getDatabasePath(name)
    private val damaged = File(file.path + ".damaged")
    val backup = UserBackup(file, File(context.filesDir, "backup"), clock)

    suspend fun open(): Outcome<UserDb> = withContext(io) {
        if (damaged.exists()) replaceDamaged()
        else outcome("user_db_copy") { backup.beforeMigration(UserDb.VERSION) }.reported()
        val first = tryOpen()
        // Only a damaged file is replaced. After a failed migration the file is as it was before: SQLite undid everything.
        if (first is Outcome.Fail && first.cause.isCorruption()) {
            onError(first.cause)
            replaceDamaged()
            tryOpen()
        } else first
    }

    private fun tryOpen(): Outcome<UserDb> {
        val db = build()
        val result = outcome("user_db") { db.openHelper.writableDatabase; db }
        if (result is Outcome.Fail) outcome("user_db_close") { db.close() }.reported()
        return result
    }

    private fun build(): UserDb = Room.databaseBuilder(context, UserDb::class.java, name)
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .openHelperFactory(KeepDamagedFile(damaged))
        .addMigrations(*migrations)
        .addCallback(Guards)
        .build()

    private fun replaceDamaged() {
        outcome("user_db_damaged") {
            val aside = File(file.path + ".aside-" + clock.now())
            for (end in listOf("", "-wal", "-journal")) File(file.path + end).let { if (it.exists()) check(it.renameTo(File(aside.path + end))) { "cannot set $it aside" } }
            File(file.path + "-shm").delete()
            val restored = backup.restoreInto(file, UserDb.VERSION)
            damaged.delete()
            onError(Failure("user_db_damaged", if (restored == null) "damaged, no copy" else "damaged, back to ${restored.name}"))
        }.reported()
    }

    private fun Failure.isCorruption() = damaged.exists() || generateSequence(error) { it.cause }.take(8).any { it is SQLiteDatabaseCorruptException }

    private fun Outcome<*>.reported() { if (this is Outcome.Fail) onError(cause) }
}
