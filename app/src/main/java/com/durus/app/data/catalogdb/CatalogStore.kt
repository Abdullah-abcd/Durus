package com.durus.app.data.catalogdb

import com.durus.app.data.userdb.transaction
import com.durus.core.catalog.CatalogFiles
import com.durus.core.catalog.CatalogJson
import com.durus.core.catalog.CatalogLimits
import com.durus.core.catalog.CatalogSource
import com.durus.core.catalog.CatalogValidator
import com.durus.core.catalog.Channel
import com.durus.core.catalog.CommonFile
import com.durus.core.catalog.Compilation
import com.durus.core.catalog.CompilationsFile
import com.durus.core.catalog.DirectoryFiles
import com.durus.core.catalog.Manifest
import com.durus.core.catalog.Photo
import com.durus.core.catalog.Problem
import com.durus.core.catalog.Proof
import com.durus.core.catalog.ScholarFile
import com.durus.core.catalog.Segment
import com.durus.core.catalog.Validation
import com.durus.core.catalog.Video
import com.durus.core.catalog.WordsFile
import com.durus.core.text.TextNorm
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import com.durus.core.words.ArabicForm
import com.durus.core.words.Lemma
import com.durus.core.words.Lexicon
import java.io.File
import java.security.PublicKey
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

sealed interface Install {
    /** [missing]: files named by the manifest whose content is not on the phone yet. */
    data class Done(val manifest: Manifest, val missing: List<String>) : Install
    /** The catalogue before is untouched. */
    data class Refused(val problems: List<Problem>) : Install
}

/**
 * Puts a downloaded version into `catalog.db` (§5.4): validation, loading and switch in ONE transaction, so that a refusal, an
 * error or the death of the app in the middle leaves the version before, whole (invariant I6). The accepted files stay in
 * [good]: a database made again ([reload]) needs no network.
 *
 * The client writes `manifest.json`, `manifest.sig` and the files it wants to [staging], then calls [install]. Later it can put
 * more files of the same version there (other channels) and call [install] again.
 */
class CatalogStore(
    private val db: CatalogDb,
    private val root: File,
    private val key: PublicKey,
    private val appVersion: Int,
    limits: CatalogLimits = CatalogLimits(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** For the tests: called inside the transaction. */
    private val inTransaction: (String) -> Unit = {},
) {
    private val validator = CatalogValidator(limits)
    private val one = Mutex()
    private val good = File(root, "good")

    fun staging(version: Long) = File(root, "staging/$version")

    /** Accepted before, and still on the phone. */
    fun has(path: String) = File(good, path).isFile

    fun accepted(path: String): ByteArray? = File(good, path).takeIf { it.isFile }?.readBytes()

    suspend fun install(from: File): Outcome<Install> = withContext(io) { one.withLock { outcome("catalog") { load(from) } } }

    /** When the database is empty though a version had been accepted. Null: nothing to do. */
    suspend fun reload(): Outcome<Install?> = withContext(io) {
        one.withLock { outcome("catalog") { if (db.catalog().meta(VERSION) == null && File(good, MANIFEST).exists()) load(good) else null } }
    }

    private class RefusedVersion(val problems: List<Problem>) : RuntimeException(problems.joinToString("; "))

    private fun load(from: File): Install {
        val text = File(from, MANIFEST).takeIf { it.isFile && it.length() < 20_000_000 }?.readBytes() ?: return Install.Refused(listOf(Problem("missing", MANIFEST)))
        val before = db.catalog().meta(MANIFEST)
        // The same version again brings more files. Any other file with the same number is refused by the validator.
        val previous = before?.takeIf { it != text.decodeToString() }?.let { CatalogJson.format.decodeFromString(Manifest.serializer(), it) }
        val files = Files(from)
        val done = try {
            var result: Install.Done? = null
            db.transaction {
                val loaded = HashSet<String>()
                val found = validator.onPhone(files, previous, key, appVersion) { channel, videos ->
                    putChannel(channel, videos)
                    loaded += channel
                    inTransaction("channel")
                }
                when (found) {
                    is Validation.Refused -> throw RefusedVersion(found.problems)
                    is Validation.Accepted -> result = Install.Done(found.manifest, switch(found, loaded, files, text.decodeToString()))
                }
                inTransaction("end")
            }
            result!!
        } catch (e: RefusedVersion) {
            return Install.Refused(e.problems)
        }
        if (from != good) keep(from, done.manifest)
        return done
    }

    /** The files just downloaded; and those accepted before, except what the database already holds. */
    private inner class Files(private val from: File) : CatalogFiles {
        private val fresh = DirectoryFiles(from)
        private val old = DirectoryFiles(good)
        private val hashes = db.loader().loadedChannels().mapNotNull { it.hash }.toSet() +
            db.loader().allScholars().mapNotNull { it.loadedHash } + setOfNotNull(db.catalog().meta(WORDS))
        private val here = hashes.mapTo(HashSet()) { it.take(8) }

        override fun read(path: String, limit: Int): ByteArray? {
            if (path == MANIFEST || path == SIGNATURE) return fresh.read(path, limit)
            val big = path.startsWith("ch/") || path.startsWith("s/") || path.startsWith("words.")
            if (big && path.removeSuffix(".json.gz").substringAfterLast('.') in here) return null
            return fresh.read(path, limit) ?: old.read(path, limit)
        }
    }

    // ---- inside the transaction ----

    private fun putChannel(id: String, videos: List<Video>) {
        val to = db.loader()
        to.deleteSubjectsOf(id)
        to.deleteVideosOf(id)
        // A video that was in another channel, or outside the list, until now.
        videos.map { it.id }.chunked(500).flatMap(to::present).forEach { to.deleteSubjectsOfVideo(it); to.deleteVideo(it) }
        putVideos(videos, extra = false)
    }

    private fun putVideos(videos: List<Video>, extra: Boolean) {
        for (part in videos.chunked(500)) {
            db.loader().videos(part.map { it.toRow(extra) })
            if (!extra) db.loader().videoSubjects(part.flatMap { v -> v.subjects.map { VideoSubjectRow(it, v.id) } })
        }
    }

    private fun putAbsent(videos: List<Video>, extra: Boolean) {
        val there = videos.map { it.id }.chunked(500).flatMap(db.loader()::present).toSet()
        putVideos(videos.filter { it.id !in there && it.channel != null }.distinctBy { it.id }, extra)
    }

    /** Everything except the videos of the channels. Returns what is still missing. */
    private fun switch(v: Validation.Accepted, loaded: Set<String>, files: CatalogFiles, manifest: String): List<String> {
        val to = db.loader()
        val f = v.manifest.files
        val hashes = to.loadedChannels().associate { it.id to it.hash } + loaded.associateWith { f.channel.getValue(it).sha256 }
        putCommon(v.common, f.channel.mapValues { it.value.sha256 }, hashes)
        putScholars(v, files)

        to.clearBooks()
        to.books(v.books.books.mapIndexed { i, b -> BookRow(b.id, i, b.titleAr, b.titleFr, b.titleEn, b.author, b.subject, b.level, b.isbn, json(b.links, LINKS)) })

        val compilations = v.compilations
        if (compilations != null || f.compilations == null) putCompilations(compilations)
        to.deleteOrphanSubjects()
        to.deleteOrphans()
        putAbsent(v.common.videos, extra = false)
        compilations?.let { putAbsent(it.extraVideos, extra = true) }

        val words = v.words
        if (words != null) { putWords(words); to.meta(MetaRow(WORDS, f.words!!.sha256)) }
        else if (f.words == null) { to.clearLemmas(); to.clearForms(); to.clearMeta(WORDS) }

        to.meta(MetaRow(MANIFEST, manifest))
        to.meta(MetaRow(WELCOME, v.common.welcome.orEmpty()))
        v.engine?.let { to.meta(MetaRow("engine", CatalogJson.format.encodeToString(com.durus.core.catalog.EngineFile.serializer(), it))) }
        v.updates?.let { to.meta(MetaRow("updates", CatalogJson.format.encodeToString(com.durus.core.catalog.UpdatesFile.serializer(), it))) }
        to.meta(MetaRow(VERSION, v.manifest.version.toString()))

        val here = (to.loadedChannels().mapNotNull { it.hash } + to.allScholars().mapNotNull { it.loadedHash } + listOfNotNull(db.catalog().meta(WORDS))).mapTo(HashSet()) { it.take(8) }
        return v.missing.filter { it.removeSuffix(".json.gz").substringAfterLast('.') !in here }
    }

    private fun putCommon(c: CommonFile, published: Map<String, String>, loaded: Map<String, String?>) {
        val to = db.loader()
        to.clearChannels(); to.clearChannelScholars(); to.clearSubjects(); to.clearSeries(); to.clearSeriesItems()
        to.channels(c.channels.map { ChannelRow(it.id, it.name, it.nameTranslated, it.avatar, it.official, it.scholar, it.category, strings(it.langs), it.n, published[it.id], loaded[it.id]) })
        to.channelScholars(c.channels.flatMap { ch -> (listOfNotNull(ch.scholar) + ch.scholars).distinct().map { ChannelScholarRow(ch.id, it) } })
        to.subjects(c.subjects.mapIndexed { i, s -> SubjectRow(s.id, i, s.fr, s.en, s.ar, strings(s.near), strings(c.picks[s.id].orEmpty())) })
        to.series(c.series.map { SeriesRow(it.id, it.book, it.channel, it.scholar, it.playlist, it.title, it.items.size) })
        to.seriesItems(c.series.flatMap { s -> s.items.mapIndexedNotNull { i, id -> id?.let { SeriesItemRow(s.id, i + 1, it) } } })
    }

    private fun putScholars(v: Validation.Accepted, files: CatalogFiles) {
        val to = db.loader()
        val old = to.allScholars().associateBy { it.id }
        val pages = v.manifest.files.scholar
        to.clearScholars(); to.clearTeachers()
        to.scholars(v.scholars.scholars.mapIndexed { i, s ->
            val o = old[s.id]
            ScholarRow(
                s.id, i, s.nameFr, s.nameEn, s.nameAr, s.birth, s.death, s.country, s.level, s.photo?.let { json(it, Photo.serializer()) },
                strings(s.specialties), pages[s.id]?.sha256, o?.loadedHash.takeIf { pages[s.id] != null }, o?.bioFr, o?.bioEn, o?.bioAr,
            )
        })
        to.teachers(v.scholars.scholars.flatMap { s -> s.teachers.map { ScholarTeacherRow(s.id, it) } })
        to.deleteOrphanProofs()
        // The validator has read these files too: their hash is the signed one.
        for ((id, ref) in pages) {
            val bytes = files.read(ref.path, PAGE_LIMIT) ?: continue
            val page = CatalogJson.format.decodeFromString(ScholarFile.serializer(), GZIPInputStream(bytes.inputStream()).use { it.readBytes() }.decodeToString())
            to.scholarPage(id, page.bio?.fr, page.bio?.en, page.bio?.ar)
            to.deleteProofs(id)
            to.proofs(page.proofs.mapIndexed { i, p -> ScholarProofRow(id, i, json(p, Proof.serializer())) })
        }
    }

    private fun putCompilations(file: CompilationsFile?) {
        val to = db.loader()
        to.clearCompilations(); to.clearSegments(); to.deleteExtra()
        val list = file?.compilations.orEmpty()
        to.compilations(list.mapIndexed { i, c -> CompilationRow(c.id, i, c.title, c.titleFr, c.titleEn, c.titleAr, c.subject, strings(c.keywords)) })
        to.segments(list.flatMap { c -> c.segments.mapIndexed { i, s -> CompilationSegmentRow(c.id, i, s.v, s.s, s.e, s.label, s.labelFr, s.channel, s.scholar, s.checked) } })
    }

    private fun putWords(w: WordsFile) {
        val to = db.loader()
        to.clearLemmas(); to.clearForms()
        w.lemmas.chunked(500).forEach { part -> to.lemmas(part.map { LemmaRow(it.l, it.rank, it.root, it.cls, it.en, it.fr, it.st, w.pack) }) }
        // As MemoryLexicon does: the bare form of each word, and of each published form.
        val forms = w.lemmas.map { LemmaFormRow(ArabicForm.of(it.l), it.l) } + w.forms.map { (form, lemma) -> LemmaFormRow(ArabicForm.of(form), lemma) }
        forms.filter { it.form.isNotEmpty() }.chunked(500).forEach(to::forms)
    }

    // ---- after the switch ----

    /** The manifest last: files without their manifest are only useless, the opposite would be a broken version. */
    private fun keep(from: File, m: Manifest) {
        val f = m.files
        val named = (listOfNotNull(f.common, f.scholars, f.books, f.compilations, f.words, f.engine, f.updates) + f.scholar.values + f.channel.values).mapTo(HashSet()) { it.path }
        for (path in named.toList() + SIGNATURE + MANIFEST) {
            val file = File(from, path).takeIf { it.isFile } ?: continue
            val to = File(good, path)
            to.parentFile!!.mkdirs()
            if (!file.renameTo(to)) file.copyTo(to, overwrite = true)
        }
        good.walkBottomUp().filter { it.isFile && it.relativeTo(good).invariantSeparatorsPath.let { p -> p !in named && p != MANIFEST && p != SIGNATURE } }.forEach { it.delete() }
        File(root, "staging").deleteRecursively()
    }

    // ---- reading ----

    /** Every word of [text] at the beginning of a word of the title, with or without the Arabic article. The newest first. */
    suspend fun search(text: String, limit: Int = 200): List<VideoRow> {
        val words = TextNorm.tokens(text).map { TextNorm.stem(it) }.distinct().take(8)
        return if (words.isEmpty()) emptyList() else db.catalog().search(words.joinToString(" ") { "$it*" }, limit)
    }

    companion object {
        const val MANIFEST = "manifest.json"
        const val SIGNATURE = "manifest.sig"
        /** Keys of `meta`. */
        const val VERSION = "version"
        const val WORDS = "words_hash"
        const val WELCOME = "welcome"
        private const val PAGE_LIMIT = 20_000_000
        private val LINKS = ListSerializer(com.durus.core.catalog.ShopLink.serializer())
    }
}

/** `authorize` reads the database: `Catalog(RoomCatalog(db))` is the only way to a playable video. */
class RoomCatalog(private val db: CatalogDb) : CatalogSource {
    private val dao = db.catalog()

    override suspend fun channel(id: String): Channel? = dao.channel(id)?.toChannel(dao.scholarsOf(id))
    override suspend fun video(id: String): Video? = dao.video(id)?.toVideo()
    override suspend fun extraVideo(id: String): Video? = dao.extraVideo(id)?.toVideo()
    override suspend fun compilation(id: String): Compilation? = dao.compilation(id)?.let { c ->
        Compilation(c.id, c.title, c.titleFr, c.titleEn, c.titleAr, c.subjectId, strings(c.keywords),
            dao.segments(id).map { Segment(it.videoId, it.startS, it.endS, it.label, it.labelFr, it.channelId, it.scholarId, it.checked) })
    }
}

/** Not on the main thread. */
class RoomLexicon(private val db: CatalogDb) : Lexicon {
    override fun lemmasOf(form: String): List<Lemma> = db.catalog().lemmasOf(form).map {
        Lemma(it.lemma, it.rank ?: Int.MAX_VALUE, it.root, it.cls, it.senseEn, it.senseFr, sure = it.senseState != "possible")
    }
}

private val STRINGS = ListSerializer(String.serializer())
private fun <T> json(value: T, type: kotlinx.serialization.SerializationStrategy<T>) = CatalogJson.format.encodeToString(type, value)
private fun strings(list: List<String>) = json(list, STRINGS)
/** The lists kept as JSON in a column (`langs`, `subjects`, `tr`, `near`, `picks`…). */
fun strings(column: String): List<String> = CatalogJson.format.decodeFromString(STRINGS, column)

fun ChannelRow.toChannel(scholars: List<String>) = Channel(id, name, nameTr, avatar, official, scholarId, scholars, category, strings(langs), n)

fun VideoRow.toVideo() = Video(
    id, channelId, title, titleFr, durationS, publishedAt, kind, visual, bookId, lessonNo, strings(subjects), level, dupGroup, strings(tr), humanSubs, rulesVer,
)

private fun Video.toRow(extra: Boolean) = VideoRow(
    0, id, channel!!, title, titleFr, duration, published, kindCode, image, book, lesson, level, duplicateGroup, strings(subjects), strings(translatedTo),
    humanSubtitles, rules, extra, if (extra) "" else searchable(title, titleFr),
)

/** Each word as written and without its article: "الزواج" is found by "زواج" and the other way round. */
private fun searchable(vararg titles: String?): String =
    titles.filterNotNull().flatMap(TextNorm::tokens).flatMap { listOf(it, TextNorm.stem(it)) }.distinct().joinToString(" ")
