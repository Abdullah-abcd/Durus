package com.durus.core.catalog

import kotlinx.serialization.DeserializationStrategy
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.PublicKey
import java.util.zip.GZIPInputStream
import kotlin.math.ceil

/** Where the files of one version of the catalogue are. A file that is not there gives null. */
interface CatalogFiles {
    /** At most [limit] + 1 bytes are read: a huge file is recognised without filling the memory. */
    fun read(path: String, limit: Int): ByteArray?
}

class DirectoryFiles(private val dir: File) : CatalogFiles {
    override fun read(path: String, limit: Int): ByteArray? {
        val file = File(dir, path)
        if (!file.isFile) return null
        return file.inputStream().use { it.readAtMost(limit + 1) }
    }
}

/** Limits that a new version must respect. The server may be stricter through `catalog/rules.json`. */
data class CatalogLimits(
    val minChannels: Int = 200,
    /** Largest part of the channels, or of a channel's videos, that may disappear in one publication. */
    val maxDrop: Double = 0.20,
    /** The same for all the videos together and for the scholars. */
    val maxTotalDrop: Double = 0.10,
    /** Channels that must not come back (`channel_deny`). */
    val denied: Set<String> = emptySet(),
    /** An announced drop may go under [minChannels], never under this. */
    val hardMinChannels: Int = 20,
    /** Server only: the number of channels typed by the owner to announce a drop today. */
    val dropTo: Int? = null,
    /** Server only: the levels of scholars that `catalog/rules.json` allows (null: all). */
    val levels: Set<String>? = null,
)

data class Problem(val code: String, val detail: String) {
    override fun toString() = "$code: $detail"
}

sealed interface Validation {
    /** Nothing of this version may be used; the previous one stays. */
    data class Refused(val problems: List<Problem>) : Validation

    /** Only the validator makes one: holding it is the proof that the files were checked. */
    sealed interface Accepted : Validation {
        val manifest: Manifest
        val common: CommonFile
        val scholars: ScholarsFile
        val books: BooksFile
        val compilations: CompilationsFile?
        val words: WordsFile?
        val engine: EngineFile?
        val updates: UpdatesFile?

        /** Files named by the manifest that are not here yet (never on the server). */
        val missing: List<String>
    }
}

private class AcceptedCatalog(
    override val manifest: Manifest, override val common: CommonFile, override val scholars: ScholarsFile, override val books: BooksFile,
    override val compilations: CompilationsFile?, override val words: WordsFile?, override val engine: EngineFile?,
    override val updates: UpdatesFile?, override val missing: List<String>,
) : Validation.Accepted

/**
 * Checks a version of the catalogue before anything of it is used (§5.3): the same code runs on the server before
 * publication and on the phone before the switch. A phone cannot skip the signature: [onPhone] asks for the key.
 *
 * The videos of each channel are handed to `onChannel` file by file, so that a phone never holds 400 000 of them.
 * They are only provisional until the result is [Validation.Accepted]: write them in a transaction, undo it on a refusal.
 */
class CatalogValidator(private val limits: CatalogLimits = CatalogLimits()) {

    /** Every file of the manifest must be there. [key] is null before the manifest is signed. */
    fun onServer(files: CatalogFiles, previous: Manifest?, key: PublicKey? = null, onChannel: (String, List<Video>) -> Unit = { _, _ -> }): Validation =
        Run(files, previous, key, appVersion = null, onChannel).result()

    /** Files not downloaded yet are listed in [Validation.Accepted.missing]; `common`, `scholars` and `books` are required. */
    fun onPhone(files: CatalogFiles, previous: Manifest?, key: PublicKey, appVersion: Int, onChannel: (String, List<Video>) -> Unit = { _, _ -> }): Validation =
        Run(files, previous, key, appVersion, onChannel).result()

    private inner class Run(
        val files: CatalogFiles, val previous: Manifest?, val key: PublicKey?, val appVersion: Int?, val onChannel: (String, List<Video>) -> Unit,
    ) {
        val onServer = appVersion == null
        val problems = LinkedHashSet<Problem>()
        val missing = ArrayList<String>()

        fun bad(code: String, detail: String) { if (problems.size < MAX_PROBLEMS) problems += Problem(code, detail) }
        fun check(ok: Boolean, code: String, detail: () -> String) { if (!ok) bad(code, detail()) }

        fun result(): Validation {
            val manifest = manifest() ?: return refused()
            checkManifest(manifest)
            // Files of a manifest that is not trusted are not even opened.
            if (problems.isNotEmpty()) return refused()

            val f = manifest.files
            val common = load(f.common, CommonFile.serializer(), COMMON_LIMIT, required = true)
            val scholars = load(f.scholars, ScholarsFile.serializer(), FILE_LIMIT, required = true)
            val books = load(f.books, BooksFile.serializer(), FILE_LIMIT, required = true)
            val compilations = f.compilations?.let { load(it, CompilationsFile.serializer()) }
            val words = f.words?.let { load(it, WordsFile.serializer()) }
            val engine = f.engine?.let { load(it, EngineFile.serializer()) }
            val updates = f.updates?.let { load(it, UpdatesFile.serializer()) }
            if (common == null || scholars == null || books == null) return refused()

            listOf(common.schema to f.common, scholars.schema to f.scholars, books.schema to f.books, compilations?.schema to f.compilations,
                words?.schema to f.words, engine?.schema to f.engine, updates?.schema to f.updates).forEach { (schema, ref) -> if (schema != null) schema(schema, ref!!.path) }
            Contents(manifest, common, scholars, books, compilations).check()
            words?.let { checkWords(it, manifest) }
            engine?.let(::checkEngine)
            updates?.let(::checkUpdates)

            return if (problems.isEmpty()) AcceptedCatalog(manifest, common, scholars, books, compilations, words, engine, updates, missing) else refused()
        }

        fun refused() = Validation.Refused(problems.toList())

        // ---- manifest ----

        fun manifest(): Manifest? {
            val bytes = readOrReport("manifest.json", MANIFEST_LIMIT) ?: return null.also { bad("missing", "manifest.json") }
            if (key != null) {
                val sig = readOrReport("manifest.sig", 10_000) ?: return null.also { bad("signature", "manifest.sig is missing") }
                if (!Integrity.signed(bytes, sig, key)) return null.also { bad("signature", "manifest.json was not signed with the expected key") }
            }
            return decode(bytes, Manifest.serializer(), "manifest.json")
        }

        fun checkManifest(m: Manifest) {
            schema(m.schema, "manifest.json")
            check(m.version > 0, "format") { "version ${m.version}" }
            check(DATE.matches(m.generatedAt), "format") { "generated_at ${m.generatedAt}" }
            if (appVersion != null) check(m.minApp <= appVersion, "app_too_old") { "needs app ${m.minApp}, this is $appVersion" }

            val f = m.files
            val refs = listOfNotNull(f.common, f.scholars, f.books, f.compilations, f.words, f.engine, f.updates) + f.scholar.values + f.channel.values
            refs.forEach { ref ->
                check(PATH.matches(ref.path), "format") { "path ${ref.path}" }
                check(SHA.matches(ref.sha256), "format") { "sha256 of ${ref.path}" }
                check(ref.path.substringAfterLast('/').removeSuffix(".json.gz").substringAfterLast('.') == ref.sha256.take(8), "hash") { "${ref.path} is not named after its hash" }
                check(ref.bytes in 1..FILE_LIMIT, "too_big") { "${ref.path}: ${ref.bytes} bytes" }
            }
            check(refs.map { it.path }.toSet().size == refs.size, "format") { "two entries share a file" }
            check(f.common.bytes <= COMMON_LIMIT, "too_big") { "${f.common.path}: ${f.common.bytes} bytes" }
            f.channel.keys.forEach { check(CHANNEL.matches(it), "format") { "channel $it" } }
            f.scholar.keys.forEach { check(SCHOLAR.matches(it), "format") { "scholar $it" } }
            f.channel.forEach { (id, ref) -> check(ref.n != null && ref.n >= 0, "format") { "channel $id has no number of videos" } }

            val c = m.counts
            check(c.channels == f.channel.size, "count") { "${c.channels} channels announced, ${f.channel.size} files" }
            check(c.videos.toLong() == f.channel.values.sumOf { (it.n ?: 0).toLong() }, "count") { "${c.videos} videos announced, ${f.channel.values.sumOf { it.n ?: 0 }} in the files" }
            val least = m.drop?.let { minOf(limits.minChannels, maxOf(limits.hardMinChannels, ceil(it.channels * (1 - limits.maxDrop) - 1e-9).toInt())) } ?: limits.minChannels
            check(c.channels >= least, "too_few") { "${c.channels} channels, at least $least expected" }
            check(c.videos > 0 && c.scholars > 0, "too_few") { "${c.videos} videos, ${c.scholars} scholars" }
            // A channel of `removed` may still be published: it lost videos on YouTube, and this announces it (§5.3).
            limits.denied.forEach { check(it !in f.channel, "outside_list") { "$it is denied and still published" } }
            checkFigures(m)
            previous?.let { checkDrop(m, it) }
        }

        /** What the manifest says of the past must be true: the server can check it, a phone has only the signature. */
        fun checkFigures(m: Manifest) {
            m.before?.let { check(it.version in 1 until m.version, "format") { "before: version ${it.version}" } }
            m.drop?.let { d ->
                check(d.version in 1..m.version && !d.reason.isNullOrBlank(), "format") { "drop: version ${d.version}, reason ${d.reason}" }
                check(d.version != m.version || d.copy(reason = null) == m.figures(), "count") { "drop does not have the figures of this version" }
            }
            if (!onServer) return
            check(m.before == previous?.figures(), "format") { "before is not the version published last" }
            if (m.drop?.version == m.version) {
                check(limits.dropTo == m.counts.channels, "not_announced") { "drop to ${m.counts.channels} channels, ${limits.dropTo ?: "nothing"} was announced by hand" }
            } else {
                check(m.drop == previous?.drop, "not_announced") { "drop is not the one published before" }
                check(limits.dropTo == null, "not_announced") { "a drop to ${limits.dropTo} channels was announced, the manifest does not have it" }
            }
        }

        fun Manifest.figures() = Figures(version, counts.channels, counts.videos, counts.scholars)

        fun checkDrop(m: Manifest, old: Manifest) {
            check(m.version > old.version, "old_version") { "version ${m.version}, already at ${old.version}" }
            fun kept(what: String, now: Int, before: Int, drop: Double) =
                check(now >= before * (1 - drop) - 1e-9, "drop") { "$what: $before → $now" }
            // A phone that missed some versions: the server compared each of them with the one before, only the last step is left to check.
            val late = m.before != null && m.before.version > old.version
            val from = if (late) m.before else old.figures()
            // The version of an announced drop has its exact figures (checkFigures): there is nothing to compare them with.
            if (m.drop?.version != m.version) {
                kept("channels", m.counts.channels, from.channels, limits.maxDrop)
                kept("videos", m.counts.videos, from.videos, limits.maxTotalDrop)
                kept("scholars", m.counts.scholars, from.scholars, limits.maxTotalDrop)
            }
            if (late) return
            val removed = m.removed.map { it.channel }.toSet()
            old.files.channel.forEach { (id, ref) -> if (id !in removed) kept("channel $id", m.files.channel[id]?.n ?: 0, ref.n ?: 0, limits.maxDrop) }
        }

        // ---- reading ----

        fun readOrReport(path: String, limit: Int): ByteArray? = try {
            files.read(path, limit)?.takeIf { bytes -> (bytes.size <= limit).also { if (!it) bad("too_big", path) } }
        } catch (e: IOException) {
            null.also { bad("unreadable", "$path: ${e.message}") }
        }

        fun <T> load(ref: FileRef, type: DeserializationStrategy<T>, limit: Int = FILE_LIMIT, required: Boolean = onServer): T? {
            val before = problems.size
            val bytes = readOrReport(ref.path, limit)
            if (bytes == null) {
                if (problems.size == before) if (required) bad("missing", ref.path) else missing += ref.path
                return null
            }
            if (Integrity.sha256(bytes) != ref.sha256 || bytes.size.toLong() != ref.bytes) return null.also { bad("hash", "${ref.path} is not the file that was signed") }
            val text = try {
                GZIPInputStream(bytes.inputStream()).use { it.readAtMost(UNPACKED_LIMIT + 1) }
            } catch (e: IOException) {
                return null.also { bad("format", "${ref.path}: ${e.message}") }
            }
            if (text.size > UNPACKED_LIMIT) return null.also { bad("too_big", "${ref.path} once unpacked") }
            return decode(text, type, ref.path)
        }

        fun <T> decode(bytes: ByteArray, type: DeserializationStrategy<T>, name: String): T? = try {
            (if (onServer) CatalogJson.strict else CatalogJson.format).decodeFromString(type, bytes.decodeToString(throwOnInvalidSequence = true))
        } catch (e: IllegalArgumentException) { // SerializationException is one
            null.also { bad("format", "$name: ${e.message?.lineSequence()?.first()}") }
        } catch (e: CharacterCodingException) {
            null.also { bad("format", "$name is not UTF-8") }
        }

        fun schema(found: Int, name: String) = check(found == CatalogJson.SCHEMA, "schema") { "$name: schema $found, ${CatalogJson.SCHEMA} expected" }

        // ---- contents ----

        inner class Contents(val m: Manifest, val common: CommonFile, val scholars: ScholarsFile, val books: BooksFile, val compilations: CompilationsFile?) {
            val channelIds = common.channels.map { it.id }.toSet()
            val scholarIds = scholars.scholars.map { it.id }.toSet()
            val bookIds = books.books.map { it.id }.toSet()
            val subjectIds = common.subjects.map { it.id }.toSet()
            val extra = compilations?.extraVideos.orEmpty().associateBy { it.id }

            /** Videos that something points to → who; what is left at the end does not exist. */
            val wanted = HashMap<String, String>()
            /** Duration of the wanted videos found (0: not confirmed). */
            val found = HashMap<String, Int>()
            /** Channel of the wanted videos found. */
            val home = HashMap<String, String>()
            /** Server only, where memory is not counted: every video, and the duplicate groups. */
            val all = HashSet<String>()
            val groups = HashSet<String>()
            /** Lessons that must be in the channel of their series. */
            val bySeries = common.series.groupBy { it.channel }

            fun check() {
                unique("channel", common.channels.map { it.id }); unique("scholar", scholars.scholars.map { it.id })
                unique("book", books.books.map { it.id }); unique("subject", common.subjects.map { it.id })
                unique("series", common.series.map { it.id }); unique("video of common", common.videos.map { it.id })
                compilations?.let { file -> unique("compilation", file.compilations.map { it.id }); unique("extra video", file.extraVideos.map { it.id }) }

                checkCounts(); checkCommon(); checkScholars(); checkBooks()
                compilations?.let(::checkCompilations)
                m.files.channel.forEach { (id, ref) -> readChannel(id, ref) }
                checkWanted()
            }

            fun unique(what: String, ids: List<String>) = ids.groupingBy { it }.eachCount().forEach { (id, n) -> check(n == 1, "duplicate") { "$what $id: $n times" } }
            fun ref(ok: Boolean, from: String, to: String) = check(ok, "reference") { "$from → $to does not exist" }
            fun https(url: String?, from: String) = check(url == null || url.startsWith("https://"), "format") { "$from: $url" }
            fun want(id: String, from: String) {
                check(VIDEO.matches(id), "format") { "$from: video $id" }
                check(id !in extra, "outside_list") { "$from uses $id, allowed only in its compilation" }
                wanted.putIfAbsent(id, from)
            }

            fun checkCounts() {
                fun same(what: String, announced: Int, real: Int) = check(announced == real, "count") { "$announced $what announced, $real found" }
                same("scholars", m.counts.scholars, scholars.scholars.size)
                same("series", m.counts.series, common.series.size)
                compilations?.let { same("compilations", m.counts.compilations, it.compilations.size) }
                val withoutFile = channelIds - m.files.channel.keys
                val withoutEntry = m.files.channel.keys - channelIds
                check(withoutFile.isEmpty(), "reference") { "channels without a file: ${withoutFile.take(3)}" }
                check(withoutEntry.isEmpty(), "reference") { "channel files outside the list: ${withoutEntry.take(3)}" }
            }

            fun checkCommon() {
                common.subjects.forEach { s ->
                    check(SLUG.matches(s.id), "format") { "subject ${s.id}" }
                    s.near.forEach { ref(it in subjectIds, "subject ${s.id}", "subject $it") }
                }
                common.channels.forEach { c ->
                    check(CHANNEL.matches(c.id), "format") { "channel ${c.id}" }
                    check(c.n == null || c.n == m.files.channel[c.id]?.n, "count") { "channel ${c.id}: ${c.n} videos in common, ${m.files.channel[c.id]?.n} in the manifest" }
                    check(c.name.isNotBlank(), "format") { "channel ${c.id} has no name" }
                    https(c.avatar, "channel ${c.id}")
                    (c.scholars + listOfNotNull(c.scholar)).forEach { ref(it in scholarIds, "channel ${c.id}", "scholar $it") }
                }
                common.series.forEach { s ->
                    check(s.id == "${s.channel}:${s.book}" || s.id.startsWith("${s.channel}:${s.book}:"), "format") { "series ${s.id}" }
                    ref(s.book in bookIds, "series ${s.id}", "book ${s.book}")
                    ref(s.channel in channelIds, "series ${s.id}", "channel ${s.channel}")
                    s.scholar?.let { ref(it in scholarIds, "series ${s.id}", "scholar $it") }
                    check(s.items.any { it != null }, "format") { "series ${s.id} is empty" }
                    val items = s.items.filterNotNull()
                    check(items.toSet().size == items.size, "duplicate") { "series ${s.id} has the same video twice" }
                    items.forEach { want(it, "series ${s.id}") }
                }
                common.picks.forEach { (subject, ids) ->
                    ref(subject in subjectIds, "picks", "subject $subject")
                    ids.forEach { want(it, "picks of $subject") }
                }
                common.welcome?.let { want(it, "welcome") }
                common.videos.forEach { v ->
                    val c = v.channel
                    if (c == null) bad("format", "video ${v.id} of common has no channel") else ref(c in channelIds, "video ${v.id}", "channel $c")
                    want(v.id, "common")
                    checkVideo(v)
                }
            }

            fun checkVideo(v: Video) {
                check(VIDEO.matches(v.id), "format") { "video ${v.id}" }
                check(v.title.isNotBlank(), "format") { "video ${v.id} has no title" }
                check(v.duration == null || v.duration >= 0, "format") { "video ${v.id}: duration ${v.duration}" }
                check(v.published == null || v.published > 0, "format") { "video ${v.id}: date ${v.published}" }
                check(v.humanSubtitles == null || v.humanSubtitles in 0..1, "format") { "video ${v.id}: h ${v.humanSubtitles}" }
                check(v.kindCode == null || v.kind != null, "format") { "video ${v.id}: kind ${v.kindCode}" }
                check(v.image == null || v.image in IMAGES, "format") { "video ${v.id}: image ${v.image}" }
                check(v.lesson == null || v.lesson > 0, "format") { "video ${v.id}: lesson ${v.lesson}" }
                check(v.level == null || v.level in 1..3, "format") { "video ${v.id}: level ${v.level}" }
                check(v.duplicateGroup == null || VIDEO.matches(v.duplicateGroup), "format") { "video ${v.id}: group ${v.duplicateGroup}" }
                v.book?.let { ref(it in bookIds, "video ${v.id}", "book $it") }
                v.subjects.forEach { ref(it in subjectIds, "video ${v.id}", "subject $it") }
            }

            fun checkScholars() {
                if (onServer) check(scholars.levelsShown?.toSet() == limits.levels, "outside_list") { "levels ${scholars.levelsShown}, the rules say ${limits.levels}" }
                scholars.scholars.forEach { s ->
                    check(SCHOLAR.matches(s.id), "format") { "scholar ${s.id}" }
                    https(s.photo?.url, "scholar ${s.id}")
                    s.teachers.forEach { ref(it in scholarIds, "scholar ${s.id}", "teacher $it") }
                    s.channels.forEach { ref(it in channelIds, "scholar ${s.id}", "channel $it") }
                    val levels = scholars.levelsShown
                    check(levels == null || s.level in levels, "outside_list") { "scholar ${s.id}: level ${s.level} is not shown" }
                }
                m.files.scholar.forEach { (id, file) ->
                    ref(id in scholarIds, "manifest", "scholar $id")
                    val page = load(file, ScholarFile.serializer()) ?: return@forEach
                    schema(page.schema, file.path)
                    check(page.id == id, "format") { "${file.path} is about ${page.id}" }
                    page.proofs.forEach { p ->
                        p.by?.let { ref(it in scholarIds, "proof of $id", "scholar $it") }
                    }
                }
            }

            fun checkBooks() = books.books.forEach { b ->
                check(SLUG.matches(b.id), "format") { "book ${b.id}" }
                check(b.level == null || b.level in 1..3, "format") { "book ${b.id}: level ${b.level}" }
                b.author?.let { ref(it in scholarIds, "book ${b.id}", "scholar $it") }
                b.subject?.let { ref(it in subjectIds, "book ${b.id}", "subject $it") }
                b.links.forEach { https(it.url, "book ${b.id}") }
            }

            fun checkCompilations(file: CompilationsFile) {
                val removed = m.removed.map { it.channel }.toSet() - m.files.channel.keys
                val used = HashSet<String>()
                file.compilations.forEach { c ->
                    check(SLUG.matches(c.id), "format") { "compilation ${c.id}" }
                    check(listOf(c.title, c.titleFr, c.titleEn, c.titleAr).any { !it.isNullOrBlank() }, "format") { "compilation ${c.id} has no title" }
                    ref(c.subject in subjectIds, "compilation ${c.id}", "subject ${c.subject}")
                    check(c.segments.isNotEmpty(), "format") { "compilation ${c.id} is empty" }
                    c.segments.forEach { s ->
                        check(s.s in 0 until s.e, "segment") { "compilation ${c.id}, ${s.v}: ${s.s} → ${s.e}" }
                        used += s.v
                        if (s.v !in extra) want(s.v, "compilation ${c.id}")
                    }
                }
                file.extraVideos.forEach { v ->
                    checkVideo(v)
                    check(v.id in used, "outside_list") { "extra video ${v.id} is in no compilation" }
                    check(v.channel != null && CHANNEL.matches(v.channel), "format") { "extra video ${v.id}: channel ${v.channel}" }
                    // Only before publication: on a phone, the good files must not be refused with it.
                    check(!onServer || v.channel !in removed, "removed") { "extra video ${v.id} comes from a removed channel" }
                }
            }

            fun readChannel(id: String, ref: FileRef) {
                val file = load(ref, ChannelFile.serializer()) ?: return
                schema(file.schema, ref.path)
                check(file.channel == id, "format") { "${ref.path} is about ${file.channel}" }
                check(!onServer || file.videos.isNotEmpty(), "too_few") { "channel $id is empty" }
                check(file.videos.size == ref.n, "count") { "channel $id: ${ref.n} videos announced, ${file.videos.size} found" }
                val ids = HashSet<String>(file.videos.size * 2)
                file.videos.forEach { v ->
                    check(ids.add(v.id), "duplicate") { "video ${v.id} twice in channel $id" }
                    check(v.channel == null || v.channel == id, "format") { "video ${v.id} of $id says ${v.channel}" }
                    check(v.id !in extra, "outside_list") { "extra video ${v.id} is in the white list" }
                    checkVideo(v)
                    if (onServer) {
                        check(all.add(v.id) || home[v.id] == id, "duplicate") { "video ${v.id} is in two channels" }
                        v.duplicateGroup?.let(groups::add)
                    }
                    if (v.id in wanted) { found[v.id] = v.duration ?: 0; home[v.id] = id }
                }
                bySeries[id].orEmpty().forEach { s -> s.items.filterNotNull().forEach { ref(it in ids, "series ${s.id}", "video $it in its channel") } }
                onChannel(id, file.videos.map { if (it.channel == null) it.copy(channel = id) else it })
            }

            fun checkWanted() {
                common.videos.forEach { v -> home[v.id]?.let { check(it == v.channel, "reference") { "video ${v.id} of common says ${v.channel}, it is in $it" } } }
                if (onServer) (groups - all).take(3).forEach { bad("reference", "duplicate group $it has no such video") }
                // On a phone some channels are not downloaded yet: the server has checked these references.
                if (missing.none { it.startsWith("ch/") }) wanted.forEach { (id, from) -> ref(id in found, from, "video $id") }
                compilations?.compilations.orEmpty().forEach { c ->
                    c.segments.forEach { s ->
                        val duration = (if (s.v in extra) extra[s.v]?.duration else found[s.v]) ?: 0
                        check(duration == 0 || s.e <= duration, "segment") { "compilation ${c.id}, ${s.v}: ends at ${s.e}, the video lasts $duration" }
                    }
                }
            }
        }

        fun checkWords(w: WordsFile, m: Manifest) {
            check(m.counts.lemmas == w.lemmas.size, "count") { "${m.counts.lemmas} lemmas announced, ${w.lemmas.size} found" }
            if (w.licence == null) check(w.lemmas.none { it.en != null || it.fr != null }, "licence") { "meanings published without a licence" }
            val lemmas = w.lemmas.map { it.l }.toSet()
            w.forms.values.filter { it !in lemmas }.take(3).forEach { bad("reference", "words → lemma $it does not exist") }
        }

        fun checkEngine(e: EngineFile) {
            check(e.clients.isNotEmpty() && e.order.isNotEmpty(), "format") { "engine without a client" }
            check(e.flags.maxHeight == null || e.flags.maxHeight in 144..4320, "format") { "engine: max_height ${e.flags.maxHeight}" }
        }

        fun checkUpdates(u: UpdatesFile) = listOfNotNull(u.trial, u.stable).forEach { r ->
            check(r.url.startsWith("https://"), "format") { "update ${r.code}: ${r.url}" }
            check(SHA.matches(r.sha256), "format") { "update ${r.code}: sha256" }
            check(r.rollout == null || r.rollout in 0..100, "format") { "update ${r.code}: rollout ${r.rollout}" }
            check(r.code !in u.blocked, "removed") { "update ${r.code} is blocked and still offered" }
        }
    }

    private companion object {
        const val MB = 1024 * 1024
        const val MANIFEST_LIMIT = 5 * MB
        const val COMMON_LIMIT = 2 * MB
        const val FILE_LIMIT = 5 * MB
        /** Titles shrink about 5 times; a file that unpacks to more than this is not ours. */
        const val UNPACKED_LIMIT = 64 * MB
        const val MAX_PROBLEMS = 50

        val VIDEO = Regex("[A-Za-z0-9_-]{11}")
        val CHANNEL = Regex("UC[A-Za-z0-9_-]{22}")
        /** "S001" of BatchShuyukh, or "D3f09a1c" made by the server from today's `data/scholars.json`. */
        val SCHOLAR = Regex("S[0-9]{3,6}|D[0-9a-f]{7}")
        val DATE = Regex("20[0-9]{2}-[01][0-9]-[0-3][0-9]T[0-2][0-9]:[0-5][0-9]:[0-6][0-9]Z")
        val SLUG = Regex("[a-z0-9][a-z0-9_-]{0,63}")
        val SHA = Regex("[0-9a-f]{64}")
        val PATH = Regex("(?:s/|ch/)?[A-Za-z0-9_-]+\\.[0-9a-f]{8}\\.json\\.gz")
        val IMAGES = setOf("V", "P", "F", "T", "?")
    }
}

private fun java.io.InputStream.readAtMost(max: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (out.size() < max) {
        val n = read(buffer, 0, minOf(buffer.size, max - out.size()))
        if (n < 0) break
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}
