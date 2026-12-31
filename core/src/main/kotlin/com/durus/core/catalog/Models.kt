package com.durus.core.catalog

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * The files of the catalogue (docs/refonte/ARCHITECTURE.md §5.2). A field that is absent is null and means
 * "not confirmed": screens show nothing in its place. Unknown fields are ignored, so an older app reads a newer file.
 */
object CatalogJson {
    const val SCHEMA = 1

    val format = Json { ignoreUnknownKeys = true; explicitNulls = false }

    /** On the server a field that nobody knows is a mistake: it is refused before publication. */
    val strict = Json { ignoreUnknownKeys = false; explicitNulls = false }
}

// ---- manifest ---------------------------------------------------------------------------------------------------

@Serializable
data class Manifest(
    val schema: Int,
    /** Grows with each publication. */
    val version: Long,
    @SerialName("generated_at") val generatedAt: String,
    /** Smallest versionCode able to read these files. */
    @SerialName("min_app") val minApp: Int,
    val rules: Int,
    val counts: Counts,
    val files: ManifestFiles,
    val removed: List<RemovedChannel> = emptyList(),
    /** The version published just before this one. A phone that is further behind compares with it, not with its own old catalogue. */
    val before: Figures? = null,
    /** The last big drop that the owner announced by hand; kept in the versions that follow. */
    val drop: Figures? = null,
)

/** The size of one version. [reason]: why it is smaller, for an announced drop. */
@Serializable
data class Figures(val version: Long, val channels: Int, val videos: Int, val scholars: Int, val reason: String? = null)

@Serializable
data class Counts(
    val channels: Int, val videos: Int, val scholars: Int,
    val series: Int = 0, val compilations: Int = 0, val lemmas: Int = 0,
)

@Serializable
data class ManifestFiles(
    val common: FileRef,
    val scholars: FileRef,
    val books: FileRef,
    val compilations: FileRef? = null,
    val words: FileRef? = null,
    val engine: FileRef? = null,
    val updates: FileRef? = null,
    /** Scholar id → the biography and proofs. */
    val scholar: Map<String, FileRef> = emptyMap(),
    /** Channel id → its videos. */
    val channel: Map<String, FileRef> = emptyMap(),
)

/** [sha256] and [bytes] are those of the compressed file, as downloaded. [n]: videos inside (channels only). */
@Serializable
data class FileRef(val path: String, val sha256: String, val bytes: Long, val n: Int? = null)

@Serializable
data class RemovedChannel(val channel: String, val reason: String? = null)

// ---- videos -----------------------------------------------------------------------------------------------------

@Serializable
data class Video(
    val id: String,
    /** Absent inside a channel's own file. */
    @SerialName("c") val channel: String? = null,
    @SerialName("t") val title: String,
    @SerialName("tf") val titleFr: String? = null,
    /** Seconds. */
    @SerialName("d") val duration: Int? = null,
    /** Seconds since 1970. */
    @SerialName("p") val published: Long? = null,
    @SerialName("k") val kindCode: String? = null,
    @SerialName("v") val image: String? = null,
    @SerialName("b") val book: String? = null,
    @SerialName("n") val lesson: Int? = null,
    @SerialName("s") val subjects: List<String> = emptyList(),
    @SerialName("l") val level: Int? = null,
    @SerialName("g") val duplicateGroup: String? = null,
    @SerialName("tr") val translatedTo: List<String> = emptyList(),
    @SerialName("h") val humanSubtitles: Int? = null,
    @SerialName("r") val rules: Int? = null,
) {
    val kind: VideoKind? get() = VideoKind.of(kindCode)
}

@Serializable
data class ChannelFile(val schema: Int, val channel: String, val videos: List<Video>)

// ---- common -----------------------------------------------------------------------------------------------------

@Serializable
data class CommonFile(
    val schema: Int,
    val subjects: List<Subject>,
    val channels: List<Channel>,
    val series: List<Series> = emptyList(),
    /** Subject id → videos chosen for it. */
    val picks: Map<String, List<String>> = emptyMap(),
    val welcome: String? = null,
    val videos: List<Video> = emptyList(),
)

@Serializable
data class Subject(val id: String, val fr: String, val en: String, val ar: String, val near: List<String> = emptyList())

@Serializable
data class Channel(
    val id: String,
    val name: String,
    @SerialName("name_tr") val nameTranslated: String? = null,
    val avatar: String? = null,
    val official: Boolean? = null,
    /** The scholar the channel is dedicated to. */
    val scholar: String? = null,
    val scholars: List<String> = emptyList(),
    val category: String? = null,
    val langs: List<String> = emptyList(),
    val n: Int? = null,
)

/** [items]: lesson 1, 2, 3…; null where a lesson is missing. */
@Serializable
data class Series(
    val id: String, val book: String, val channel: String,
    val scholar: String? = null, val playlist: String? = null, val title: String? = null,
    val items: List<String?>,
)

// ---- scholars ---------------------------------------------------------------------------------------------------

@Serializable
data class ScholarsFile(
    val schema: Int,
    @SerialName("levels_shown") val levelsShown: List<String>? = null,
    val scholars: List<Scholar>,
)

@Serializable
data class Scholar(
    val id: String,
    @SerialName("name_fr") val nameFr: String? = null,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("name_ar") val nameAr: String? = null,
    val birth: Int? = null,
    val death: Int? = null,
    val country: String? = null,
    val level: String? = null,
    val photo: Photo? = null,
    val specialties: List<String> = emptyList(),
    val teachers: List<String> = emptyList(),
    val channels: List<String> = emptyList(),
) {
    /** A photo without a known licence is never shown. */
    val shownPhoto: Photo? get() = photo?.takeIf { !it.licence.isNullOrBlank() && !it.url.isNullOrBlank() }

    /** Whether the word "verified" may be shown. */
    val verified: Boolean get() = !level.isNullOrBlank() && level != "D" && level != "en_cours"
}

@Serializable
data class Photo(val url: String? = null, val source: String? = null, val licence: String? = null)

@Serializable
data class ScholarFile(val schema: Int, val id: String, val bio: LocalText? = null, val proofs: List<Proof> = emptyList()) {
    /** Only what was checked at its source may be shown. */
    val shownProofs: List<Proof> get() = proofs.filter { it.checked == true }
}

@Serializable
data class LocalText(val fr: String? = null, val en: String? = null, val ar: String? = null)

@Serializable
data class Proof(
    @SerialName("quote_ar") val quoteAr: String? = null,
    @SerialName("quote_fr") val quoteFr: String? = null,
    val by: String? = null, val source: String? = null, val page: String? = null, val url: String? = null,
    val checked: Boolean? = null, val kind: String? = null, val date: String? = null,
)

// ---- books ------------------------------------------------------------------------------------------------------

@Serializable
data class BooksFile(val schema: Int, val books: List<Book>)

@Serializable
data class Book(
    val id: String,
    @SerialName("title_ar") val titleAr: String? = null,
    @SerialName("title_fr") val titleFr: String? = null,
    @SerialName("title_en") val titleEn: String? = null,
    val author: String? = null, val subject: String? = null, val level: Int? = null, val isbn: String? = null,
    val links: List<ShopLink> = emptyList(),
)

@Serializable
data class ShopLink(val shop: String, val url: String, @SerialName("checked_at") val checkedAt: String? = null)

// ---- compilations -----------------------------------------------------------------------------------------------

@Serializable
data class CompilationsFile(
    val schema: Int,
    val compilations: List<Compilation>,
    /** Videos outside the white list, playable only inside the compilations above. */
    @SerialName("extra_videos") val extraVideos: List<Video> = emptyList(),
)

@Serializable
data class Compilation(
    val id: String,
    val title: String? = null,
    @SerialName("title_fr") val titleFr: String? = null,
    @SerialName("title_en") val titleEn: String? = null,
    @SerialName("title_ar") val titleAr: String? = null,
    val subject: String,
    val keywords: List<String> = emptyList(),
    val segments: List<Segment>,
) {
    /**
     * The extracts as they must be played, by index: those of one block come one after the other here and in the video
     * (the scholar goes on speaking), so they are never separated, shuffled nor taken alone. Any other is a block of its
     * own. The order itself is a reviewed choice: "arabe-2" puts the middle of a lesson at the end on purpose.
     */
    val blocks: List<IntRange>
        get() {
            val out = ArrayList<IntRange>()
            segments.forEachIndexed { i, s ->
                if (i > 0 && s.follows(segments[i - 1])) out[out.lastIndex] = out.last().first..i else out += i..i
            }
            return out
        }
}

/** From [s] to [e], in seconds. */
@Serializable
data class Segment(
    val v: String, val s: Int, val e: Int,
    val label: String? = null,
    @SerialName("label_fr") val labelFr: String? = null,
    @SerialName("channel_id") val channel: String? = null,
    val scholar: String? = null,
    /** How the extract was verified ("ecoute", "lu"). For us only, and not exact for all of them: never shown. */
    val checked: String? = null,
) {
    /** The end of [before] and the start of this one touch, to the second. */
    fun follows(before: Segment): Boolean = v == before.v && s - before.e in 0..1
}

/** The reviewed compilations as they are prepared by hand (`compilations-app.json`), before publication. */
@Serializable
data class PreparedCompilations(val version: Int, val items: List<Compilation>) {
    /** [details]: titles and durations of the videos outside the white list; without them the validator refuses the file. */
    fun toFile(details: List<Video>): CompilationsFile {
        val used = items.flatMap { c -> c.segments.map { it.v } }.toSet()
        val channelOf = items.flatMap { it.segments }.associate { it.v to it.channel }
        return CompilationsFile(
            CatalogJson.SCHEMA,
            items.map { it.copy(title = it.title ?: it.titleFr, subject = it.subject.lowercase()) },
            details.filter { it.id in used }.map { v -> if (v.channel != null) v else v.copy(channel = channelOf[v.id]) },
        )
    }

    /** Extracts whose channel is not in the white list: each needs an entry in `extra_videos`. */
    fun outside(whitelist: Set<String>): Set<String> =
        items.flatMap { it.segments }.filter { it.channel !in whitelist }.map { it.v }.toSet()
}

// ---- words, engine, updates --------------------------------------------------------------------------------------

@Serializable
data class WordsFile(
    val schema: Int, val pack: String, val licence: String? = null, val senses: List<String> = emptyList(),
    val lemmas: List<Lemma> = emptyList(), val forms: Map<String, String> = emptyMap(),
)

@Serializable
data class Lemma(
    val l: String, val rank: Int? = null, val root: String? = null, val cls: String? = null,
    val en: String? = null, val fr: String? = null, val st: String? = null,
)

@Serializable
data class EngineFile(
    val schema: Int, val clients: List<JsonObject> = emptyList(), val order: List<String> = emptyList(),
    val flags: EngineFlags = EngineFlags(),
)

@Serializable
data class EngineFlags(
    @SerialName("embed_first") val embedFirst: Boolean? = null,
    val preload: Boolean? = null,
    @SerialName("max_height") val maxHeight: Int? = null,
)

@Serializable
data class UpdatesFile(val schema: Int? = null, val trial: Release? = null, val stable: Release? = null, val blocked: List<Int> = emptyList())

@Serializable
data class Release(val code: Int, val url: String, val sha256: String, val rollout: Int? = null)
