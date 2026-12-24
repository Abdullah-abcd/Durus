package com.durus.app.data

import com.durus.app.core.orReport
import com.durus.app.data.catalogdb.RoomCatalog
import com.durus.core.catalog.Catalog
import com.durus.core.catalog.CatalogJson
import com.durus.core.catalog.CatalogSource
import com.durus.core.catalog.Channel
import com.durus.core.catalog.Compilation
import com.durus.core.catalog.ExtractId
import com.durus.core.catalog.PreparedCompilations
import com.durus.core.catalog.Video
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A place where reviewed compilations come from. Both are signed: the catalogue by its key, the app by its own. */
interface CompilationSource {
    suspend fun all(): List<Compilation>
    /** What [Catalog.authorize] reads to allow one extract. */
    val catalog: CatalogSource
}

/**
 * The compilations of the app: those of the published catalogue as soon as it has some, those that came with the app until then. Never
 * both: a compilation that the catalogue takes away is gone.
 */
class Compilations(private val published: () -> CompilationSource?, private val withTheApp: CompilationSource) {
    private suspend fun source(): CompilationSource = published()?.takeIf { it.all().isNotEmpty() } ?: withTheApp

    /** Not on the main thread. The names of the scholars that the catalogue does not carry are those of the same extract in the app. */
    suspend fun all(): List<Compilation> {
        val here = source()
        if (here === withTheApp) return here.all()
        val names = withTheApp.all().flatMap { it.segments }.associate { Triple(it.v, it.s, it.e) to it.scholar }
        return here.all().map { c -> c.copy(segments = c.segments.map { s -> if (s.scholar != null) s else s.copy(scholar = names[Triple(s.v, s.s, s.e)]) }) }
    }

    suspend fun get(id: String): Compilation? = all().firstOrNull { it.id == id }

    /** Permission to play one extract, from the list as it is now: moved or changed since, it is refused. */
    suspend fun authorize(extract: ExtractId) = when (val answer = Catalog(source().catalog).authorize(extract.compilation, extract.index)) {
        is Outcome.Ok -> if (answer.value.extract == extract) answer else Outcome.Fail(com.durus.core.util.Failure(Catalog.NOT_ALLOWED, "$extract is not in the list any more"))
        is Outcome.Fail -> answer
    }

    companion object { val None = Compilations({ null }, InTheApp { null }) }
}

class InTheCatalogue(private val db: com.durus.app.data.catalogdb.CatalogDb) : CompilationSource {
    override val catalog = RoomCatalog(db)
    override suspend fun all(): List<Compilation> = withContext(Dispatchers.IO) { db.catalog().compilations().first().mapNotNull { catalog.compilation(it.id) } }
}

/** `assets/compilations.json`: a copy of the file prepared by hand and listened to. [read] gives its text; null: no such file. */
class InTheApp(private val read: () -> String?) : CompilationSource {
    private val one = Mutex()
    private var kept: List<Compilation>? = null

    override suspend fun all(): List<Compilation> = one.withLock {
        kept ?: withContext(Dispatchers.IO) {
            outcome("compilations") { read()?.let { CatalogJson.format.decodeFromString(PreparedCompilations.serializer(), it).toFile(emptyList()).compilations } }.orReport()
        }.orEmpty().filter { c -> c.segments.isNotEmpty() && c.segments.indices.all { i -> ExtractId.of(ExtractId.of(c, i).toString()) != null } }.also { kept = it }
    }

    override val catalog = object : CatalogSource {
        override suspend fun channel(id: String): Channel? = null
        // Outside its compilation, none of these videos is allowed by this file.
        override suspend fun video(id: String): Video? = null
        override suspend fun extraVideo(id: String): Video? = null
        override suspend fun compilation(id: String): Compilation? = all().firstOrNull { it.id == id }
    }
}
