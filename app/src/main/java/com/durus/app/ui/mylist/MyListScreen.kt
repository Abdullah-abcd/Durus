package com.durus.app.ui.mylist

import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueItem
import com.durus.app.ui.components.Avatar
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.components.VideoCard
import com.durus.app.ui.components.rememberPlayingId
import com.durus.app.ui.components.scrollbar
import com.durus.app.ui.downloads.downloadsSection
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * "My list": everything the user kept, in rows that scroll sideways like Home
 * (watch later, history, liked, playlists, subscriptions), downloads at the bottom.
 */
@Composable
fun MyListScreen(nav: Navigator, play: PlayActions) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.durus.app.ui.navigation.TabReselect.events.collect { if (it == Screen.MyList) listState.animateScrollToItem(0) }
    }
    val favorites by AppGraph.library.favorites.collectAsStateWithLifecycle()
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val downloads by AppGraph.downloads.downloads.collectAsStateWithLifecycle()
    val continueList by AppGraph.library.continueWatching.collectAsStateWithLifecycle()
    var historyVersion by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val history by produceState(emptyList<QueueItem>(), continueList, historyVersion) {
        kotlinx.coroutines.delay(150)
        value = withContext(Dispatchers.IO) { AppGraph.library.recentlyWatched(60).distinctBy { it.videoId } }
    }
    val scope = rememberCoroutineScope()
    val playingId = rememberPlayingId()
    val expanded = remember { mutableStateMapOf<String, Int>() }
    val wlTitle = stringResource(R.string.watch_later)
    val byKind = favorites.groupBy { it.kind }
    val playOne: (QueueItem) -> Unit = { item -> scope.launch { play.playSingle(item) } }

    LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.my_list), fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(16.dp))
                // Favourite scholars: proposed first everywhere.
                androidx.compose.material3.IconButton(onClick = { nav.open(Screen.ScholarPrefs) }) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.PersonSearch,
                        contentDescription = stringResource(R.string.scholar_prefs), tint = com.durus.app.ui.theme.Accent)
                }
                androidx.compose.material3.IconButton(onClick = { nav.open(Screen.Settings) }) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.settings))
                }
            }
        }
        if (favorites.isEmpty() && downloads.isEmpty() && history.isEmpty()) item { CenteredMessage(stringResource(R.string.empty_list)) }
        // Progress first: the days of learning, the series and their badges (finishing series is the goal).
        item(key = "activity") { ActivityMap() }
        item(key = "series") { Column { MySeries(play) } }

        val wl = byKind[Favorite.Kind.WATCH_LATER].orEmpty().map { QueueItem(it.ref, it.title, it.subtitle) }
        videoRow(R.string.watch_later, wl, progress, { v -> play.playList(com.durus.app.player.Playback.WATCH_LATER, wlTitle, wl, wl.indexOf(v)) },
            seeAll = { nav.open(Screen.LibraryPage(LibraryKind.WATCH_LATER)) })
        videoRow(R.string.history, history, progress, playOne, removable = true, onRemove = { id ->
            AppGraph.library.removeFromHistory(id)
            historyVersion++
        }, seeAll = { nav.open(Screen.LibraryPage(LibraryKind.HISTORY)) }, trailing = {
            // What the suggestions learn from: pause it, or erase a recent part (like Google's history).
            var open by remember { mutableStateOf(false) }
            androidx.compose.material3.IconButton(onClick = { open = true }) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Tune, stringResource(R.string.prefs_title))
            }
            if (open) PreferencesDialog { open = false }
        })
        videoRow(R.string.liked_videos, byKind[Favorite.Kind.VIDEO].orEmpty().map { QueueItem(it.ref, it.title, it.subtitle) }, progress, playOne,
            seeAll = { nav.open(Screen.LibraryPage(LibraryKind.LIKED)) })

        val playlists = byKind[Favorite.Kind.PLAYLIST].orEmpty()
        if (playlists.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.playlists), leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.PlaylistPlay) }) {
                com.durus.app.ui.components.SeeAll { nav.open(Screen.LibraryPage(LibraryKind.PLAYLISTS)) } } }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(playlists, key = { it.key }) { fav ->
                        VideoCard(fav.title, fav.subtitle, fav.thumbnail, null, width = 200.dp) {
                            nav.open(Screen.PlaylistPage(PlaylistRef(fav.ref, fav.title, fav.thumbnail, fav.count), fav.subtitle))
                        }
                    }
                }
            }
        }

        val subscriptions = byKind[Favorite.Kind.CHANNEL].orEmpty()
        if (subscriptions.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.subscriptions), leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.Subscriptions) }) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(subscriptions, key = { it.key }) { fav ->
                        Column(
                            Modifier.width(76.dp).clickable { AppGraph.catalog.channelByUrl(fav.ref)?.let { nav.open(Screen.ChannelPage(it)) } },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Avatar(fav.thumbnail, 60.dp)
                            Spacer(Modifier.height(4.dp))
                            Text(fav.title, fontSize = 11.sp, maxLines = 2, textAlign = TextAlign.Center, lineHeight = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Downloads last: the longest part, organised by channel / playlist.
        downloadsSection(downloads, play, playingId, progress, showTitle = true, expanded)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.videoRow(
    title: Int, list: List<QueueItem>, progress: Map<String, Float>, onPlay: (QueueItem) -> Unit,
    removable: Boolean = false, onRemove: (String) -> Unit = {},
    seeAll: () -> Unit, trailing: (@Composable () -> Unit)? = null,
) {
    if (list.isEmpty()) return
    item(key = "t$title") {
        SectionTitle(stringResource(title), leading = { com.durus.app.ui.components.SectionIcon(when (title) {
            R.string.watch_later -> androidx.compose.material.icons.Icons.Outlined.WatchLater
            R.string.history -> androidx.compose.material.icons.Icons.Outlined.History
            else -> androidx.compose.material.icons.Icons.Outlined.FavoriteBorder
        }) }, trailing = { trailing?.invoke(); com.durus.app.ui.components.SeeAll(seeAll) })
    }
    item(key = "r$title") {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list, key = { it.videoId }) { v ->
                val remove = if (removable) listOf(com.durus.app.ui.components.MenuAction(
                    androidx.compose.material.icons.Icons.Outlined.Delete, stringResource(R.string.remove_from_history), separated = true,
                ) { onRemove(v.videoId) }) else emptyList()
                VideoCard(v.title, v.channelName, v.thumbnail, progress[v.videoId], v.durationSec, width = 200.dp, item = v,
                    menu = remove) { onPlay(v) }
            }
        }
    }
}

/** Pause what the suggestions learn, or erase the last hour / day / week / month / everything (with a confirmation). */
@Composable
private fun PreferencesDialog(onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var paused by remember { mutableStateOf(com.durus.app.data.hub.Signals.pausedAt() != null) }
    var confirm by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    val hour = 3_600_000L
    val choices = listOf(Triple(R.string.prefs_1h, hour, "1h"), Triple(R.string.prefs_1d, 24 * hour, "24h"),
        Triple(R.string.prefs_7d, 7 * 24 * hour, "7j"), Triple(R.string.prefs_30d, 30 * 24 * hour, "30j"), Triple(R.string.prefs_all, Long.MAX_VALUE, "∞"))
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        androidx.compose.material3.Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Tune, null, tint = com.durus.app.ui.theme.Accent)
                    androidx.compose.foundation.layout.Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.prefs_title), fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
                Text(stringResource(R.string.prefs_text), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
                // Pause: a clear card with its switch.
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.PauseCircle, null,
                        tint = if (paused) com.durus.app.ui.theme.Accent else MaterialTheme.colorScheme.onSurfaceVariant)
                    androidx.compose.foundation.layout.Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.prefs_pause), fontSize = 15.sp)
                        Text(stringResource(R.string.prefs_pause_desc), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Switch(paused, onCheckedChange = { paused = it; com.durus.app.data.hub.Signals.setPaused(it) })
                }
                androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.prefs_reset), fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                // Each period as a round badge: seen at a glance.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                    choices.forEach { (label, ms, badge) ->
                        Column(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).clickable { confirm = label to ms }
                            .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            androidx.compose.foundation.layout.Box(Modifier.size(46.dp)
                                .background(com.durus.app.ui.theme.Accent.copy(alpha = if (ms == Long.MAX_VALUE) 0.35f else 0.15f), androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = Alignment.Center) {
                                Text(badge, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = com.durus.app.ui.theme.Accent)
                            }
                            Text(stringResource(label), fontSize = 10.sp, maxLines = 2, lineHeight = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.width(56.dp).padding(top = 4.dp))
                        }
                    }
                }
                androidx.compose.material3.TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.close)) }
            }
        }
    }
    confirm?.let { (label, ms) ->
        androidx.compose.material3.AlertDialog(onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.prefs_confirm_title)) },
            text = { Text(stringResource(R.string.prefs_confirm_text, stringResource(label).lowercase())) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = {
                com.durus.app.data.hub.Signals.reset(ms)
                com.durus.app.ui.components.MemCache.map.clear()
                android.widget.Toast.makeText(context, R.string.prefs_done, android.widget.Toast.LENGTH_SHORT).show()
                confirm = null; onClose()
            }) { Text(stringResource(R.string.prefs_reset_do)) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel)) } })
    }
}
