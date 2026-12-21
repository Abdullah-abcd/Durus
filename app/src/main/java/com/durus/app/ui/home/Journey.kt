package com.durus.app.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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

/** One page of the book side or of the series side. [ctx] null: not started yet. */
class JourneyEntry(
    val ctx: QueueContext?, val book: Book? = null, val ref: PlaylistRef? = null, val channel: String = "",
    val pinned: Boolean = false, val suggested: Boolean = false,
)

class Journey(val books: List<JourneyEntry>, val series: List<JourneyEntry>) {
    /** Keys shown here, so "continue" rows below do not show them twice. */
    val keys: Set<String> get() = (books + series).mapNotNull { it.ctx?.key }.toSet()
}

/**
 * The user's path: on the left his book (the explanation watched last first, other scholars' explanations
 * of the same book by swiping), on the right his main series. Pinned ones stay until finished; with
 * nothing started, one beginner book and one beginner series are proposed (the season's when it comes).
 */
fun loadJourney(unfinished: List<QueueContext>): Journey {
    val all = runCatching { AppGraph.library.allSeries() }.getOrDefault(emptyList())
    val finishedKeys = all.filter { it.finished && it.index >= it.items.lastIndex }.map { it.key }.toSet()
    val courses = unfinished.filter { it.items.size > 1 && Courses.isCourse(it) }.sortedByDescending { it.updatedAt }

    // Books.
    val pinnedBooks = Pins.books()
    val bookList = pinnedBooks.ifEmpty { listOfNotNull(courses.firstNotNullOfOrNull { Book.of(it.title) }) }
    val books = bookList.flatMap { b ->
        val started = courses.filter { Book.of(it.title) == b }
        if (started.isEmpty()) listOf(JourneyEntry(null, b, pinned = b in pinnedBooks))
        else started.map { JourneyEntry(it, b, pinned = b in pinnedBooks) }
    }.ifEmpty {
        val startedBooks = all.mapNotNull { Book.of(it.title) }.toSet()
        listOf(JourneyEntry(null, Courses.bookSuggestion(startedBooks), suggested = true))
    }

    // Series (not books).
    val pinned = Pins.series().filter { p ->
        // A pinned series that was finished leaves by itself.
        if (p.key in finishedKeys) { Pins.toggle(p.ref, p.channel); false } else true
    }
    val series = pinned.map { p -> JourneyEntry(unfinished.firstOrNull { it.key == p.key }, ref = p.ref, channel = p.channel, pinned = true) }
        .ifEmpty { courses.filter { Book.of(it.title) == null }.take(1).map { JourneyEntry(it) } }
        .ifEmpty {
            val s = Courses.suggestion(all.map { it.key }.toSet())
            listOfNotNull(s?.let { JourneyEntry(null, ref = it.ref, channel = it.channel, suggested = true) })
        }
    return Journey(books, series)
}

@Composable
fun JourneyRow(journey: Journey, nav: Navigator, play: PlayActions) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        JourneyPager(journey.books, nav, play, Modifier.weight(1f))
        if (journey.series.isNotEmpty()) JourneyPager(journey.series, nav, play, Modifier.weight(1f))
        else Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun JourneyPager(entries: List<JourneyEntry>, nav: Navigator, play: PlayActions, modifier: Modifier) {
    val pager = rememberPagerState { entries.size }
    Column(modifier) {
        HorizontalPager(pager, pageSpacing = 8.dp) { i -> JourneyCard(entries[i], nav, play) }
        if (entries.size > 1) Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
            repeat(entries.size) { i ->
                Box(Modifier.padding(horizontal = 2.dp).size(if (i == pager.currentPage) 7.dp else 5.dp).clip(CircleShape)
                    .background(if (i == pager.currentPage) Accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)))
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
            ctx != null -> play.resume(ctx)
            e.book != null -> nav.open(Screen.BookPage(e.book))
            e.ref != null -> {
                starting = true
                scope.launch {
                    val items = withContext(Dispatchers.IO) { runCatching { AppGraph.newPipe.playlist(e.ref.url).items }.getOrNull() }
                    starting = false
                    if (!items.isNullOrEmpty()) play.playList("pl:${e.ref.url}", e.ref.name, items, 0)
                }
            }
        }
    }
    Column(Modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = open, onLongClick = { menu = true })) {
        // What it is: your book / your series / proposed.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(when {
                e.book != null && e.suggested -> R.string.journey_book_suggested
                e.book != null -> R.string.journey_book
                e.suggested -> R.string.journey_series_suggested
                else -> R.string.journey_series
            }), color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            if (e.pinned) androidx.compose.material3.Icon(Icons.Filled.PushPin, null, tint = Accent, modifier = Modifier.size(13.dp))
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))) {
            val thumb = ctx?.current?.thumbnail ?: e.ref?.thumbnail
            if (thumb != null) AsyncImage(thumb, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2A220C), Color(0xFF121008)))),
                contentAlignment = Alignment.Center) {
                Text(e.book?.arabic.orEmpty(), color = Accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(8.dp))
            }
            // Level of a proposed course (a beginner knows it is for him).
            val level = e.book?.level ?: e.ref?.let { Courses.levelOf(it.name, it.count) }
            if (ctx == null && level != null) Text(level.title.get(), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color(0xB3000000)).padding(horizontal = 6.dp, vertical = 1.dp))
            if (ctx != null) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x66FFFFFF))) {
                Box(Modifier.fillMaxWidth((ctx.index + 1f) / ctx.items.size).height(3.dp).background(Accent))
            }
            if (starting) CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = Accent, strokeWidth = 2.dp)
        }
        Spacer(Modifier.height(6.dp))
        if (e.book != null) Text(e.book.arabic, color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
        else com.durus.app.ui.components.TitleText(ctx?.title ?: e.ref?.name.orEmpty(), maxLines = 2, fontWeight = FontWeight.SemiBold,
            lineHeight = 17.sp)
        // Who explains it, and where you are.
        val channelName = ctx?.current?.channelName ?: e.channel
        val scholar = remember(channelName) { AppGraph.catalog.channels.value.firstOrNull { it.name == channelName }?.dedicatedTo }
        val who = scholar?.let { com.durus.app.ui.components.scholarLabel(it) } ?: channelName
        if (who.isNotBlank()) Text(who, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
        Text(
            if (ctx != null) stringResource(R.string.journey_episode, ctx.index + 1, ctx.items.size)
            else if (e.book != null) e.book.latin else stringResource(R.string.episodes, (e.ref?.count ?: 0).toInt()),
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Accent).padding(vertical = 7.dp),
            contentAlignment = Alignment.Center) {
            Text(stringResource(if (ctx != null) R.string.resume else R.string.start), color = Color.Black, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold)
        }
    }
    // Long press: pin as main / take off.
    val pinLabel = stringResource(if (e.pinned) R.string.unpin else if (e.book != null) R.string.pin_book else R.string.pin_series)
    com.durus.app.ui.components.LongPressMenu(menu, listOf(
        com.durus.app.ui.components.MenuAction(if (e.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin, pinLabel) {
            val ref = e.ref ?: ctx?.let { c -> PlaylistRef(c.key.removePrefix("pl:"), c.title, c.current?.thumbnail, c.items.size.toLong()) }
            when {
                e.book != null -> Pins.toggle(e.book)
                ref != null -> Pins.toggle(ref, e.channel.ifEmpty { ctx?.current?.channelName.orEmpty() })
            }
            android.widget.Toast.makeText(context, if (e.pinned) R.string.unpinned else R.string.pinned, android.widget.Toast.LENGTH_SHORT).show()
        },
    ), header = e.book?.arabic ?: ctx?.title ?: e.ref?.name) { menu = false }
}
