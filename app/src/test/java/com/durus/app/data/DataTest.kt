package com.durus.app.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.durus.app.core.BackgroundErrors
import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.UserDbOpener
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real SQLite and real files, on the JVM. The tests run on the "main thread" of Android: Room refuses it, as on a phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
abstract class DataTest {
    protected val context: Context = ApplicationProvider.getApplicationContext()
    protected var now = 1_790_000_000_000L
    protected val clock = Clock { now }
    protected val errors = CopyOnWriteArrayList<Failure>()
    protected val scope: CoroutineScope = BackgroundErrors.scope(Dispatchers.IO)
    private val opened = ArrayList<UserDb>()

    @After fun closeAll() { scope.cancel(); opened.forEach { it.close() } }

    protected fun opener(name: String = UserDb.NAME) = UserDbOpener(context, clock, { errors += it }, name)

    protected fun openUser(name: String = UserDb.NAME): UserDb = runBlocking { opener(name).open().value() }.also { opened += it }

    protected fun settings(name: String = "settings"): SettingsStore = SettingsStore(
        androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = scope) { File(context.filesDir, "$name.preferences_pb") },
    ) { "fr" }

    protected fun <T> io(block: suspend CoroutineScope.() -> T): T = runBlocking(Dispatchers.IO, block)

    /** Every line of every table, to compare two databases. */
    protected fun dump(db: UserDb): Map<String, List<String>> = io { dump(db.openHelper.readableDatabase) }

    protected fun dump(db: androidx.sqlite.db.SupportSQLiteDatabase): Map<String, List<String>> {
        val tables = db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT IN ('android_metadata', 'room_table_modification_log')")
            .use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
        return tables.associateWith { t ->
            db.query("SELECT * FROM `$t`").use { c -> buildList { while (c.moveToNext()) add((0 until c.columnCount).joinToString("|") { if (c.getType(it) == android.database.Cursor.FIELD_TYPE_BLOB) c.getBlob(it).contentHashCode().toString() else c.getString(it) ?: "null" }) } }.sorted()
        }
    }

    /** What stays on the disk when the app is killed now: the files as they are, transaction open or not. */
    protected fun copyAsKilled(from: String, to: String) {
        for (end in listOf("", "-wal")) context.getDatabasePath(from + end).let { if (it.exists()) it.copyTo(context.getDatabasePath(to + end), overwrite = true) }
    }

    protected fun rawOpen(file: File): SQLiteDatabase {
        file.parentFile!!.mkdirs()
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.CREATE_IF_NECESSARY or SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING)
    }

    protected fun <T> Outcome<T>.value(): T = when (this) {
        is Outcome.Ok -> value
        is Outcome.Fail -> throw AssertionError("${cause.kind}: ${cause.message}", cause.error)
    }
}
