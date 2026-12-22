package com.durus.app.ui.mylist

import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.activity.Activity
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.Topic
import com.durus.app.ui.components.PlaylistCard
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Days of learning, like Anki's map: weeks from left to right starting from the first day of use, days
 * from top (Monday) to bottom; gold as deep as the time spent; today outlined; arrows for earlier
 * periods. Calm on purpose: no reminder, no notification; just the pleasure of seeing it fill.
 */
@Composable
fun ActivityMap() {
    val weeks = 17
    val day = 86_400_000L
    var page by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // Monday of the first week of use; windows of 17 weeks from there.
    val firstMonday = androidx.compose.runtime.remember {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = Activity.firstDay() }
        c.set(java.util.Calendar.HOUR_OF_DAY, 12)
        while (c.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.MONDAY) c.add(java.util.Calendar.DAY_OF_MONTH, -1)
        c.timeInMillis
    }
    val today = System.currentTimeMillis()
    val lastPage = ((today - firstMonday) / day / 7 / weeks).toInt()
    val shown = (lastPage - page).coerceIn(0, lastPage)
    val start = firstMonday + shown * weeks * 7L * day
    val data by produceState(emptyList<Int>(), start) {
        value = withContext(Dispatchers.IO) { (0 until weeks * 7).map { Activity.on(java.util.Date(start + it * day)) } }
    }
    val recent by produceState(emptyList<Int>()) { value = withContext(Dispatchers.IO) { Activity.lastDays(60) } }
    val active30 = recent.takeLast(30).count { it > 0 }
    val streak = recent.reversed().let { d -> if (d.isEmpty()) 0 else (if (d.first() == 0) d.drop(1) else d).takeWhile { it > 0 }.size }
    val empty = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)
    val future = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.05f)
    val todayMark = MaterialTheme.colorScheme.onSurface
    val fmt = androidx.compose.runtime.remember { java.text.SimpleDateFormat("MMM yyyy", java.util.Locale.getDefault()) }
    val dayKey = androidx.compose.runtime.remember { java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT) }
    val todayKey = dayKey.format(java.util.Date(today))
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(fmt.format(java.util.Date(start)) + " – " + fmt.format(java.util.Date(start + (weeks * 7 - 1) * day)),
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            androidx.compose.material3.IconButton(onClick = { page++ }, enabled = shown > 0) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null)
            }
            androidx.compose.material3.IconButton(onClick = { page-- }, enabled = page > 0) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
            }
        }
        // Days that start a month: a thin line goes around them, so months show without cutting the map.
        val monthStarts = androidx.compose.runtime.remember(start) {
            val c = java.util.Calendar.getInstance()
            (0 until weeks * 7).filter { c.timeInMillis = start + it * day; c.get(java.util.Calendar.DAY_OF_MONTH) == 1 }
        }
        val line = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val gap = 3.dp.toPx()
            val cell = minOf((size.width - gap * (weeks - 1)) / weeks, (size.height - gap * 6) / 7)
            val w = 1.dp.toPx()
            monthStarts.forEach { i ->
                val col = i / 7; val row = i % 7
                val x0 = col * (cell + gap) - gap / 2          // before this day's column
                val x1 = (col + 1) * (cell + gap) - gap / 2    // after it
                val yRow = row * (cell + gap) - gap / 2
                val bottom = 7 * (cell + gap) - gap
                // From this day down, the line runs before its column; above it, after its column.
                if (col > 0) drawLine(line, Offset(x0, maxOf(yRow, 0f)), Offset(x0, bottom), w)
                if (row > 0) {
                    drawLine(line, Offset(x0, yRow), Offset(x1, yRow), w)
                    if (col < weeks - 1) drawLine(line, Offset(x1, 0f), Offset(x1, yRow), w)
                }
            }
            data.forEachIndexed { i, seconds ->
                val date = start + i * day
                val col = i / 7
                val row = i % 7
                val minutes = seconds / 60
                val color = when {
                    date > today -> future
                    seconds == 0 -> empty
                    minutes < 5 -> Accent.copy(alpha = 0.3f)
                    minutes < 20 -> Accent.copy(alpha = 0.55f)
                    minutes < 45 -> Accent.copy(alpha = 0.8f)
                    else -> Accent
                }
                val o = Offset(col * (cell + gap), row * (cell + gap))
                drawRoundRect(color, o, Size(cell, cell), CornerRadius(3.dp.toPx()))
                if (dayKey.format(java.util.Date(date)) == todayKey) {
                    drawRoundRect(todayMark, o, Size(cell, cell), CornerRadius(3.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                }
            }
        }
        Text(stringResource(R.string.activity_summary, active30) + if (streak > 1) " · " + stringResource(R.string.activity_streak, streak) else "",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        // What the squares mean (nobody guesses it).
        Text(stringResource(R.string.activity_explain), fontSize = 12.sp, lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Series started and finished, and a badge per subject for finished series. */
@Composable
fun MySeries(play: PlayActions) {
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val series by produceState(emptyList<QueueContext>()) { value = withContext(Dispatchers.IO) { AppGraph.library.allSeries().filter { com.durus.app.data.hub.Courses.isCourse(it) } } }
    if (series.isEmpty()) return
    fun watched(c: QueueContext) = c.items.count { (progress[it.videoId] ?: 0f) >= 0.9f }
    val done = series.filter { c -> c.finished || watched(c) >= (c.items.size * 0.9).toInt().coerceAtLeast(1) }
    SectionTitle(stringResource(R.string.my_series), leading = { com.durus.app.ui.components.SectionIcon(Icons.Filled.EmojiEvents) })
    // Next step: the series closest to its end ("2 lessons left"), like the next item of a to-do list.
    val next = series.filter { it !in done }.minByOrNull { it.items.size - watched(it) }
    if (next != null) {
        val left = next.items.size - watched(next)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                .background(Accent.copy(alpha = 0.12f), RoundedCornerShape(12.dp)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.series_left, left), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Accent)
                com.durus.app.ui.components.TitleText(next.title, maxLines = 2, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                    val n = next.items.size
                    val gap = if (n > 60) 0f else 2.dp.toPx()
                    val w = (size.width - gap * (n - 1)) / n
                    next.items.forEachIndexed { i, it ->
                        val ok = (progress[it.videoId] ?: 0f) >= 0.9f
                        drawRoundRect(if (ok) Accent else Accent.copy(alpha = 0.2f), Offset(i * (w + gap), 0f), Size(w, size.height),
                            CornerRadius(2.dp.toPx()))
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            androidx.compose.material3.Button(onClick = { play.resume(next) }) { Text(stringResource(R.string.continue_short)) }
        }
    }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(series.sortedBy { it in done }, key = { it.key }) { c ->
            val w = watched(c)
            val cur = c.current ?: c.items.first()
            PlaylistCard(c.title, cur.channelName, cur.thumbnail, c.items.size.toLong(), width = 200.dp,
                progressLabel = if (c in done) "✓ ${c.items.size}" else "$w/${c.items.size}",
                progress = w.toFloat() / c.items.size) { play.resume(c) }
        }
    }
    // Badges: one per subject where a series was finished (a to-do list you like to complete).
    // Badges by subject of the course (a book counts in its subject: "Creed · 1").
    val badges = done.groupBy { c -> com.durus.app.data.hub.Courses.subjectOf(c.title)
        ?: com.durus.app.data.islamic.Book.of(c.title)?.let { b -> com.durus.app.data.hub.Courses.subjectOf(b.arabic) ?: com.durus.app.data.hub.Courses.subjects[1] } }
    Spacer(Modifier.height(10.dp))
    if (done.isEmpty()) Text(stringResource(R.string.first_badge), fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
    else LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(badges.entries.toList(), key = { it.key?.id ?: "other" }) { (topic, list) ->
            Row(
                Modifier.background(Accent.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.EmojiEvents, null, tint = Accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text((topic?.title?.get() ?: stringResource(R.string.other_series)) + " · " + list.size,
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
