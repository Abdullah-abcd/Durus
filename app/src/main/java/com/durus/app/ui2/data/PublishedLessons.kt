package com.durus.app.ui2.data

import androidx.sqlite.db.SimpleSQLiteQuery
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.LightVideo
import com.durus.app.data.catalogdb.strings
import com.durus.core.catalog.CatalogJson
import com.durus.core.catalog.ShopLink
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Visual
import com.durus.core.text.TextNorm
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer

/** The catalogue made by our server. [stamp]: its version, and what is loaded of it. */
class PublishedLessons(
    private val db: CatalogDb, override val stamp: Any, private val nowSec: () -> Long = { System.currentTimeMillis() / 1000 },
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : LessonSource {
    private val dao = db.shelf()
    private val lists = HashMap<String, List<String>>()
    private class Channels(val scholar: Map<String, String?>, val official: Set<String>, val languages: Map<String, List<String>>)
    @Volatile private var known: Channels? = null

    /** Few different lists for many videos: each is read, and kept, once. */
    private fun list(json: String) = synchronized(lists) { lists.getOrPut(json) { strings(json) } }

    override suspend fun shelf(): Catalogue = withContext(io) {
        val catalog = db.catalog()
        val rows = catalog.channels().first()
        val speakers = dao.channelScholars().groupBy({ it.channelId }, { it.scholarId })
        channels()
        val own = rows.associate { it.id to it.scholarId }
        val where = HashMap<String, MutableList<String>>()
        speakers.forEach { (channel, ids) -> ids.forEach { where.getOrPut(it) { ArrayList() } += channel } }
        val series = dao.series().map { SeriesInfo(it.id, it.bookId, it.channelId, it.scholarId ?: known!!.scholar[it.channelId], it.playlist, it.lessons) }
        val sizes = dao.compilationSizes().associateBy { it.id }
        val each = (POOL / rows.size.coerceAtLeast(1)).coerceIn(EACH)
        val pool = LinkedHashMap<String, RankedVideo>()
        for (c in rows) for (v in dao.bestOf(c.id, each)) pool[v.id] = v.ranked()
        val fresh = SimpleSQLiteQuery("SELECT ${LightVideo.COLUMNS} FROM video v WHERE v.extra = 0 AND v.published_at > ? AND (v.kind IS NULL OR v.kind <> 'r') ORDER BY v.published_at DESC LIMIT $NEW", arrayOf(nowSec() - NEW_DAYS * 86_400L))
        for (v in dao.find(fresh)) pool.getOrPut(v.id) { v.ranked() }
        Catalogue(
            catalog.subjects().first().filter { it.id !in NOT_A_SUBJECT }.map { s ->
                Subject(s.id, s.fr, s.en, s.ar, strings(s.near), KnownSubjects.words(s.id))
            },
            rows.associate { it.id to ChannelInfo(it.id, it.name, it.nameTr, it.avatar, it.official == true, known!!.scholar[it.id], it.n) },
            catalog.scholars().first().associate { s -> s.id to ScholarInfo(s.id, s.nameFr, s.nameEn, s.nameAr, where[s.id].orEmpty().sortedBy { own[it] != s.id }) },
            catalog.books().first().associate { b ->
                b.id to BookInfo(b.id, b.titleAr, b.titleFr, b.titleEn, b.author, b.subject, b.level, CatalogJson.format.decodeFromString(LINKS, b.links).filter { it.url.startsWith("https://") }.map { BookLink(it.shop, it.url) })
            },
            series,
            catalog.compilations().first().mapNotNull { c -> sizes[c.id]?.let { CompilationInfo(c.id, c.titleFr, c.titleEn, c.titleAr ?: c.title, c.subjectId, strings(c.keywords), it.parts, it.seconds, it.firstVideo) } },
            pool.values.toList(),
        )
    }

    private suspend fun channels(): Channels = known ?: withContext(io) {
        val rows = db.catalog().channels().first()
        val speakers = dao.channelScholars().groupBy({ it.channelId }, { it.scholarId })
        // Several scholars in one channel and none is its own: nobody knows who speaks. Never guessed.
        Channels(rows.associate { it.id to (it.scholarId ?: speakers[it.id]?.singleOrNull()) }, rows.filter { it.official == true }.mapTo(HashSet()) { it.id }, rows.associate { it.id to strings(it.langs) }).also { known = it }
    }

    private fun LightVideo.ranked(): RankedVideo {
        val c = known!!
        val said = c.languages[channelId].orEmpty(); val translated = list(tr)
        return RankedVideo(
            id, channelId, c.scholar[channelId], Visual.of(visual), durationS, publishedAt, bookId, lessonNo, level, list(subjects), dupGroup,
            if (translated.isEmpty()) said else (said + translated).distinct(), officialChannel = channelId in c.official,
        )
    }

    override suspend fun find(query: Query, limit: Int): List<RankedVideo> = withContext(io) {
        channels()
        val words = TextNorm.tokens(query.text).map(TextNorm::stem).filter { it.isNotEmpty() }.distinct().take(8)
        if (query.text.isNotBlank() && words.isEmpty()) return@withContext emptyList()
        val where = ArrayList<String>(); val values = ArrayList<Any>()
        var from = "video v"
        if (words.isNotEmpty()) { from = "video_fts f JOIN video v ON v.row = f.rowid"; where += "f.norm MATCH ?"; values += words.joinToString(" ") { "$it*" } }
        where += "v.extra = 0"
        query.subject?.let { where += "v.id IN (SELECT video_id FROM video_subject WHERE subject_id = ?)"; values += it }
        if (query.scholarSeen) where += "v.visual = 'V'"
        query.seconds?.let { where += "v.duration_s >= ? AND v.duration_s <= ?"; values += it.first; values += it.last }
        query.channels?.let { ids ->
            if (ids.isEmpty()) return@withContext emptyList()
            where += ids.take(500).joinToString(",", "v.channel_id IN (", ")") { "?" }; values.addAll(ids.take(500))
        }
        // Recitations have their own place (« Coran »); the search finds them all the same.
        if (words.isEmpty()) where += "(v.kind IS NULL OR v.kind <> 'r')"
        dao.find(SimpleSQLiteQuery("SELECT ${LightVideo.COLUMNS} FROM $from WHERE ${where.joinToString(" AND ")} ORDER BY v.published_at DESC, v.id LIMIT $limit", values.toTypedArray())).map { it.ranked() }
    }

    override suspend fun byId(ids: Collection<String>): List<RankedVideo> = withContext(io) {
        channels()
        ids.distinct().chunked(500).flatMap { part ->
            dao.find(SimpleSQLiteQuery("SELECT ${LightVideo.COLUMNS} FROM video v WHERE v.extra = 0 AND v.id IN (${part.joinToString(",") { "?" }})", part.toTypedArray()))
        }.map { it.ranked() }
    }

    override suspend fun titles(ids: Collection<String>): Map<String, LessonTitle> = withContext(io) {
        ids.distinct().chunked(500).flatMap(dao::titles).associate { it.id to LessonTitle(it.id, it.channelId, it.title, it.titleFr, it.durationS, it.publishedAt) }
    }

    override suspend fun lessonsOf(book: String): List<RankedVideo> = withContext(io) {
        channels()
        val placed = LinkedHashMap<String, RankedVideo>()
        for (s in db.catalog().seriesOf(book)) {
            val items = db.catalog().seriesItems(s.id)
            val videos = byId(items.map { it.videoId }).associateBy { it.id }
            // The catalogue has settled the numbers of a series: they win over the one read in the title.
            for (i in items) videos[i.videoId]?.let { placed[it.id] = it.copy(channel = s.channelId, book = book, lesson = i.lessonNo, playlist = s.id, playlistPos = i.lessonNo) }
        }
        val others = dao.find(SimpleSQLiteQuery("SELECT ${LightVideo.COLUMNS} FROM video v WHERE v.extra = 0 AND v.book_id = ? ORDER BY v.channel_id, v.lesson_no", arrayOf(book)))
        placed.values + others.filter { it.id !in placed }.map { it.ranked() }
    }

    private companion object {
        /** About 10 MB in memory. */
        const val POOL = 40_000
        val EACH = 20..200
        const val NEW = 5_000
        const val NEW_DAYS = 31
        /** Recitations are the shelf « Coran », not a subject to learn. */
        val NOT_A_SUBJECT = setOf("recitation")
        val LINKS = ListSerializer(ShopLink.serializer())
    }
}
