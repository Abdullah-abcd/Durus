package com.durus.core.catalog

import kotlinx.serialization.SerializationStrategy
import java.io.ByteArrayOutputStream
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import java.util.zip.GZIPOutputStream

internal fun gzip(bytes: ByteArray): ByteArray = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(bytes) } }.toByteArray()

internal fun channelId(i: Int) = "UC" + "channel%015d".format(i)
internal fun videoId(channel: Int, i: Int) = "v%04d_%05d".format(channel, i)

internal val keys: KeyPair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair() }
internal val otherKeys: KeyPair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair() }

/** A small catalogue that is right; each test breaks one thing. */
internal data class Fixture(
    val version: Long = 20261224,
    val channels: Int = 10,
    val videosPerChannel: Int = 10,
    val perChannel: Map<Int, Int> = emptyMap(),
    val scholars: Int = 10,
    val removed: List<RemovedChannel> = emptyList(),
    val minApp: Int = 90,
    val before: Figures? = null,
    val drop: Figures? = null,
    val compilations: CompilationsFile? = CompilationsFile(
        1, listOf(Compilation("prayer-1", titleFr = "La prière", subject = "prayer", segments = listOf(Segment(videoId(1, 0), 10, 60), Segment(EXTRA, 5, 50, label = "un extrait")))),
        listOf(Video(EXTRA, channel = channelId(999), title = "hors liste", duration = 100)),
    ),
    val words: WordsFile? = WordsFile(1, "essai", "CC0", listOf("en"), listOf(Lemma("علم", en = "knowledge")), mapOf("العلم" to "علم")),
    val editCommon: (CommonFile) -> CommonFile = { it },
    val editChannel: (ChannelFile) -> ChannelFile = { it },
    val editManifest: (Manifest) -> Manifest = { it },
) {
    fun count(channel: Int) = perChannel[channel] ?: videosPerChannel

    fun files(sign: KeyPair? = keys): MemoryFiles {
        val out = MemoryFiles()
        fun <T> put(name: String, type: SerializationStrategy<T>, value: T, n: Int? = null): FileRef {
            val bytes = gzip(CatalogJson.format.encodeToString(type, value).toByteArray())
            val sha = Integrity.sha256(bytes)
            val path = "$name.${sha.take(8)}.json.gz"
            out.content[path] = bytes
            return FileRef(path, sha, bytes.size.toLong(), n)
        }
        val ids = 1..channels
        val common = editCommon(
            CommonFile(
                1, listOf(Subject("prayer", "Prière", "Prayer", "الصلاة", listOf("aqida")), Subject("aqida", "Croyance", "Creed", "العقيدة")),
                ids.map { Channel(channelId(it), "قناة $it", scholar = "S001", scholars = listOf("S001")) },
                listOf(Series("${channelId(1)}:tawhid", "tawhid", channelId(1), items = listOf(videoId(1, 0), null, videoId(1, 1)))),
                mapOf("aqida" to listOf(videoId(2, 0))), videoId(1, 0),
                listOf(Video(videoId(1, 2), channelId(1), "درس", duration = 300, kindCode = "c", subjects = listOf("prayer"))),
            ),
        )
        val files = ManifestFiles(
            put("common", CommonFile.serializer(), common),
            put("scholars", ScholarsFile.serializer(), ScholarsFile(1, scholars = (1..scholars).map { Scholar("S%03d".format(it), nameFr = "Savant $it") })),
            put("books", BooksFile.serializer(), BooksFile(1, listOf(Book("tawhid", subject = "aqida", level = 2)))),
            compilations?.let { put("compilations", CompilationsFile.serializer(), it) },
            words?.let { put("words", WordsFile.serializer(), it) },
            scholar = mapOf("S001" to put("s/S001", ScholarFile.serializer(), ScholarFile(1, "S001"))),
            channel = ids.associate { c ->
                channelId(c) to put(
                    "ch/${channelId(c)}", ChannelFile.serializer(),
                    editChannel(ChannelFile(1, channelId(c), (0 until count(c)).map { Video(videoId(c, it), title = "درس $it", duration = 300) })), count(c),
                )
            },
        )
        val manifest = editManifest(
            Manifest(
                1, version, "2026-12-24T03:23:00Z", minApp, 1,
                Counts(channels, ids.sumOf(::count), scholars, common.series.size, compilations?.compilations?.size ?: 0, words?.lemmas?.size ?: 0), files, removed, before, drop,
            ),
        )
        val bytes = CatalogJson.format.encodeToString(Manifest.serializer(), manifest).toByteArray()
        out.content["manifest.json"] = bytes
        if (sign != null) out.sign(sign)
        return out
    }

    /** The same version, published after [previous]. */
    fun after(previous: Fixture) = copy(before = previous.figures(), drop = drop ?: previous.drop)
    /** The same version, with its own drop announced. */
    fun announced(reason: String? = "savants filtrés") = copy(drop = figures().copy(reason = reason))
    fun figures() = Figures(version, channels, (1..channels).sumOf(::count), scholars)

    fun manifest(): Manifest = CatalogJson.format.decodeFromString(Manifest.serializer(), files(null).content.getValue("manifest.json").decodeToString())

    companion object {
        const val EXTRA = "extra_video"
        val limits = CatalogLimits(minChannels = 5)
    }
}

internal class MemoryFiles(val content: MutableMap<String, ByteArray> = LinkedHashMap()) : CatalogFiles {
    val opened = ArrayList<String>()

    override fun read(path: String, limit: Int): ByteArray? = content[path].also { opened += path }

    fun sign(with: KeyPair) {
        val sig = Signature.getInstance("SHA256withRSA").run { initSign(with.private); update(content.getValue("manifest.json")); sign() }
        content["manifest.sig"] = Base64.getMimeEncoder().encode(sig) // several lines, as openssl and base64 write it
    }

    fun find(prefix: String) = content.keys.first { it.startsWith(prefix) }
}
