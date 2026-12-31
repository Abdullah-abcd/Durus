package com.durus.app.data

import android.content.Context
import com.durus.app.data.legacy.LegacyImporter
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.data.repo.UserLibrary
import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.userdb.ProgressWriter
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.UserDbOpener
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import java.io.File
import kotlinx.coroutines.CoroutineScope

/** `user.db`, open and up to date with the old database. New screens read [db]`.user()` and write the places with [progress]. */
class UserData(val db: UserDb, val progress: ProgressWriter)

/**
 * The step from the old database to `user.db`, at each start of the app, behind the screens. Whatever fails here, the app works
 * on the old database as before, the failure is reported, and the next start tries again.
 */
class UserDataStart(
    private val context: Context,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val settings: SettingsStore,
    private val fileExists: (String) -> Boolean,
    private val channelIdOf: (url: String) -> String?,
    private val onError: (Failure) -> Unit,
    private val opener: UserDbOpener = UserDbOpener(context, clock, onError),
    private val old: File = context.getDatabasePath("durus.db"),
    /** For the tests: called inside the transaction of the import. */
    private val inTransaction: (String) -> Unit = {},
) {
    val backup get() = opener.backup

    /** Null: [library] stays on the old database. */
    suspend fun open(library: LibraryRepository): UserData? {
        val db = when (val opened = opener.open()) {
            is Outcome.Ok -> opened.value
            is Outcome.Fail -> { onError(opened.cause); return null }
        }
        val importer = LegacyImporter(old, db, settings, clock, fileExists, File(context.cacheDir, "legacy"), inTransaction = inTransaction)
        when (val done = importer.run()) {
            is Outcome.Ok -> done.value?.problems?.takeIf { it.isNotEmpty() }?.let { onError(Failure("legacy_import_lines", it.take(20).joinToString("\n"))) }
            is Outcome.Fail -> return give(db, done.cause)
        }
        val progress = ProgressWriter(db, scope, onError)
        val attached = library.attach(UserLibrary(db, progress, channelIdOf)) { importer.run() }
        return if (attached is Outcome.Fail) give(db, attached.cause) else UserData(db, progress)
    }

    private fun give(db: UserDb, cause: Failure): UserData? {
        onError(cause)
        outcome("user_db_close") { db.close() }.orNull()
        return null
    }
}
