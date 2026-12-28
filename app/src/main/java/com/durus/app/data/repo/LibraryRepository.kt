package com.durus.app.data.repo

import com.durus.core.plan.PlanItem
import com.durus.app.data.userdb.changePlanItems
import com.durus.app.data.userdb.schema.VideoRefRow
import android.os.Looper
import com.durus.app.core.BackgroundErrors
import com.durus.app.core.SerialWriter
import com.durus.app.core.orReport
import com.durus.app.data.db.ContextDao
import com.durus.app.data.db.FavoriteDao
import com.durus.app.data.db.ProgressDao
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.core.player.Sample
import com.durus.core.player.SavedPosition
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * What the user did: progress in each video, lists to continue, favorites, as today's screens know them.
 *
 * Until [attach], and when `user.db` cannot be used, everything is in the old database, as before the rebuild. After it,
 * `user.db` is the truth: it is what is read. Each change is still written in the old database too, so that going back to an
 * older version of the app loses nothing.
 */
class LibraryRepository(
    private val progressDao: ProgressDao,
    private val contextDao: ContextDao,
    private val favoriteDao: FavoriteDao,
    private val io: CoroutineScope,
) {
    private val _progress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progress: StateFlow<Map<String, Float>> = _progress.asStateFlow()

    private val _continueWatching = MutableStateFlow<List<QueueContext>>(emptyList())
    val continueWatching: StateFlow<List<QueueContext>> = _continueWatching.asStateFlow()

    private val _favorites = MutableStateFlow<List<Favorite>>(emptyList())
    val favorites: StateFlow<List<Favorite>> = _favorites.asStateFlow()

    /** Every change goes through here, one after the other, in the order it was asked. */
    private val writer = SerialWriter(io) { BackgroundErrors.note("library", it) }

    @Volatile private var user: UserLibrary? = null
    /** Something was written in the old database only: to import before `user.db` is used. */
    private var writtenBefore = false
    private var following: Job? = null
    /** The old favourites changed: the list of `user.db` depends on them too. */
    private val oldChanged = MutableStateFlow(0)

    init {
        writer.submit { reloadAll() }
    }

    private fun reloadAll() {
        _progress.value = progressDao.fractions()
        _continueWatching.value = contextDao.unfinished(20).filter { it.key != SHORTS }
        _favorites.value = favoriteDao.all()
    }

    // ---- the new database ----

    val usesUserDb: Boolean get() = user != null

    /**
     * From now on `user.db` is used. [importAgain] takes what the old database received since the first import; when it fails,
     * nothing changes.
     */
    suspend fun attach(library: UserLibrary, importAgain: suspend () -> Outcome<*>): Outcome<Unit> {
        val answer = CompletableDeferred<Outcome<Unit>>()
        writer.submit {
            val again = if (writtenBefore) runBlocking { importAgain() } else Outcome.Ok(Unit)
            val ready = if (again is Outcome.Fail) again else outcome("library") {
                show(library.fractions(), library.unfinished(20), library.favorites(favoriteDao.all()))
                user = library
                follow(library)
            }
            answer.complete(if (ready is Outcome.Fail) ready else Outcome.Ok(Unit))
        }
        return answer.await()
    }

    private fun show(progress: Map<String, Float>, lists: List<QueueContext>, favorites: List<Favorite>) {
        _progress.value = progress
        _continueWatching.value = lists
        _favorites.value = favorites
    }

    private fun follow(library: UserLibrary) {
        val dao = library.db.user()
        following = io.launch {
            launch { dao.progress().conflate().safely { _progress.value = library.fractions(it) } }
            launch { combine(dao.lists(), dao.progress()) { _, _ -> }.conflate().safely { _continueWatching.value = library.unfinished(20) } }
            launch { combine(dao.saved(), dao.plan(), oldChanged) { _, _, _ -> }.conflate().safely { _favorites.value = library.favorites(favoriteDao.all()) } }
        }
    }

    /** `user.db` cannot be read any more (a damaged file): the old database, which has everything, takes over until the next start. */
    private suspend fun <T> Flow<T>.safely(show: suspend (T) -> Unit) = catch { e -> fallBack(Failure("library", "user.db", e)) }.collect { v ->
        outcome("library") { show(v) }.let { if (it is Outcome.Fail) fallBack(it.cause) }
    }

    private fun fallBack(cause: Failure) {
        BackgroundErrors.note(cause)
        writer.submit {
            if (user == null) return@submit
            user = null
            following?.cancel()
            writtenBefore = true
            reloadAll()
        }
    }

    /** The same change in the old database, then in the new one. A failure of one does not stop the other. */
    private fun change(old: () -> Unit, shown: () -> Unit = {}, new: (UserLibrary) -> Unit) = writer.submit {
        val library = user
        if (library == null) { writtenBefore = true; old(); shown(); return@submit }
        outcome("library_old") { old() }.orReport()
        outcome("library") { new(library) }.orReport()
    }

    /** From `user.db`; from the old database without it, and on the main thread, where Room refuses to work. */
    private fun <T : Any> reading(old: () -> T?, new: (UserLibrary) -> T?): T? {
        val library = user
        if (library == null || Looper.getMainLooper().isCurrentThread) return old()
        return when (val answer = outcome("library_read") { new(library) }) {
            is Outcome.Ok -> answer.value
            is Outcome.Fail -> { BackgroundErrors.note(answer.cause); old() }
        }
    }

    /** Everything asked before is on the disk (or waits for space on a full phone). */
    suspend fun flush() {
        writer.read { }
        user?.progress?.flush()
    }

    // ---- progress & lists (called from the player, off the main thread) ----

    /** Where the lesson was left, once everything already asked to be saved is saved. */
    suspend fun place(videoId: String): SavedPosition? {
        writer.read { }
        user?.let { library ->
            when (val answer = outcome("library_place") { library.progress.load(videoId) }) {
                is Outcome.Ok -> return answer.value
                is Outcome.Fail -> BackgroundErrors.note(answer.cause)
            }
        }
        return writer.read { progressDao.get(videoId) }?.let { (pos, dur) -> SavedPosition(pos.coerceAtLeast(0), done = dur > 0 && pos >= dur * SEEN) }
    }

    fun context(key: String): QueueContext? = reading({ contextDao.get(key) }) { it.context(key) }

    /** [list]: the list the lesson belongs to, with its new place, for "Continue watching". */
    fun save(sample: Sample, list: QueueContext?, lastPlayId: Long = 0, speed: Float = 1f) = change(
        old = {
            // The date of the line itself, in both databases: that is how the importer knows it already has it.
            progressDao.put(sample.videoId, sample.posMs, sample.durMs, sample.at)
            list?.let { contextDao.put(it.copy(updatedAt = sample.at)) }
        },
        shown = {
            if (sample.durMs > 0) _progress.value = _progress.value + (sample.videoId to (sample.posMs.toFloat() / sample.durMs).coerceIn(0f, 1f))
            if (list != null) _continueWatching.value = contextDao.unfinished(20).filter { it.key != SHORTS }
        },
    ) { it.save(sample, list, lastPlayId, speed) }

    fun removeFromContinue(key: String, done: () -> Unit = {}) {
        change(
            old = { contextDao.delete(key) },
            shown = { _continueWatching.value = contextDao.unfinished(20).filter { it.key != SHORTS } },
        ) { it.removeList(key) }
        writer.submit { done() }
    }

    /** Removes a single video from the history (series keep their progress). */
    fun removeFromHistory(videoId: String, done: () -> Unit = {}) {
        change(
            old = {
                contextDao.recent(1_000).filter { it.items.size == 1 && it.current?.videoId == videoId }.forEach { contextDao.delete(it.key) }
                com.durus.app.data.hub.Signals.forget(videoId)
            },
            shown = { _continueWatching.value = contextDao.unfinished(20).filter { it.key != SHORTS } },
        ) { it.forget(videoId) }
        writer.submit { done() } // after the change: the writer keeps the order
    }

    /** Every series ever started (playlists, channels), finished ones included. */
    fun allSeries(): List<QueueContext> =
        reading({ contextDao.recent(300) }) { it.recent(300) }.orEmpty().filter { it.key != SHORTS && it.items.size > 1 }

    /** Everything watched, newest first (the full history page). */
    fun recentLists(limit: Int) = recentContexts(limit).filter { it.key != SHORTS }

    /** Everything begun and not finished (the full "Continue watching" page). */
    fun unfinished(limit: Int) = reading({ contextDao.unfinished(limit) }) { it.unfinished(limit) }.orEmpty().filter { it.key != SHORTS }

    fun recentContexts(limit: Int): List<QueueContext> = reading({ contextDao.recent(limit) }) { it.recentlyWatched(limit) }.orEmpty()

    /** Videos watched recently (current item of each list), for recommendations. */
    fun recentlyWatched(limit: Int = 100): List<QueueItem> = recentContexts(limit).filter { it.key != SHORTS }.mapNotNull { it.current }

    /** A share ("shared"), or a clip watched to 80 % ("watched"): the old table is written by `Signals`. */
    fun signal(kind: String, item: QueueItem, at: Long) = change(old = {}) { it.signal(kind, item, at) }

    // ---- favorites ----
    /** Read straight from the database (usable from background jobs). */
    fun subscribedChannelUrls(): Set<String> = reading({ favoriteDao.all() }) { it.favorites(emptyList()) }.orEmpty()
        .filter { it.kind == Favorite.Kind.CHANNEL }.mapTo(HashSet()) { it.ref }

    fun isFavorite(key: String): Boolean = _favorites.value.any { it.key == key }

    fun toggleFavorite(f: Favorite) {
        writer.submit {
            val library = user
            if (library == null) {
                writtenBefore = true
                if (favoriteDao.all().any { it.key == f.key }) favoriteDao.delete(f.key) else favoriteDao.put(f)
                _favorites.value = favoriteDao.all()
                return@submit
            }
            val before = favoriteDao.all()
            val on = library.favorites(before).any { it.key == f.key }
            // Another address of the same channel or playlist goes with it.
            val same = before.filter { it.key == f.key || it.kind == f.kind && library.savedKey(it) == library.savedKey(f) }
            outcome("library_old") { if (on) same.forEach { favoriteDao.delete(it.key) } else favoriteDao.put(f) }.orReport()
            outcome("library") { if (on) library.remove(f) else library.add(f) }.orReport()
            oldChanged.value++
        }
    }

    // ---- the plan of the new screens ----

    /**
     * The one way to change the plan (« Garder », « Prévoir », « Retirer », the first opening of a day), whatever the screen: in the
     * queue of all the changes, in `user.db` in one transaction, and what is added or taken away goes to "watch later" of the old
     * database too. Without `user.db`, only kept or not kept: the old database has no days. [picture]: kept beside the plan.
     */
    suspend fun changePlan(at: Long, picture: VideoRefRow?, how: (List<PlanItem>) -> List<PlanItem>): Outcome<Unit> {
        val answer = CompletableDeferred<Outcome<Unit>>()
        writer.submit {
            val library = user
            val result = outcome("plan") {
                if (library == null) {
                    writtenBefore = true
                    val later = favoriteDao.all().filter { it.kind == Favorite.Kind.WATCH_LATER }
                    mirror(later.mapTo(HashSet()) { it.ref }, how(later.mapIndexed { i, f -> PlanItem(f.ref, createdAt = f.addedAt, id = i + 1L) }).todo(), picture, at) { null }
                    _favorites.value = favoriteDao.all()
                } else {
                    val dao = library.db.user()
                    picture?.let { dao.snap(listOf(it)) }
                    val before = dao.planNow().filter { it.state == "todo" }.mapTo(HashSet()) { it.videoId }
                    dao.changePlanItems(at, how)
                    val after = dao.planNow().filter { it.state == "todo" }.mapTo(HashSet()) { it.videoId }
                    // The truth is written: a failure of the copy for the older versions is only reported.
                    outcome("library_old") { mirror(before, after, picture, at, dao::videoRef) }.orReport()
                    oldChanged.value++
                }
                Unit
            }
            answer.complete(result)
        }
        return answer.await()
    }

    private fun List<PlanItem>.todo() = filter { it.todo }.mapTo(HashSet()) { it.videoId }

    private fun mirror(before: Set<String>, after: Set<String>, picture: VideoRefRow?, at: Long, refOf: (String) -> VideoRefRow?) {
        for (id in before - after) favoriteDao.delete("wl:$id")
        for (id in after - before) {
            val ref = picture?.takeIf { it.videoId == id } ?: refOf(id)
            favoriteDao.put(Favorite.watchLater(QueueItem(id, ref?.title.orEmpty(), ref?.channelName.orEmpty())).copy(addedAt = at))
        }
    }

    companion object {
        /** Play queue of the Clips tab (not shown in "Continue watching"). */
        const val SHORTS = "shorts"
        /** The old database has no "finished": from there on, a lesson starts again at 0. */
        const val SEEN = 0.95
    }
}
