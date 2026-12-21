package com.durus.app.ui.channel

import androidx.compose.material.icons.outlined.Flag
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.ui.components.scrollbar
import com.durus.app.data.model.Channel
import com.durus.app.data.model.PlaylistRef
import com.durus.app.ui.components.Avatar
import com.durus.app.ui.components.OfficialBadge
import com.durus.app.ui.components.SubscribeButton
import com.durus.app.ui.components.CenteredMessage
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import com.durus.app.ui.components.rememberLibraryKeys
import com.durus.app.ui.components.toggleWatchLater
import com.durus.app.ui.components.MoreButton
import com.durus.app.ui.components.Thumbnail
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen

@Composable
fun ChannelScreen(
    channel: Channel,
    nav: Navigator,
    play: PlayActions,
    vm: ChannelViewModel = viewModel(key = "channel:" + channel.url) { ChannelViewModel(channel) },
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val playingId = com.durus.app.ui.components.rememberPlayingId()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val keys = rememberLibraryKeys()

    Column(Modifier.fillMaxSize()) {
        TopBar(
            channel.name, nav::back,
            actions = {
                val context = androidx.compose.ui.platform.LocalContext.current
                val preparing by vm.preparingDownload.collectAsStateWithLifecycle()
                com.durus.app.ui.components.DownloadAllButton(preparing) {
                    // Big channels take a moment to list: say so at once, then the wheel turns.
                    android.widget.Toast.makeText(context, R.string.download_preparing, android.widget.Toast.LENGTH_SHORT).show()
                    vm.allVideos { com.durus.app.ui.components.downloadAll(context, it, "ch:" + (channel.id ?: channel.url), channel.name) }
                }
                SubscribeButton(favorites.any { it.key == vm.favoriteKey }, vm::toggleFavorite)
                com.durus.app.ui.components.MoreMenu(listOf(
                    com.durus.app.ui.components.MenuAction(androidx.compose.material.icons.Icons.Outlined.Flag,
                        stringResource(R.string.report)) {
                        com.durus.app.ui.report.Reports.ask(com.durus.app.ui.report.ReportTarget(
                            com.durus.app.ui.report.ReportTarget.Kind.CHANNEL, channel.id ?: channel.url, channel.name))
                    },
                ))
            },
            leading = { Avatar(state.avatar) },
            badge = { if (channel.official) OfficialBadge() },
        )
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.videos)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.playlists)) })
        }
        if (state.error) {
            CenteredMessage(stringResource(R.string.error_loading), stringResource(R.string.retry), vm::load)
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            if (tab == 0) {
                itemsIndexed(state.videos, key = { i, v -> "$i-${v.videoId}" }) { i, v ->
                    VideoRow(v.title, v.channelName, v.thumbnail, progress[v.videoId], v.durationSec, date = v.publishedAt,
                        highlighted = v.videoId == playingId,
                        watchLater = "wl:${v.videoId}" in keys, onWatchLater = { toggleWatchLater(v) },
                        item = v) {
                        play.playList("ch:${channel.id ?: channel.url}", channel.name, state.videos, i)
                    }
                }
                if (state.videosNext != null) item { MoreButton(state.loading, vm::moreVideos) }
            } else {
                itemsIndexed(state.playlists, key = { i, p -> "$i-${p.url}" }) { _, p ->
                    PlaylistRow(p) { nav.open(Screen.PlaylistPage(p, channel.name)) }
                }
                if (state.playlistsNext != null) item { MoreButton(state.loading, vm::morePlaylists) }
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
private fun PlaylistRow(p: PlaylistRef, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Thumbnail(p.thumbnail, null, 0, Modifier.width(150.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name, maxLines = 3, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (p.count > 0) Text("${p.count} ▶", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
