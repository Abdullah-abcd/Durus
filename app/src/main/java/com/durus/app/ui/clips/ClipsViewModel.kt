package com.durus.app.ui.clips

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Video
import com.durus.app.data.repo.ClipsRanker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The clips list for this session. Ordered once and kept stable: going to a channel and back
 * never reshuffles it (new clips are only added at the end).
 */
class ClipsViewModel(app: Application) : AndroidViewModel(app) {
    private val _clips = MutableStateFlow<List<Video>?>(null)
    val clips: StateFlow<List<Video>?> = _clips.asStateFlow()

    private var builtAt = System.currentTimeMillis()

    /** Coming back to the tab after a while: a fresh order, clips already passed go to the end. */
    fun refreshIfOld(currentIndex: Int) {
        if (System.currentTimeMillis() - builtAt < 10 * 60_000L) return
        builtAt = System.currentTimeMillis()
        viewModelScope.launch {
            val fresh = ranked()
            val keep = _clips.value.orEmpty().take(currentIndex + 1)
            val known = keep.mapTo(HashSet()) { it.id }
            _clips.value = keep + fresh.filter { it.id !in known }
        }
    }

    /** A clip tapped on Home: put it in the list (first if new) and return its place. */
    fun bring(video: Video, currentPage: Int): Int {
        // Put it right after the clip on screen (never jump over hundreds of clips).
        val list = _clips.value.orEmpty().filter { it.id != video.id }.toMutableList()
        val at = (currentPage + 1).coerceAtMost(list.size)
        list.add(at, video)
        _clips.value = list
        return at
    }

    init {
        viewModelScope.launch {
            val first = ranked()
            if (first.isNotEmpty()) _clips.value = first
            val found = AppGraph.catalog.fetchShorts(AppGraph.library.subscribedChannelUrls())
            val current = _clips.value.orEmpty()
            if (found > 0 || current.isEmpty()) {
                val known = current.mapTo(HashSet()) { it.id }
                _clips.value = current + ranked().filter { it.id !in known }
            }
        }
    }

    private suspend fun ranked(): List<Video> = withContext(Dispatchers.IO) {
        val catalog = AppGraph.catalog
        val subs = AppGraph.library.subscribedChannelUrls()
        val subIds = catalog.channels.value.filter { it.url in subs }.mapNotNull { it.id }.toSet()
        ClipsRanker(AppGraph.library.recentlyWatched(), subIds, com.durus.app.data.repo.SeenClips.get()).rank(catalog.shorts())
    }
}
