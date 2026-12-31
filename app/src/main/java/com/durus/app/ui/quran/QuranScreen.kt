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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import com.durus.app.data.search.NameMatcher
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.SearchField
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.scholar.ScholarFace
import com.durus.app.ui.scholar.ScholarMedallion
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.durus.app.core.NetworkState
import com.durus.app.data.repo.KeptSurah
import com.durus.app.data.repo.QuranRules
import com.durus.app.data.repo.Reciter
import com.durus.app.data.repo.SurahChain
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.durus.app.core.AppGraph
import com.durus.app.data.islamic.Surahs
import com.durus.app.data.model.QueueItem
import com.durus.app.data.repo.Recitations
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Qur'an tab, usable without reading: « continue » on top, the reciters by their faces, then the 114 big numbers.
 * One touch plays the surah with the reciter heard last (else the one who has the most), and the next ones follow by
 * themselves. A face opens that reciter's own page. A surah found by the search is kept while the voice is chosen.
 */
@Composable
fun QuranScreen(nav: Navigator, play: PlayActions) {
    val quran = rememberQuran(play)
    val rows by AppGraph.catalog.reciters.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val recent = remember(quran.kept, quran.reciters) { QuranRules.recent(quran.kept, quran.reciters) }
    val current = remember(quran.chosen, recent, quran.reciters) { QuranRules.pick(quran.reciters, quran.chosen, recent?.reciter?.key) }
    val searching = query.isNotBlank()
    // Surah chosen from the search (0 = none): the next face tapped recites it.
    var chosen by rememberSaveable { mutableIntStateOf(0) }
    val picking = chosen > 0
    // "2", "al" or "cheikh" name nobody: no reciter then, rather than all of them.
    val names = remember(query) { NameMatcher.words(query).any { w -> w.any { it.isLetter() } } }
    val faces = remember(rows, query) {
        if (!searching) rows else if (!names) emptyList() else rows.filter { NameMatcher.matches(query, AppGraph.scholars.spellings(it.title)) }
    }
    // Reciters who only have a channel inside a group ("Quran and recitations").
    val channels = remember(rows, query, picking) {
        if (!names || picking) emptyList() else rows.filter { AppGraph.catalog.isGroup(it.title) }.flatMap { it.channels }
            .filter { NameMatcher.matches(query, listOf(it.name)) }
    }
    Column(Modifier.fillMaxSize()) {
        Text(stringResource(R.string.quran_tab), fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp))
        Text(stringResource(R.string.quran_choose_surah), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp))
        if (rows.isEmpty()) {
            com.durus.app.ui.components.CatalogWaiting(Modifier.fillMaxSize())
            return@Column
        }
        SearchField(query, stringResource(R.string.search_quran)) { query = it }
        if (picking) {
            val drop = { quran.player.cancel(); chosen = 0 }
            BackHandler(onBack = drop)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                .background(Accent.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val name = Surahs.names[chosen - 1].let { if (LocalContext.current.resources.configuration.locales[0].language == "ar") it.first else it.second }
                Text(stringResource(R.string.quran_pick_voice, name), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = drop) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel)) }
            }
        }
        QuranProblem(quran.player)
        // Another search, or a voice to choose: back to the top. The list would else stay on the line it was showing.
        val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        val shown = "$chosen|$query"
        var last by rememberSaveable { mutableStateOf(shown) }
        androidx.compose.runtime.LaunchedEffect(shown) { if (shown != last) { last = shown; grid.scrollToItem(0) } }
        val focus = LocalFocusManager.current
        // "Coran et récitations" is not one voice: its own line, in sight, not at the far end of the row of faces.
        val (groups, people) = faces.map { it.title }.partition { !picking && AppGraph.catalog.isGroup(it) }
        QuranGrid(
            surahs = remember(query, picking) { quranSurahs(query, picking) },
            reciters = people, current = current?.takeIf { !searching && !picking },
            recent = recent?.takeIf { !searching && !picking }, picking = picking,
            dim = { n -> current != null && current.lacks(n) && quran.here(current, n) == null },
            busy = { n -> quran.player.busy(n) },
            onContinue = { recent?.let(quran::resume) },
            onSurah = { n ->
                focus.clearFocus()
                if (searching) { quran.player.cancel(); chosen = n; query = "" } else current?.let { quran.player.play(it, n) }
            },
            none = searching && faces.isEmpty() && channels.isEmpty() && Surahs.search(query).isEmpty(),
            face = { title ->
                ScholarFace(title, nav, size = 72.dp) {
                    if (!picking) nav.open(Screen.ReciterPage(title))
                    else quran.reciters.firstOrNull { it.key == title }?.let { quran.player.play(it, chosen) { chosen = 0 } }
                }
                if (picking && quran.player.busy(chosen, title)) CircularProgressIndicator(Modifier.padding(top = 32.dp).size(32.dp), color = Accent)
            },
            label = { com.durus.app.ui.components.scholarLabel(it) },
            state = grid,
        ) {
            items(groups, key = { "g$it" }, span = { GridItemSpan(maxLineSpan) }) { title ->
                val open = { nav.open(Screen.ReciterPage(title)) }
                Row(Modifier.fillMaxWidth().clickable(onClick = open).padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    ScholarMedallion(title, nav, width = 40.dp, showName = false, onClick = open)
                    Spacer(Modifier.width(12.dp))
                    Text(com.durus.app.ui.components.scholarLabel(title), fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2)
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
        }
    }
}

/** The numbers to show: those searched, else the 114, except while a voice is being chosen. */
internal fun quranSurahs(query: String, picking: Boolean): List<Int> =
    if (query.isNotBlank()) Surahs.search(query) else if (picking) emptyList() else (1..Surahs.names.size).toList()

/** The page under the search bar. It reads nothing by itself, so that a test can draw it. */
@Composable
fun QuranGrid(
    surahs: List<Int>, reciters: List<String>, current: Reciter?, recent: KeptSurah?, dim: (Int) -> Boolean, busy: (Int) -> Boolean,
    onContinue: () -> Unit, onSurah: (Int) -> Unit, none: Boolean, face: @Composable (String) -> Unit, label: @Composable (String) -> String,
    picking: Boolean = false, state: androidx.compose.foundation.lazy.grid.LazyGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(),
    more: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit = {},
) {
    val arabic = LocalContext.current.resources.configuration.locales[0].language == "ar"
    LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(10.dp)) {
        fun line(key: String, content: @Composable () -> Unit) = item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
        if (recent != null) line("continue") {
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().padding(6.dp).heightIn(min = 72.dp).testTag("quran-continue"),
                shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.Black)) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(40.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui2_quran_continue), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    val name = Surahs.names[recent.surah - 1].let { if (arabic) it.first else it.second }
                    Text("${recent.surah} · $name · ${label(recent.reciter.key)}", fontSize = 13.sp, maxLines = 2)
                }
            }
        }
        if (none) line("none") { CenteredMessage(stringResource(R.string.no_results)) }
        // While a voice is chosen, every face is in sight; else one row, above the numbers.
        if (picking) items(reciters, key = { "r$it" }) { title -> Box(contentAlignment = Alignment.TopCenter) { face(title) } }
        else if (reciters.isNotEmpty()) line("reciters") {
            androidx.compose.foundation.lazy.LazyRow {
                items(reciters, key = { it }) { title -> Box(Modifier.width(104.dp), contentAlignment = Alignment.TopCenter) { face(title) } }
            }
        }
        more()
        // Whose voice the numbers below play.
        if (surahs.isNotEmpty()) line("surahs") {
            SectionTitle(stringResource(R.string.quran_surahs) + current?.let { " · " + label(it.key) }.orEmpty())
        }
        items(surahs, key = { "s$it" }) { n -> SurahTile(n, arabic, dim(n), busy(n)) { onSurah(n) } }
    }
}

/** One surah, found by its number: the number big, the name under it. Dimmed: not known for this reciter, still touchable. */
@Composable
private fun SurahTile(n: Int, arabic: Boolean, dim: Boolean, busy: Boolean, onClick: () -> Unit) {
    val (ar, latin) = Surahs.names[n - 1]
    Column(
        Modifier.padding(4.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick).testTag("surah-$n").fillMaxWidth().heightIn(min = 96.dp).padding(vertical = 6.dp, horizontal = 4.dp)
            .alpha(if (dim) 0.38f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(36.dp), color = Accent)
        else Text("$n", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(ar, fontSize = 16.sp, color = Accent, maxLines = 1)
        if (!arabic) Text(latin, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Why nothing plays, written in the page until the next touch. */
@Composable
private fun QuranProblem(player: SurahPlayer) {
    val text = player.problem ?: return
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        .background(Accent.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(text), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        IconButton(onClick = { player.problem = null }) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close)) }
    }
}

/** Plays a surah of a reciter: the phone first, else a search; one at a time, the last touch wins. */
private class SurahPlayer(private val scope: kotlinx.coroutines.CoroutineScope, private val context: android.content.Context, private val play: PlayActions) {
    var problem by mutableStateOf<Int?>(null)
    private var now by mutableStateOf<Pair<String, Int>?>(null)
    private var job: kotlinx.coroutines.Job? = null
    var all: List<Reciter> = emptyList()
    var saved: List<QueueItem> = emptyList()
    var instead = ""
    var language = ""

    /** The user changed his mind: the surah being looked for must not start. */
    fun cancel() { job?.cancel(); now = null; problem = null }

    fun busy(n: Int, reciter: String? = null) = now?.let { it.second == n && (reciter == null || it.first == reciter) } == true

    /** With its surah and its reciter, the next surah follows by itself at the end. */
    fun start(reciter: Reciter, n: Int, item: QueueItem) {
        problem = null
        val list = SurahChain.list(reciter.key, n, item)
        play.playList(list.key, list.title, list.items, 0)
    }

    fun play(reciter: Reciter, n: Int, onFound: () -> Unit = {}) {
        cancel()
        QuranRules.here(saved, reciter, n, all) { it }?.let { onFound(); return start(reciter, n, it) }
        val mine = reciter.key to n
        now = mine
        job = scope.launch {
            val answer = outcome("surah") { QuranRules.find(reciter, QuranRules.instead(all, reciter, n), n, ::search) }
            if (now === mine) now = null
            when (answer) {
                is Outcome.Fail -> problem = if (answer.cause.error is Recitations.Offline) R.string.quran_no_network else R.string.ui2_quran_failed
                is Outcome.Ok -> answer.value.let { (who, item) ->
                    if (item == null) problem = R.string.quran_not_found
                    else {
                        if (who.key != reciter.key) android.widget.Toast.makeText(context, instead.format(who.label(language)), android.widget.Toast.LENGTH_LONG).show()
                        onFound(); start(who, n, item)
                    }
                }
            }
        }
    }

    private suspend fun search(reciter: Reciter, n: Int): QueueItem? = withContext(Dispatchers.IO) {
        AppGraph.catalog.reciters.value.firstOrNull { it.title == reciter.key }?.let { Recitations.find(it, n) }?.toQueueItem()
    }
}

/** What both pages of this tab read of the phone. */
private class QuranHere(val reciters: List<Reciter>, val chosen: String?, val kept: String?, val player: SurahPlayer) {
    fun here(reciter: Reciter, n: Int) = QuranRules.here(player.saved, reciter, n, reciters) { it }

    fun resume(recent: KeptSurah) {
        if (NetworkState.cut() && player.saved.none { it.videoId == recent.item.videoId }) player.problem = R.string.quran_no_network
        else player.start(recent.reciter, recent.surah, recent.item)
    }
}

@Composable
private fun rememberQuran(play: PlayActions): QuranHere {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val player = remember { SurahPlayer(scope, context, play) }
    val rows by AppGraph.catalog.reciters.collectAsStateWithLifecycle()
    val reciters by produceState(emptyList<Reciter>(), rows) { value = withContext(Dispatchers.IO) { rows.map(QuranRules::reciter) } }
    val downloads by AppGraph.downloads.downloads.collectAsStateWithLifecycle()
    val saved = remember(downloads, reciters) {
        QuranRules.recitations(downloads, reciters).map { QueueItem(it.videoId, it.title, it.channelName, it.durationSec, it.channelId) }
    }
    val chosen by remember { AppGraph.settingsStore.texts(SurahChain.RECITER) }.collectAsStateWithLifecycle(null)
    val kept by remember { AppGraph.settingsStore.texts(SurahChain.LAST) }.collectAsStateWithLifecycle(null)
    player.all = reciters; player.saved = saved
    player.instead = stringResource(R.string.ui2_quran_instead); player.language = context.resources.configuration.locales[0].language
    return QuranHere(reciters, chosen, kept, player)
}

/** One surah in the list of a reciter: its number big, its name, its Arabic name in gold. */
@Composable
private fun SurahRow(n: Int, busy: Boolean, dim: Boolean, onClick: () -> Unit) {
    val (ar, latin) = Surahs.names[n - 1]
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("surah-$n").heightIn(min = 56.dp)
        .padding(horizontal = 16.dp, vertical = 8.dp).alpha(if (dim) 0.38f else 1f),
        verticalAlignment = Alignment.CenterVertically) {
        Text("$n", fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.width(52.dp))
        Text(latin, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(ar, fontSize = 18.sp, color = Accent)
        Spacer(Modifier.width(12.dp))
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Accent)
        else Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * One reciter: the 114 surahs. A tap plays that surah in his voice (found among his videos, or by a
 * search limited to his channels), and the next ones follow.
 */
@Composable
fun ReciterScreen(name: String, nav: Navigator, play: PlayActions) {
    val quran = rememberQuran(play)
    val reciter = quran.reciters.firstOrNull { it.key == name }
    var query by rememberSaveable { mutableStateOf("") }
    val surahs = remember(query) { Surahs.search(query) }
    Column(Modifier.fillMaxSize()) {
        TopBar(com.durus.app.ui.components.scholarLabel(name), nav::back, leading = {
            com.durus.app.ui.scholar.ScholarMedallion(name, nav, width = 30.dp, showName = false)
        })
        Text(stringResource(R.string.quran_choose_surah), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        SearchField(query, stringResource(R.string.search_surah)) { query = it }
        QuranProblem(quran.player)
        if (surahs.isEmpty()) CenteredMessage(stringResource(R.string.no_results))
        LazyColumn(Modifier.fillMaxSize()) {
            items(surahs, key = { it }) { n ->
                SurahRow(n, busy = quran.player.busy(n, name), dim = reciter != null && reciter.lacks(n) && quran.here(reciter, n) == null) {
                    reciter?.let { quran.player.play(it, n) }
                }
            }
        }
    }
}
