package com.durus.app.ui.scholar

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.outlined.Flag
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.ui.components.scrollbar
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Channel
import com.durus.app.ui.components.Avatar
import com.durus.app.ui.components.OfficialBadge
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.VideoRow
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import kotlinx.coroutines.launch

/** A scholar's page: all his channels, then his latest videos. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ScholarScreen(name: String, nav: Navigator, play: PlayActions) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val playingId = com.durus.app.ui.components.rememberPlayingId()
    val catalog = AppGraph.catalog
    val rows by catalog.rows.collectAsStateWithLifecycle()
    val allChannels by catalog.channels.collectAsStateWithLifecycle()
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val channels = remember(name, allChannels) { catalog.channelsOf(name) }
    val videos = rows.firstOrNull { it.title == name }?.videos.orEmpty()
    val scope = rememberCoroutineScope()
    LaunchedEffect(name) { catalog.ensureAvatars(channels) }

    Column(Modifier.fillMaxSize()) {
        TopBar(name, nav::back, leading = if (AppGraph.scholars.get(name) != null) {
            { com.durus.app.ui.scholar.ScholarMedallion(name, nav, width = 34.dp, showName = false) }
        } else null, actions = {
            com.durus.app.ui.components.MoreMenu(listOf(
                com.durus.app.ui.components.MenuAction(androidx.compose.material.icons.Icons.Outlined.Flag,
                    androidx.compose.ui.res.stringResource(R.string.report)) {
                    com.durus.app.ui.report.Reports.ask(com.durus.app.ui.report.ReportTarget(
                        com.durus.app.ui.report.ReportTarget.Kind.SCHOLAR, name, name))
                },
            ))
        })
        // His courses ready to follow (books explained, complete courses), then his latest videos;
        // his channels at the end. Not a channel with 60 000 videos to sort out alone.
        val loaded by com.durus.app.ui.components.rememberCached<List<Pair<com.durus.app.data.model.PlaylistRef, String>>?>("scholar.pl.$name", null,
            name, ttlMs = 6 * 3_600_000L) {
            channels.take(4).flatMap { ch ->
                runCatching { AppGraph.newPipe.channelPlaylists(ch, null).items }.getOrDefault(emptyList()).map { it to ch.name }
            }.filter { (p, _) -> p.count >= 3 && com.durus.app.ui.components.isCourse(p.name, p.count) &&
                com.durus.app.data.hub.CourseCheck.known(p.url) != false }
        }
        // His books and his courses, one level at a time (the easiest he has, first).
        var booksLevel by remember(name) { mutableStateOf<com.durus.app.data.hub.Level?>(null) }
        var coursesLevel by remember(name) { mutableStateOf<com.durus.app.data.hub.Level?>(null) }
        var bio by remember { mutableStateOf(false) }
        if (bio) androidx.compose.material3.ModalBottomSheet(onDismissRequest = { bio = false }) {
            com.durus.app.ui.scholar.ScholarBio(name, nav) { bio = false }
        }
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            if (AppGraph.scholars.get(name) != null) item {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.durus.app.ui.scholar.ScholarMedallion(name, nav, width = 64.dp, showName = false) { bio = true }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(com.durus.app.ui.components.scholarLabel(name), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        androidx.compose.material3.OutlinedButton(onClick = { bio = true }, modifier = Modifier.padding(top = 6.dp)) {
                            Text(stringResource(R.string.see_biography))
                        }
                    }
                }
            }
            // While his courses load: a wheel, nothing else (no channel list flashing first).
            val courses = loaded
            if (courses == null) {
                item { Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator(color = com.durus.app.ui.theme.Accent) } }
                return@LazyColumn
            }
            val books = courses.filter { com.durus.app.data.islamic.Book.of(it.first.name) != null }
            val others = courses.filter { com.durus.app.data.islamic.Book.of(it.first.name) == null }
            if (books.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.book_explanations), boxed = true,
                    leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.MenuBook) }) }
                val byLevel = books.groupBy { com.durus.app.data.hub.Courses.levelOf(it.first.name, it.first.count) }
                val levels = byLevel.keys.sorted()
                val level = booksLevel?.takeIf { it in byLevel } ?: levels.first()
                item(key = "books-level") { com.durus.app.ui.components.LevelPicker(level, levels = levels) { booksLevel = it } }
                items(byLevel.getValue(level), key = { "b" + it.first.url }) { (p, ch) ->
                    com.durus.app.ui.components.CourseRow(p, ch, nav) { nav.open(Screen.PlaylistPage(p, ch)) }
                }
            }
            if (others.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.full_courses), boxed = true,
                    leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.School) }) }
                val byLevel = others.groupBy { com.durus.app.data.hub.Courses.levelOf(it.first.name, it.first.count) }
                val levels = byLevel.keys.sorted()
                val level = coursesLevel?.takeIf { it in byLevel } ?: levels.first()
                item(key = "courses-level") { com.durus.app.ui.components.LevelPicker(level, levels = levels) { coursesLevel = it } }
                items(byLevel.getValue(level).take(12), key = { "o" + it.first.url }) { (p, ch) ->
                    com.durus.app.ui.components.CourseRow(p, ch, nav) { nav.open(Screen.PlaylistPage(p, ch)) }
                }
            }
            if (videos.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.new_on_channel), boxed = true,
                    leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.NewReleases) }) }
                items(videos.take(15), key = { "v" + it.id }) { v ->
                    VideoRow(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt, item = v.toQueueItem()) {
                        scope.launch { play.playVideo(v) }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.channels_count, channels.size), boxed = true,
                leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.VideoLibrary) }) }
            items(channels, key = { "c" + it.url }) { ch ->
                ChannelRow(ch) { nav.open(Screen.ChannelPage(ch)) }
            }
        }
    }
}

@Composable
private fun ChannelRow(ch: Channel, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(ch.avatar, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ch.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (ch.official) OfficialBadge()
            }
            val extra = listOfNotNull(
                ch.videoCount.takeIf { it > 0 }?.let { stringResource(R.string.videos_count, it.toInt()) },
                ch.subtitleLanguages.takeIf { it.isNotEmpty() }?.joinToString(" ") { it.uppercase() }?.let { "CC $it" },
                ch.createdAt?.take(4),
            ).joinToString(" · ")
            if (extra.isNotEmpty()) Text(extra, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null)
    }
}
