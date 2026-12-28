package com.durus.app.data.catalogdb

import com.durus.core.catalog.CatalogJson
import com.durus.core.catalog.Manifest
import com.durus.core.util.Outcome
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * The catalogue carried inside the trial app (nothing is published yet), installed by the same checks as a downloaded one:
 * signed with the key of this app. Null: this version, or a newer one, is already there.
 */
object CarriedCatalogue {
    const val ASSET = "catalogue.zip"

    suspend fun install(store: CatalogStore, zip: () -> InputStream): Outcome<Install>? {
        val version = zip().use { stream ->
            entries(stream) { name, data -> if (name == CatalogStore.MANIFEST) CatalogJson.format.decodeFromString(Manifest.serializer(), data.readBytes().decodeToString()).version else null }
        } ?: return null
        val here = store.accepted(CatalogStore.MANIFEST)?.let { CatalogJson.format.decodeFromString(Manifest.serializer(), it.decodeToString()).version }
        if (here != null && here >= version) return null
        val folder = store.staging(version)
        folder.deleteRecursively()
        zip().use { stream ->
            entries<Unit>(stream) { name, data ->
                val file = File(folder, name)
                require(file.canonicalPath.startsWith(folder.canonicalPath + File.separator)) { "outside: $name" }
                file.parentFile!!.mkdirs()
                file.outputStream().use { data.copyTo(it) }
                null
            }
        }
        return store.install(folder).also { folder.deleteRecursively() }
    }

    /** Each file of the zip, until [use] answers something. */
    private fun <T> entries(stream: InputStream, use: (String, InputStream) -> T?): T? {
        val zip = ZipInputStream(stream)
        while (true) {
            val entry = zip.nextEntry ?: return null
            if (!entry.isDirectory) use(entry.name, zip)?.let { return it }
        }
    }
}
