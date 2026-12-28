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

    /** The clip on screen: whatever is put in a new order, it does not move. */
    @Volatile var onScreen: String? = null

    /** Coming back to the tab after a while: a fresh order, clips already passed go to the end. */
    fun refreshIfOld() {
        if (System.currentTimeMillis() - builtAt < 10 * 60_000L) return
        builtAt = System.currentTimeMillis()
        viewModelScope.launch {
            val fresh = ranked()
            _clips.value = ClipFollow.refreshed(_clips.value.orEmpty(), fresh, onScreen) { it.id }
        }
    }

    /**
     * How close the next clips stay to what the user chose: a search keeps the same subject even after a
     * skip; a clip tapped on Home keeps a link that loosens a little at each skip; the Clips tab alone
     * follows his taste — until he watches one to 80 %: then clips like it come next.
     */
    private var origin = com.durus.app.ui.home.ClipOrigin.TAB
    private var anchors = emptyList<String>()   // words of what was chosen (titles, the search)
    private var anchorChannel: String? = null
    private var strength = 0.0

    private fun words(text: String) = com.durus.app.data.search.TextNorm.normalize(text)
        .split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 }.toSet()

    private fun similarity(v: Video): Double {
        if (anchors.isEmpty()) return 0.0
        val w = words(v.title)
        val shared = anchors.count { it in w }.coerceAtMost(3)
        val topics = com.durus.app.data.model.Topic.entries.count { t ->
            t.keywords.any { k -> k in v.title } && t.keywords.any { k -> anchors.any { a -> com.durus.app.data.search.TextNorm.normalize(k).contains(a) } }
        }.coerceAtMost(2)
        return shared * 0.5 + topics * 0.6 + (if (v.channelId == anchorChannel) 0.4 else 0.0)
    }

    /** Puts the clips after [keepUntil] in a new order: the taste order, pulled toward the anchor. */
    private fun reorder(keepUntil: Int) {
        val list = _clips.value ?: return
        if (keepUntil + 1 >= list.size) return
        val head = list.take(keepUntil + 1)
        val tail = list.drop(keepUntil + 1)
        if (strength <= 0.0) return
        val n = tail.size.toDouble()
        _clips.value = head + tail.withIndex()
            .sortedByDescending { (i, v) -> (1.0 - i / n) + strength * similarity(v) * 1.6 }
            .map { it.value }
    }

    /** A clip tapped somewhere: put it right after the one on screen; the next ones follow its subject. */
    fun bring(video: Video, currentPage: Int, from: com.durus.app.ui.home.ClipOrigin, query: String?): Int {
        // Put it right after the clip on screen (never jump over hundreds of clips).
        val list = _clips.value.orEmpty().filter { it.id != video.id }.toMutableList()
        val at = (currentPage + 1).coerceAtMost(list.size)
        list.add(at, video)
        _clips.value = list
        origin = from
        anchors = (words(video.title) + query?.let { words(it) }.orEmpty()).toList()
        anchorChannel = video.channelId
        strength = when (from) { com.durus.app.ui.home.ClipOrigin.SEARCH -> 1.2; com.durus.app.ui.home.ClipOrigin.HOME -> 0.7; else -> 0.0 }
        viewModelScope.launch { reorder(at) }
        return at
    }

    /** The user left a clip after watching [fraction] of it (page = the clip now on screen). */
    fun left(video: Video, fraction: Float, page: Int) {
        if (fraction >= 0.7f) {
            // Watched: he chose it. Clips like it come next, and it counts for his taste.
            com.durus.app.data.hub.Signals.record("clip", video.toQueueItem())
            val mine = words(video.title)
            anchors = if (origin == com.durus.app.ui.home.ClipOrigin.SEARCH) (anchors + mine).distinct().takeLast(14) else mine.toList()
            anchorChannel = video.channelId
            strength = maxOf(strength, if (origin == com.durus.app.ui.home.ClipOrigin.SEARCH) 1.2 else 0.7)
        } else if (fraction < 0.3f) {
            strength = when (origin) {
                com.durus.app.ui.home.ClipOrigin.SEARCH -> maxOf(0.8, strength - 0.05) // still the searched subject
                com.durus.app.ui.home.ClipOrigin.HOME -> (strength - 0.15).coerceAtLeast(0.0) // little by little
                com.durus.app.ui.home.ClipOrigin.TAB -> 0.0 // nothing chosen: his taste only
            }
        } else return
        reorder(page + 1)
    }

    init {
        viewModelScope.launch {
            val first = ranked()
            val held = com.durus.app.player.Playback.state.value.context
                ?.takeIf { it.key == com.durus.app.data.repo.LibraryRepository.SHORTS }?.current?.videoId
            if (first.isNotEmpty()) _clips.value = ClipFollow.firstOnTop(first, held) { it.id }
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
        ClipsRanker(com.durus.app.data.hub.Signals.watched(), subIds, com.durus.app.data.repo.SeenClips.get()).rank(catalog.shorts())
    }
}
