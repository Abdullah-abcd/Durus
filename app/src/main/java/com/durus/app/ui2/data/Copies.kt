package com.durus.app.ui2.data

import android.content.Context
import android.net.Uri
import com.durus.app.core.orReport
import com.durus.app.data.backup.UserExport
import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.userdb.UserDb
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** « Enregistrer une copie », « Reprendre une copie »: one file, where the person wants it. */
class Copies(private val context: Context, private val user: Flow<UserDb?>, private val settings: SettingsStore) {
    private fun export(db: UserDb) = UserExport(db, settings, File(context.filesDir, "cards"))

    /** Made whole in the phone first: never half a copy in the chosen file. */
    suspend fun save(to: Uri, now: Long): Boolean = withContext(Dispatchers.IO) {
        outcome("copy_save") {
            val db = checkNotNull(user.first()) { "no user.db" }
            val whole = File.createTempFile("copy", ".zip", context.cacheDir)
            try {
                whole.outputStream().use { export(db).write(it, now).orThrow() }
                checkNotNull(context.contentResolver.openOutputStream(to, "wt")) { "cannot write there" }.use { out -> whole.inputStream().use { it.copyTo(out) } }
            } finally {
                whole.delete()
            }
        }.orReport() != null
    }

    /** Adds, never replaces. */
    suspend fun restore(from: Uri): Boolean = withContext(Dispatchers.IO) {
        outcome("copy_restore") {
            val db = checkNotNull(user.first()) { "no user.db" }
            checkNotNull(context.contentResolver.openInputStream(from)) { "cannot read it" }.use { export(db).read(it, mapOf(ChoiceStore.NAME to ChoiceStore::merge)).orThrow() }
        }.orReport() != null
    }

    private fun <T> Outcome<T>.orThrow(): T = when (this) {
        is Outcome.Ok -> value
        is Outcome.Fail -> error("${cause.kind}: ${cause.message ?: cause.error}")
    }
}
