package com.durus.app.ui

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R

@Composable
fun HomeScreen(vm: AppViewModel) {
    val channels by vm.channels.collectAsStateWithLifecycle()
    val latest by vm.latest.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()
    val refreshProgress by vm.refreshProgress.collectAsStateWithLifecycle()
    val continueList by vm.continueList.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val updating by vm.updating.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.app_name), fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                Text(" v" + com.durus.app.BuildConfig.VERSION_NAME, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                refreshProgress?.let { (done, total) ->
                    Text("$done / $total", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (refreshing) {
                    CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                }
            }
        }

        update?.let { u ->
            item {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp)
                        .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (updating) stringResource(R.string.update_downloading)
                        else stringResource(R.string.update_available, u.versionName),
                        modifier = Modifier.weight(1f), fontSize = 14.sp
                    )
                    if (!updating) Button(onClick = { vm.installUpdate(context) }) {
                        Text(stringResource(R.string.update_install))
                    }
                }
            }
        }

        if (continueList.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.continue_watching)) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(continueList, key = { it.key }) { ctx ->
                        val cur = ctx.current ?: return@items
                        val frac = if (ctx.durationMs > 0) ctx.positionMs.toFloat() / ctx.durationMs else progress[cur.videoId]
                        val sub = if (ctx.items.size > 1)
                            ctx.title + " · " + stringResource(R.string.episode, ctx.index + 1, ctx.items.size)
                        else cur.channelName
                        VideoCard(cur.title, sub, cur.thumbnail, frac, onClick = { vm.resume(ctx) })
                    }
                }
            }
        }

        if (latest.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.latest)) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(latest, key = { "l" + it.id }) { v ->
                        VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec) { vm.playVideo(v) }
                    }
                }
            }
        }

        if (channels.isEmpty() && !refreshing) {
            item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_channels), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        rows.forEach { row ->
            item(key = "h" + row.title) {
                val ch = row.channels.first()
                Row(
                    Modifier.fillMaxWidth().clickable { vm.openRow(row) }
                        .padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(row.channels.firstNotNullOfOrNull { it.avatar })
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(row.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            if (row.channels.size == 1) ch.name
                            else stringResource(R.string.channels_count, row.channels.size),
                            fontSize = 12.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null)
                }
            }
            item(key = "r" + row.title) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(row.videos, key = { it.id }) { v ->
                        VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec, width = 200.dp) {
                            vm.playVideo(v)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
