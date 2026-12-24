package com.durus.app.ui2.data

import com.durus.app.data.model.Channel
import com.durus.app.data.model.Video
import com.durus.core.rank.RankedVideo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * While no catalogue is published: the channels of the app and their last videos, as in the old interface. What nobody has worked
 * out stays unknown: the picture, the books, the lesson numbers. Subjects come from words of the titles.
 */
class OldLessons(
    override val stamp: Any,
    private val channels: List<Channel>,
    /** The newest first, clips left out. */
    private val latest: () -> List<Video>,
    private val search: (String) -> List<Video>,
    private val isRecitation: (Video) -> Boolean,
    private val scholarOf: (Video, Channel?) -> String?,
    private val arabicName: (String) -> String?,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : LessonSource {
    private class Row(val video: Video, val ranked: RankedVideo, val recitation: Boolean)

    private val byChannel = channels.mapNotNull { c -> c.id?.let { it to c } }.toMap()
    private val one = Mutex()
    private var rows: Map<String, Row>? = null

    private suspend fun rows(): Map<String, Row> = one.withLock { rows ?: withContext(io) { latest().filter { it.channelId in byChannel }.associate { it.id to row(it) } }.also { rows = it } }

    private fun row(v: Video): Row {
        val title = v.title.lowercase()
        val c = byChannel[v.channelId]
        val subjects = WORDS.filter { (_, words) -> words.any { it in title } }.map { it.first }
        return Row(
            v, RankedVideo(
                v.id, v.channelId, scholarOf(v, c), durationSec = v.durationSec.toInt().takeIf { it > 0 }, publishedAtSec = (v.publishedAt / 1000).takeIf { it > 0 },
                subjects = subjects, languages = c?.subtitleLanguages.orEmpty(), officialChannel = c?.official == true,
            ), isRecitation(v),
        )
    }

    override suspend fun shelf(): Catalogue {
        val lessons = rows().values.filter { !it.recitation }.map { it.ranked }
        return withContext(io) {
            val names = (channels.flatMap { it.scholars + listOfNotNull(it.dedicatedTo) }).distinct()
            Catalogue(
                KnownSubjects.all,
                byChannel.mapValues { (id, c) -> ChannelInfo(id, c.name, null, c.avatar, c.official, c.scholarGroup, c.videoCount.toInt().takeIf { it > 0 }, c.url) },
                names.associateWith { n -> ScholarInfo(n, n, n, arabicName(n), channels.filter { n in it.scholars || n == it.dedicatedTo }.sortedBy { it.scholarGroup != n }.mapNotNull { it.id }) },
                emptyMap(), emptyList(), emptyList(), lessons,
            )
        }
    }

    override suspend fun find(query: Query, limit: Int): List<RankedVideo> {
        val all = rows()
        return withContext(io) {
            val found = if (query.text.isBlank()) all.values.asSequence().filter { !it.recitation } else search(query.text).asSequence().mapNotNull { all[it.id] }
            found.map { it.ranked }.filter { v ->
                (query.subject == null || query.subject in v.subjects) && !query.scholarSeen && (query.channels == null || v.channel in query.channels) &&
                    (query.seconds == null || v.length?.let { it in query.seconds } == true)
            }.take(limit).toList()
        }
    }

    override suspend fun byId(ids: Collection<String>): List<RankedVideo> = rows().let { all -> ids.mapNotNull { all[it]?.ranked } }

    override suspend fun titles(ids: Collection<String>): Map<String, LessonTitle> {
        val all = rows()
        val here = ids.mapNotNull { all[it]?.video }
        return here.associate { v -> v.id to LessonTitle(v.id, v.channelId, v.title, null, v.durationSec.toInt().takeIf { it > 0 }, (v.publishedAt / 1000).takeIf { it > 0 }) }
    }

    override suspend fun lessonsOf(book: String): List<RankedVideo> = emptyList()

    private companion object {
        val WORDS = KnownSubjects.all.map { s -> s.id to s.words.map { it.lowercase() } }
    }
}
