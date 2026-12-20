package com.durus.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.data.PlaylistRef

@Composable
fun PlaylistScreen(vm: AppViewModel, ref: PlaylistRef) {
    LaunchedEffect(ref.url) { vm.loadPlaylist(ref) }
    val state by vm.playlistState.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val key = vm.playlistKey(ref.url)
    val title = state.name.ifBlank { ref.name }

    Column(Modifier.fillMaxSize()) {
        TopBar(title, vm::back)
        state.saved?.let { saved ->
            val cur = saved.current
            if (cur != null) Button(
                onClick = { vm.resume(saved) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Text(
                    stringResource(R.string.continue_watching) + " · " +
                        stringResource(R.string.episode, saved.index + 1, saved.items.size),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (state.error) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.error_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { vm.loadPlaylist(ref) }) { Text(stringResource(R.string.retry)) }
            }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(state.items, key = { i, v -> "$i-${v.videoId}" }) { i, v ->
                VideoRow(
                    "${i + 1}. ${v.title}", v.channelName, v.thumbnail, progress[v.videoId], v.durationSec,
                    highlighted = state.saved?.index == i
                ) { vm.playList(key, title, state.items, i) }
            }
            if (state.loading) item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}
