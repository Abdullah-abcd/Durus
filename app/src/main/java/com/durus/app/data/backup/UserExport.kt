package com.durus.app.data.backup

import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.userdb.UserBundle
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.UserMerger
import com.durus.app.data.userdb.transaction
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** `user.json` in the exported zip. [format] only goes up when an older app could no longer understand the file. */
@Serializable
data class ExportFile(val format: Int, val exportedAt: Long, val user: UserBundle, val settings: Map<String, String> = emptyMap())

/**
 * The export by hand (§4.6): `user.json` + the pictures and sounds of the cards. The import merges, it never replaces.
 * The downloads stay out: they are files of this phone.
 */
class UserExport(
    private val db: UserDb,
    private val settings: SettingsStore,
    /** Where the pictures and sounds of the cards are; `image_path` and `audio_path` are names inside it. */
    private val media: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun write(to: OutputStream, now: Long): Outcome<Unit> = withContext(io) {
        outcome("export") {
            val u = db.user()
            // One after the other: a line written in between is either there or not, and a later import completes it.
            val user = UserBundle(
                u.allVideoRefs().first(), u.progress().first(), u.journal().first(), u.lists().first(), u.allItems(), u.planNow(), u.rulesNow(),
                u.saved().first(), u.cards().first(), u.reviews().first(), u.words().first(), u.signals().first(),
            )
            ZipOutputStream(to).use { zip ->
                zip.putNextEntry(ZipEntry(USER))
                zip.write(json.encodeToString(ExportFile.serializer(), ExportFile(FORMAT, now, user, settings.all().filterKeys(::ofPerson))).toByteArray())
                zip.closeEntry()
                for (name in user.cards.flatMap { listOfNotNull(it.imagePath, it.audioPath) }.distinct()) {
                    val file = mediaFile(name)?.takeIf { it.isFile } ?: continue
                    zip.putNextEntry(ZipEntry(MEDIA + name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    /** All or nothing for the database; a file already there is not replaced. */
    suspend fun read(from: InputStream, /** For a setting that is in both: here, in the file. Otherwise the one here stays. */ merge: Map<String, (String, String) -> String> = emptyMap()): Outcome<Int> = withContext(io) {
        outcome("import") {
            var file: ExportFile? = null
            ZipInputStream(from).use { zip ->
                for (entry in generateSequence { zip.nextEntry }) when {
                    entry.name == USER -> file = json.decodeFromString(ExportFile.serializer(), zip.readBytes().decodeToString())
                    entry.name.startsWith(MEDIA) && !entry.isDirectory -> mediaFile(entry.name.removePrefix(MEDIA))?.let { save(zip, it) }
                }
            }
            val export = checkNotNull(file) { "no $USER in this file" }
            check(export.format <= FORMAT) { "format ${export.format}: made by a newer version" }
            db.transaction { UserMerger(db).merge(export.user) }
            merge.forEach { (name, how) -> export.settings[name]?.let { new -> settings.changeText(name) { old -> if (old == null) new else how(old, new) } } }
            settings.addMissing(export.settings.filterKeys(::ofPerson))
            export.user.rows
        }
    }

    private fun save(from: InputStream, to: File) {
        if (to.exists()) return
        to.parentFile!!.mkdirs()
        val part = File(to.path + ".tmp")
        part.outputStream().use { from.copyTo(it) }
        check(part.renameTo(to)) { "cannot name $to" }
    }

    /** Null for a name that would leave the folder ("../"). */
    private fun mediaFile(name: String): File? = File(media, name).takeIf { it.canonicalFile.startsWith(media.canonicalFile) && it.canonicalFile != media.canonicalFile }

    companion object {
        const val FORMAT = 1
        private const val USER = "user.json"
        private const val MEDIA = "media/"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        /** What belongs to this phone or to its version does not travel. */
        private fun ofPerson(name: String) = !name.startsWith("imported:") && !name.startsWith("followed:") && name !in setOf("download_folder", "last_version", "seen_version", "trial_versions", "shell")
    }
}
