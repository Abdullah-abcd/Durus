package com.durus.app.ui.mylist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.search.ListFilter
import com.durus.app.data.translate.TitleTranslator
import com.durus.app.player.Playback
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.MenuAction
import com.durus.app.ui.components.SearchField
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.components.rememberPlayingId
import com.durus.app.ui.components.scrollbar
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The lists that have their own full page ("See more"). */
enum class LibraryKind(val title: Int) {
    HISTORY(R.string.history),
    CONTINUE(R.string.continue_watching),
    CONTINUE_SERIES(R.string.continue_playlists),
    LIKED(R.string.liked_videos),
    WATCH_LATER(R.string.watch_later),
    PLAYLISTS(R.string.playlists),
}

/** One line of these lists, whatever it holds. */
private class Line(
    val key: String, val item: QueueItem, val subtitle: String, val progress: Float?,
    val texts: List<String>, val remove: (Pair<Int, () -> Unit>)? = null, val isVideo: Boolean = true, val open: () -> Unit,
)

/** The whole list of one kind, newest first, with a search bar: a lesson seen last month is found in two words. */
@Composable
fun LibraryScreen(kind: LibraryKind, nav: Navigator, play: PlayActions) {
    val library = AppGraph.library
    val favorites by library.favorites.collectAsStateWithLifecycle()
    val progress by library.progress.collectAsStateWithLifecycle()
    val changes by library.continueWatching.collectAsStateWithLifecycle()
    val translated by TitleTranslator.translations.collectAsStateWithLifecycle()
    val playingId = rememberPlayingId()
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var version by remember { mutableIntStateOf(0) }
    val wlTitle = stringResource(R.string.watch_later)

    // Read again when another lesson was watched, not at each second saved.
    val begun = changes.map { it.key to it.index }
    // null = still reading (never "nothing here" for half a second).
    val contexts by produceState<List<QueueContext>?>(null, kind, begun, version) {
        value = withContext(Dispatchers.IO) {
            when (kind) {
                LibraryKind.HISTORY -> library.recentLists(FULL)
                LibraryKind.CONTINUE, LibraryKind.CONTINUE_SERIES -> library.unfinished(FULL)
                    .filter { com.durus.app.data.hub.Courses.isSeries(it) == (kind == LibraryKind.CONTINUE_SERIES) }
                else -> emptyList()
            }
        }
    }

    fun ofKind(k: Favorite.Kind) = favorites.filter { it.kind == k }
    fun texts(vararg t: String) = t.toList() + t.mapNotNull { translated[it] }
    val watchLater = ofKind(Favorite.Kind.WATCH_LATER).map { QueueItem(it.ref, it.title, it.subtitle) }
    val lines: List<Line>? = when (kind) {
        LibraryKind.HISTORY -> contexts?.filter { it.current != null }?.distinctBy { it.current?.videoId }?.map { ctx ->
            val v = ctx.current!!
            Line(v.videoId, v, v.channelName, progress[v.videoId], texts(v.title, v.channelName),
                // An episode of a series stays: removing it would lose the place in the series.
                (R.string.remove_from_history to { library.removeFromHistory(v.videoId) { version++ } }).takeIf { ctx.items.size == 1 }) { scope.launch { play.playSingle(v) } }
        }
        LibraryKind.CONTINUE, LibraryKind.CONTINUE_SERIES -> contexts?.mapNotNull { ctx ->
            val v = ctx.current ?: return@mapNotNull null
            val part = if (ctx.items.size > 1) "${ctx.title} · ${ctx.index + 1}/${ctx.items.size}" else v.channelName
            Line(ctx.key, v, part, if (ctx.durationMs > 0) (ctx.positionMs.toFloat() / ctx.durationMs).coerceIn(0f, 1f) else progress[v.videoId],
                texts(v.title, v.channelName, ctx.title),
                R.string.remove_from_continue to { library.removeFromContinue(ctx.key) { version++ } }) { play.resume(ctx) }
        }
        LibraryKind.LIKED -> ofKind(Favorite.Kind.VIDEO).map { f ->
            val v = QueueItem(f.ref, f.title, f.subtitle)
            Line(f.key, v, f.subtitle, progress[f.ref], texts(f.title, f.subtitle)) { scope.launch { play.playSingle(v) } }
        }
        LibraryKind.WATCH_LATER -> watchLater.mapIndexed { i, v ->
            Line(v.videoId, v, v.channelName, progress[v.videoId], texts(v.title, v.channelName)) {
                play.playList(Playback.WATCH_LATER, wlTitle, watchLater, i)
            }
        }
        LibraryKind.PLAYLISTS -> ofKind(Favorite.Kind.PLAYLIST).map { f ->
            Line(f.key, QueueItem(f.ref, f.title, f.subtitle), f.subtitle, null, texts(f.title, f.subtitle), isVideo = false) {
                nav.open(Screen.PlaylistPage(PlaylistRef(f.ref, f.title, f.thumbnail, f.count), f.subtitle))
            }
        }
    }
    val thumbs = remember(favorites) { favorites.associate { it.key to it.thumbnail } }
    val shown = remember(lines, query) { lines?.filter { ListFilter.matches(query, it.texts) } }

    // Searching in French must also find the Arabic titles never shown yet: they are translated once, then kept.
    LaunchedEffect(query.isNotBlank(), lines?.size) {
        if (query.isNotBlank()) lines?.forEach { TitleTranslator.request(it.item.title) }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(kind.title), nav::back)
        SearchField(query, stringResource(R.string.search_in_list)) { query = it }
        val list = rememberLazyListState()
        // Each letter typed: the best lines are on top again.
        var typed by remember { mutableStateOf(query) }
        LaunchedEffect(query) { if (typed != query) { typed = query; list.scrollToItem(0) } }
        when {
            shown == null -> Unit
            shown.isEmpty() -> CenteredMessage(stringResource(if (query.isBlank()) R.string.empty_list else R.string.no_results))
            else -> LazyColumn(Modifier.fillMaxSize().scrollbar(list), state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
                items(shown, key = { it.key }) { l ->
                    val remove = l.remove?.let { (label, action) ->
                        listOf(MenuAction(Icons.Outlined.Delete, stringResource(label), separated = true, onClick = action))
                    }.orEmpty()
                    VideoRow(l.item.title, l.subtitle, if (l.isVideo) l.item.thumbnail else thumbs[l.key], l.progress, l.item.durationSec,
                        highlighted = l.isVideo && l.item.videoId == playingId, menu = remove, item = l.item.takeIf { l.isVideo }) { l.open() }
                }
            }
        }
    }
}

/** How many lines the full page goes back to. */
private const val FULL = 500
