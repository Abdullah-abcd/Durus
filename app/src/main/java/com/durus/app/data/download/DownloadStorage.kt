package com.durus.app.data.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.OutputStream

/**
 * Where downloads are written, well organised: <folder>/<Scholar>/<Channel>/<Title> [id].m4a (+ .jpg, .vtt).
 * Default folder: Download/Durus. The user can pick another folder in Settings.
 */
class DownloadStorage(private val context: Context) {
    class Target(val uri: Uri, val stream: OutputStream)

    /**
     * [treeUri]: folder picked by the user, or null for the default Download/Durus folder.
     * [partial]: not whole yet, hidden or named ".part" until [finish].
     */
    fun create(treeUri: String?, subFolders: List<String>, fileName: String, mime: String, partial: Boolean = false): Target {
        val folders = subFolders.map(::clean)
        val name = clean(fileName)
        if (treeUri != null) {
            // The same folder may have been chosen in the real app: the trial app keeps to a folder of its own.
            @Suppress("NAME_SHADOWING") val folders = if (com.durus.app.core.Apercu.on) listOf(com.durus.app.core.Apercu.folder) + folders else folders
            var dir = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: error("Folder not available")
            for (f in folders) dir = dir.findFile(f)?.takeIf { it.isDirectory } ?: dir.createDirectory(f) ?: error("Cannot create $f")
            dir.findFile(name)?.delete()
            if (partial) dir.findFile(name + PART)?.delete()
            val file = (if (partial) dir.createFile("application/octet-stream", name + PART) else dir.createFile(mime, name))
                ?: error("Cannot create $name")
            return Target(file.uri, context.contentResolver.openOutputStream(file.uri)!!)
        }
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, (listOf(Environment.DIRECTORY_DOWNLOADS, com.durus.app.core.Apercu.folder) + folders).joinToString("/"))
                if (partial) put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("Cannot save")
            return Target(uri, context.contentResolver.openOutputStream(uri)!!)
        }
        // Android 8-9: the app's own folder (no permission needed).
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), (listOf(com.durus.app.core.Apercu.folder) + folders).joinToString("/"))
        dir.mkdirs()
        val file = File(dir, if (partial) name + PART else name)
        return Target(Uri.fromFile(file), file.outputStream())
    }

    /** Opens a half-downloaded file to write from exactly [position]; anything after it is cut. */
    fun openAt(uri: String, position: Long): OutputStream {
        val u = Uri.parse(uri)
        if (u.scheme == "file") {
            val out = java.io.FileOutputStream(File(u.path!!), true)
            return try { out.apply { channel.truncate(position) } } catch (e: java.io.IOException) { out.close(); throw e }
        }
        val fd = context.contentResolver.openFileDescriptor(u, "rw") ?: error("Cannot reopen $uri")
        val out = android.os.ParcelFileDescriptor.AutoCloseOutputStream(fd)
        try {
            out.channel.truncate(position)
            out.channel.position(position)
            return out
        } catch (e: java.io.IOException) {
            out.close()
        }
        // Some folders (cloud) cannot be written in the middle: only at the end, if the end is the right place.
        if (position == 0L) return context.contentResolver.openOutputStream(u, "wt") ?: error("Cannot reopen $uri")
        if (size(uri) != position) throw java.io.IOException("Cannot continue at $position")
        return context.contentResolver.openOutputStream(u, "wa") ?: error("Cannot reopen $uri")
    }

    /** The file is whole: gives it its final name. Returns its address (it may change). */
    fun finish(uri: String): String {
        val u = Uri.parse(uri)
        if (u.scheme == "file") {
            val f = File(u.path!!)
            if (!f.name.endsWith(PART)) return uri
            val final = File(f.path.removeSuffix(PART))
            return if (f.renameTo(final)) Uri.fromFile(final).toString() else uri
        }
        if (u.authority == MediaStore.AUTHORITY) {
            // Not caught: Android deletes a file left "pending" after a week, so this must work or be tried again.
            if (Build.VERSION.SDK_INT >= 29) context.contentResolver.update(u,
                ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            return uri
        }
        // The folder does not allow it: the lesson is whole and plays all the same.
        return runCatching {
            val name = DocumentFile.fromSingleUri(context, u)?.name
            if (name == null || !name.endsWith(PART)) uri
            else android.provider.DocumentsContract.renameDocument(context.contentResolver, u, name.removeSuffix(PART))?.toString() ?: uri
        }.getOrDefault(uri)
    }

    /** Current size of a saved file, or null if unknown. */
    fun size(uri: String): Long? = runCatching {
        val u = Uri.parse(uri)
        if (u.scheme == "file") File(u.path!!).takeIf { it.exists() }?.length()
        else context.contentResolver.openFileDescriptor(u, "r")?.use { it.statSize }?.takeIf { it >= 0 }
    }.getOrNull()

    /** False only when we are sure: the file was deleted, or its folder is no longer open to us. */
    fun exists(uri: String): Boolean {
        val u = Uri.parse(uri)
        if (u.scheme == "file") return File(u.path!!).exists()
        return try {
            context.contentResolver.openFileDescriptor(u, "r")?.use { true } ?: false
        } catch (e: java.io.FileNotFoundException) { false
        } catch (e: SecurityException) { false
        } catch (e: IllegalArgumentException) { false
        } catch (e: Exception) { true }
    }

    fun delete(uri: String?) {
        if (uri == null) return
        runCatching {
            val u = Uri.parse(uri)
            if (u.scheme == "file") File(u.path!!).delete() else context.contentResolver.delete(u, null, null)
        }
    }

    /** Names safe for every file system. */
    private fun clean(s: String) = s.replace(Regex("[\\\\/:*?\"<>|\\n\\r\\t]"), " ").trim().take(80).ifEmpty { "_" }

    private companion object { const val PART = ".part" }
}
