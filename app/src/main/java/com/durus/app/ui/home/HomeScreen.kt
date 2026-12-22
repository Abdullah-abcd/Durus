package com.durus.app.ui.home

import androidx.compose.material.icons.outlined.EmojiPeople
import androidx.compose.material.icons.outlined.Face3
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.foundation.border
import com.durus.app.player.Playback
import androidx.compose.ui.res.vectorResource
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.outlined.Download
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
import com.durus.app.ui.components.PlaylistCard
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    nav: Navigator,
    play: PlayActions,
    vm: HomeViewModel = viewModel(),
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
) {
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.durus.app.ui.navigation.TabReselect.events.collect { if (it == Screen.Home) listState.animateScrollToItem(0) }
    }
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
    val downloads by AppGraph.downloads.downloads.collectAsStateWithLifecycle()
    val quranLabel = stringResource(R.string.quran_recitations)
    val wlTitle = stringResource(R.string.watch_later)
    // Series (playlists, channels) apart from single videos: a series takes longer and must not get lost.
    // The path (main book + main series) on top; then real courses; loose playlists go with the videos.
    val pinsChanged by com.durus.app.data.hub.Pins.changed.collectAsStateWithLifecycle()
    val journey by com.durus.app.ui.components.rememberCached<Journey?>("home.journey", null, continueList, pinsChanged) {
        runCatching { loadJourney(continueList) }.getOrNull()
    }
    val inJourney = journey?.keys.orEmpty()
    val continueVideos = continueList.filter { (it.items.size <= 1 || !com.durus.app.data.hub.Courses.isCourse(it)) && it.key !in inJourney }
    val continueSeries = continueList.filter { it.items.size > 1 && com.durus.app.data.hub.Courses.isCourse(it) && it.key !in inJourney }
    val recent by com.durus.app.ui.components.rememberCached("home.recent", emptyList<com.durus.app.data.model.QueueItem>(), continueList) { com.durus.app.data.hub.Signals.watched() }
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

    // Pull down on Home: check for an update and fetch the new lessons (no video plays here).
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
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
                LaunchedEffect(u.versionCode) { vm.prefetchUpdate(context) }
                Row(
                    Modifier.fillMaxWidth().padding(16.dp)
                        .background(com.durus.app.ui.theme.Accent, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (updating && updateProgress >= 0f && updateProgress < 1f) stringResource(R.string.update_downloading)
                            else if (updating) stringResource(R.string.update_restart_notice)
                            else stringResource(R.string.update_available, u.versionName),
                            fontSize = 15.sp, color = Color.Black, fontWeight = FontWeight.SemiBold
                        )
                        if (updating) {
                            Spacer(Modifier.height(8.dp))
                            // Smooth fill; a moving bar while the size is not known yet.
                            val shown by androidx.compose.animation.core.animateFloatAsState(updateProgress.coerceAtLeast(0f), label = "update")
                            if (updateProgress < 0f) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                            else androidx.compose.material3.LinearProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    // First update: ask once to let Durus reopen by itself afterwards (Android needs this).
                    var askReopen by remember { mutableStateOf(false) }
                    // Back from Android's permission screen: install at once, no second tap needed.
                    var installOnReturn by remember { mutableStateOf(false) }
                    androidx.lifecycle.compose.LifecycleResumeEffect(installOnReturn) {
                        if (installOnReturn && !updating) { installOnReturn = false; vm.installUpdate(context) }
                        onPauseOrDispose { }
                    }
                    if (askReopen) androidx.compose.material3.AlertDialog(
                        onDismissRequest = { askReopen = false },
                        title = { Text(stringResource(R.string.reopen_title)) },
                        text = { Text(stringResource(R.string.reopen_text)) },
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                askReopen = false
                                AppGraph.kv.put("asked_reopen", "1")
                                installOnReturn = true
                                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    android.net.Uri.parse("package:" + context.packageName)))
                            }) { Text(stringResource(R.string.allow)) }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                askReopen = false; AppGraph.kv.put("asked_reopen", "1"); vm.installUpdate(context)
                            }) { Text(stringResource(R.string.later)) }
                        },
                    )
                    if (!updating) Button(colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = com.durus.app.ui.theme.Accent), onClick = {
                        val needAsk = android.os.Build.VERSION.SDK_INT >= 29 &&
                            !android.provider.Settings.canDrawOverlays(context) && AppGraph.kv.get("asked_reopen") != "1"
                        if (needAsk) askReopen = true else vm.installUpdate(context)
                    }) {
                        Text(stringResource(R.string.update_install))
                    }
                }
            }
        }

        // An event opens only its main section (not ten sections at once).
        item { HijriLine { hub -> nav.open(Screen.HubSection(hub, hub.sections.indexOf(com.durus.app.data.hub.Taste.bestSection(hub)).coerceAtLeast(0))) } }
        // The scholars' faces on top: the user's scholars first, then the great scholars. A tap shows
        // his courses ready to follow (not a channel with thousands of videos).
        if (rows.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.scholars), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.Groups) }) { SeeAll { nav.open(Screen.Scholars) } } }
            item {
                val top = androidx.compose.runtime.remember(rows) {
                    com.durus.app.data.hub.ScholarRank.sort(rows.filter { !it.haram && AppGraph.scholars.get(it.title) != null }) {
                        AppGraph.catalog.mainChannel(it).name }.take(20)
                }
                androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 10.dp)) {
                    items(top, key = { "sf" + it.title }) { row ->
                        com.durus.app.ui.scholar.ScholarFace(row.title, nav, size = 60.dp) { nav.open(Screen.ScholarPage(row.title)) }
                    }
                }
            }
        }

        // A lesson streamed live now by a scholar: first, it does not wait.
        item(key = "lives") {
            val lives by com.durus.app.ui.components.rememberCached("home.lives", emptyList<Video>(), ttlMs = 10 * 60_000L) {
                runCatching { com.durus.app.data.hub.Lives.now() }.getOrDefault(emptyList())
            }
            if (lives.isNotEmpty()) Column {
                SectionTitle(stringResource(R.string.live_now), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.Sensors) })
                androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                    items(lives, key = { "live" + it.id }) { v ->
                        Box {
                            VideoCard(v.title, whoSays(v.channelId), v.thumbnail, null, 0, width = 240.dp, item = v.toQueueItem()) {
                                scope.launch { play.playVideo(v) }
                            }
                            Text(stringResource(R.string.live_badge), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                                    .background(Color(0xFFD93025), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
            }
        }

        // Like Netflix's big picture on top: your book and your series (or the ones we propose to begin).
        journey?.takeIf { j -> (j.books + j.series).any { it.pinned || it.ctx != null } }?.let { j ->
            item(key = "journey") {
                Column {
                    SectionTitle(stringResource(R.string.journey_title), boxed = true,
                        leading = { com.durus.app.ui.components.SectionIcon(Icons.AutoMirrored.Outlined.MenuBook) })
                    SectionHint(stringResource(R.string.journey_hint))
                    JourneyRow(j, nav, play)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        // An Islamic season here or close: its lessons first, right under the date.
        eventSection(nav, play, progress)
        // Friday: Surat al-Kahf (several reciters) and the latest Friday sermons of the scholars.
        fridaySection(play, progress)

        if (continueVideos.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.continue_watching), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.History) }) }
            item {
                HorizontalRow(continueVideos, key = { it.key }) { ctx ->
                    val cur = ctx.current ?: return@HorizontalRow
                    val frac = if (ctx.durationMs > 0) ctx.positionMs.toFloat() / ctx.durationMs else progress[cur.videoId]
                    val sub = if (ctx.items.size > 1)
                        ctx.title + " · " + stringResource(R.string.episode, ctx.index + 1, ctx.items.size)
                    else whoSays(cur.channelId)
                    VideoCard(cur.title, sub, cur.thumbnail, frac,
                        menu = listOf(
                            MenuAction(Icons.Outlined.Delete, stringResource(R.string.remove_from_continue)) { vm.removeFromContinue(ctx.key) },
                            MenuAction(Icons.Outlined.Download, stringResource(R.string.download)) {
                                com.durus.app.ui.components.downloadAll(context, listOf(cur))
                            },
                            MenuAction(Icons.Filled.Share, stringResource(R.string.share)) { shareVideo(context, cur.videoId, cur.title) },
                        ),
                        onClick = { play.resume(ctx) })
                }
            }
        }

        if (continueSeries.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.continue_playlists), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.AutoMirrored.Outlined.PlaylistPlay) }) }
            item {
                // Series look like series (a pile, "7/24", a gold bar of the episodes done).
                HorizontalRow(continueSeries, key = { it.key }) { ctx ->
                    val cur = ctx.current ?: return@HorizontalRow
                    // Long press: pin it as a main series, download it all, share it.
                    var menu by remember { mutableStateOf(false) }
                    val url = ctx.key.removePrefix("pl:")
                    val ref = com.durus.app.data.model.PlaylistRef(url, ctx.title, cur.thumbnail, ctx.items.size.toLong())
                    val pinLabel = stringResource(R.string.pin_series)
                    com.durus.app.ui.components.LongPressMenu(menu, listOf(
                        com.durus.app.ui.components.MenuAction(Icons.Outlined.PushPin, pinLabel) {
                            val r = com.durus.app.data.hub.Pins.toggle(ref, cur.channelName)
                            android.widget.Toast.makeText(context, when (r) {
                                com.durus.app.data.hub.Pins.Result.PINNED -> R.string.pinned
                                com.durus.app.data.hub.Pins.Result.UNPINNED -> R.string.unpinned
                                com.durus.app.data.hub.Pins.Result.FULL -> R.string.pin_full_subject
                            }, android.widget.Toast.LENGTH_LONG).show()
                        },
                    ) + com.durus.app.ui.components.playlistMenu(url, ctx.title), header = ctx.title) { menu = false }
                    PlaylistCard(ctx.title, cur.channelName, cur.thumbnail, ctx.items.size.toLong(),
                        progressLabel = "${ctx.index + 1}/${ctx.items.size}",
                        progress = (ctx.index + 1f) / ctx.items.size, onLongClick = { menu = true }) { play.resume(ctx) }
                }
            }
        }

        // Books explained from start to end by a scholar: the word "explanation" says what it is.
        item { SectionTitle(stringResource(R.string.book_explanations), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.AutoMirrored.Outlined.MenuBook) }) }
        item { SectionHint(stringResource(R.string.book_explanations_hint)) }
        item { BooksRow(com.durus.app.data.islamic.Book.entries.sortedBy { it.level }) { nav.open(Screen.BookPage(it)) } }

        // The three levels of the official series: the user picks where he stands.
        item { SectionTitle(stringResource(R.string.series_by_level), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.PlayCircle) }) }
        item { SectionHint(stringResource(R.string.series_by_level_hint)) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.durus.app.data.hub.Level.entries.forEachIndexed { i, l ->
                    // Three rising steps, filled up to the level: easy to read, no words needed.
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF15130D))
                        .border(1.dp, com.durus.app.ui.theme.Accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .clickable { nav.open(Screen.SeriesPage(l)) }.padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(Modifier.height(18.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            repeat(3) { k ->
                                Box(Modifier.width(6.dp).height((6 + k * 6).dp).clip(RoundedCornerShape(2.dp))
                                    .background(if (k <= i) Color(l.color) else Color.White.copy(alpha = 0.18f)))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(l.title.get(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Watch later: what the user himself wanted to see — the best suggestions. Smaller pictures.
        val watchLater = favorites.filter { it.kind == Favorite.Kind.WATCH_LATER }
        if (watchLater.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.watch_later), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.WatchLater) }) { SeeAll { nav.selectTab(Screen.MyList) } } }
            item {
                HorizontalRow(watchLater, key = { "w" + it.key }) { fav ->
                    VideoCard(fav.title, fav.subtitle, fav.thumbnail, progress[fav.ref], width = 160.dp,
                        watchLater = true, onWatchLater = { AppGraph.library.toggleFavorite(fav) },
                        item = QueueItem(fav.ref, fav.title, fav.subtitle)) {
                        // The whole list plays, one after the other, starting here.
                        val items = watchLater.map { QueueItem(it.ref, it.title, it.subtitle) }
                        play.playList(Playback.WATCH_LATER, wlTitle, items, watchLater.indexOf(fav))
                    }
                }
            }
        }

        // Subjects and sciences here, between your lists and the lessons: clearer than at the bottom.
        item { SectionTitle(stringResource(R.string.subjects), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.Category) }) }
        item { TopicGrid(byInterest(Topic.entries.filter { !it.isScience }, recent)) { nav.open(Screen.TopicPage(it)) } }
        item { SectionTitle(stringResource(R.string.sciences), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.School) }) }
        item { TopicGrid(byInterest(Topic.entries.filter { it.isScience && it != Topic.RECITATION && it != Topic.TAJWID && it != Topic.HIFZ }, recent)) { nav.open(Screen.TopicPage(it)) } }


        if (channels.isEmpty() && !refreshing) {
            item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_channels), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
    // A small arrow back to the top (people do not know that tapping "Home" does it).
    ScrollTopButton(listState)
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
        // Refreshing: pull the page down (a small wheel shows while it works).
        if (refreshing) CircularProgressIndicator(Modifier.padding(horizontal = 8.dp).size(18.dp), strokeWidth = 2.dp)
        // Order: search (used most), bell, settings at the edge.
        com.durus.app.ui.components.Tip(stringResource(R.string.search)) {
            IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search)) }
        }
        com.durus.app.ui.components.Tip(stringResource(R.string.inbox)) { IconButton(onClick = onInbox) {
            androidx.compose.material3.BadgedBox(badge = {
                if (newCount > 0) androidx.compose.material3.Badge(containerColor = MaterialTheme.colorScheme.primary) {
                    Text(if (newCount > 99) "99+" else newCount.toString())
                }
            }) { Icon(Icons.Filled.Notifications, contentDescription = stringResource(R.string.inbox)) }
        } }
        com.durus.app.ui.components.Tip(stringResource(R.string.settings)) { IconButton(onClick = onSettings) {
            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
        } }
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
    // Picture cards (a recent lesson of the subject behind its name) rather than plain words:
    // the picture changes with new lessons, and the order turns every day, so it stays worth a look.
    val pictures by com.durus.app.ui.components.rememberCached("home.topicpics", emptyMap<Topic, String>(), topics) {
            topics.associateWith { t ->
                AppGraph.catalog.topicVideos(t.keywords, recitations = t == Topic.RECITATION).firstOrNull()?.thumbnail.orEmpty()
            }
        }
    LazyRow(
        Modifier.fillMaxWidth().sectionBottom(sectionColor()),
        contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(topics, key = { it.name }) { t ->
            Box(
                Modifier.width(150.dp).height(86.dp).clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant).clickable { onClick(t) }
            ) {
                pictures[t]?.takeIf { it.isNotEmpty() }?.let { url ->
                    coil.compose.AsyncImage(url, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.matchParentSize())
                }
                Box(Modifier.matchParentSize().background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color(0x33000000), 1f to Color(0xE6000000))))
                Box(Modifier.align(Alignment.CenterStart).width(3.dp).height(30.dp).background(com.durus.app.ui.theme.Accent))
                Text(stringResource(t.label), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                    lineHeight = 17.sp, modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, end = 8.dp, bottom = 8.dp))
            }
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
                // A scholar (all his channels): his door with his face. A single channel or the Quran
                // row: the channel's round picture. Easy to tell apart at a glance.
                val isScholar = !row.haram && AppGraph.scholars.get(row.title) != null
                val nav = com.durus.app.ui.navigation.LocalNav.current
                if (isScholar && nav != null) com.durus.app.ui.scholar.ScholarMedallion(row.title, nav, width = 30.dp, showName = false)
                else if (row.haram) Icon(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_quran), null,
                    tint = com.durus.app.ui.theme.Accent, modifier = Modifier.size(28.dp))
                else Avatar(row.channels.firstNotNullOfOrNull { it.avatar })
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (isScholar) com.durus.app.ui.components.scholarLabel(row.title) else row.title,
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }, item = v.toQueueItem()) {
                    playVideo(v)
                }
            }
        }
    }
}

/**
 * The Durus logo: the first "u" of the word is an open book seen from the front. Each page is one arm
 * of the "u", the spine is its bottom, and a darker cover under the pages gives the depth of a real book.
 * Flat and minimal, sitting on the same baseline as the letters. دروس ("lessons") underneath.
 */
@Composable
private fun Wordmark() {
    val gold = MaterialTheme.colorScheme.primary
    val cover = androidx.compose.ui.graphics.lerp(gold, androidx.compose.ui.graphics.Color.Black, 0.4f)
    val fontSize = 26.sp
    val style = androidx.compose.ui.text.TextStyle(
        fontSize = fontSize, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp,
        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, color = gold,
    )
    val em = with(androidx.compose.ui.platform.LocalDensity.current) { fontSize.toDp() }
    val pageH = em * 0.5f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            Text("D", style = style, modifier = Modifier.alignByBaseline())
            androidx.compose.foundation.Canvas(
                Modifier.padding(horizontal = em * 0.05f).size(em * 0.6f, pageH * 1.1f)
                    .alignBy { (it.measuredHeight / 1.1f * 0.94f).toInt() }
            ) {
                val w = size.width
                val h = size.height / 1.1f
                fun pt(x: Float, y: Float, side: Int) = androidx.compose.ui.geometry.Offset((0.5f + side * (x - 0.5f)) * w, y * h)
                val gap = 0.02f
                for (side in listOf(1, -1)) {
                    val back = androidx.compose.ui.graphics.Path().apply {
                        pt(-0.03f, 0.30f, side).let { moveTo(it.x, it.y) }
                        val c1 = pt(-0.03f, 1.08f, side); val e1 = pt(0.5f, 1.08f, side)
                        quadraticTo(c1.x, c1.y, e1.x, e1.y)
                        pt(0.5f, 0.92f, side).let { lineTo(it.x, it.y) }
                        val c2 = pt(0f, 0.94f, side); val e2 = pt(0f, 0.30f, side)
                        quadraticTo(c2.x, c2.y, e2.x, e2.y)
                        close()
                    }
                    drawPath(back, cover)
                    val page = androidx.compose.ui.graphics.Path().apply {
                        pt(0f, -0.02f, side).let { moveTo(it.x, it.y) }
                        val c1 = pt(0f, 0.94f, side); val e1 = pt(0.5f - gap, 0.94f, side)
                        quadraticTo(c1.x, c1.y, e1.x, e1.y)
                        pt(0.5f - gap, 0.66f, side).let { lineTo(it.x, it.y) }
                        val c2 = pt(0.25f, 0.66f, side); val e2 = pt(0.25f, 0.06f, side)
                        quadraticTo(c2.x, c2.y, e2.x, e2.y)
                        close()
                    }
                    drawPath(page, gold)
                }
                // Small star of light rising from the open book (same as the app icon).
                val star = androidx.compose.ui.graphics.Path().apply {
                    val cx = w / 2; val cy = h * 0.29f; val r = w * 0.13f
                    for (i in 0 until 16) {
                        val a = Math.PI / 2 + i * Math.PI / 8
                        val rr = if (i % 2 == 0) r else r * 0.62f
                        val x = cx + (rr * Math.cos(a)).toFloat(); val y = cy - (rr * Math.sin(a)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(star, gold)
            }
            Text("rus", style = style, modifier = Modifier.alignByBaseline())
        }
        Text("دروس", fontSize = 11.sp, color = gold.copy(alpha = 0.75f), lineHeight = 12.sp)
    }
}

/**
 * Topics the user watches most come first (titles matched with the topic's keywords); the others
 * turn every day, so the row never looks the same twice.
 */
private fun byInterest(topics: List<Topic>, recent: List<com.durus.app.data.model.QueueItem>): List<Topic> {
    val day = (System.currentTimeMillis() / 86_400_000L).toInt()
    val turned = if (topics.isEmpty()) topics else topics.indices.map { topics[(it + day) % topics.size] }
    if (recent.isEmpty()) return turned
    val topics = turned
    val titles = recent.map { com.durus.app.data.search.TextNorm.normalize(it.title) }
    return topics.sortedByDescending { t ->
        titles.count { title -> t.keywords.any { k -> title.contains(com.durus.app.data.search.TextNorm.normalize(k)) } }
    }
}

private fun shortAgeOrChannel(v: Video): String = v.channelName

/** One quiet line under a section title, saying what it is (nobody should have to guess). */
@Composable
fun SectionHint(text: String) {
    Text(text, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp))
}

/** Small arrow at the bottom right, shown once scrolled down: back to the top of the page. */
@Composable
fun androidx.compose.foundation.layout.BoxScope.ScrollTopButton(state: androidx.compose.foundation.lazy.LazyListState) {
    val scope = rememberCoroutineScope()
    val show by androidx.compose.runtime.remember { androidx.compose.runtime.derivedStateOf { state.firstVisibleItemIndex > 4 } }
    androidx.compose.animation.AnimatedVisibility(show, Modifier.align(Alignment.BottomEnd).padding(16.dp),
        enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
        androidx.compose.material3.SmallFloatingActionButton(onClick = { scope.launch { state.animateScrollToItem(0) } },
            containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.back_to_top))
        }
    }
}

/**
 * Subjects as a tidy grid of tiles (icon + name), all visible at once: nothing hidden in a row that
 * scrolls sideways, no busy pictures behind the words.
 */
@Composable
fun TopicGrid(topics: List<Topic>, onOpen: (Topic) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        topics.chunked(2).forEach { pair ->
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                pair.forEach { t ->
                    Row(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { onOpen(t) }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).background(com.durus.app.ui.theme.Accent.copy(alpha = 0.14f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(topicIcon(t), null, tint = com.durus.app.ui.theme.Accent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(t.label), fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, lineHeight = 17.sp)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun topicIcon(t: Topic): androidx.compose.ui.graphics.vector.ImageVector = when (t) {
    Topic.AQIDA -> Icons.Outlined.AutoAwesome
    Topic.FIQH -> Icons.Outlined.Gavel
    Topic.TAFSIR, Topic.TAJWID, Topic.HIFZ, Topic.RECITATION -> androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_quran)
    Topic.HADITH -> Icons.Outlined.FormatQuote
    Topic.SIRA -> Icons.Outlined.HistoryEdu
    Topic.MANHAJ -> Icons.Outlined.Explore
    Topic.REMINDERS -> Icons.Outlined.FavoriteBorder
    Topic.ARABIC -> Icons.Outlined.Translate
    Topic.BIOGRAPHIES -> Icons.Outlined.Groups
    Topic.HISTORY -> Icons.Outlined.Public
    Topic.PRAYER -> Icons.Outlined.Mosque
    Topic.FASTING -> Icons.Outlined.DarkMode
    Topic.FAMILY -> Icons.Outlined.FamilyRestroom
    Topic.MONEY -> Icons.Outlined.Payments
    Topic.HAJJ -> Icons.Outlined.Place
    Topic.HEREAFTER -> Icons.Outlined.Spa
    Topic.WOMEN -> Icons.Outlined.Face3
    Topic.YOUTH -> Icons.Outlined.EmojiPeople
}
