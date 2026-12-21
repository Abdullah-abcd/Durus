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

    /** [treeUri]: folder picked by the user, or null for the default Download/Durus folder. */
    fun create(treeUri: String?, subFolders: List<String>, fileName: String, mime: String): Target {
        val folders = subFolders.map(::clean)
        val name = clean(fileName)
        if (treeUri != null) {
            var dir = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: error("Folder not available")
            for (f in folders) dir = dir.findFile(f)?.takeIf { it.isDirectory } ?: dir.createDirectory(f) ?: error("Cannot create $f")
            dir.findFile(name)?.delete()
            val file = dir.createFile(mime, name) ?: error("Cannot create $name")
            return Target(file.uri, context.contentResolver.openOutputStream(file.uri)!!)
        }
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, (listOf(Environment.DIRECTORY_DOWNLOADS, "Durus") + folders).joinToString("/"))
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("Cannot save")
            return Target(uri, context.contentResolver.openOutputStream(uri)!!)
        }
        // Android 8-9: the app's own folder (no permission needed).
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), (listOf("Durus") + folders).joinToString("/"))
        dir.mkdirs()
        val file = File(dir, name)
        return Target(Uri.fromFile(file), file.outputStream())
    }

    /** Reopens a half-downloaded file to continue where it stopped. */
    fun openAppend(uri: String): OutputStream {
        val u = Uri.parse(uri)
        return if (u.scheme == "file") java.io.FileOutputStream(File(u.path!!), true)
        else context.contentResolver.openOutputStream(u, "wa") ?: error("Cannot reopen $uri")
    }

    /** Current size of a saved file, or null if unknown. */
    fun size(uri: String): Long? = runCatching {
        val u = Uri.parse(uri)
        if (u.scheme == "file") File(u.path!!).length()
        else context.contentResolver.openFileDescriptor(u, "r")?.use { it.statSize }?.takeIf { it >= 0 }
    }.getOrNull()

    fun delete(uri: String?) {
        if (uri == null) return
        runCatching {
            val u = Uri.parse(uri)
            if (u.scheme == "file") File(u.path!!).delete() else context.contentResolver.delete(u, null, null)
        }
    }

    /** Names safe for every file system. */
    private fun clean(s: String) = s.replace(Regex("[\\\\/:*?\"<>|\\n\\r\\t]"), " ").trim().take(80).ifEmpty { "_" }
}
