package com.durus.app.ui2.data

import androidx.sqlite.db.SimpleSQLiteQuery
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.ChannelRow
import com.durus.app.data.catalogdb.LightVideo
import com.durus.app.data.catalogdb.strings
import com.durus.app.data.model.QueueItem
import com.durus.core.catalog.CatalogJson
import com.durus.core.catalog.ShopLink
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Visual
import com.durus.core.text.TextNorm
import com.durus.core.util.Outcome
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer

/** The catalogue made by our server. [stamp]: its version, and what is loaded of it. */
class PublishedLessons(
    private val db: CatalogDb, override val stamp: Any, private val nowSec: () -> Long = { System.currentTimeMillis() / 1000 },
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Where the choice made for Explorer is kept until the catalogue changes: sorting every channel again at each start was its longest wait. */
    private val kept: File? = null,
    /** Up to so many lessons, the whole catalogue is read to choose; above, each channel gives its best. The answer is the same. */
    private val readAll: Int = 120_000,
) : LessonSource {
    private val dao = db.shelf()
    private val lists = HashMap<String, List<String>>()
    private inner class Channels(val scholar: Map<String, String?>, val official: Set<String>, val languages: Map<String, List<String>>) {
        private val both = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
        /** Those of the channel, and those of its translations. The same list for the lessons that say the same. */
        fun spoken(channel: String, tr: String): List<String> {
            val said = languages[channel].orEmpty()
            return if (tr == "[]") said else both.getOrPut("$channel $tr") { (said + list(tr)).distinct() }
        }
    }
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
        val pool = chosen(rows, each).map { it.ranked() }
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
            pool,
        )
    }

    /** The best of each channel, then what is new. */
    private fun chosen(rows: List<ChannelRow>, each: Int): List<LightVideo> {
        val key = "1 $each ${dao.lastRow()} " + rows.joinToString(" ") { "${it.id}:${it.loadedHash}" }.let { "${it.length}-${it.hashCode()}" }
        kept?.takeIf { it.exists() }?.let { f ->
            // Damaged, or of another catalogue: made again.
            outcome("explorer_kept") { f.readText().let { t -> if (t.substringBefore('\n') == key) LightVideo.lines(t, key.length + 1) else null } }.orNull()?.let { return it }
        }
        val since = nowSec() - NEW_DAYS * 86_400L
        val all = if (rows.sumOf { it.n ?: 0 } > readAll) null else (0..(dao.lastRow() ?: 0) step PART).flatMap { LightVideo.lines(dao.part(it, it + PART)) }
        val best = if (all == null) rows.flatMap { LightVideo.lines(dao.bestOf(it.id, each)) } else all.groupBy { it.channelId }.let { by -> rows.flatMap { by[it.id].orEmpty().sortedWith(BEST_FIRST).take(each) } }
        val fresh = if (all == null) LightVideo.lines(dao.newSince(since, NEW)) else all.filter { (it.publishedAt ?: 0) > since }.sortedWith(NEWEST).take(NEW)
        val chosen = LinkedHashMap<String, LightVideo>(best.size * 2)
        for (v in best) chosen[v.id] = v
        for (v in fresh) chosen.getOrPut(v.id) { v }
        kept?.let { f ->
            val written = outcome("explorer_keep") {
                val whole = File(f.path + ".new")
                whole.bufferedWriter().use { w -> w.append(key).append('\n'); chosen.values.forEachIndexed { i, v -> if (i > 0) w.append(LightVideo.NEXT_LINE); v.writeTo(w) } }
                check(whole.renameTo(f))
            }
            if (written is Outcome.Fail) f.delete() // a full phone: it is made again next time
        }
        return chosen.values.toList()
    }

    private suspend fun channels(): Channels = known ?: withContext(io) {
        val rows = db.catalog().channels().first()
        val speakers = dao.channelScholars().groupBy({ it.channelId }, { it.scholarId })
        // Several scholars in one channel and none is its own: nobody knows who speaks. Never guessed.
        Channels(rows.associate { it.id to (it.scholarId ?: speakers[it.id]?.singleOrNull()) }, rows.filter { it.official == true }.mapTo(HashSet()) { it.id }, rows.associate { it.id to strings(it.langs) }).also { known = it }
    }

    private fun LightVideo.ranked(): RankedVideo {
        val c = known!!
        return RankedVideo(
            id, channelId, c.scholar[channelId], Visual.of(visual), durationS, publishedAt, bookId, lessonNo, level, list(subjects), dupGroup,
            c.spoken(channelId, tr), officialChannel = channelId in c.official,
        )
    }

    override suspend fun find(query: Query, limit: Int): List<RankedVideo> {
        val words = TextNorm.tokens(query.text).map(TextNorm::stem).filter { it.isNotEmpty() }.distinct().take(8)
        if (query.text.isNotBlank() && words.isEmpty()) return emptyList()
        return matching(if (words.isEmpty()) emptyList() else listOf(words.joinToString(" ") { "$it*" }), query, limit)
    }

    /** One « MATCH » for each group: some phones read « a b OR c » as « a (b OR c) », others as « (a b) OR c ». « NEAR » goes before « OR » on all. */
    override suspend fun speaking(groups: List<List<List<String>>>, query: Query, limit: Int): List<RankedVideo> =
        matching(groups.map { group -> group.flatMap(::written).distinct().joinToString(" OR ") { words -> words.joinToString(" NEAR/6 ") } }, query, limit)

    /** A short word is taken whole: « hajj » begins no other word, « sin » begins many. An Arabic one may be glued to و ب ل. */
    private fun written(words: List<String>): List<List<String>> {
        val asked = words.map { w -> if (w.length < 4 && words.size == 1) w else "$w*" }
        val arabic = words.size == 1 && words[0].length > 2 && words[0].all { it in '\u0621'..'\u064A' }
        return if (arabic) listOf(asked) + GLUED.map { listOf(it + asked[0]) } else listOf(asked)
    }

    private suspend fun matching(match: List<String>, query: Query, limit: Int): List<RankedVideo> = withContext(io) {
        channels()
        val where = ArrayList<String>(); val values = ArrayList<Any>()
        var from = "video v"
        match.forEachIndexed { i, m ->
            if (i == 0) { from = "video_fts f JOIN video v ON v.row = f.rowid"; where += "f.norm MATCH ?" } else where += "v.row IN (SELECT rowid FROM video_fts WHERE norm MATCH ?)"
            values += m
        }
        where += "v.extra = 0"
        query.subject?.let { where += "v.id IN (SELECT video_id FROM video_subject WHERE subject_id = ?)"; values += it }
        if (query.scholarSeen) where += "v.visual = 'V'"
        query.seconds?.let { where += "v.duration_s >= ? AND v.duration_s <= ?"; values += it.first; values += it.last }
        query.channels?.let { ids ->
            if (ids.isEmpty()) return@withContext emptyList()
            where += ids.take(500).joinToString(",", "v.channel_id IN (", ")") { "?" }; values.addAll(ids.take(500))
        }
        // Recitations have their own place (« Coran »); the search finds them all the same.
        if (match.isEmpty()) where += "(v.kind IS NULL OR v.kind <> 'r')"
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
        val GLUED = listOf("و", "ب", "ل")
        /** About 10 MB in memory. */
        const val POOL = 40_000
        val EACH = 20..200
        const val NEW = 5_000
        /** A text of about 200 KB: Android refuses 2 MB. */
        const val PART = 2_000
        /** The order of `ShelfDao.bestOf`. */
        val NEWEST = compareByDescending<LightVideo> { it.publishedAt }.thenBy { it.id }
        val BEST_FIRST = compareBy<LightVideo> { when (it.visual) { "V" -> 0; "T" -> 2; else -> 1 } }.then(NEWEST)
        const val NEW_DAYS = 31
        /** Recitations are the shelf « Coran », not a subject to learn. */
        val NOT_A_SUBJECT = setOf("recitation")
        val LINKS = ListSerializer(ShopLink.serializer())
    }
}

/** A lesson known by its address alone. */
suspend fun CatalogDb.lessonOf(videoId: String): QueueItem? = withContext(Dispatchers.IO) {
    shelf().titles(listOf(videoId)).firstOrNull()?.let { v ->
        QueueItem(v.id, v.title, catalog().channels().first().firstOrNull { it.id == v.channelId }?.name.orEmpty(), (v.durationS ?: 0).toLong(), v.channelId, (v.publishedAt ?: 0) * 1000)
    }
}
