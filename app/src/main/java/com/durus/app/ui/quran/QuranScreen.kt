package com.durus.app.ui.quran

import androidx.compose.foundation.clickable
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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import com.durus.app.data.search.NameMatcher
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.SearchField
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.scholar.ScholarFace
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import com.durus.app.data.islamic.SurahPick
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

/**
 * The Qur'an tab: choose a reciter by his face, then a surah, and listen. The search bar finds both: a
 * reciter opens his page; a surah is kept while the voice is chosen, then it plays.
 */
@Composable
fun QuranScreen(nav: Navigator, play: PlayActions) {
    val rows by AppGraph.catalog.rows.collectAsStateWithLifecycle()
    val reciters = remember(rows) { rows.filter { it.haram } }
    var query by rememberSaveable { mutableStateOf("") }
    // Surah chosen from the search (0 = none): the next face tapped recites it.
    var chosen by rememberSaveable { mutableIntStateOf(0) }
    val player = rememberSurahPlayer(play)
    Column(Modifier.fillMaxSize()) {
        Text(stringResource(R.string.quran_tab), fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp))
        Text(stringResource(R.string.quran_choose_reciter), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp))
        if (reciters.isEmpty()) {
            com.durus.app.ui.components.CatalogWaiting(Modifier.fillMaxSize())
            return@Column
        }
        SearchField(query, stringResource(R.string.search_quran)) { query = it }
        if (chosen > 0) {
            BackHandler { player.cancel(); chosen = 0 }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                .background(Accent.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val name = Surahs.names[chosen - 1].let { if (LocalContext.current.resources.configuration.locales[0].language == "ar") it.first else it.second }
                Text(stringResource(R.string.quran_pick_voice, name), fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = { player.cancel(); chosen = 0 }) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel)) }
            }
        }
        val searching = query.isNotBlank()
        // "2", "al" or "cheikh" name nobody: no reciter then, rather than all of them.
        val names = remember(query) { NameMatcher.words(query).any { w -> w.any { it.isLetter() } } }
        val faces = remember(reciters, query, searching) {
            if (!searching) reciters else if (!names) emptyList() else reciters.filter { NameMatcher.matches(query, AppGraph.scholars.spellings(it.title)) }
        }
        // Reciters who only have a channel inside a group ("Quran and recitations").
        val channels = remember(reciters, query, searching) {
            if (!names || chosen > 0) emptyList() else reciters.filter { AppGraph.catalog.isGroup(it.title) }.flatMap { it.channels }
                .filter { NameMatcher.matches(query, listOf(it.name)) }
        }
        val surahs = remember(query, searching) { if (searching) Surahs.search(query) else emptyList() }
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(10.dp)) {
            fun line(key: String, content: @Composable () -> Unit) = item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
            if (searching && faces.isEmpty() && channels.isEmpty() && surahs.isEmpty())
                line("none") { CenteredMessage(stringResource(R.string.no_results)) }
            if (searching && (faces.isNotEmpty() || channels.isNotEmpty())) line("reciters") { SectionTitle(stringResource(R.string.quran_reciters)) }
            items(faces, key = { it.title }) { r ->
                Box(contentAlignment = Alignment.TopCenter) {
                    ScholarFace(r.title, nav, size = 72.dp) {
                        if (chosen > 0) player.play(r, chosen) { chosen = 0 } else nav.open(Screen.ReciterPage(r.title))
                    }
                    if (player.busy(r.title)) CircularProgressIndicator(Modifier.padding(top = 32.dp).size(32.dp), color = Accent)
                }
            }
            items(channels, key = { "c" + it.url }, span = { GridItemSpan(maxLineSpan) }) { ch ->
                Row(Modifier.fillMaxWidth().clickable { nav.open(Screen.ChannelPage(ch)) }.padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    com.durus.app.ui.components.Avatar(ch.avatar, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(ch.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2)
                }
            }
            if (surahs.isNotEmpty()) line("surahs") { SectionTitle(stringResource(R.string.quran_surahs)) }
            items(surahs, key = { "s$it" }, span = { GridItemSpan(maxLineSpan) }) { n ->
                val focus = LocalFocusManager.current
                SurahRow(n, busy = false, enabled = true) { focus.clearFocus(); player.cancel(); chosen = n; query = "" }
            }
        }
    }
}

/** Finds a surah in a reciter's voice and plays it; one search at a time. */
private class SurahPlayer(
    private val scope: kotlinx.coroutines.CoroutineScope, private val context: android.content.Context, private val play: PlayActions,
) {
    private var now by mutableStateOf<Pair<String, Int>?>(null)
    private var job: kotlinx.coroutines.Job? = null
    val idle get() = now == null

    /** The user changed his mind: the surah being looked for must not start. */
    fun cancel() { job?.cancel(); now = null }
    fun busy(reciter: String, surah: Int? = null) = now?.let { it.first == reciter && (surah == null || it.second == surah) } == true

    fun play(row: com.durus.app.data.repo.CatalogRepository.Row?, n: Int, onFound: () -> Unit = {}) {
        if (now != null) return
        val mine = row?.title.orEmpty() to n
        now = mine
        job = scope.launch {
            // Cancelled meanwhile: a newer search may be running, it keeps its own circle.
            val found = try { withContext(Dispatchers.IO) { findSurah(row, n) } } finally { if (now === mine) now = null }
            if (found == null) android.widget.Toast.makeText(context, R.string.quran_not_found, android.widget.Toast.LENGTH_SHORT).show()
            else { onFound(); play.playVideo(found) }
        }
    }
}

@Composable
private fun rememberSurahPlayer(play: PlayActions): SurahPlayer {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    return remember { SurahPlayer(scope, context, play) }
}

/** One surah: its number, its name, its Arabic name in gold. */
@Composable
private fun SurahRow(n: Int, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val (ar, latin) = Surahs.names[n - 1]
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("$n", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(34.dp))
        Text(latin, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(ar, fontSize = 18.sp, color = Accent)
        Spacer(Modifier.width(12.dp))
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Accent)
        else Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val player = rememberSurahPlayer(play)
    var query by rememberSaveable { mutableStateOf("") }
    val surahs = remember(query) { Surahs.search(query) }
    Column(Modifier.fillMaxSize()) {
        TopBar(com.durus.app.ui.components.scholarLabel(name), nav::back, leading = {
            com.durus.app.ui.scholar.ScholarMedallion(name, nav, width = 30.dp, showName = false)
        })
        Text(stringResource(R.string.quran_choose_surah), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        SearchField(query, stringResource(R.string.search_surah)) { query = it }
        if (surahs.isEmpty()) CenteredMessage(stringResource(R.string.no_results))
        LazyColumn(Modifier.fillMaxSize()) {
            items(surahs, key = { it }) { n ->
                SurahRow(n, busy = player.busy(name, n), enabled = player.idle) { player.play(row, n) }
            }
        }
    }
}

private fun findSurah(row: com.durus.app.data.repo.CatalogRepository.Row?, n: Int): Video? {
    row ?: return null
    // His name in Arabic: it is how his recitations are titled, and what YouTube finds.
    fun arabic(name: String) = AppGraph.scholars.get(name)?.nameAr?.trim()
    val reciter = if (AppGraph.catalog.isGroup(row.title)) null else arabic(row.title)
    val all = AppGraph.catalog.rows.value.filter { it.haram }.mapNotNull { arabic(it.title) }
    val surahs = Surahs.names.map { it.first }
    fun ok(title: String, channel: String, seconds: Long) = SurahPick.accepts(title, channel, seconds, n, surahs, reciter, all)
    // His recent videos first (already on the phone).
    val local = (row.videos + row.channels.flatMap { ch -> ch.id?.let { AppGraph.catalog.channelLatest(it, 400) }.orEmpty() })
        .distinctBy { it.id }.filter { !it.isShort && ok(it.title, it.channelName, it.durationSec) }
    // A whole surah rather than a short passage: the longest.
    local.maxByOrNull { it.durationSec }?.let { return it }
    val ids = row.channels.mapNotNull { it.id }.toSet()
    val voice = reciter ?: row.title
    var results = 0
    var error: Throwable? = null
    for (query in listOf("سورة ${surahs[n - 1]} $voice", "$voice سورة ${surahs[n - 1]} كاملة")) {
        val found = runCatching { AppGraph.newPipe.searchVideos(query, ids) }.onFailure { error = it }.getOrDefault(emptyList())
        results += found.size
        found.filter { ok(it.title, it.channelName, it.durationSec) }.maxByOrNull { it.durationSec }?.let {
            return Video(it.videoId, it.title, it.channelId, it.channelName, it.publishedAt, it.durationSec)
        }
    }
    // The person sees "not found": tell us, with what tells a real gap from YouTube not answering.
    com.durus.app.core.Telemetry.problem("surah not found: $n, ${row.title}",
        error?.let { "search failed: ${it.javaClass.simpleName}: ${it.message?.take(120)}" }
            ?: "searches answered, $results videos of this reciter, none is surely the whole surah; ${ids.size} channels")
    return null
}
