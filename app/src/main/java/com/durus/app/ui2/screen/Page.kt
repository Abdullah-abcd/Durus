package com.durus.app.ui2.screen

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.core.orReport
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.ErrorState
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.OfflineState
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.Load
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.TitleBook
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.data.translated
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.part
import com.durus.core.rank.RankedVideo
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** What a page behind Explorer can be. */
sealed interface Page<out T> {
    data object Waiting : Page<Nothing>
    data object Failed : Page<Nothing>
    /** No lesson at all in the phone yet. */
    data object NoCatalogue : Page<Nothing>
    /** The catalogue does not have it, or not any more. */
    data object Missing : Page<Nothing>
    data class Ready<T>(val value: T) : Page<T>
}

/** A part of a list, with how many there are in all. */
@Immutable
data class LessonsUi(val count: Int, val more: Boolean, val rows: List<VideoUi>) {
    fun translated(titles: TitleBook) = copy(rows = rows.map { it.translated(titles) })
    companion object { val None = LessonsUi(0, false, emptyList()) }
}

/** One page: made again when the catalogue, the person or the network change; the last one stays on the screen meanwhile. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class PageViewModel<T : Any>(protected val study: Study, protected val language: String) : ViewModel() {
    private val online = MutableStateFlow(true)
    private val limits = MutableStateFlow(emptyMap<String, Int>())
    /** What the person chose in the page. */
    protected val choice = MutableStateFlow<String?>(null)

    /** Null: not in the catalogue. */
    protected abstract suspend fun make(w: Crossed, online: Boolean): T?
    protected open fun translated(page: T, titles: TitleBook): T = page

    val state: StateFlow<Page<T>> by lazy {
        combine(study.world, online, limits, choice) { w, o, _, _ -> w to o }.mapLatest { (load, online) ->
            when (load) {
                Load.Waiting -> Page.Waiting
                Load.Failed -> Page.Failed
                is Load.Ready -> if (load.world.shelf.isEmpty()) Page.NoCatalogue else when (val made = outcome("page") { make(load.world, online) }) {
                    is Outcome.Ok -> made.value?.let { Page.Ready(it) } ?: Page.Missing
                    is Outcome.Fail -> { made.orReport(); Page.Failed }
                }
            }
        }.combine(study.titles.book) { page, titles -> if (page is Page.Ready) Page.Ready(translated(page.value, titles)) else page }
            .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Page.Waiting)
    }

    fun online(now: Boolean) { online.value = now }
    fun more(list: String) = limits.update { it + (list to (it[list] ?: START) + MORE) }

    protected suspend fun lessons(w: Crossed, videos: List<RankedVideo>, online: Boolean, list: String, cut: Boolean = false, start: Int = START) =
        LessonsUi(videos.size, cut, study.cards(w, videos.take(maxOf(limits.value[list] ?: 0, start)), online, language))

    protected companion object { const val START = 8; const val MORE = 40; const val FOUND = 1_000 }
}

/** The ViewModel of a page, told about the network. */
@Composable
inline fun <T : Any, reified V : PageViewModel<T>> pageModel(key: String, crossinline make: (Study, String) -> V): Pair<V, Page<T>> {
    val study = LocalStudy.current; val language = uiLanguage(); val online = LocalOnline.current
    val vm = viewModel(key = "$key-$language") { make(study, language) }
    LaunchedEffect(vm, online) { vm.online(online) }
    val state by vm.state.collectAsStateWithLifecycle()
    return vm to state
}

/** The states without content, the same for every page. */
fun LazyListScope.otherwise(page: Page<*>, online: Boolean, onRetry: () -> Unit) {
    when (page) {
        Page.Waiting -> part("loading") { LoadingState() }
        Page.Failed -> part("error") { ErrorState(onRetry) }
        Page.NoCatalogue -> part("none") { if (online) Coming(onRetry) else OfflineState() }
        Page.Missing -> part("missing") { EmptyState(DurusIcons.Search, stringResource(R.string.ui2_missing)) }
        is Page.Ready -> Unit
    }
}

/** [rows], then « Voir plus » while there are others. */
fun LazyListScope.section(name: String, list: LessonsUi, hands: LessonHands, onMore: () -> Unit, open: (VideoUi) -> Unit = { hands.open(it) }, title: @Composable () -> Unit) {
    if (list.count == 0) return
    part("$name-title", "title") { title() }
    lessons(list.rows, hands, "$name-", open = open)
    if (list.rows.size < list.count) part("$name-more", "more") { QuietButton(stringResource(R.string.ui2_more), onMore, icon = DurusIcons.Down) }
}
