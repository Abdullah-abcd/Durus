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
import com.durus.core.catalog.Compilation
import com.durus.core.catalog.ExtractId
import com.durus.app.player.Playback
import com.durus.app.ui.player.OfficialPlayerBox
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.data.Load
import com.durus.app.ui2.data.RawTitle
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.info
import com.durus.app.ui2.data.translated
import com.durus.app.ui2.data.wholeLesson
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
    /** Those already on the screen, shorts and extracts. */
    suspend fun passed(): Set<String> = emptySet()
    /** Watched nearly to its end: it was liked. */
    suspend fun liked(short: QueueItem) {}

    val play: Flow<ShortPlay> get() = flowOf(ShortPlay())
    val place: Flow<Place> get() = emptyFlow()
    /** The player holds a lesson, not a short: no short takes its place without a touch. */
    fun holdsLesson(): Boolean = false
    /** Only this pack is given to the player: it prepares the one after, and never goes on by itself. */
    fun start(pack: List<QueueItem>, index: Int, atMs: Long) {}
    fun resume() {}
    fun pause() {}
    /** From its start: heard to the end, or refused. */
    fun again() {}
    /** To [ms] of the short in the player. */
    fun seek(ms: Long) {}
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
    override suspend fun passed(): Set<String> = withContext(Dispatchers.IO) { SeenClips.get() }
    override suspend fun liked(short: QueueItem) = withContext(Dispatchers.IO) { Signals.record("clip", short); Unit }

    override val play: Flow<ShortPlay> get() = combine(Playback.state, AppGraph.player.official.shown.map { it != null }, AppGraph.player.state.map { it.reason == BlockReason.Gone }.distinctUntilChanged()) { p, official, gone ->
        val id = p.context?.takeIf { it.key == LibraryRepository.SHORTS }?.current?.videoId
        if (id == null) ShortPlay() else ShortPlay(id, stageOf(p, official, online = true, saved = true), p.buffering, gone)
    }.distinctUntilChanged()
    override val place: Flow<Place> get() = AppGraph.player.position.map { p -> if (p == null) Place() else Place(p.posMs, p.durMs.coerceAtLeast(0)) }
    override fun start(pack: List<QueueItem>, index: Int, atMs: Long) = Playback.play(QueueContext(LibraryRepository.SHORTS, "Shorts", pack), index, atMs)
    override fun holdsLesson() = Playback.state.value.context.let { it != null && it.key != LibraryRepository.SHORTS }
    override fun resume() = Playback.playOrRecover()
    override fun pause() { if (mine()) Playback.player?.pause() }
    override fun again() { if (Playback.state.value.ended) Playback.player?.run { seekTo(0); play() } else Playback.state.value.context?.let { Playback.play(it, it.index) } }
    override fun seek(ms: Long) { if (mine()) Playback.player?.seekTo(ms) }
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

    /**
     * The extracts of the compilations, the only shorts whose long lesson is known: one of each compilation in turn, those not yet
     * passed first. Their words are those of the compilations: the label (French only), else the title of the compilation.
     */
    fun extracts(all: List<Compilation>, language: String, passed: Set<String>): List<QueueItem> =
        (0 until (all.maxOfOrNull { it.segments.size } ?: 0)).flatMap { i -> all.mapNotNull { c -> c.segments.getOrNull(i)?.let { c to i } } }
            .distinctBy { (c, i) -> c.segments[i].let { Triple(it.v, it.s, it.e) } }
            .map { (c, i) ->
                val s = c.segments[i]; val id = ExtractId.of(c, i)
                val words = (s.labelFr ?: s.label)?.takeIf { language == "fr" }?.replaceFirstChar(Char::uppercase) ?: c.info().title(language)
                QueueItem(id.toString(), words, s.scholar.orEmpty(), id.seconds.toLong(), s.channel.orEmpty())
            }
            .sortedBy { it.videoId in passed }

    /** Two extracts, then a short of the channels; what is left of one follows. */
    fun mix(extracts: List<QueueItem>, shorts: List<QueueItem>): List<QueueItem> {
        val two = extracts.chunked(2)
        return (0 until maxOf(two.size, shorts.size)).flatMap { two.getOrNull(it).orEmpty() + listOfNotNull(shorts.getOrNull(it)) }
    }
}

/**
 * One short on the screen. [who]: the page of who speaks, when the app has one. [piece]: it is an extract of a compilation. [whole]:
 * its lesson, only when it is allowed. [stays]: that lesson is longer than the extract, « Rester » has a meaning.
 */
@Immutable data class ShortUi(
    val item: QueueItem, val video: VideoUi, val who: Route? = null, val piece: ExtractId? = null, val whole: QueueItem? = null, val stays: Boolean = false,
) {
    /** What « Garder » and « Prévoir » act on: never an extract; null: nothing. */
    val lesson: QueueItem? get() = if (piece == null) item else whole
}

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

    private class Named(val load: Load, val french: Map<String, String?>, val whole: Map<String, QueueItem>)

    /**
     * What Explorer knows, and for this pack: the French titles of the catalogue (the same title here, in the player and in the
     * notification) and the whole lessons that are allowed.
     */
    private val named: Flow<Named> = combine(pack, study.world, ::Pair).mapLatest { (pack, load) ->
        val w = (load as? Load.Ready)?.world
        if (pack == null || w == null) return@mapLatest Named(load, emptyMap(), emptyMap())
        val french = outcome("shorts_titles") { w.lessons.titles(pack.map { it.videoId }).mapValues { it.value.french } }.orReport().orEmpty()
        val whole = outcome("shorts_whole") {
            pack.mapNotNull { item -> ExtractId.of(item.videoId)?.let { id -> study.wholeLesson(w, id.video, item.channelId.ifEmpty { null }, item.title)?.let { item.videoId to it } } }.toMap()
        }.orReport().orEmpty()
        Named(load, french, whole)
    }

    val state: StateFlow<Page<ShortsUi>> = combine(pack, failed, best, named, study.titles.book) { pack, failed, best, named, titles ->
        when {
            pack == null -> if (failed) Page.Failed else Page.Waiting
            pack.isEmpty() -> Page.Missing
            else -> {
                val w = (named.load as? Load.Ready)?.world; val here = pack.mapTo(HashSet()) { it.videoId }
                Page.Ready(ShortsUi(pack.map { one(it, w, named).let { s -> s.copy(video = s.video.translated(titles)) } }, best.any { it.videoId !in shown && it.videoId !in here }))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Page.Waiting)

    private fun one(v: QueueItem, w: Crossed?, named: Named): ShortUi {
        val channel = w?.shelf?.channels?.get(v.channelId); val scholar = channel?.scholar?.let { w.shelf.scholars[it] }
        val who = if (scholar != null) Route.Scholar(scholar.id) else channel?.let { Route.Channel(it.id) }
        val piece = ExtractId.of(v.videoId)
        if (piece == null) return ShortUi(
            v, VideoUi(v.videoId, v.title, scholar?.name(language) ?: channel?.label(language) ?: v.channelName, v.durationSec, scholarAr = scholar?.ar, needsNetwork = w != null && v.videoId !in w.person.downloaded, kept = w?.person?.isSaved(v.videoId) == true, names = RawTitle(v.title, named.french[v.videoId])),
            who,
        )
        val whole = named.whole[v.videoId]
        // The compilation may give a name, or the id of a scholar.
        val name = v.channelName.takeIf { it.isNotBlank() }?.let { w?.shelf?.scholars?.get(it)?.name(language) ?: it } ?: channel?.label(language).orEmpty()
        return ShortUi(
            v, VideoUi(v.videoId, v.title, name, v.durationSec, needsNetwork = w != null && piece.video !in w.person.downloaded, kept = whole != null && w?.person?.isSaved(whole.videoId) == true),
            who, piece, whole, whole != null && whole.durationSec !in 1..(piece.seconds + NOTHING_MORE),
        )
    }

    /** Where the person stopped in this one, from its start. */
    fun placeOf(id: String): Long = positions[id] ?: 0

    /** [ids]: the pack that was on the screen when Android closed the app; it comes back the same. */
    fun open(ids: List<String>) {
        if (opened) return
        opened = true
        load(ids)
    }

    fun retry() { failed.value = false; pack.value = null; load(emptyList()) }

    private fun load(ids: List<String>) {
        viewModelScope.launch {
            // Without its compilations the screen still has the shorts of the channels.
            val pieces = outcome("shorts_extracts") { withContext(work) { ShortPacks.extracts(study.compilations.all(), language, source.passed()) } }.orReport().orEmpty()
            when (val here = outcome("shorts") { source.known() }) {
                is Outcome.Ok -> {
                    best.value = ShortPacks.mix(pieces, here.value)
                    val byId = best.value.associateBy { it.videoId }
                    val now = ids.mapNotNull { byId[it] }.ifEmpty { ShortPacks.next(best.value, shown, first) }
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
        // An extract is not a short of a channel: it says nothing of the taste.
        if (ExtractId.of(id) != null || id in liked || !ended && (place.length <= 0 || place.at < place.length * LIKED)) return
        liked += id
        val item = pack.value?.firstOrNull { it.videoId == id } ?: return
        viewModelScope.launch { outcome("shorts_liked") { source.liked(item) }.orReport() }
    }

    private companion object { const val LIKED = 0.7; /** Seconds: less left than that, the extract is the lesson. */ const val NOTHING_MORE = 10 }
}
