package com.durus.app.data.catalogdb

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.durus.core.catalog.CatalogJson
import com.durus.core.catalog.FileRef
import com.durus.core.catalog.Integrity
import com.durus.core.catalog.Manifest
import com.durus.core.catalog.Problem
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.io.File
import java.io.IOException
import java.security.PublicKey
import java.security.cert.CertificateFactory
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** What one visit to the published catalogue gave. In every case but [Installed], the phone keeps what it had. */
sealed interface CatalogVisit {
    /** Nothing is published at these addresses (the branch does not exist yet). Not an error. */
    data object NotPublished : CatalogVisit
    data object UpToDate : CatalogVisit
    /** [version] is in `catalog.db`, or more of its channels are. */
    data class Installed(val version: Long) : CatalogVisit
    /** Not signed by us, damaged, or for a newer version of the app. */
    data class Refused(val problems: List<Problem>) : CatalogVisit
    /** No network, a server that does not answer, a full phone: what was downloaded stays, the next visit goes on from there. */
    data class Later(val cause: Failure) : CatalogVisit
}

/**
 * Brings the catalogue published on the `catalog` branch (§5.4): manifest, signature checked before anything else is asked for,
 * files compared with the signed hashes, then [CatalogStore] validates and switches. Never a request to YouTube.
 */
class CatalogClient(
    private val db: CatalogDb,
    private val store: CatalogStore,
    /** Keeps the marks of the visits; the files are given to [store]. */
    root: File,
    private val key: PublicKey,
    private val appVersion: Int,
    /** Addresses to try in this order, without a final "/". */
    private val addresses: suspend () -> List<String>,
    private val http: () -> OkHttpClient,
    private val batch: Int = 60,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val one = Mutex()
    private val mark = File(root, "etag")

    /**
     * [everything]: all the channels and the pages of the scholars (Wi-Fi). Otherwise only what every screen needs, and the
     * channels of [first], which come first in both cases.
     */
    suspend fun visit(everything: Boolean, first: Set<String> = emptySet()): CatalogVisit = quietly {
        val here = present()
        val answer = manifest(here)
        if (answer is Head.Said) return@quietly answer.visit
        val head = answer as Head.New
        val changed = head.manifest.version != here?.version
        if (changed) {
            install(head, core(head.manifest) + if (everything) head.manifest.files.scholar.values else emptyList())?.let { return@quietly it }
            head.etag?.let { mark.parentFile!!.mkdirs(); mark.writeText("$appVersion\n${head.address}\n$it") }
        }
        val more = channels(head, everything, first)
        when {
            more is More.Stopped -> more.visit
            changed || more == More.Loaded -> CatalogVisit.Installed(head.manifest.version)
            else -> CatalogVisit.UpToDate
        }
    }

    /** For a page the person opens: the videos of these channels, the biographies of these scholars. */
    suspend fun load(channels: Collection<String> = emptyList(), scholars: Collection<String> = emptyList()): CatalogVisit = quietly {
        val here = present() ?: return@quietly CatalogVisit.NotPublished
        val head = Head.New(here, store.accepted(CatalogStore.MANIFEST) ?: return@quietly CatalogVisit.NotPublished, store.accepted(CatalogStore.SIGNATURE)!!, addresses(), null, "")
        val old = db.catalog().channelsToLoad().toSet()
        val refs = channels.filter { it in old }.mapNotNull { here.files.channel[it] } +
            scholars.mapNotNull { id -> here.files.scholar[id]?.takeIf { it.sha256 != db.catalog().scholar(id)?.loadedHash } }
        if (refs.isEmpty()) CatalogVisit.UpToDate else install(head, refs) ?: CatalogVisit.Installed(here.version)
    }

    /** What is in the database. */
    private fun present(): Manifest? = db.catalog().meta(CatalogStore.MANIFEST)?.let { CatalogJson.format.decodeFromString(Manifest.serializer(), it) }

    private suspend fun quietly(work: suspend () -> CatalogVisit): CatalogVisit = withContext(io) {
        one.withLock {
            when (val done = outcome("catalog_visit") { work() }) {
                is Outcome.Ok -> done.value
                is Outcome.Fail -> CatalogVisit.Later(done.cause)
            }
        }
    }

    // ---- the manifest ----

    private sealed interface Head {
        class New(val manifest: Manifest, val bytes: ByteArray, val signature: ByteArray, val from: List<String>, val etag: String?, val address: String) : Head
        class Said(val visit: CatalogVisit) : Head
    }

    private suspend fun manifest(here: Manifest?): Head {
        val all = addresses()
        val marks = if (here != null && mark.exists()) mark.readLines() else emptyList()
        var failure: IOException? = null
        for ((i, address) in all.withIndex()) {
            val etag = marks.takeIf { it.size == 3 && it[0] == appVersion.toString() && it[1] == address }?.get(2)
            try {
                val answer = get("$address/${CatalogStore.MANIFEST}", MANIFEST_LIMIT, etag)
                if (answer.code == 404) return Head.Said(CatalogVisit.NotPublished)
                if (answer.code == 304) {
                    val bytes = store.accepted(CatalogStore.MANIFEST); val signature = store.accepted(CatalogStore.SIGNATURE)
                    if (bytes != null && signature != null) return Head.New(here!!, bytes, signature, all.drop(i), null, address)
                    // The files were erased: asked again without the mark.
                    mark.delete()
                    return manifest(here)
                }
                val signature = get("$address/${CatalogStore.SIGNATURE}", 10_000).also { if (it.code != 200) throw IOException("no signature at $address") }
                if (!Integrity.signed(answer.body, signature.body, key))
                    return Head.Said(CatalogVisit.Refused(listOf(Problem("signature", "the manifest of $address was not signed with the expected key"))))
                val manifest = CatalogJson.format.decodeFromString(Manifest.serializer(), answer.body.decodeToString())
                return when {
                    // A copy that is late (the second address keeps its files for hours).
                    here != null && manifest.version < here.version -> Head.Said(CatalogVisit.UpToDate)
                    manifest.minApp > appVersion -> Head.Said(CatalogVisit.Refused(listOf(Problem("app_too_old", "needs app ${manifest.minApp}, this is $appVersion"))))
                    else -> Head.New(manifest, answer.body, signature.body, all.drop(i), answer.etag, address)
                }
            } catch (e: IOException) {
                failure = e
            }
        }
        throw failure ?: IOException("no address")
    }

    // ---- the files ----

    private fun core(m: Manifest) = m.files.run { listOfNotNull(common, scholars, books, compilations, words, engine, updates) }

    private sealed interface More {
        data object Nothing : More
        data object Loaded : More
        class Stopped(val visit: CatalogVisit) : More
    }

    private suspend fun channels(head: Head.New, everything: Boolean, first: Set<String>): More {
        val wanted = db.catalog().channelsToLoad().filter { everything || it in first }.sortedByDescending { it in first }
        val pages = if (!everything) emptyList() else head.manifest.files.scholar.values.filter { !store.has(it.path) }
        val refs = wanted.mapNotNull { head.manifest.files.channel[it] } + pages
        for (part in refs.chunked(batch)) install(head, part)?.let { return More.Stopped(it) }
        return if (refs.isEmpty()) More.Nothing else More.Loaded
    }

    /** Downloads what is not here yet, then gives everything to [store]. Null: done. */
    private suspend fun install(head: Head.New, refs: List<FileRef>): CatalogVisit? {
        val dir = store.staging(head.manifest.version).also { check(it.isDirectory || it.mkdirs()) { "cannot create $it" } }
        val limit = Semaphore(4)
        coroutineScope { refs.filter { !store.has(it.path) }.map { ref -> async { limit.withPermit { download(head, ref, dir) } } }.awaitAll() }
        File(dir, CatalogStore.SIGNATURE).writeBytes(head.signature)
        File(dir, CatalogStore.MANIFEST).writeBytes(head.bytes)
        return when (val done = store.install(dir)) {
            is Outcome.Fail -> CatalogVisit.Later(done.cause)
            is Outcome.Ok -> when (val install = done.value) {
                is Install.Done -> null
                // Downloaded again next time: a file could be good on the server and bad here.
                is Install.Refused -> { dir.deleteRecursively(); CatalogVisit.Refused(install.problems) }
            }
        }
    }

    private suspend fun download(head: Head.New, ref: FileRef, dir: File) {
        val file = File(dir, ref.path)
        // Left by a visit that was cut.
        if (file.isFile && file.length() == ref.bytes && Integrity.sha256(file.readBytes()) == ref.sha256) return
        val failure = AtomicReference<IOException>()
        for (address in head.from) try {
            val answer = get("$address/${ref.path}", ref.bytes)
            if (answer.code != 200 || Integrity.sha256(answer.body) != ref.sha256) throw IOException("${ref.path} at $address: ${answer.code}, ${answer.body.size} bytes")
            file.parentFile!!.mkdirs()
            val part = File(file.path + ".part")
            part.writeBytes(answer.body)
            if (!part.renameTo(file)) throw IOException("cannot name $file")
            return
        } catch (e: IOException) {
            failure.set(e)
        }
        throw failure.get() ?: IOException("no address")
    }

    private class Answer(val code: Int, val body: ByteArray, val etag: String?)

    /** 200 with the whole file, 304 or 404. Anything else is a failure. */
    private suspend fun get(url: String, limit: Long, etag: String? = null): Answer = runInterruptible(io) {
        val request = Request.Builder().url(url).apply { if (etag != null) header("If-None-Match", etag) }.build()
        http().newCall(request).execute().use { r ->
            if (r.code == 304 || r.code == 404) return@use Answer(r.code, ByteArray(0), null)
            if (r.code != 200) throw IOException("HTTP ${r.code} for $url")
            val source = r.body!!.source()
            if (source.request(limit + 1)) throw IOException("$url is longer than $limit bytes")
            Answer(200, source.readByteArray(), r.header("ETag"))
        }
    }

    companion object {
        private const val MANIFEST_LIMIT = 5_000_000L

        /** GitHub, then its public copy. */
        fun addresses(repo: String) = listOf("https://raw.githubusercontent.com/$repo/catalog", "https://cdn.jsdelivr.net/gh/$repo@catalog")

        /** The catalogue is signed with the key that signs the app: the one of the app installed on this phone. */
        @Suppress("DEPRECATION")
        fun keyOfThisApp(context: Context): PublicKey {
            val packages = context.packageManager
            val signature = if (Build.VERSION.SDK_INT >= 28) packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo!!.apkContentsSigners.first()
                else packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures!!.first()
            return CertificateFactory.getInstance("X.509").generateCertificate(signature.toByteArray().inputStream()).publicKey
        }
    }
}
