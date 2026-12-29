package com.durus.app.ui2.screen

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import com.durus.app.core.orReport
import com.durus.app.data.islamic.Surahs
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import com.durus.app.data.repo.Recitations
import com.durus.app.data.repo.SurahChain
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.NameSearch
import com.durus.app.ui2.data.Ui2Graph
import com.durus.core.util.Outcome
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import org.json.JSONObject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** [key]: his name as the white list writes it; [channels]: the only ones where he is looked for. */
@Immutable data class Reciter(val key: String, val name: String, val ar: String?, val channels: Set<String>, /** His face, when the app has one. */ val photo: String? = null) {
    fun label(language: String) = if (language == "ar") ar ?: name else name
}

/** A recitation with what the player needs. */
@Immutable data class RecitationUi(val item: QueueItem, val video: VideoUi)

/** The recitation heard last: what « continue » plays, without anything to choose. */
@Immutable data class Recent(val reciter: String, val surah: Int, val recitation: RecitationUi)

/** The recitations of the white list. The real one is the old interface's: same reciters, same search. */
interface QuranSource {
    /** Empty while the catalogue is not there. */
    val reciters: Flow<List<Reciter>> get() = flowOf(emptyList())
    /** The reciter chosen last; null: never chosen. */
    val chosen: Flow<String?> get() = flowOf(null)
    val recent: Flow<Recent?> get() = flowOf(null)
    suspend fun choose(reciter: String) = Unit
    /** The last one left before its end. */
    val last: Flow<RecitationUi?> get() = flowOf(null)
    /** Downloaded: they play without internet. */
    val saved: Flow<List<RecitationUi>> get() = flowOf(emptyList())
    /** Surah [n] by him. Null: none says its name. Throws when YouTube does not answer. */
    suspend fun find(reciter: Reciter, n: Int): QueueItem? = null

    object None : QuranSource
}

val LocalQuran = staticCompositionLocalOf<QuranSource> { QuranSource.None }

object RealQuran : QuranSource {
    override val reciters: Flow<List<Reciter>> get() = AppGraph.catalog.reciters.map { rows ->
        // « Ahmad Ibn Tâlib (…) »: what is between brackets is for the search.
        rows.map { r ->
            val scholar = AppGraph.scholars.get(r.title)
            val photo = scholar?.photo ?: r.channels.firstOrNull { it.official && it.dedicatedTo == r.title }?.avatar
            Reciter(r.title, r.title.substringBefore(" ("), scholar?.nameAr, r.channels.mapNotNullTo(HashSet()) { it.id }, photo)
        }
    }.flowOn(Dispatchers.IO)

    override val chosen: Flow<String?> get() = AppGraph.settingsStore.texts(SurahChain.RECITER)
    override suspend fun choose(reciter: String) { AppGraph.settingsStore.changeText(SurahChain.RECITER) { reciter } }

    override val recent: Flow<Recent?> get() = combine(AppGraph.settingsStore.texts(SurahChain.LAST), reciters, saved, NetworkState.online) { kept, all, mine, online ->
        val (key, item) = kept?.let { outcome("quran_last") { JSONObject(it).let { o -> o.getString("k") to QueueItem.fromJson(o.getJSONObject("i")) } }.orNull() } ?: return@combine null
        val (n, name) = SurahChain.read(key) ?: return@combine null
        val reciter = all.firstOrNull { it.key == name && item.channelId in it.channels } ?: return@combine null
        val here = mine.any { it.item.videoId == item.videoId }
        val label = reciter.label(Ui2Graph.learner.language.value)
        Recent(name, n, RecitationUi(item, VideoUi(item.videoId, item.title, label, item.durationSec, needsNetwork = !online && !here)))
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override val last: Flow<RecitationUi?> get() = combine(Ui2Graph.learner.now, reciters) { now, all ->
        val channels = all.flatMapTo(HashSet()) { it.channels }
        if (now == null || channels.isEmpty()) return@combine null
        val refs = now.person.refs.associateBy { it.videoId }
        now.person.progress.filter { !it.done && it.positionMs > BEGUN_MS }.sortedByDescending { it.updatedAt }.firstNotNullOfOrNull { p ->
            val ref = refs[p.videoId]?.takeIf { it.channelId in channels && recitation(it.videoId, it.title, it.channelId.orEmpty()) }
            ref?.let { now.item(p.videoId) }?.let { item -> now.ui(p.videoId)?.let { RecitationUi(item, it) } }
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override val saved: Flow<List<RecitationUi>> get() = combine(AppGraph.downloads.downloads, reciters, Ui2Graph.learner.now) { all, reciters, now ->
        val by = reciters.flatMap { r -> r.channels.map { it to r } }.toMap()
        all.filter { it.status == Download.Status.DONE && it.channelId in by && recitation(it.videoId, it.title, it.channelId) }.map { d ->
            val item = QueueItem(d.videoId, d.title, d.channelName, d.durationSec, d.channelId)
            val name = by.getValue(d.channelId).label(Ui2Graph.learner.language.value)
            // The title of the player and of the notification.
            RecitationUi(item, now?.ui(d.videoId)?.copy(scholar = name, needsNetwork = false) ?: VideoUi(d.videoId, d.title, name, d.durationSec))
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun find(reciter: Reciter, n: Int): QueueItem? = withContext(Dispatchers.IO) {
        AppGraph.catalog.reciters.value.firstOrNull { it.title == reciter.key }?.let { Recitations.find(it, n) }?.toQueueItem()
    }

    /** The imams give sermons on the same channels. */
    private fun recitation(id: String, title: String, channel: String) = AppGraph.catalog.isRecitation(Video(id, title, channel, "", 0, 0))
    private const val BEGUN_MS = 10_000L
}

@Immutable data class QuranUi(
    val reciters: List<Reciter> = emptyList(), val last: RecitationUi? = null, val saved: List<RecitationUi> = emptyList(), /** Before the first answer of the phone. */ val waiting: Boolean = false,
    val chosen: String? = null, val recent: Recent? = null,
) {
    /** The one whose surahs the page shows: touched, else chosen before, else heard last, else the first. */
    fun reciter(touched: String?): Reciter? = listOfNotNull(touched, chosen, recent?.reciter).firstNotNullOfOrNull { k -> reciters.firstOrNull { it.key == k } } ?: reciters.firstOrNull()
    /** The surah [n] of [reciter], when the phone has it. */
    fun here(reciter: Reciter, n: Int): RecitationUi? = saved.filter { it.item.channelId in reciter.channels }.let { mine -> Surahs.longest(mine, n, { it.item.title }, { it.item.durationSec }) }
}

/** What was typed: surahs, reciters. */
@Immutable data class QuranFound(val surahs: List<Int>, val reciters: List<Reciter>) {
    companion object {
        fun of(text: String, reciters: List<Reciter>): QuranFound = NameSearch(text).let { n -> QuranFound(Surahs.find(text), reciters.filter { n.finds(it.key, it.ar) }) }
    }
}

/** One touch: whose surah is looked for. */
@Immutable data class Seek(val reciter: String, val surah: Int)
enum class SeekEnd { NONE, FAILED }
@Immutable data class SeekUi(val now: Seek? = null, val found: QueueItem? = null, val end: SeekEnd? = null, /** What [found] answers. */ val asked: Seek? = null)

class QuranModel(private val source: QuranSource, work: CoroutineDispatcher = Dispatchers.Default) : ViewModel() {
    val state: StateFlow<QuranUi> = combine(source.reciters, source.last, source.saved, source.chosen, source.recent) { r, l, s, c, recent -> QuranUi(r, l, s, chosen = c, recent = recent) }
        .flowOn(work).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuranUi(waiting = true))

    private val _seek = MutableStateFlow(SeekUi())
    val seek: StateFlow<SeekUi> = _seek
    private var job: Job? = null

    fun choose(reciter: String) { viewModelScope.launch { outcome("quran_reciter") { source.choose(reciter) }.orReport() } }

    /** Another touch replaces the first. */
    fun seek(reciter: Reciter, n: Int) {
        job?.cancel()
        _seek.value = SeekUi(Seek(reciter.key, n))
        job = viewModelScope.launch {
            _seek.value = when (val f = outcome("surah") { source.find(reciter, n) }) {
                is Outcome.Ok -> f.value?.let { SeekUi(found = it, asked = Seek(reciter.key, n)) } ?: SeekUi(end = SeekEnd.NONE)
                is Outcome.Fail -> { f.orReport(); SeekUi(end = SeekEnd.FAILED) }
            }
        }
    }
    fun leave() { job?.cancel(); _seek.value = SeekUi() }
    fun answered() { if (_seek.value.now == null) _seek.value = SeekUi() }
}
