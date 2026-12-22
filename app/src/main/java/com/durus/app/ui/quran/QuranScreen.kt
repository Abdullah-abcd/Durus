package com.durus.app.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.islamic.Surahs
import com.durus.app.data.model.Video
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Qur'an tab: choose a reciter by his face, then a surah, and listen. Nothing else. */
@Composable
fun QuranScreen(nav: Navigator) {
    val rows by AppGraph.catalog.rows.collectAsStateWithLifecycle()
    val reciters = remember(rows) { rows.filter { it.haram } }
    Column(Modifier.fillMaxSize()) {
        Text(stringResource(R.string.quran_tab), fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp))
        Text(stringResource(R.string.quran_choose_reciter), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        if (reciters.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Accent) }
        else LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(10.dp)) {
            items(reciters, key = { it.title }) { r ->
                Box(contentAlignment = Alignment.TopCenter) {
                    com.durus.app.ui.scholar.ScholarFace(r.title, nav, size = 72.dp) { nav.open(Screen.ReciterPage(r.title)) }
                }
            }
        }
    }
}

/**
 * One reciter: the 114 surahs. A tap plays that surah in his voice (found among his videos, or by a
 * search limited to his channels).
 */
@Composable
fun ReciterScreen(name: String, nav: Navigator, play: PlayActions) {
    val rows by AppGraph.catalog.rows.collectAsStateWithLifecycle()
    val row = remember(rows, name) { rows.firstOrNull { it.title == name } }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var searching by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize()) {
        TopBar(com.durus.app.ui.components.scholarLabel(name), nav::back, leading = {
            com.durus.app.ui.scholar.ScholarMedallion(name, nav, width = 30.dp, showName = false)
        })
        Text(stringResource(R.string.quran_choose_surah), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(Surahs.names, key = { i, _ -> i }) { i, (ar, latin) ->
                val n = i + 1
                Row(Modifier.fillMaxWidth().clickable(enabled = searching == null) {
                    searching = n
                    scope.launch {
                        val found = withContext(Dispatchers.IO) { findSurah(row, n) }
                        searching = null
                        if (found == null) android.widget.Toast.makeText(context, R.string.quran_not_found, android.widget.Toast.LENGTH_SHORT).show()
                        else play.playVideo(found)
                    }
                }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$n", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(34.dp))
                    Column(Modifier.weight(1f)) {
                        Text(latin, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    Text(ar, fontSize = 18.sp, color = Accent)
                    Spacer(Modifier.width(12.dp))
                    if (searching == n) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Accent)
                    else Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun findSurah(row: com.durus.app.data.repo.CatalogRepository.Row?, n: Int): Video? {
    row ?: return null
    // His recent videos first (already on the phone).
    val local = (row.videos + row.channels.flatMap { ch -> ch.id?.let { AppGraph.catalog.channelLatest(it, 400) }.orEmpty() })
        .distinctBy { it.id }.filter { !it.isShort && Surahs.matches(it.title, n) }
    // A whole surah rather than a short passage: the longest.
    local.maxByOrNull { it.durationSec }?.let { return it }
    val ids = row.channels.mapNotNull { it.id }.toSet()
    val found = runCatching { AppGraph.newPipe.searchVideos("سورة " + Surahs.names[n - 1].first + " " + row.title, ids) }.getOrDefault(emptyList())
        .filter { Surahs.matches(it.title, n) }.maxByOrNull { it.durationSec } ?: return null
    return Video(found.videoId, found.title, found.channelId, found.channelName, found.publishedAt, found.durationSec)
}
