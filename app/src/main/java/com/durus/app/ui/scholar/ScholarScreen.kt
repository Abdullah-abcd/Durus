package com.durus.app.ui.scholar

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
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            item { SectionTitle(stringResource(R.string.channels_count, channels.size)) }
            items(channels, key = { "c" + it.url }) { ch ->
                ChannelRow(ch) { nav.open(Screen.ChannelPage(ch)) }
            }
            if (videos.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.latest_videos)) }
                items(videos, key = { "v" + it.id }) { v ->
                    VideoRow(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, date = v.publishedAt, item = v.toQueueItem()) {
                        scope.launch { play.playVideo(v) }
                    }
                }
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
