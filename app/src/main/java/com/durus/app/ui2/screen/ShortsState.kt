package com.durus.app.ui2.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.media3.ui.AspectRatioFrameLayout
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.core.orReport
import com.durus.app.data.hub.Signals
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.repo.ClipsRanker
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.data.repo.SeenClips
import com.durus.app.player.Playback
import com.durus.app.ui.player.OfficialPlayerBox
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.data.Load
import com.durus.app.ui2.data.RawTitle
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.translated
import com.durus.app.ui2.nav.Route
import com.durus.core.player.BlockReason
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the player does with the short of this screen. [id] null: it holds something else, or nothing. */
@Immutable data class ShortPlay(val id: String? = null, val stage: Stage = Stage.NOTHING, val buffering: Boolean = false, /** YouTube took it away. */ val gone: Boolean = false)

/** The shorts of the channels, and the one player of the app when it plays them. */
interface ShortsSource {
    /** In the phone, best first. Not on the main thread. */
    suspend fun known(): List<QueueItem> = emptyList()
    /** Asks YouTube for more: at most every 12 hours for each channel. */
    suspend fun fetch() {}
    /** It was on the screen: it comes after the others next time. */
    suspend fun seen(id: String) {}
    /** Watched nearly to its end: it was liked. */
    suspend fun liked(short: QueueItem) {}

    val play: Flow<ShortPlay> get() = flowOf(ShortPlay())
    val place: Flow<Place> get() = emptyFlow()
    /** Only this pack is given to the player: it prepares the one after, and never goes on by itself. */
    fun start(pack: List<QueueItem>, index: Int, atMs: Long) {}
    fun resume() {}
    fun pause() {}
    /** From its start: heard to the end, or refused. */
    fun again() {}
    @Composable fun Film(modifier: Modifier) {}

    object None : ShortsSource
}

val LocalShorts = staticCompositionLocalOf<ShortsSource> { ShortsSource.None }

/** [Playback] and the old lists: the same shorts, the same taste, the same « déjà passé » in both interfaces. */
object RealShorts : ShortsSource {
    override suspend fun known(): List<QueueItem> = withContext(Dispatchers.IO) {
        val catalog = AppGraph.catalog; val followed = AppGraph.library.subscribedChannelUrls()
        val ids = catalog.channels.value.filter { it.url in followed }.mapNotNullTo(HashSet()) { it.id }
        ClipsRanker(Signals.watched(), ids, SeenClips.get()).rank(catalog.shorts()).map { it.toQueueItem() }
    }
    override suspend fun fetch() { AppGraph.catalog.fetchShorts(AppGraph.library.subscribedChannelUrls()) }
    override suspend fun seen(id: String) = withContext(Dispatchers.IO) { SeenClips.add(id); Unit }
    override suspend fun liked(short: QueueItem) = withContext(Dispatchers.IO) { Signals.record("clip", short); Unit }

    override val play: Flow<ShortPlay> get() = combine(Playback.state, AppGraph.player.official.shown.map { it != null }, AppGraph.player.state.map { it.reason == BlockReason.Gone }.distinctUntilChanged()) { p, official, gone ->
        val id = p.context?.takeIf { it.key == LibraryRepository.SHORTS }?.current?.videoId
        if (id == null) ShortPlay() else ShortPlay(id, stageOf(p, official, online = true, saved = true), p.buffering, gone)
    }.distinctUntilChanged()
    override val place: Flow<Place> get() = AppGraph.player.position.map { p -> if (p == null) Place() else Place(p.posMs, p.durMs.coerceAtLeast(0)) }
    override fun start(pack: List<QueueItem>, index: Int, atMs: Long) = Playback.play(QueueContext(LibraryRepository.SHORTS, "Shorts", pack), index, atMs)
    override fun resume() = Playback.playOrRecover()
    override fun pause() { if (mine()) Playback.player?.pause() }
    override fun again() { if (Playback.state.value.ended) Playback.player?.run { seekTo(0); play() } else Playback.state.value.context?.let { Playback.play(it, it.index) } }
    private fun mine() = Playback.state.value.context?.key == LibraryRepository.SHORTS

    /** Transparent until its first image: the picture of the short stays under it, never a black flash. */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    @Composable override fun Film(modifier: Modifier) = Box(modifier) {
        val playback by Playback.state.collectAsStateWithLifecycle()
        val mine = with(Playback) { playback.showsRequested() }
        AndroidView(
            factory = { c ->
                (android.view.LayoutInflater.from(c).inflate(R.layout.clip_player_view, null) as androidx.media3.ui.PlayerView).apply {
                    useController = false; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; subtitleView?.visibility = android.view.View.GONE
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT); setBackgroundColor(android.graphics.Color.TRANSPARENT)
                }
            },
            update = { v ->
                val wanted = if (mine) Playback.sessionPlayer else null
                if (v.player !== wanted) {
                    v.player = wanted
                    // Paused when coming back: its present image, not black.
                    if (wanted != null) Playback.player?.let { p -> if (!p.isPlaying && p.playbackState == androidx.media3.common.Player.STATE_READY) p.seekTo(p.currentPosition) }
                }
                v.keepScreenOn = playback.isPlaying
            },
            onRelease = { it.player = null; it.keepScreenOn = false }, modifier = Modifier.matchParentSize(),
        )
        OfficialPlayerBox(Modifier.matchParentSize())
    }
}

object ShortPacks {
    const val SIZE = 6
    /** The next six, never one already shown since the screen was opened. [first]: the one that was touched. */
    fun next(best: List<QueueItem>, shown: Set<String>, first: String? = null): List<QueueItem> =
        best.filter { it.videoId !in shown }.distinctBy { it.videoId }.sortedByDescending { it.videoId == first }.take(SIZE)
}

/** One short on the screen. [who]: the page of who speaks, when the app has one. */
@Immutable data class ShortUi(val item: QueueItem, val video: VideoUi, val who: Route? = null)

@Immutable data class ShortsUi(val pack: List<ShortUi>, /** « 6 autres courts ». */ val more: Boolean)

@OptIn(ExperimentalCoroutinesApi::class)
class ShortsModel(private val study: Study, private val source: ShortsSource, private val language: String, private val first: String?, private val work: CoroutineDispatcher = Dispatchers.Default) : ViewModel() {
    private val best = MutableStateFlow<List<QueueItem>>(emptyList())
    /** Null: not known yet. */
    private val pack = MutableStateFlow<List<QueueItem>?>(null)
    private val failed = MutableStateFlow(false)
    private val shown = HashSet<String>()
    private val positions = HashMap<String, Long>()
    private val liked = HashSet<String>()
    /** Asked for last: while it loads, the player still says the place of the one before. */
    private var current: String? = null
    private var opened = false

    /** What Explorer knows, and the French titles of the catalogue for this pack: the same title here, in the player and in the notification. */
    private val named: Flow<Pair<Load, Map<String, String?>>> = combine(pack, study.world, ::Pair).mapLatest { (pack, world) ->
        val lessons = (world as? Load.Ready)?.world?.lessons
        world to if (pack == null || lessons == null) emptyMap() else outcome("shorts_titles") { lessons.titles(pack.map { it.videoId }).mapValues { it.value.french } }.orReport().orEmpty()
    }

    val state: StateFlow<Page<ShortsUi>> = combine(pack, failed, best, named, study.titles.book) { pack, failed, best, (world, french), titles ->
        when {
            pack == null -> if (failed) Page.Failed else Page.Waiting
            pack.isEmpty() -> Page.Missing
            else -> {
                val w = (world as? Load.Ready)?.world; val here = pack.mapTo(HashSet()) { it.videoId }
                Page.Ready(ShortsUi(pack.map { one(it, w, french[it.videoId]).let { s -> s.copy(video = s.video.translated(titles)) } }, best.any { it.videoId !in shown && it.videoId !in here }))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Page.Waiting)

    private fun one(v: QueueItem, w: Crossed?, french: String?): ShortUi {
        val channel = w?.shelf?.channels?.get(v.channelId); val scholar = channel?.scholar?.let { w.shelf.scholars[it] }
        return ShortUi(
            v, VideoUi(v.videoId, v.title, scholar?.name(language) ?: channel?.label(language) ?: v.channelName, v.durationSec, scholarAr = scholar?.ar, needsNetwork = w != null && v.videoId !in w.person.downloaded, kept = w?.person?.isSaved(v.videoId) == true, names = RawTitle(v.title, french)),
            if (scholar != null) Route.Scholar(scholar.id) else channel?.let { Route.Channel(it.id) },
        )
    }

    /** [ids]: the pack that was on the screen when Android closed the app; it comes back the same. */
    fun open(ids: List<String>) {
        if (opened) return
        opened = true
        load(ids)
    }

    fun retry() { failed.value = false; pack.value = null; load(emptyList()) }

    private fun load(ids: List<String>) {
        viewModelScope.launch {
            when (val here = outcome("shorts") { source.known() }) {
                is Outcome.Ok -> {
                    best.value = here.value
                    val byId = here.value.associateBy { it.videoId }
                    val now = ids.mapNotNull { byId[it] }.ifEmpty { ShortPacks.next(here.value, shown, first) }
                    if (now.isNotEmpty()) give(now)
                }
                is Outcome.Fail -> { outcomeFailed(here); return@launch }
            }
            // More for the next pack; the one on the screen never changes under the finger.
            outcome("shorts_fetch") { source.fetch(); source.known() }.let { found ->
                if (found is Outcome.Ok) { val before = best.value.mapTo(HashSet()) { it.videoId }; best.value = best.value + found.value.filter { it.videoId !in before } } else found.orReport()
            }
            if (pack.value == null) give(ShortPacks.next(best.value, shown, first))
        }
    }
    private fun outcomeFailed(answer: Outcome<*>) { answer.orReport(); failed.value = true }

    private fun give(next: List<QueueItem>) {
        next.forEach { shown += it.videoId }
        pack.value = next
    }

    fun another() { ShortPacks.next(best.value, shown).takeIf { it.isNotEmpty() }?.let(::give) }

    /** The page has stopped moving on this short. */
    fun start(index: Int) {
        val items = pack.value ?: return; val item = items.getOrNull(index) ?: return
        current = item.videoId
        source.start(items, index, positions[item.videoId] ?: 0)
        viewModelScope.launch { outcome("shorts_seen") { source.seen(item.videoId) }.orReport() }
    }

    fun at(id: String, place: Place, ended: Boolean) {
        if (current != null && id != current) return
        positions[id] = if (ended) 0 else place.at
        if (id in liked || !ended && (place.length <= 0 || place.at < place.length * LIKED)) return
        liked += id
        val item = pack.value?.firstOrNull { it.videoId == id } ?: return
        viewModelScope.launch { outcome("shorts_liked") { source.liked(item) }.orReport() }
    }

    private companion object { const val LIKED = 0.7 }
}
