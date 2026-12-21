package com.durus.app.ui.mylist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.ui.components.scrollbar
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueItem
import com.durus.app.ui.components.Avatar
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.downloads.downloadsSection
import kotlinx.coroutines.launch

/** "My list" tab: watch later, liked videos, saved playlists, subscriptions. */
@Composable
fun MyListScreen(nav: Navigator, play: PlayActions) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val favorites by AppGraph.library.favorites.collectAsStateWithLifecycle()
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val byKind = favorites.groupBy { it.kind }
    val downloads by AppGraph.downloads.downloads.collectAsStateWithLifecycle()
    val playingId = com.durus.app.ui.components.rememberPlayingId()
    val expanded = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }

    LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
        item {
            Text(stringResource(R.string.my_list), fontSize = 24.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp))
        }
        if (favorites.isEmpty() && downloads.isEmpty()) item { CenteredMessage(stringResource(R.string.empty_list)) }
        listOf(
            Favorite.Kind.WATCH_LATER to R.string.watch_later,
            Favorite.Kind.VIDEO to R.string.liked_videos,
            Favorite.Kind.PLAYLIST to R.string.playlists,
            Favorite.Kind.CHANNEL to R.string.subscriptions,
        ).forEach { (kind, title) ->
            val list = byKind[kind].orEmpty()
            if (list.isNotEmpty()) {
                item(key = "t$kind") { SectionTitle(stringResource(title)) }
                items(list, key = { it.key }) { fav ->
                    when (kind) {
                        Favorite.Kind.CHANNEL -> Row(
                            Modifier.fillMaxWidth().clickable {
                                AppGraph.catalog.channelByUrl(fav.ref)?.let { nav.open(Screen.ChannelPage(it)) }
                            }.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(fav.thumbnail, 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(fav.title, fontSize = 15.sp)
                        }
                        Favorite.Kind.PLAYLIST -> VideoRow(fav.title, fav.subtitle, fav.thumbnail, null, 0) {
                            nav.open(Screen.PlaylistPage(PlaylistRef(fav.ref, fav.title, fav.thumbnail, fav.count), fav.subtitle))
                        }
                        else -> VideoRow(fav.title, fav.subtitle, fav.thumbnail, progress[fav.ref], 0,
                            watchLater = if (kind == Favorite.Kind.WATCH_LATER) true else null,
                            onWatchLater = { AppGraph.library.toggleFavorite(fav) },
                            item = QueueItem(fav.ref, fav.title, fav.subtitle)) {
                            scope.launch { play.playSingle(QueueItem(fav.ref, fav.title, fav.subtitle)) }
                        }
                    }
                }
            }
        }
        downloadsSection(downloads, play, playingId, progress, showTitle = true, expanded)
    }
}
