package com.durus.app.ui2

import com.durus.app.core.BackgroundErrors
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.app.ui2.data.BookInfo
import com.durus.app.ui2.data.BookLink
import com.durus.app.ui2.data.ChannelInfo
import com.durus.app.ui2.data.CompilationInfo
import com.durus.app.ui2.data.FileProofs
import com.durus.app.ui2.data.Hands
import com.durus.app.ui2.data.KnownSubjects
import com.durus.app.ui2.data.LessonSource
import com.durus.app.ui2.data.LessonTitle
import com.durus.app.ui2.data.MarksStore
import com.durus.app.ui2.data.NoProofs
import com.durus.app.ui2.data.Habits
import com.durus.app.ui2.data.Query
import com.durus.app.ui2.data.ScholarInfo
import com.durus.app.ui2.data.ScholarProofs
import com.durus.app.ui2.data.SeriesInfo
import com.durus.app.ui2.data.Catalogue
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.Titles
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Visual
import com.durus.core.rank.Watched
import com.durus.core.text.TextNorm
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The real lessons of the mockup, with the real [Study] on them: only the network, the player and the databases are false. */
class StudyWorld(dir: File, proofs: Boolean = true, val empty: Boolean = false, private val name: String = "marks", compilations: com.durus.app.data.Compilations = com.durus.app.data.Compilations.None) {
    val playing = MutableStateFlow<String?>(null)
    var now = LocalDate.of(2026, 12, 24).atTime(10, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
    val clock = Clock { now }
    val scope: CoroutineScope = BackgroundErrors.scope(Dispatchers.IO)
    val errors = CopyOnWriteArrayList<Failure>()
    val played = CopyOnWriteArrayList<Pair<QueueContext, Int>>()
    var broken = false
    val lessons = TestLessons()
    val source = MutableStateFlow<LessonSource?>(lessons)
    val person = MutableStateFlow(Habits())
    val settings = SettingsStore(androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = scope) { File(dir, "$name.preferences_pb") }) { "fr" }
    val marks = MarksStore(settings, clock) { errors += it }
    private val files = FileProofs { n -> StudyWorld::class.java.getResource("/scholars/$n")?.readText() }

    val places = java.util.concurrent.CopyOnWriteArrayList<Pair<com.durus.core.rec.OpenedFrom, com.durus.app.ui2.data.DrawPlace?>>()
    val playedFrom = CopyOnWriteArrayList<Pair<String, Long>>()
    val planned = CopyOnWriteArrayList<Pair<String, LocalDate>>()
    private val hands = object : Hands {
        override suspend fun schedule(video: QueueItem, day: LocalDate) { keep(video, true); planned += video.videoId to day }
        override suspend fun keep(video: QueueItem, on: Boolean) = person.update { p ->
            p.copy(planned = if (on) p.planned + video.videoId else p.planned - video.videoId, kept = if (on) p.kept + (video.videoId to LocalDate.of(2026, 12, 24)) else p.kept - video.videoId)
        }
        override suspend fun hide(videoId: String, on: Boolean) = person.update { it.copy(hidden = if (on) it.hidden + videoId else it.hidden - videoId) }
        override suspend fun follow(row: SavedRow, on: Boolean) = person.update { it.copy(saved = if (on) it.saved + (row.key to row) else it.saved - row.key) }
        override suspend fun playFrom(lesson: QueueItem, atMs: Long) { playedFrom += lesson.videoId to atMs }
        override suspend fun play(list: QueueContext, index: Int, from: com.durus.core.rec.OpenedFrom, draw: com.durus.app.ui2.data.DrawPlace?) { played += list to index; places += from to draw }
    }
    val study = Study(scope, source, person, marks, Titles(MutableStateFlow("fr")), hands, if (proofs) ScholarProofs { files.page(it) } else NoProofs, clock, { ZoneId.of("UTC") }, { "fr" }, onError = { errors += it }, compilations = compilations, playing = playing)

    fun watch(id: String, part: Float, at: Long = now) = person.update { p ->
        p.copy(watched = p.watched.filterNot { it.videoId == id } + Watched(id, if (part > 0f) 61_000 else 0, part >= 0.95f, at), part = p.part + (id to part))
    }
    fun follow(kind: String, ref: String) = person.update { it.copy(saved = it.saved + (SavedRow.keyOf(kind, ref) to SavedRow(SavedRow.keyOf(kind, ref), kind, ref, now))) }

    @Serializable private class S(val id: String, val fr: String, val ar: String)
    @Serializable private class V(val id: String, val s: String, val m: String, val d: Int, val c: String, val b: String? = null, val n: Int? = null, val fr: String, val ar: String)
    @Serializable private class All(val scholars: List<S>, val videos: List<V>)

    inner class TestLessons : LessonSource {
        private val all = Json.decodeFromString(All.serializer(), StudyWorld::class.java.getResource("/explore.json")!!.readText())
        private val books = mapOf("tawhid" to Triple("Kitâb at-Tawhîd", "كتاب التوحيد", 1), "rawd" to Triple("Ar-Rawd al-Mourbi’", "الروض المربع", 3), "umda" to Triple("’Oumdat al-Ahkâm", "عمدة الأحكام", 2), "yatima" to Triple("Al-Yatîma", "اليتيمة", null))
        /** Twelve lessons of the first book, one lost, and a second explanation. */
        private val more = (3..12).filter { it != 7 }.map { V("t$it", "S${100 + 7}", "aqida", 3000 + it * 60, "T", "tawhid", it, "Leçon $it · Explication de « Kitâb at-Tawhîd »", "الدرس $it ــ شرح كتاب التوحيد") } +
            (1..4).map { V("x$it", "S034", "aqida", 2400 + it * 60, "V", "tawhid", it, "Leçon $it · Kitâb at-Tawhîd expliqué", "الدرس $it من كتاب التوحيد") }
        private val videos = (all.videos.filter { it.id !in setOf("t35", "t47") } + more).associateBy { it.id }
        override val stamp: Any = 1
        private fun channel(s: String) = "UC$s"
        private fun V.ranked(i: Int) = RankedVideo(
            id, channel(s), s, Visual.of(c), d, now / 1000 - (if (id in setOf("e200", "v6", "e204")) 86_400L * 2 else 86_400L * (40 + i)), b, n, null, listOf(m).filter { it != "recitation" }, languages = listOf("ar"),
        )
        val ranked = videos.values.mapIndexed { i, v -> v.ranked(i) }.associateBy { it.id }
        private fun check() { if (broken) throw java.io.IOException("no disk") }

        override suspend fun shelf(): Catalogue {
            check()
            if (empty) return Catalogue(emptyList(), emptyMap(), emptyMap(), emptyMap(), emptyList(), emptyList(), emptyList())
            return Catalogue(
                KnownSubjects.all,
                all.scholars.associate { channel(it.id) to ChannelInfo(channel(it.id), "قناة ${it.ar}", "Chaîne de ${it.fr}", null, it.id == "S107", it.id, null) },
                all.scholars.associate { it.id to ScholarInfo(it.id, it.fr, null, it.ar, listOf(channel(it.id))) },
                books.mapValues { (id, b) -> BookInfo(id, b.second, b.first, null, if (id == "tawhid") "Mouhammad ibn ’Abd al-Wahhâb" else null, if (id == "tawhid") "aqida" else "fiqh", b.third, if (id == "tawhid") listOf(BookLink("Librairie", "https://example.org/livre")) else emptyList()) },
                ranked.values.filter { it.book in books }.groupBy { it.channel to it.book!! }.map { (k, l) -> SeriesInfo("${k.first}:${k.second}", k.second, k.first, l.first().scholar, null, if (k.second == "tawhid" && l.size > 5) 14 else l.size) },
                listOf(CompilationInfo("prayer-1", "Les bienfaits de la prière", null, "فضائل الصلاة", "prayer", listOf("salat"), 6, 1260, null)),
                ranked.values.filter { videos.getValue(it.id).m != "recitation" },
            )
        }
        override suspend fun find(query: Query, limit: Int): List<RankedVideo> {
            check()
            val words = TextNorm.tokens(query.text).map(TextNorm::stem)
            return ranked.values.filter { v ->
                val t = videos.getValue(v.id); val norm = (TextNorm.tokens(t.fr) + TextNorm.tokens(t.ar)).map(TextNorm::stem)
                (query.subject == null || query.subject in v.subjects) && (!query.scholarSeen || v.visual == Visual.SCHOLAR) && (query.channels == null || v.channel in query.channels!!) &&
                    (query.seconds == null || v.durationSec!! in query.seconds!!) && words.all { w -> norm.any { it.startsWith(w) } } && (words.isNotEmpty() || t.m != "recitation")
            }.take(limit)
        }
        override suspend fun byId(ids: Collection<String>) = ids.mapNotNull { ranked[it] }
        override suspend fun titles(ids: Collection<String>) = ids.mapNotNull { videos[it] }.associate { it.id to LessonTitle(it.id, channel(it.s), it.ar, it.fr, it.d, null) }
        override suspend fun lessonsOf(book: String) = ranked.values.filter { it.book == book }
    }
}
