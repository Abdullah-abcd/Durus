package com.durus.app.ui.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import com.durus.app.ui.components.rememberLibraryKeys
import com.durus.app.ui.components.toggleWatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.ui.components.scrollbar
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Video
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Searches the titles of all lessons already known by the app (works offline). */
@Composable
fun SearchScreen(nav: Navigator, play: PlayActions) {
    // Videos, or Books: the explanations (courses) of any book the user names, even one not in our list.
    var books by rememberSaveable { mutableStateOf(SearchStart.books.also { SearchStart.books = false }) }
    var bookResults by remember { mutableStateOf<List<Pair<com.durus.app.data.model.PlaylistRef, String>>?>(null) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val playingId = com.durus.app.ui.components.rememberPlayingId()
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Video>?>(null) }
    var history by remember { mutableStateOf(emptyList<String>()) }
    val catalog = AppGraph.catalog
    val keys = rememberLibraryKeys()
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        history = withContext(Dispatchers.IO) { catalog.searchHistory() }
        if (query.isEmpty()) focus.requestFocus()
    }
    LaunchedEffect(query) {
        if (query.isBlank()) { results = null; return@LaunchedEffect }
        delay(250) // wait for the user to stop typing
        results = withContext(Dispatchers.Default) { catalog.search(query) }
    }
    LaunchedEffect(query, books) {
        bookResults = null
        if (!books || query.isBlank()) return@LaunchedEffect
        delay(700)
        bookResults = withContext(Dispatchers.IO) { searchBooks(query) }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = nav::back) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { androidx.compose.material3.Text(stringResource(R.string.search_hint)) },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                },
                modifier = Modifier.weight(1f).focusRequester(focus)
            )
        }
        // Tags, like YouTube's: what kind of results.
        Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.FilterChip(selected = !books, onClick = { books = false },
                label = { androidx.compose.material3.Text(stringResource(R.string.tag_videos)) })
            androidx.compose.material3.FilterChip(selected = books, onClick = { books = true },
                label = { androidx.compose.material3.Text(stringResource(R.string.tag_books)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null, Modifier.size(16.dp)) })
        }
        val list = results
        if (books && query.isNotBlank()) {
            val found = bookResults
            // Our books whose name matches, then the courses found on YouTube.
            val ours = com.durus.app.data.islamic.Book.entries.filter { b ->
                listOf(b.arabic, b.latin, b.title.fr, b.title.en).any { it.contains(query.trim(), ignoreCase = true) }
            }
            LazyColumn(Modifier.fillMaxSize()) {
                if (ours.isNotEmpty()) item { com.durus.app.ui.home.BooksRow(ours) { nav.open(com.durus.app.ui.navigation.Screen.BookPage(it)) } }
                when {
                    found == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(color = com.durus.app.ui.theme.Accent) } }
                    found.isEmpty() && ours.isEmpty() -> item { androidx.compose.material3.Text(stringResource(R.string.book_none),
                        modifier = Modifier.padding(24.dp)) }
                    else -> items(found, key = { it.first.url }) { (p, ch) ->
                        com.durus.app.ui.components.CourseRow(p, ch, nav, subject = "book:${query.trim().take(40)}") {
                            nav.open(com.durus.app.ui.navigation.Screen.PlaylistPage(p, ch))
                        }
                    }
                }
            }
            return@Column
        }
        when {
            list == null -> LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
                items(history, key = { it }) { h ->
                    Row(
                        Modifier.fillMaxWidth().clickable { query = h }.padding(start = 20.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(16.dp))
                        androidx.compose.material3.Text(h, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            scope.launch {
                                history = withContext(Dispatchers.IO) { catalog.removeFromHistory(h); catalog.searchHistory() }
                            }
                        }) { Icon(Icons.Filled.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            list.isEmpty() -> CenteredMessage(stringResource(R.string.no_results))
            else -> LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
                items(list, key = { it.id }) { v ->
                    VideoRow(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt,
                        highlighted = v.id == playingId, item = v.toQueueItem(),
                        watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }) {
                        scope.launch {
                            withContext(Dispatchers.IO) { catalog.addToHistory(query) }
                            // A clip opens in Clips, and the next ones stay on what was searched.
                            if (v.isShort) {
                                com.durus.app.ui.home.ClipsStart.open(v, com.durus.app.ui.home.ClipOrigin.SEARCH, query)
                                nav.selectTab(com.durus.app.ui.navigation.Screen.Clips)
                            } else play.playVideo(v)
                        }
                    }
                }
            }
        }
    }
}

/** Set before opening Search to start on the "Books" tag. */
object SearchStart { @Volatile var books = false }

/** Courses explaining a book: YouTube playlists of the list's scholars, real courses only, kept a week. */
private fun searchBooks(query: String): List<Pair<com.durus.app.data.model.PlaylistRef, String>> {
    val q = query.trim()
    val key = "booksearch:$q"
    AppGraph.kv.get(key)?.let { c ->
        val o = org.json.JSONObject(c)
        if (System.currentTimeMillis() - o.getLong("at") < 7 * 86_400_000L) {
            val a = o.getJSONArray("items")
            return (0 until a.length()).map { a.getJSONObject(it) }.map {
                com.durus.app.data.model.PlaylistRef(it.getString("url"), it.getString("name"), it.optString("thumb").ifEmpty { null },
                    it.optLong("count")) to it.optString("ch")
            }
        }
    }
    val allowed = AppGraph.catalog.channels.value.mapNotNull { it.id }.toSet()
    val arabic = q.any { it in '\u0600'..'\u06FF' }
    val found = runCatching { AppGraph.newPipe.searchPlaylists(if (arabic && !q.startsWith("شرح")) "شرح $q" else q, allowed) }
        .getOrDefault(emptyList())
        .filter { (p, _) -> p.count >= 3 && com.durus.app.ui.components.isCourse(p.name, p.count) }
    val sorted = com.durus.app.data.hub.ScholarRank.sort(found) { it.second }
    val a = org.json.JSONArray()
    sorted.forEach { (p, ch) -> a.put(org.json.JSONObject().put("url", p.url).put("name", p.name).put("thumb", p.thumbnail ?: "")
        .put("count", p.count).put("ch", ch)) }
    AppGraph.kv.put(key, org.json.JSONObject().put("at", System.currentTimeMillis()).put("items", a).toString())
    return sorted
}
