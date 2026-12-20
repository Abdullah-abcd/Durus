package com.durus.app.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R

/** A scholar's page: all his channels, then his latest videos. */
@Composable
fun ScholarScreen(vm: AppViewModel, name: String) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val channels = remember(name, rows) { vm.channelsOf(name) }
    val videos = rows.firstOrNull { it.title == name }?.videos.orEmpty()

    Column(Modifier.fillMaxSize()) {
        TopBar(name, vm::back)
        LazyColumn(Modifier.fillMaxSize()) {
            item { SectionTitle(stringResource(R.string.channels_count, channels.size)) }
            items(channels, key = { "c" + it.url }) { ch ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.open(AppViewModel.Screen.ChannelPage(ch)) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(ch.avatar, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ch.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (ch.official) Icon(Icons.Filled.Verified, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
                        }
                        val extra = listOfNotNull(
                            ch.subtitleLanguages.takeIf { it.isNotEmpty() }?.joinToString(" ") { it.uppercase() }?.let { "CC $it" },
                            ch.createdAt?.take(4),
                        ).joinToString(" · ")
                        if (extra.isNotEmpty()) Text(extra, fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null)
                }
            }
            if (videos.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.latest_videos)) }
                items(videos, key = { "v" + it.id }) { v ->
                    VideoRow(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec) { vm.playVideo(v) }
                }
            }
        }
    }
}
