package com.durus.app.ui.mylist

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
 * The last 17 weeks, one square per day, gold as deep as the time spent learning (like Anki's map).
 * Calm on purpose: no reminder, no notification, nothing lost; just the pleasure of seeing it fill.
 */
@Composable
fun ActivityMap() {
    val days by produceState(emptyList<Int>()) { value = withContext(Dispatchers.IO) { Activity.lastDays(119) } }
    if (days.isEmpty()) return
    val active30 = days.takeLast(30).count { it > 0 }
    val streak = days.reversed().let { d -> (if (d.first() == 0) d.drop(1) else d).takeWhile { it > 0 }.size }
    val empty = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(stringResource(R.string.activity_summary, active30) + if (streak > 1) " · " + stringResource(R.string.activity_streak, streak) else "",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val weeks = 17
            val gap = 3.dp.toPx()
            val cell = minOf((size.width - gap * (weeks - 1)) / weeks, (size.height - gap * 6) / 7)
            // Columns are weeks (oldest left), rows are days; the last square is today.
            days.forEachIndexed { i, seconds ->
                val col = i / 7
                val row = i % 7
                val minutes = seconds / 60
                val color = when {
                    seconds == 0 -> empty
                    minutes < 5 -> Accent.copy(alpha = 0.3f)
                    minutes < 20 -> Accent.copy(alpha = 0.55f)
                    minutes < 45 -> Accent.copy(alpha = 0.8f)
                    else -> Accent
                }
                drawRoundRect(color, Offset(col * (cell + gap), row * (cell + gap)), Size(cell, cell), CornerRadius(3.dp.toPx()))
            }
        }
    }
}

/** Series started and finished, and a badge per subject for finished series. */
@Composable
fun MySeries(play: PlayActions) {
    val progress by AppGraph.library.progress.collectAsStateWithLifecycle()
    val series by produceState(emptyList<QueueContext>()) { value = withContext(Dispatchers.IO) { AppGraph.library.allSeries() } }
    if (series.isEmpty()) return
    fun watched(c: QueueContext) = c.items.count { (progress[it.videoId] ?: 0f) >= 0.9f }
    val done = series.filter { c -> c.finished || watched(c) >= (c.items.size * 0.9).toInt().coerceAtLeast(1) }
    SectionTitle(stringResource(R.string.my_series))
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
    val badges = done.groupBy { c -> Topic.entries.firstOrNull { t -> t.keywords.any { it in c.title } } }
    Spacer(Modifier.height(10.dp))
    if (done.isEmpty()) Text(stringResource(R.string.first_badge), fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
    else LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(badges.entries.toList(), key = { it.key?.name ?: "other" }) { (topic, list) ->
            Row(
                Modifier.background(Accent.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.EmojiEvents, null, tint = Accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text((topic?.let { stringResource(it.label) } ?: stringResource(R.string.other_series)) + " · " + list.size,
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
