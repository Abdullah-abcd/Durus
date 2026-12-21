package com.durus.app.ui.home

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
    val favouriteChannels by com.durus.app.ui.components.rememberCached("home.favch", emptyList<Pair<com.durus.app.data.model.Channel, List<Video>>>(), recent) {
            val counts = recent.filter { it.channelId.isNotEmpty() }.groupingBy { it.channelId }.eachCount()
                .filterValues { it >= 2 }.entries.sortedByDescending { it.value }.take(2)
            counts.mapNotNull { (id, _) ->
                val ch = AppGraph.catalog.channels.value.firstOrNull { it.id == id } ?: return@mapNotNull null
                val vids = AppGraph.catalog.channelLatest(id, 15)
                if (vids.isEmpty()) null else ch to vids
            }
        }
    // Endless feed: lessons and clips ranked by what the user watches; not the ones he finished.
    var feedBlocks by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(3) }
    val feed by com.durus.app.ui.components.rememberCached("home.feed", emptyList<Video>(), rows, recent) {
            val subs = AppGraph.library.subscribedChannelUrls()
            val subIds = AppGraph.catalog.channels.value.filter { it.url in subs }.mapNotNull { it.id }.toSet()
            val done = AppGraph.library.progress.value
            com.durus.app.data.repo.ClipsRanker(recent, subIds).rank(AppGraph.catalog.feedVideos())
                .filter { (done[it.id] ?: 0f) < 0.9f }
        }
    val feedClips by com.durus.app.ui.components.rememberCached("home.feedclips", emptyList<Video>(), rows) {
            com.durus.app.data.repo.ClipsRanker(recent, emptySet(), com.durus.app.data.repo.SeenClips.get())
                .rank(AppGraph.catalog.shorts(200)).drop(8)
        }
    val shorts by com.durus.app.ui.components.rememberCached("home.shortsgrid", emptyList<Video>(), rows) {
            val subs = AppGraph.library.subscribedChannelUrls()
            val subIds = AppGraph.catalog.channels.value.filter { it.url in subs }.mapNotNull { it.id }.toSet()
            com.durus.app.data.repo.ClipsRanker(recent, subIds, com.durus.app.data.repo.SeenClips.get()).rank(AppGraph.catalog.shorts(80)).take(8)
        }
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
        item { HijriLine { nav.open(Screen.HubPage(it)) } }

        update?.let { u ->
            item {
                LaunchedEffect(u.versionCode) { vm.prefetchUpdate(context) }
                Row(
                    Modifier.fillMaxWidth().padding(16.dp)
                        .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (updating && updateProgress >= 0f && updateProgress < 1f) stringResource(R.string.update_downloading)
                            else if (updating) stringResource(R.string.update_restart_notice)
                            else stringResource(R.string.update_available, u.versionName),
                            fontSize = 14.sp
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
                    if (!updating) Button(onClick = {
                        val needAsk = android.os.Build.VERSION.SDK_INT >= 29 &&
                            !android.provider.Settings.canDrawOverlays(context) && AppGraph.kv.get("asked_reopen") != "1"
                        if (needAsk) askReopen = true else vm.installUpdate(context)
                    }) {
                        Text(stringResource(R.string.update_install))
                    }
                }
            }
        }

        // Like Netflix's big picture on top: your book and your series (or the ones we propose to begin).
        journey?.let { j ->
            item(key = "journey") {
                Column {
                    SectionTitle(stringResource(R.string.journey_title), boxed = true,
                        leading = { com.durus.app.ui.components.SectionIcon(Icons.AutoMirrored.Outlined.MenuBook) })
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
                    else cur.channelName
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

        // A taste of clips (2 × 2), then the series you follow.
        if (shorts.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.shorts_for_you), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_clips)) }) }
            item { ShortsGrid(shorts.take(4)) { ClipsStart.open(it, ClipOrigin.HOME); nav.selectTab(Screen.Clips) } }
        }

        if (continueSeries.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.continue_playlists), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.AutoMirrored.Outlined.PlaylistPlay) }) }
            item {
                // Series look like series (a pile, "7/24", a gold bar of the episodes done).
                HorizontalRow(continueSeries, key = { it.key }) { ctx ->
                    val cur = ctx.current ?: return@HorizontalRow
                    PlaylistCard(ctx.title, cur.channelName, cur.thumbnail, ctx.items.size.toLong(),
                        progressLabel = "${ctx.index + 1}/${ctx.items.size}",
                        progress = (ctx.index + 1f) / ctx.items.size, onLongClick = {
                            // Long press: make it a main series (on top, in "Your path").
                            com.durus.app.data.hub.Pins.toggle(com.durus.app.data.model.PlaylistRef(ctx.key.removePrefix("pl:"), ctx.title,
                                cur.thumbnail, ctx.items.size.toLong()), cur.channelName)
                            android.widget.Toast.makeText(context, R.string.pinned, android.widget.Toast.LENGTH_SHORT).show()
                        }) { play.resume(ctx) }
                }
            }
        }

        // The three levels of the official series: the user picks where he stands.
        item { SectionTitle(stringResource(R.string.series_by_level), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.PlayCircle) }) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.durus.app.data.hub.Level.entries.forEachIndexed { i, l ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF2A220C), Color(0xFF121008))))
                        .clickable { nav.open(Screen.SeriesPage(l)) }.padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("●".repeat(i + 1), color = com.durus.app.ui.theme.Accent, fontSize = 9.sp, letterSpacing = 2.sp)
                        Text(l.title.get(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
            item {
                // Whole title on top (titles of courses are long), then picture, scholar, episodes, start.
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    com.durus.app.ui.components.TitleText(p.name, maxLines = 4, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.durus.app.ui.components.PlaylistThumbnail(p.thumbnail, p.count,
                            com.durus.app.ui.components.isCourse(p.name, p.count), Modifier.width(160.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            val scholar = remember(ch) { AppGraph.catalog.channels.value.firstOrNull { it.name == ch }?.dedicatedTo }
                            if (scholar != null) Text(com.durus.app.ui.components.scholarLabel(scholar), fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold, color = com.durus.app.ui.theme.Accent, maxLines = 2)
                            Text(ch, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            if (p.count > 0) Text(stringResource(R.string.episodes, p.count.toInt()), fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            var starting by remember { mutableStateOf(false) }
                            Button(onClick = {
                                starting = true
                                scope.launch {
                                    val items = withContext(Dispatchers.IO) { runCatching { AppGraph.newPipe.playlist(p.url).items }.getOrNull() }
                                    starting = false
                                    if (!items.isNullOrEmpty()) play.playList("pl:${p.url}", p.name, items, 0)
                                }
                            }, modifier = Modifier.padding(top = 6.dp)) {
                                if (starting) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                else Text(stringResource(R.string.start))
                            }
                        }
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
        item { TopicChips(byInterest(Topic.entries.filter { !it.isScience }, recent)) { nav.open(Screen.TopicPage(it)) } }
        item { SectionTitle(stringResource(R.string.sciences), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.School) }) }
        item { TopicChips(byInterest(Topic.entries.filter { it.isScience && it != Topic.RECITATION && it != Topic.TAJWID && it != Topic.HIFZ }, recent)) { nav.open(Screen.TopicPage(it)) } }

        if (subscriptionVideos.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.from_subscriptions), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.Subscriptions) }) }
            item {
                HorizontalRow(subscriptionVideos, key = { "s" + it.id }) { v ->
                    VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt,
                        watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }, item = v.toQueueItem()) { playVideo(v) }
                }
            }
        }

        // The 2 channels the user watches most: their new lessons first (often a channel with
        // subtitles in his language, or his favourite teacher).
        favouriteChannels.forEach { (ch, videos) ->
            item(key = "fc-t-${ch.url}") {
                // One precise channel: its round picture, and the scholar's name in your language.
                val label = ch.dedicatedTo?.let { com.durus.app.ui.components.scholarLabel(it) } ?: ch.name
                SectionTitle(label, boxed = true, leading = { Avatar(ch.avatar, 26.dp) }) { SeeAll { nav.open(Screen.ChannelPage(ch)) } }
            }
            item(key = "fc-r-${ch.url}") {
                HorizontalRow(videos, key = { "fc" + it.id }) { v ->
                    VideoCard(v.title, shortAgeOrChannel(v), v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt,
                        watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }, item = v.toQueueItem()) {
                        playVideo(v)
                    }
                }
            }
        }

        if (shorts.size > 4) item { Spacer(Modifier.height(10.dp)); ShortsGrid(shorts.drop(4).take(4)) { ClipsStart.open(it, ClipOrigin.HOME); nav.selectTab(Screen.Clips) } }

        if (latest.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.latest), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.NewReleases) }) }
            item {
                HorizontalRow(latest, key = { "l" + it.id }) { v ->
                    VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt,
                        watchLater = "wl:${v.id}" in keys, onWatchLater = { toggleWatchLater(v.toQueueItem()) }, item = v.toQueueItem()) { playVideo(v) }
                }
            }
        }

        item { SectionTitle(stringResource(R.string.books), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.AutoMirrored.Outlined.MenuBook) }) }
        item { BooksRow(com.durus.app.data.islamic.Book.entries.sortedBy { it.level }) { nav.open(Screen.BookPage(it)) } }

        if (rows.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.scholars), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(Icons.Outlined.Groups) }) { SeeAll { nav.selectTab(Screen.Scholars) } } }
            item {
                val top = rows.filter { !it.haram }.take(20)
                LaunchedEffect(top.size) { AppGraph.catalog.ensureAvatars(top.map { AppGraph.catalog.mainChannel(it) }) }
                HorizontalRow(top, key = { "a" + it.title }) { row -> ScholarBubble(row) { openRow(row) } }
            }
        }

        if (channels.isEmpty() && !refreshing) {
            item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_channels), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // A few scholars with their latest lessons; the full list is in the "Scholars" tab.
        // Your scholars first (what you watch), only 3 rows; Quran and recitations at the very end.
        val watchedChannels = recent.map { it.channelName }.toSet()
        val mine = rows.filter { !it.haram }.sortedByDescending { r -> r.channels.count { it.name in watchedChannels } }
        scholarRows(mine.take(3), progress, keys, playVideo, openRow)
        // The Qur'an part: what to learn about it (tajwid, memorising, tafsir, Arabic), then recitations.
        item { SectionTitle(stringResource(R.string.quran_learn), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_quran)) }) }
        item { TopicChips(com.durus.app.data.model.QURAN_TOPICS) { nav.open(Screen.TopicPage(it)) } }
        // One Quran row for all reciters (imams of the Haram and Quran channels), taking turns.
        val quranRows = rows.filter { it.haram }
        if (quranRows.isNotEmpty()) {
            val mixed = (0 until 20).flatMap { i -> quranRows.mapNotNull { it.videos.getOrNull(i) } }.distinctBy { it.id }
                .filter { AppGraph.catalog.isRecitation(it) }.take(24)
            scholarRows(listOf(CatalogRepository.Row(quranLabel, quranRows.flatMap { it.channels },
                mixed, true)), progress, keys, playVideo, openRow)
        }
        endlessFeed(feed, feedClips, feedBlocks, progress, onMore = { feedBlocks += 3 },
            onPlay = playVideo, onClip = { ClipsStart.open(it, ClipOrigin.HOME); nav.selectTab(Screen.Clips) })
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
        // Refreshing: pull the page down (a small wheel shows while it works).
        if (refreshing) CircularProgressIndicator(Modifier.padding(horizontal = 8.dp).size(18.dp), strokeWidth = 2.dp)
        // Order: search (used most), bell, settings at the edge.
        IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search)) }
        IconButton(onClick = onInbox) {
            androidx.compose.material3.BadgedBox(badge = {
                if (newCount > 0) androidx.compose.material3.Badge(containerColor = MaterialTheme.colorScheme.primary) {
                    Text(if (newCount > 99) "99+" else newCount.toString())
                }
            }) { Icon(Icons.Filled.Notifications, contentDescription = stringResource(R.string.inbox)) }
        }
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
