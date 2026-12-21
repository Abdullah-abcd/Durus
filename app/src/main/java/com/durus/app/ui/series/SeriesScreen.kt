package com.durus.app.ui.series

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.hub.Course
import com.durus.app.data.hub.CourseSubject
import com.durus.app.data.hub.Courses
import com.durus.app.data.hub.Level
import com.durus.app.data.hub.Pins
import com.durus.app.data.islamic.Book
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.rememberCached
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.theme.Accent

/**
 * The official series, by level (beginner, intermediate, advanced) then by subject, with how many of
 * them you finished ("Fiqh · 1 / 3 finished"): a clear goal inside each subject. Books of the level first.
 */
@Composable
fun SeriesScreen(start: Level, nav: Navigator) {
    var level by rememberSaveable { mutableStateOf(start) }
    val series by rememberCached("series.all", emptyList<com.durus.app.data.model.QueueContext>(), ttlMs = 60_000L) {
        AppGraph.library.allSeries()
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.series_and_books), nav::back)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Level.entries.forEach { l ->
                FilterChip(selected = l == level, onClick = { level = l }, label = { Text(l.title.get()) })
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            val books = Book.entries.filter { it.level == level }
            if (books.isNotEmpty()) {
                item(key = "books-$level") {
                    Column {
                        SectionTitle(stringResource(R.string.books_title), boxed = true)
                        com.durus.app.ui.home.BooksRow(books) { nav.open(Screen.BookPage(it)) }
                    }
                }
            }
            Courses.subjects.filter { level == Level.BEGINNER || !it.onlyBeginner }.forEach { subject ->
                item(key = "${subject.id}-$level") { SubjectRow(subject, level, series, nav) }
            }
        }
    }
}

@Composable
private fun SubjectRow(subject: CourseSubject, level: Level, started: List<com.durus.app.data.model.QueueContext>, nav: Navigator) {
    val all by rememberCached("courses.${subject.id}", emptyList<Course>(), ttlMs = 3_600_000L) { Courses.of(subject) }
    val list = all.filter { it.level == level && Book.of(it.ref.name) == null }
    if (list.isEmpty()) return
    val byKey = started.associateBy { it.key }
    val done = list.count { c -> byKey["pl:${c.ref.url}"]?.let { it.finished && it.index >= it.items.lastIndex } == true }
    Column {
        SectionTitle(subject.title.get(), boxed = true, trailing = {
            Text(stringResource(R.string.series_done, done, list.size), fontSize = 12.sp,
                color = if (done == list.size) Accent else MaterialTheme.colorScheme.onSurfaceVariant)
        })
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list, key = { it.ref.url }) { c -> CourseCard(c, byKey["pl:${c.ref.url}"], nav) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CourseCard(c: Course, ctx: com.durus.app.data.model.QueueContext?, nav: Navigator) {
    var menu by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val pinned = remember(menu) { Pins.isPinned(c.ref.url) }
    Box {
        com.durus.app.ui.components.PlaylistCard(c.ref.name, c.channel, c.ref.thumbnail, c.ref.count, width = 220.dp,
            progressLabel = ctx?.let { "${it.index + 1}/${it.items.size}" },
            progress = ctx?.let { (it.index + 1f) / it.items.size }, onLongClick = { menu = true }) { nav.open(Screen.PlaylistPage(c.ref, c.channel)) }
        if (pinned) androidx.compose.material3.Icon(Icons.Filled.PushPin, null, tint = Accent,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 6.dp).height(16.dp))
        com.durus.app.ui.components.LongPressMenu(menu, listOf(
            com.durus.app.ui.components.MenuAction(if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                stringResource(if (pinned) R.string.unpin else R.string.pin_series)) {
                val on = Pins.toggle(c.ref, c.channel)
                android.widget.Toast.makeText(context, if (on) R.string.pinned else R.string.unpinned, android.widget.Toast.LENGTH_SHORT).show()
            },
        ), header = c.ref.name) { menu = false }
    }
}
