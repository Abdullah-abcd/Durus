package com.durus.testing

import com.durus.core.catalog.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import java.util.zip.GZIPOutputStream
import kotlinx.serialization.SerializationStrategy

/** A small catalogue as the server publishes it: compressed files named after their hash, and a signed manifest. */
data class PublishedCatalog(
    val version: Long = 1,
    /** Channel number → its videos. */
    val videos: Map<Int, List<Video>> = (1..6).associateWith { c -> List(10) { video(c, it) } },
    val scholars: List<Scholar> = listOf(Scholar("S001", nameFr = "Premier", specialties = listOf("fiqh")), Scholar("S002", nameFr = "Second", teachers = listOf("S001"))),
    val compilations: CompilationsFile? = CompilationsFile(
        1, listOf(Compilation("prayer-1", titleFr = "La prière", subject = "prayer", keywords = listOf("salat"), segments = listOf(Segment(videoId(1, 0), 10, 60), Segment(EXTRA, 5, 50, label = "un extrait")))),
        listOf(Video(EXTRA, channel = channelId(999), title = "hors liste", duration = 100)),
    ),
    val words: WordsFile? = WordsFile(
        1, "essai", "CC0", listOf("en"), listOf(Lemma("ذَهَبَ", 1, en = "he went", st = "ok"), Lemma("ذَهَب", 2, en = "gold", st = "ok"), Lemma("علم", en = "knowledge")),
        mapOf("العلم" to "علم"),
    ),
    val biography: String = "Une vie",
) {
    /** Writes in [dir] the manifest and the files whose path passes [only]. */
    fun writeTo(dir: File, sign: KeyPair = keys, only: (String) -> Boolean = { true }): File {
        dir.mkdirs()
        fun <T> put(name: String, type: SerializationStrategy<T>, value: T, n: Int? = null): FileRef {
            val raw = CatalogJson.format.encodeToString(type, value).toByteArray()
            val bytes = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(raw) } }.toByteArray()
            val sha = Integrity.sha256(bytes)
            val path = "$name.${sha.take(8)}.json.gz"
            if (only(path)) File(dir, path).run { parentFile!!.mkdirs(); writeBytes(bytes) }
            return FileRef(path, sha, bytes.size.toLong(), n)
        }
        val files = ManifestFiles(
            put("common", CommonFile.serializer(), CommonFile(
                1, listOf(Subject("prayer", "Prière", "Prayer", "الصلاة")),
                videos.keys.map { Channel(channelId(it), "قناة $it", scholar = "S001", scholars = listOf("S001", "S002"), langs = listOf("ar"), n = videos.getValue(it).size) },
                listOf(Series("${channelId(1)}:tawhid", "tawhid", channelId(1), items = listOf(videoId(1, 0), null, videoId(1, 1)))),
                mapOf("prayer" to listOf(videoId(2, 0))), videoId(1, 0), listOf(video(2, 0).copy(channel = channelId(2))),
            )),
            put("scholars", ScholarsFile.serializer(), ScholarsFile(1, scholars = scholars)),
            put("books", BooksFile.serializer(), BooksFile(1, listOf(Book("tawhid", titleFr = "L'unicité", subject = "prayer")))),
            compilations?.let { put("compilations", CompilationsFile.serializer(), it) },
            words?.let { put("words", WordsFile.serializer(), it) },
            scholar = mapOf("S001" to put("s/S001", ScholarFile.serializer(), ScholarFile(1, "S001", LocalText(fr = biography), listOf(Proof(quoteFr = "preuve", checked = true))))),
            channel = videos.entries.associate { (c, list) -> channelId(c) to put("ch/${channelId(c)}", ChannelFile.serializer(), ChannelFile(1, channelId(c), list), list.size) },
        )
        val manifest = CatalogJson.format.encodeToString(Manifest.serializer(), Manifest(
            1, version, "2026-12-24T03:23:00Z", 1, 1,
            Counts(videos.size, videos.values.sumOf { it.size }, scholars.size, 1, compilations?.compilations?.size ?: 0, words?.lemmas?.size ?: 0), files,
        )).toByteArray()
        File(dir, "manifest.json").writeBytes(manifest)
        val sig = Signature.getInstance("SHA256withRSA").run { initSign(sign.private); update(manifest); sign() }
        File(dir, "manifest.sig").writeBytes(Base64.getMimeEncoder().encode(sig))
        return dir
    }

    companion object {
        const val EXTRA = "extra_video"
        val keys: KeyPair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair() }
        val limits = CatalogLimits(minChannels = 3)
        fun channelId(i: Int) = "UC" + "channel%015d".format(i)
        fun videoId(channel: Int, i: Int) = "v%04d_%05d".format(channel, i)
        fun video(c: Int, i: Int) = Video(
            videoId(c, i), title = "شرح الزواج $c - الدرس $i", titleFr = "Le mariage, leçon $i", duration = 300, published = 1_700_000_000L + c * 100 + i,
            kindCode = "c", image = "V", subjects = listOf("prayer"), duplicateGroup = if (i == 3) videoId(1, 3) else null,
        )
    }
}
