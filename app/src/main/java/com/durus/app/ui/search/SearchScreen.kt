package com.durus.app.ui.search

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

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = nav::back) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) androidx.compose.material3.IconButton(onClick = { query = "" }) {
                        Icon(androidx.compose.material.icons.Icons.Filled.Close, contentDescription = stringResource(R.string.clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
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
        val list = results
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
                            play.playVideo(v)
                        }
                    }
                }
            }
        }
    }
}
