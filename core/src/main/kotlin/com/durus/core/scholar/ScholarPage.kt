package com.durus.core.scholar

import com.durus.core.catalog.CatalogJson
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.net.URI
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

// ---- the files of BatchShuyukh `scholars/app`, as they are --------------------------------------------------------------

@Serializable
data class ScholarSource(val url: String? = null, val page: String? = null)

@Serializable
data class BioLine(val text: String = "", val sources: List<ScholarSource> = emptyList())

@Serializable
data class ScholarBio(val fr: List<BioLine> = emptyList())

@Serializable
data class ScholarPoint(val text: String = "", val proofs: List<String> = emptyList())

@Serializable
data class ScholarProof(
    val n: String = "",
    val kind: String? = null,
    @SerialName("quote_ar") val quoteAr: String? = null,
    @SerialName("quote_fr") val quoteFr: String? = null,
    val by: String? = null,
    @SerialName("by_id") val byId: String? = null,
    val source: String? = null,
    val page: String? = null,
    val url: String? = null,
    val date: String? = null,
)

@Serializable
data class ScholarData(
    val id: String,
    @SerialName("name_fr") val nameFr: String? = null,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("name_ar") val nameAr: String? = null,
    @SerialName("full_name_ar") val fullNameAr: String? = null,
    val birth: String? = null,
    val death: String? = null,
    val country: String? = null,
    val bio: ScholarBio? = null,
    val points: List<ScholarPoint> = emptyList(),
    val proofs: List<ScholarProof> = emptyList(),
    val level: Int? = null,
)

/** One line of `index.json`. [points] = how many: 0 means that there is nothing to show yet. */
@Serializable
data class ScholarIndexLine(
    val id: String,
    @SerialName("name_fr") val nameFr: String? = null,
    @SerialName("name_ar") val nameAr: String? = null,
    @SerialName("name_en") val nameEn: String? = null,
    val level: Int? = null,
    val points: Int = 0,
    val photo: Boolean = false,
)

// ---- what may be shown -------------------------------------------------------------------------------------------------

/** A proof that can be opened: words in Arabic, their author, a link. */
data class ShownProof(
    val n: String, val quoteAr: String, val quoteFr: String?, val by: String, val source: String?, val page: String?,
    val url: String, val date: String?, val kind: String?,
)

/** [proofs] is never empty; a touch on the point opens the first one. */
data class ShownPoint(val text: String, val proofs: List<ShownProof>) {
    val by: String get() = proofs.first().by
}

/**
 * A scholar's page, only with what has its source. Durus writes none of it: texts are shown as received.
 * [refused]: what was left out and why, for the check on the server; never on screen.
 */
data class ScholarPage(
    val id: String, val nameFr: String?, val nameEn: String?, val nameAr: String?, val fullNameAr: String?,
    val birth: String?, val death: String?, val country: String?,
    /** Empty = no biography: the row does not exist. */
    val bio: List<BioLine>,
    /** Empty = « Preuves en cours de vérification. », without the button of the sources. */
    val points: List<ShownPoint>,
    /** « Toutes les sources · 7 » */
    val sources: List<ShownProof>,
    val refused: List<String>,
)

object ScholarFiles {
    /** Failure kinds: "scholar" (not readable) and "scholar_id" (the file of somebody else). */
    fun page(json: String, id: String): Outcome<ScholarPage> =
        when (val data = outcome("scholar") { CatalogJson.format.decodeFromString(ScholarData.serializer(), json) }) {
            is Outcome.Fail -> data
            is Outcome.Ok -> if (data.value.id == id) Outcome.Ok(page(data.value)) else
                Outcome.Fail(Failure("scholar_id", "asked for $id, got ${data.value.id}"))
        }

    /** Lines without a valid id are left out; so are ids given twice, because nobody can say which one is right. */
    fun index(json: String): Outcome<List<ScholarIndexLine>> = outcome("scholar") {
        CatalogJson.format.decodeFromString(ListSerializer(ScholarIndexLine.serializer()), json)
            .filter { ID.matches(it.id) }.groupBy { it.id }.values.mapNotNull { it.singleOrNull() }
    }

    fun page(data: ScholarData): ScholarPage {
        val refused = ArrayList<String>()
        val twice = data.proofs.groupingBy { it.n }.eachCount().filterValues { it > 1 }.keys
        val proofs = LinkedHashMap<String, ShownProof>()
        for (p in data.proofs) {
            val why = when {
                p.n.isBlank() -> "no number"
                p.n in twice -> "number given twice"
                text(p.quoteAr) == null -> "no Arabic text"
                text(p.by) == null -> "no author"
                !isLink(p.url) -> "no link"
                else -> null
            }
            if (why != null) { refused += "proof ${p.n}: $why"; continue }
            proofs[p.n] = ShownProof(p.n, p.quoteAr!!.trim(), text(p.quoteFr), p.by!!.trim(), text(p.source), text(p.page), p.url!!.trim(), text(p.date), text(p.kind))
        }
        val points = data.points.mapNotNull { point ->
            val found = point.proofs.distinct().mapNotNull { n -> proofs[n].also { if (it == null) refused += "point « ${point.text} »: no proof $n" } }
            when {
                point.text.isBlank() -> null.also { refused += "point without text" }
                found.isEmpty() -> null.also { refused += "point « ${point.text} » refused: no proof" }
                else -> ShownPoint(point.text.trim(), found)
            }
        }
        val bio = data.bio?.fr.orEmpty().mapNotNull { line ->
            val sources = line.sources.filter { isLink(it.url) }.distinct()
            if (line.text.isBlank() || sources.isEmpty()) null.also { refused += "biography « ${line.text} » refused: no source" }
            else BioLine(line.text.trim(), sources)
        }
        return ScholarPage(
            data.id, text(data.nameFr), text(data.nameEn), text(data.nameAr), text(data.fullNameAr), text(data.birth), text(data.death),
            text(data.country), bio, points, if (points.isEmpty()) emptyList() else proofs.values.toList(), refused,
        )
    }

    private val ID = Regex("S\\d+")

    private fun text(s: String?): String? = s?.trim()?.ifEmpty { null }

    /** Opened in the browser: only a real web address, never another kind of link. */
    private fun isLink(url: String?): Boolean = try {
        url != null && URI(url.trim()).let { (it.scheme == "https" || it.scheme == "http") && !it.host.isNullOrBlank() }
    } catch (_: java.net.URISyntaxException) {
        false
    }
}
