package com.durus.app.ui.home

import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.hub.Courses
import com.durus.app.data.hub.Pins
import com.durus.app.data.islamic.Book
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueContext
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One page of the book side or of the series side. [ctx] null: not started yet. [find]: "find yours". */
class JourneyEntry(
    val ctx: QueueContext?, val book: Book? = null, val ref: PlaylistRef? = null, val channel: String = "",
    val pinned: Boolean = false, val suggested: Boolean = false, val find: Boolean = false,
    /** On the book side (also a book that is not in our list, found by a search). */
    val bookSide: Boolean = book != null,
)

class Journey(val books: List<JourneyEntry>, val series: List<JourneyEntry>) {
    /** Keys shown here, so "continue" rows below do not show them twice. */
    val keys: Set<String> get() = (books + series).mapNotNull { it.ctx?.key }.toSet()
}

/**
 * The user's path: on the left the course of his book (other scholars' explanations of the same book
 * by swiping, the last watched first), on the right his main series (one per subject, by swiping).
 * Pinned ones stay until finished. With nothing, one beginner book and one checked beginner series
 * are proposed — or "find yours".
 */
fun loadJourney(unfinished: List<QueueContext>): Journey {
    val all = runCatching { AppGraph.library.allSeries() }.getOrDefault(emptyList())
    val finishedKeys = all.filter { it.finished && it.index >= it.items.lastIndex }.map { it.key }.toSet()
    val courses = unfinished.filter { it.items.size > 1 && Courses.isCourse(it) }.sortedByDescending { it.updatedAt }
    // A pinned course that was finished leaves by itself.
    val pins = Pins.series().filter { p -> if (p.key in finishedKeys) { Pins.unpin(p.ref.url); false } else true }
    val byKey = unfinished.associateBy { it.key }

    // Books: pinned book courses, and the other explanations of those books already started.
    val pinnedBooks = pins.filter { it.subject.startsWith("book:") }
    val bookOf = { p: Pins.PinnedSeries -> Book.entries.firstOrNull { it.name == p.subject.removePrefix("book:") } }
    val wanted = pinnedBooks.mapNotNull(bookOf).ifEmpty { listOfNotNull(courses.firstNotNullOfOrNull { Book.of(it.title) }) }
    val books = (pinnedBooks.map { p -> JourneyEntry(byKey[p.key], bookOf(p), p.ref, p.channel, pinned = true, bookSide = true) } +
        courses.filter { c -> Book.of(c.title) in wanted && pinnedBooks.none { it.key == c.key } }.map { JourneyEntry(it, Book.of(it.title)) })
        .sortedByDescending { it.ctx?.updatedAt ?: 0L }
        .ifEmpty {
            val startedBooks = all.mapNotNull { Book.of(it.title) }.toSet()
            listOf(JourneyEntry(null, Courses.bookSuggestion(startedBooks), suggested = true))
        }

    // Series (not books): pinned, one per subject; else the last real course; else a checked suggestion.
    val series = pins.filter { !it.subject.startsWith("book:") }
        .map { p -> JourneyEntry(byKey[p.key], ref = p.ref, channel = p.channel, pinned = true) }
        .ifEmpty { courses.filter { Book.of(it.title) == null }.take(1).map { JourneyEntry(it) } }
        .ifEmpty {
            val s = runCatching { Courses.suggestion(all.map { it.key }.toSet()) }.getOrNull()
            listOf(s?.let { JourneyEntry(null, ref = it.ref, channel = it.channel, suggested = true) } ?: JourneyEntry(null, find = true))
        }
    return Journey(books, series)
}

@Composable
fun JourneyRow(journey: Journey, nav: Navigator, play: PlayActions) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        JourneyPager(journey.books, nav, play, Modifier.weight(1f))
        JourneyPager(journey.series, nav, play, Modifier.weight(1f))
    }
}

@Composable
private fun JourneyPager(entries: List<JourneyEntry>, nav: Navigator, play: PlayActions, modifier: Modifier) {
    val pager = rememberPagerState { entries.size }
    Column(modifier) {
        HorizontalPager(pager, pageSpacing = 8.dp) { i -> JourneyCard(entries[i], nav, play) }
        // Dots (also when alone, so both sides keep the same height).
        Row(Modifier.fillMaxWidth().height(14.dp).padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
            if (entries.size > 1) repeat(entries.size) { i ->
                Box(Modifier.padding(horizontal = 2.dp).size(width = if (i == pager.currentPage) 14.dp else 6.dp, height = 6.dp).clip(CircleShape)
                    .background(if (i == pager.currentPage) Accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun JourneyCard(e: JourneyEntry, nav: Navigator, play: PlayActions) {
    val scope = rememberCoroutineScope()
    var starting by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val ctx = e.ctx
    val open: () -> Unit = {
        when {
            e.find -> nav.open(Screen.SeriesPage(com.durus.app.data.hub.Level.BEGINNER))
            ctx != null -> play.resume(ctx)
            e.ref != null -> {
                starting = true
                scope.launch {
                    val items = withContext(Dispatchers.IO) { runCatching { AppGraph.newPipe.playlist(e.ref.url).items }.getOrNull() }
                    starting = false
                    if (!items.isNullOrEmpty()) play.playList("pl:${e.ref.url}", e.ref.name, items, 0)
                }
            }
            e.book != null -> nav.open(Screen.BookPage(e.book))
        }
    }
    Column(Modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
        .combinedClickable(onClick = open, onLongClick = { if (e.ref != null || ctx != null) menu = true }).padding(8.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(12.dp))) {
            val thumb = ctx?.current?.thumbnail ?: e.ref?.thumbnail
            if (thumb != null && !e.find) AsyncImage(thumb, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF3A2E0E), Color(0xFF14110A)))),
                contentAlignment = Alignment.Center) {
                if (e.find) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Search, null, tint = Accent,
                    modifier = Modifier.size(34.dp))
                else Text(e.book?.arabic.orEmpty(), color = Accent.copy(alpha = 0.9f), fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
            }
            // Soft shade at the bottom so the episode number reads on any picture.
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(36.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000)))))
            // What it is, on the picture.
            Text(stringResource(when {
                e.find -> R.string.journey_find
                e.bookSide && e.suggested -> R.string.journey_book_suggested
                e.bookSide -> R.string.journey_book
                e.suggested -> R.string.journey_series_suggested
                else -> R.string.journey_series
            }), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xB3000000))
                    .padding(horizontal = 7.dp, vertical = 2.dp))
            if (e.pinned) androidx.compose.material3.Icon(Icons.Filled.PushPin, null, tint = Accent,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(16.dp))
            if (ctx != null) {
                Text("${ctx.index + 1} / ${ctx.items.size}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 7.dp, bottom = 7.dp))
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x40FFFFFF))) {
                    Box(Modifier.fillMaxWidth((ctx.index + 1f) / ctx.items.size).height(3.dp).background(Accent))
                }
            }
            if (starting) CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = Accent, strokeWidth = 2.dp)
        }
        Spacer(Modifier.height(8.dp))
        // Always 2 lines of title + 1 line of scholar: both cards keep exactly the same height.
        val title = when {
            e.find -> stringResource(R.string.journey_find_text)
            e.book != null && ctx == null && e.ref == null -> e.book.title.get()
            else -> null
        }
        if (title != null) Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2,
            lineHeight = 17.sp, overflow = TextOverflow.Ellipsis)
        else com.durus.app.ui.components.TitleText(ctx?.title ?: e.ref?.name.orEmpty(), maxLines = 2, minLines = 2,
            fontWeight = FontWeight.SemiBold, lineHeight = 17.sp, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        val channelName = ctx?.current?.channelName ?: e.channel
        val scholar = remember(channelName) { AppGraph.catalog.channels.value.firstOrNull { it.name == channelName }?.dedicatedTo }
        Row(Modifier.height(22.dp), verticalAlignment = Alignment.CenterVertically) {
            if (scholar != null) com.durus.app.ui.scholar.ScholarMedallion(scholar, nav, width = 20.dp, showName = false)
            if (scholar != null) Spacer(Modifier.width(5.dp))
            Text(when {
                scholar != null -> com.durus.app.ui.components.scholarLabel(scholar)
                e.book != null && channelName.isBlank() -> e.book.level.title.get()
                else -> channelName
            }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (!e.find && (ctx != null || e.ref != null)) androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
            Text(stringResource(when {
                e.find -> R.string.choose
                ctx != null -> R.string.resume
                e.ref != null -> R.string.start
                else -> R.string.choose_explanation
            }), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
    // Long press on a pinned one: take it off the path.
    val url = e.ref?.url ?: ctx?.key?.removePrefix("pl:")
    val listTitle = ctx?.title ?: e.ref?.name.orEmpty()
    val unpinLabel = stringResource(R.string.unpin)
    val actions = (if (e.pinned && url != null) listOf(com.durus.app.ui.components.MenuAction(Icons.Outlined.PushPin, unpinLabel) {
        Pins.unpin(url)
        android.widget.Toast.makeText(context, R.string.unpinned, android.widget.Toast.LENGTH_SHORT).show()
    }) else emptyList()) + (if (url != null) com.durus.app.ui.components.playlistMenu(url, listTitle) else emptyList())
    com.durus.app.ui.components.LongPressMenu(menu, actions, header = listTitle) { menu = false }
}
