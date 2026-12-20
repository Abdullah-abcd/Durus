package com.durus.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.data.Channel

@Composable
fun TopBar(title: String, onBack: () -> Unit, leading: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(end = 16.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        leading?.let { it(); Spacer(Modifier.width(10.dp)) }
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ChannelScreen(vm: AppViewModel, channel: Channel) {
    LaunchedEffect(channel.url) { vm.loadChannel(channel) }
    val state by vm.channelState.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        TopBar(channel.name, vm::back) { Avatar(channel.avatar) }
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.videos)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.playlists)) })
        }
        if (state.error) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.error_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { vm.loadChannel(channel) }) { Text(stringResource(R.string.retry)) }
            }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize()) {
            if (tab == 0) {
                itemsIndexed(state.videos, key = { i, v -> "$i-${v.videoId}" }) { i, v ->
                    VideoRow(v.title, v.channelName, v.thumbnail, progress[v.videoId], v.durationSec) {
                        vm.playList("ch:${channel.id ?: channel.url}", channel.name, state.videos, i)
                    }
                }
                if (state.videosNext != null) item { MoreButton(state.loading) { vm.moreChannelVideos(channel) } }
            } else {
                itemsIndexed(state.playlists, key = { i, p -> "$i-${p.url}" }) { _, p ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.open(AppViewModel.Screen.PlaylistPage(p)) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Thumbnail(p.thumbnail, null, 0, Modifier.width(150.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, maxLines = 3, overflow = TextOverflow.Ellipsis, fontSize = 14.sp,
                                fontWeight = FontWeight.Medium)
                            if (p.count > 0) Text("${p.count} ▶", fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (state.playlistsNext != null) item { MoreButton(state.loading) { vm.moreChannelPlaylists(channel) } }
            }
            if (state.loading && state.videos.isEmpty()) item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
fun MoreButton(loading: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        if (loading) CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
        else TextButton(onClick = onClick) { Text(stringResource(R.string.load_more)) }
    }
}
