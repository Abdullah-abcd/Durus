package com.durus.app.ui.series

import androidx.compose.ui.res.vectorResource
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mosque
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
 * them you finished ("Fiqh · 1 / 3 finished"): a clear goal inside each subject. Books of the level first,
 * unless the user comes for the courses ([subject] not null: that subject on top, "" = all of them).
 */
@Composable
fun SeriesScreen(start: Level, nav: Navigator, subject: String? = null) {
    var level by rememberSaveable { mutableStateOf(start) }
    val series by rememberCached("series.all", emptyList<com.durus.app.data.model.QueueContext>(), ttlMs = 60_000L) {
        AppGraph.library.allSeries()
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.series_and_books), nav::back) {
            androidx.compose.material3.TextButton(onClick = { nav.open(Screen.ScholarPrefs) }) {
                Text(stringResource(R.string.scholar_prefs_short), color = Accent)
            }
        }
        com.durus.app.ui.components.LevelPicker(level) { level = it }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            val books = Book.entries.filter { it.level == level }
            fun booksOfLevel() = item(key = "books-$level") {
                Column {
                    SectionTitle(stringResource(R.string.book_explanations), boxed = true,
                        leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.MenuBook) }, trailing = {
                        // A book that is not here: search its explanations.
                        androidx.compose.material3.TextButton(onClick = {
                            com.durus.app.ui.search.SearchStart.books = true; nav.open(Screen.Search)
                        }) { Text(stringResource(R.string.search_other_books)) }
                    })
                    if (books.isNotEmpty()) com.durus.app.ui.home.BooksRow(books) { nav.open(Screen.BookPage(it)) }
                }
            }
            if (subject == null) booksOfLevel()
            // Then the courses, said plainly, subject by subject.
            item(key = "courses-head-$level") {
                Column(Modifier.padding(top = 12.dp)) {
                    Text(stringResource(R.string.full_courses), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp))
                    Text(stringResource(R.string.series_by_level_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
                }
            }
            // The subject just chosen on Home comes first.
            Courses.subjectsAt(level).sortedBy { it.id != subject }.forEach { s ->
                item(key = "${s.id}-$level") { SubjectRow(s, level, series, nav, asked = s.id == subject) }
            }
            if (subject != null) booksOfLevel()
        }
    }
}

/**
 * A subject at a level: three complementary series (different scholars, different books), the
 * user's scholars and the great scholars first; checked to be real courses. "1 / 3 finished".
 */
@Composable
private fun SubjectRow(subject: CourseSubject, level: Level, started: List<com.durus.app.data.model.QueueContext>, nav: Navigator,
                       asked: Boolean = false) {
    val found by rememberCached<List<Course>?>("courses3.${subject.id}.$level", null, ttlMs = 3_600_000L) {
        val candidates = com.durus.app.data.hub.ScholarRank.sort(
            Courses.of(subject).filter { it.level == level && Book.of(it.ref.name) == null }) { it.channel }
        val scholars = HashSet<String>(); val books = HashSet<String>()
        val out = ArrayList<Course>()
        for (c in candidates.take(16)) {
            if (out.size >= 6) break
            val who = AppGraph.catalog.channels.value.firstOrNull { it.name == c.channel }?.dedicatedTo ?: c.channel
            // Not the same scholar twice, nor the same book twice: three paths that teach different things.
            val book = com.durus.app.data.islamic.Book.of(c.ref.name)?.name ?: c.ref.name.take(18)
            if (who in scholars || book in books) continue
            if (!com.durus.app.data.hub.CourseCheck.verify(c.ref.url)) continue
            scholars += who; books += book; out += c
        }
        out
    }
    val list = found.orEmpty()
    // The subject the user asked for always answers: a wheel, or "nothing here".
    if (list.isEmpty()) {
        if (asked) Column {
            SectionTitle(subject.title.get(), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(subjectIcon(subject.id)) })
            if (found == null) Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = Accent)
            } else com.durus.app.ui.components.CenteredMessage(stringResource(
                // Without network, nothing could be searched: not the same as "there is none".
                if (com.durus.app.core.NetworkState.online.collectAsStateWithLifecycle().value) R.string.no_course_level else R.string.error_loading))
        }
        return
    }
    val path = list.take(3)
    var more by rememberSaveable("more-${subject.id}-$level") { mutableStateOf(false) }
    val byKey = started.associateBy { it.key }
    val done = path.count { c -> byKey["pl:${c.ref.url}"]?.let { it.finished && it.index >= it.items.lastIndex } == true }
    Column {
        SectionTitle(subject.title.get(), boxed = true, leading = { com.durus.app.ui.components.SectionIcon(subjectIcon(subject.id)) }, trailing = {
            Text(stringResource(R.string.series_done, done, path.size), fontSize = 12.sp,
                color = if (done == path.size) Accent else MaterialTheme.colorScheme.onSurfaceVariant)
        })
        (if (more) list else path).forEach { c ->
            val ctx = byKey["pl:${c.ref.url}"]
            com.durus.app.ui.components.CourseRow(c.ref, c.channel, nav, progress = ctx?.let { (it.index + 1f) / it.items.size }) {
                nav.open(Screen.PlaylistPage(c.ref, c.channel))
            }
        }
        if (list.size > path.size) androidx.compose.material3.TextButton(onClick = { more = !more },
            modifier = Modifier.padding(start = 8.dp)) {
            Text(stringResource(if (more) R.string.show_less else R.string.show_other_series, list.size - path.size))
        }
    }
}

/** A small picture for each subject, so the eye finds it at once. */
@Composable
fun subjectIcon(id: String): androidx.compose.ui.graphics.vector.ImageVector = when (id) {
    "prayer" -> androidx.compose.material.icons.Icons.Outlined.Mosque
    "aqida" -> androidx.compose.material.icons.Icons.Outlined.AutoAwesome
    "akhlaq" -> androidx.compose.material.icons.Icons.Outlined.VolunteerActivism
    "jahiliyya" -> androidx.compose.material.icons.Icons.Outlined.WbSunny
    "fiqh" -> androidx.compose.material.icons.Icons.Outlined.Gavel
    "hadith" -> androidx.compose.material.icons.Icons.Outlined.FormatQuote
    "tafsir" -> androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_quran)
    "sira" -> androidx.compose.material.icons.Icons.Outlined.HistoryEdu
    "family" -> androidx.compose.material.icons.Icons.Outlined.FamilyRestroom
    "hereafter" -> androidx.compose.material.icons.Icons.Outlined.Spa
    "arabic" -> androidx.compose.material.icons.Icons.Outlined.Translate
    else -> androidx.compose.material.icons.Icons.Outlined.School
}
