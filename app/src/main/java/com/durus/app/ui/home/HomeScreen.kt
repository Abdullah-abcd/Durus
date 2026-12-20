package com.durus.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AssistChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.durus.app.data.model.Topic
import com.durus.app.ui.components.rememberLibraryKeys
import com.durus.app.ui.components.shareVideo
import com.durus.app.ui.components.MenuAction
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Delete
import com.durus.app.ui.components.sectionBottom
import com.durus.app.ui.components.sectionColor
import com.durus.app.ui.components.sectionTop
import com.durus.app.ui.components.toggleWatchLater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.BuildConfig
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import com.durus.app.data.repo.CatalogRepository
import com.durus.app.ui.components.Avatar
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.components.VideoCard
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    nav: Navigator,
    play: PlayActions,
    vm: HomeViewModel = viewModel(),
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
) {
    val online by com.durus.app.core.NetworkState.online.collectAsStateWithLifecycle()
    if (!online) {
        com.durus.app.ui.downloads.OfflineHome(play)
        return
    }
    val rows by vm.rows.collectAsStateWithLifecycle()
    val latest by vm.latest.collectAsStateWithLifecycle()
    val channels by vm.channels.collectAsStateWithLifecycle()
    val continueList by vm.continueWatching.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val refreshProgress by vm.refreshProgress.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val updating by vm.updating.collectAsStateWithLifecycle()
    val updateProgress by vm.updateProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playVideo: (Video) -> Unit = { v -> scope.launch { play.playVideo(v) } }
    val keys = rememberLibraryKeys()
    val openRow: (CatalogRepository.Row) -> Unit = { row ->
        if (row.channels.size == 1) nav.open(Screen.ChannelPage(row.channels[0]))
        else nav.open(Screen.ScholarPage(row.title))
    }
    val subscriptions = remember(favorites) {
        favorites.filter { it.kind == Favorite.Kind.CHANNEL }.mapTo(HashSet()) { it.ref }
    }
    var subscriptionVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var inboxSeen by remember { mutableStateOf(Long.MAX_VALUE) }
    LaunchedEffect(Unit) { inboxSeen = withContext(Dispatchers.IO) { AppGraph.kv.get("inbox_seen")?.toLongOrNull() ?: 0L } }
    LaunchedEffect(subscriptions, rows) {
        subscriptionVideos = withContext(Dispatchers.IO) { AppGraph.catalog.subscriptionVideos(subscriptions) }
    }

    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Header(
                refreshing = refreshing, progress = refreshProgress,
                onRefresh = { vm.refresh() },
                onSearch = { nav.open(Screen.Search) },
                onSettings = { nav.open(Screen.Settings) },
                onInbox = { nav.open(Screen.Inbox) },
                newCount = subscriptionVideos.count { it.publishedAt > inboxSeen },
            )
        }

        update?.let { u ->
            item {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp)
                        .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (updating) stringResource(R.string.update_restart_notice)
                            else stringResource(R.string.update_available, u.versionName),
                            fontSize = 14.sp
                        )
                        if (updating) {
                            Spacer(Modifier.height(8.dp))
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { updateProgress }, modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (!updating) Button(onClick = { vm.installUpdate(context) }) {
                        Text(stringResource(R.string.update_install))
                    }
                }
            }
        }

        if (continueList.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.continue_watching), boxed = true) }
            item {
                HorizontalRow(continueList, key = { it.key }) { ctx ->
                    val cur = ctx.current ?: return@HorizontalRow
                    val frac = if (ctx.durationMs > 0) ctx.positionMs.toFloat() / ctx.durationMs else progress[cur.videoId]
                    val sub = if (ctx.items.size > 1)
                        ctx.title + " · " + stringResource(R.string.episode, ctx.index + 1, ctx.items.size)
                    else cur.channelName
                    VideoCard(cur.title, sub, cur.thumbnail, frac,
                        menu = listOf(
                            MenuAction(Icons.Outlined.Delete, stringResource(R.string.remove_from_continue)) { vm.removeFromContinue(ctx.key) },
                            MenuAction(Icons.Filled.Share, stringResource(R.string.share)) { shareVideo(context, cur.videoId, cur.title) },
                        ),
                        onClick = { play.resume(ctx) })
                }
            }
        }

        val watchLater = favorites.filter { it.kind == Favorite.Kind.WATCH_LATER }
        if (watchLater.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.watch_later), boxed = true) { SeeAll { nav.selectTab(Screen.MyList) } } }
            item {
                HorizontalRow(watchLater, key = { it.key }) { fav ->
                    VideoCard(fav.title, fav.subtitle, fav.thumbnail, progress[fav.ref],
                        watchLater = true, onWatchLater = { AppGraph.library.toggleFavorite(fav) },
                        menu = listOf(
                            MenuAction(Icons.Outlined.Delete, stringResource(R.string.remove_watch_later)) { AppGraph.library.toggleFavorite(fav) },
                            MenuAction(Icons.Filled.Share, stringResource(R.string.share)) { shareVideo(context, fav.ref, fav.title) },
                        )) {
                        scope.launch { play.playSingle(QueueItem(fav.ref, fav.title, fav.subtitle)) }
                    }
                }
            }
        }

        if (subscriptionVideos.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.from_subscriptions), boxed = true) }
            item {
                HorizontalRow(subscriptionVideos, key = { "s" + it.id }) { v ->
                    VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt,
                        watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }) { playVideo(v) }
                }
            }
        }

        val pinned = favorites.filter { it.kind == Favorite.Kind.VIDEO || it.kind == Favorite.Kind.PLAYLIST }
        if (pinned.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.favorites), boxed = true) }
            item {
                HorizontalRow(pinned, key = { it.key }) { fav ->
                    FavoriteCard(fav, progress[fav.ref], listOf(
                        MenuAction(Icons.Outlined.Delete, stringResource(R.string.remove_favorite)) { AppGraph.library.toggleFavorite(fav) },
                    )) {
                        when (fav.kind) {
                            Favorite.Kind.VIDEO -> scope.launch {
                                play.playSingle(QueueItem(fav.ref, fav.title, fav.subtitle))
                            }
                            Favorite.Kind.PLAYLIST -> nav.open(
                                Screen.PlaylistPage(PlaylistRef(fav.ref, fav.title, fav.thumbnail, fav.count), fav.subtitle)
                            )
                            Favorite.Kind.CHANNEL, Favorite.Kind.WATCH_LATER -> Unit
                        }
                    }
                }
            }
        }

        if (latest.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.latest), boxed = true) }
            item {
                HorizontalRow(latest, key = { "l" + it.id }) { v ->
                    VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt,
                        watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }) { playVideo(v) }
                }
            }
        }

        if (rows.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.scholars), boxed = true) { SeeAll { nav.selectTab(Screen.Scholars) } } }
            item {
                val top = rows.filter { !it.haram }.take(20)
                LaunchedEffect(top.size) { AppGraph.catalog.ensureAvatars(top.map { AppGraph.catalog.mainChannel(it) }) }
                HorizontalRow(top, key = { "a" + it.title }) { row -> ScholarBubble(row) { openRow(row) } }
            }
        }
        item { SectionTitle(stringResource(R.string.sciences), boxed = true) }
        item { TopicChips(Topic.entries.filter { it.isScience }) { nav.open(Screen.TopicPage(it)) } }
        item { SectionTitle(stringResource(R.string.subjects), boxed = true) }
        item { TopicChips(Topic.entries.filter { !it.isScience }) { nav.open(Screen.TopicPage(it)) } }

        if (channels.isEmpty() && !refreshing) {
            item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_channels), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // A few scholars with their latest lessons; the full list is in the "Scholars" tab.
        scholarRows(rows.take(6), progress, keys, playVideo, openRow)
        if (rows.size > 6) item {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                OutlinedButton(onClick = { nav.selectTab(Screen.Scholars) }) { Text(stringResource(R.string.see_all)) }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun Header(
    refreshing: Boolean,
    progress: Pair<Int, Int>?,
    onRefresh: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onInbox: () -> Unit,
    newCount: Int,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Wordmark()
        Text(" v" + BuildConfig.VERSION_NAME, fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        progress?.let { (done, total) ->
            Text("$done / $total", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (refreshing) {
            CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
        } else {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
            }
        }
        IconButton(onClick = onInbox) {
            androidx.compose.material3.BadgedBox(badge = {
                if (newCount > 0) androidx.compose.material3.Badge(containerColor = MaterialTheme.colorScheme.primary) {
                    Text(if (newCount > 99) "99+" else newCount.toString())
                }
            }) { Icon(Icons.Filled.Notifications, contentDescription = stringResource(R.string.inbox)) }
        }
        IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search)) }
        IconButton(onClick = onSettings) {
            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
        }
    }
}

@Composable
private fun <T> HorizontalRow(items: List<T>, key: (T) -> Any, content: @Composable (T) -> Unit) {
    LazyRow(
        Modifier.fillMaxWidth().sectionBottom(sectionColor()),
        contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = key) { content(it) }
    }
}

@Composable
private fun FavoriteCard(fav: Favorite, progress: Float?, menu: List<MenuAction>, onClick: () -> Unit) {
    when (fav.kind) {
        Favorite.Kind.CHANNEL -> Column(
            Modifier.width(110.dp).clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Avatar(fav.thumbnail, 72.dp)
            Spacer(Modifier.height(6.dp))
            Text(fav.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
        }
        Favorite.Kind.PLAYLIST -> Box {
            VideoCard(fav.title, fav.subtitle, fav.thumbnail, null, menu = menu, onClick = onClick)
            Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null,
                modifier = Modifier.padding(8.dp).background(MaterialTheme.colorScheme.background, RoundedCornerShape(6.dp)))
        }
        Favorite.Kind.VIDEO, Favorite.Kind.WATCH_LATER ->
            VideoCard(fav.title, fav.subtitle, fav.thumbnail, progress, menu = menu, onClick = onClick)
    }
}

@Composable
private fun SeeAll(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.see_all)) }
}

@Composable
private fun ScholarBubble(row: CatalogRepository.Row, onClick: () -> Unit) {
    val channels by AppGraph.catalog.channels.collectAsStateWithLifecycle()
    val main = remember(row, channels) {
        AppGraph.catalog.mainChannel(row).let { m -> channels.firstOrNull { it.url == m.url } ?: m }
    }
    Column(Modifier.width(96.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(main.avatar, 72.dp)
        Spacer(Modifier.height(6.dp))
        Text(row.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, lineHeight = 15.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun TopicChips(topics: List<Topic>, onClick: (Topic) -> Unit) {
    LazyRow(
        Modifier.fillMaxWidth().sectionBottom(sectionColor()),
        contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(topics, key = { it.name }) { t ->
            AssistChip(onClick = { onClick(t) }, label = { Text(stringResource(t.label)) })
        }
    }
}

private fun LazyListScope.scholarRows(
    rows: List<CatalogRepository.Row>,
    progress: Map<String, Float>,
    keys: Set<String>,
    playVideo: (Video) -> Unit,
    openRow: (CatalogRepository.Row) -> Unit,
) {
    rows.forEach { row ->
        item(key = "h" + row.title) {
            Row(
                Modifier.sectionTop(sectionColor()).fillMaxWidth().clickable { openRow(row) }
                    .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(row.channels.firstNotNullOfOrNull { it.avatar })
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(row.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text(
                        if (row.channels.size == 1) row.channels[0].name
                        else stringResource(R.string.channels_count, row.channels.size),
                        fontSize = 12.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
        }
        item(key = "r" + row.title) {
            HorizontalRow(row.videos, key = { it.id }) { v ->
                VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt, width = 200.dp,
                    watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }) {
                    playVideo(v)
                }
            }
        }
    }
}

/**
 * The Durus logo: the first "u" of the word is an open book, so mark and name are one piece.
 * دروس ("lessons") sits underneath.
 */
@Composable
private fun Wordmark() {
    val gold = MaterialTheme.colorScheme.primary
    val style = androidx.compose.ui.text.TextStyle(
        fontSize = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, color = gold,
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("D", style = style)
            androidx.compose.foundation.Canvas(Modifier.padding(horizontal = 1.dp, vertical = 5.dp).size(19.dp, 15.dp)) {
                val w = size.width
                val h = size.height
                val cx = w / 2
                // Two pages rising from the spine: an open book that reads as a "u".
                val left = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, h); quadraticTo(cx * 0.55f, h * 0.55f, 0f, h * 0.08f)
                    lineTo(0f, h * 0.28f); quadraticTo(cx * 0.5f, h * 0.7f, cx - 1.2f, h)
                    close()
                }
                val right = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, h); quadraticTo(w - cx * 0.55f, h * 0.55f, w, h * 0.08f)
                    lineTo(w, h * 0.28f); quadraticTo(w - cx * 0.5f, h * 0.7f, cx + 1.2f, h)
                    close()
                }
                drawPath(left, gold)
                drawPath(right, gold)
                drawCircle(gold, radius = 1.6.dp.toPx(), center = androidx.compose.ui.geometry.Offset(cx, h * 0.25f))
            }
            Text("rus", style = style)
        }
        Text("دروس", fontSize = 11.sp, color = gold.copy(alpha = 0.75f), lineHeight = 12.sp)
    }
}
