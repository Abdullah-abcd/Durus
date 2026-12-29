package com.durus.app.ui2.data

import com.durus.app.data.userdb.ProgressRule
import com.durus.app.data.userdb.UserDao
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.app.data.repo.LibraryRepository
import com.durus.core.rec.OpenedFrom
import com.durus.app.core.AppGraph
import com.durus.app.core.BackgroundErrors
import com.durus.app.core.orReport
import com.durus.app.data.model.Channel
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.app.data.userdb.schema.SignalRow
import com.durus.app.player.Playback
import com.durus.core.rank.Watched
import com.durus.core.util.Clock
import com.durus.core.util.outcome
import java.io.File
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext

/** [Study] on the real things of the app. */
@OptIn(ExperimentalCoroutinesApi::class)
object AppStudy {
    val study: Study by lazy {
        Study(
            AppGraph.io, source(), person(), MarksStore(AppGraph.settingsStore, Clock.System) { BackgroundErrors.note(it) },
            AppTitles.titles, AppHands, Proofs.source, onError = { BackgroundErrors.note(it) },
            compilations = AppGraph.compilations, playing = Playback.state.map { it.playing?.current?.videoId }.distinctUntilChanged(), eases = Ui2Graph.shares.shares.map { it.places },
        )
    }

    /** The published catalogue as soon as there is one; the channels of the app until then. */
    private fun source(): Flow<LessonSource?> = AppGraph.published.transformLatest { published ->
        if (published == null) {
            // A moment after the opening. If it never comes, its failure was reported and the old way works.
            emit(null); delay(OPENING_MS); emitAll(old())
        } else emitAll(published.db.catalog().version().transformLatest { version -> if (version == null) emitAll(old()) else emit(PublishedLessons(published.db, Loaded(version, System.nanoTime()), kept = File(AppGraph.app.cacheDir, "explorer.txt"))) })
    }

    /** The same version is given again when more of its channels arrived. */
    private data class Loaded(val version: Long, val at: Long)

    private fun old(): Flow<LessonSource?> = combine(AppGraph.catalog.channels, AppGraph.catalog.latest) { channels, latest ->
        if (channels.isEmpty()) null else OldLessons(
            channels.hashCode() to latest.hashCode(), channels, { AppGraph.catalog.feedVideos(OLD_VIDEOS) }, AppGraph.catalog::search, AppGraph.catalog::isRecitation,
            AppGraph.catalog::scholarOf, { AppGraph.scholars.get(it)?.nameAr },
        )
    }

    private fun person(): Flow<Habits> = AppGraph.userData.transformLatest { data ->
        if (data != null) { emitAll(personOf(data.db, ZoneId.systemDefault())); return@transformLatest }
        // Not open yet: the first draw must not be made as for somebody who never watched anything.
        delay(OPENING_MS)
        emitAll(combine(AppGraph.library.progress, AppGraph.library.favorites, AppGraph.downloads.downloads) { parts, favorites, downloads ->
            Habits(
                parts.map { (id, part) -> Watched(id, if (part > 0.05f) 61_000 else 0, part >= 0.95f) }, parts,
                kept = favorites.filter { it.kind == Favorite.Kind.WATCH_LATER }.associate { it.ref to null },
                planned = favorites.filter { it.kind == Favorite.Kind.WATCH_LATER }.mapTo(HashSet()) { it.ref },
                downloaded = downloads.filter { it.status == com.durus.app.data.model.Download.Status.DONE }.mapTo(HashSet()) { it.videoId },
            )
        }.distinctUntilChanged())
    }

    private const val OPENING_MS = 6_000L
    private const val OLD_VIDEOS = 20_000
}

/** The gestures of Explorer and its pages. All of them write where the rest of the app reads: the plan and the player through the [Learner]. */
open class PersonHands(
    private val learner: () -> Learner, private val user: () -> UserDao?, private val library: () -> LibraryRepository, private val channel: (id: String) -> Channel?,
) : Hands {
    override suspend fun keep(video: QueueItem, on: Boolean) = learner().keep(video, on)
    override suspend fun schedule(video: QueueItem, day: java.time.LocalDate) { learner().keep(video, true); learner().schedule(video.videoId, day) }

    override suspend fun hide(videoId: String, on: Boolean) {
        val user = user() ?: return
        withContext(Dispatchers.IO) { if (on) user.addSignal(SignalRow(videoId, "hidden", System.currentTimeMillis())) else user.forgetSignals(videoId) }
    }

    override suspend fun follow(row: SavedRow, on: Boolean) {
        if (row.kind == "channel") {
            // The old interface follows channels too: both must agree.
            val known = channel(row.ref) ?: Channel(row.url ?: "https://www.youtube.com/channel/${row.ref}", row.title.orEmpty(), false, emptyList(), null, emptyList(), row.ref, row.image)
            val favorite = Favorite.channel(known)
            if (library().isFavorite(favorite.key) != on) library().toggleFavorite(favorite)
            return
        }
        val user = user() ?: return
        withContext(Dispatchers.IO) { if (on) user.save(row) else user.unsave(row.key) }
    }

    override suspend fun playFrom(lesson: QueueItem, atMs: Long) {
        val begun = user()?.let { withContext(Dispatchers.IO) { it.progressOf(listOf(lesson.videoId)).isNotEmpty() } } == true
        learner().open(QueueContext.single(lesson), OpenedFrom.ELSEWHERE, atMs = atMs.takeIf { !begun })
    }

    override suspend fun stay(lesson: QueueItem, atMs: Long) {
        val row = user()?.let { withContext(Dispatchers.IO) { it.progressOf(listOf(lesson.videoId)).firstOrNull() } }
        learner().open(QueueContext.single(lesson), OpenedFrom.ELSEWHERE, atMs = stayAt(row, atMs, lesson.durationSec))
    }

    override suspend fun play(list: QueueContext, index: Int, from: OpenedFrom, draw: DrawPlace?) {
        // A recitation keeps its list: it says which surah follows.
        if (list.items.size == 1 && !list.key.startsWith(com.durus.app.data.repo.SurahChain.PREFIX)) learner().play(list.items[0].videoId, from, draw = draw, otherwise = list)
        else learner().open(list.copy(index = index), from, draw = draw)
    }
}

/**
 * Where « Rester » goes on: at the extract, [atMs]; null: where the lesson was left (its start if never begun). The jump never costs the
 * person his place, and never makes a lesson count as heard: not forward over a begun lesson, not into the last fifth of a new one.
 * Back before his place is free: what is saved never goes back by playing.
 */
internal fun stayAt(row: ProgressRow?, atMs: Long, durationSec: Long): Long? {
    val saved = row?.positionMs ?: 0
    val safe = when {
        row?.done == true -> true
        saved > 0 -> atMs <= saved + ProgressRule.BACK_MS
        else -> durationSec <= 0 || atMs < durationSec * 800
    }
    return atMs.takeIf { safe }
}

private object AppHands : PersonHands(
    { Ui2Graph.learner }, { AppGraph.userData.value?.db?.user() }, { AppGraph.library }, { id -> AppGraph.catalog.channels.value.firstOrNull { it.id == id } },
) {
    override suspend fun refresh(asked: Boolean) {
        if (asked) outcome("explore_catalogue") { AppGraph.updateCatalogue() }.orReport()
        // Nobody else asks for it in this interface; useless once a catalogue is published.
        if (AppGraph.published.value?.isHere() != true) outcome("explore_channels") { AppGraph.catalog.refresh(auto = !asked) }.orReport()
    }
}
