package com.durus.app.data.repo

import com.durus.app.core.BackgroundErrors
import com.durus.app.core.SerialWriter
import com.durus.app.data.db.ContextDao
import com.durus.app.data.db.FavoriteDao
import com.durus.app.data.db.ProgressDao
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.QueueContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the user did: progress in each video, lists to continue, favorites. Updates its flows after each write. */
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

    init {
        writer.submit { reloadAll() }
    }

    private fun reloadAll() {
        _progress.value = progressDao.fractions()
        _continueWatching.value = contextDao.unfinished(20).filter { it.key != SHORTS }
        _favorites.value = favoriteDao.all()
    }

    // ---- progress & lists (called from the player, off the main thread) ----
    /** Position and duration (ms), once everything already asked to be saved is saved. */
    suspend fun savedProgress(videoId: String): Pair<Long, Long>? = writer.read { progressDao.get(videoId) }

    fun context(key: String): QueueContext? = contextDao.get(key)

    fun save(videoId: String, positionMs: Long, durationMs: Long, ctx: QueueContext?) {
        writer.submit {
            progressDao.put(videoId, positionMs, durationMs)
            ctx?.let { contextDao.put(it) }
            if (durationMs > 0) {
                _progress.value = _progress.value + (videoId to (positionMs.toFloat() / durationMs).coerceIn(0f, 1f))
            }
            if (ctx != null) _continueWatching.value = contextDao.unfinished(20).filter { it.key != SHORTS }
        }
    }

    fun removeFromContinue(key: String) {
        writer.submit {
            contextDao.delete(key)
            _continueWatching.value = contextDao.unfinished(20).filter { it.key != SHORTS }
        }
    }

    /** Videos watched recently (current item of each list), for recommendations. */
    /** Removes a single video from the history (series keep their progress). */
    fun removeFromHistory(videoId: String) {
        writer.submit {
            contextDao.recent(300).filter { it.items.size == 1 && it.current?.videoId == videoId }.forEach { contextDao.delete(it.key) }
            com.durus.app.data.hub.Signals.forget(videoId)
            _continueWatching.value = contextDao.unfinished(20).filter { it.key != SHORTS }
        }
    }

    /** Every series ever started (playlists, channels), finished ones included. */
    fun allSeries(): List<com.durus.app.data.model.QueueContext> =
        contextDao.recent(300).filter { it.key != SHORTS && it.items.size > 1 }

    fun recentContexts(limit: Int) = contextDao.recent(limit)

    fun recentlyWatched(limit: Int = 100) =
        contextDao.recent(limit).filter { it.key != SHORTS }.mapNotNull { it.current }

    // ---- favorites ----
    /** Read straight from the database (usable from background jobs). */
    fun subscribedChannelUrls(): Set<String> =
        favoriteDao.all().filter { it.kind == Favorite.Kind.CHANNEL }.mapTo(HashSet()) { it.ref }

    fun isFavorite(key: String): Boolean = _favorites.value.any { it.key == key }

    fun toggleFavorite(f: Favorite) {
        writer.submit {
            if (_favorites.value.any { it.key == f.key }) favoriteDao.delete(f.key) else favoriteDao.put(f)
            _favorites.value = favoriteDao.all()
        }
    }

    companion object {
        /** Play queue of the Clips tab (not shown in "Continue watching"). */
        const val SHORTS = "shorts"
    }
}
