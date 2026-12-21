package com.durus.app.ui.components

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.ui.theme.Accent

/**
 * A complete course rather than a loose playlist: the explanation of a book, a "course", a numbered
 * series… (words of the title). Shown with a gold frame and a "Course" mark.
 */
fun isCourse(name: String, count: Long): Boolean {
    if (count in 1..2) return false
    val words = listOf("شرح", "كتاب", "دورة", "سلسلة", "متن", "دروس في", "تفسير سورة", "course", "cours", "explanation", "sharh", "series")
    val n = name.lowercase()
    return words.any { it in n } || com.durus.app.data.islamic.Book.entries.any { b -> b.arabic in name }
}

/**
 * Picture of a playlist, the YouTube way but lighter: two thin cards behind (a pile = several videos),
 * the number of lessons in a small band at the bottom right (the picture stays visible), gold frame for
 * complete courses.
 */
@Composable
fun PlaylistThumbnail(url: String?, count: Long, course: Boolean, modifier: Modifier = Modifier, label: String? = null) {
    Column(modifier) {
        // The pile: two thin layers above the picture.
        Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(3.dp).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(if (course) Accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)))
        Spacer(Modifier.height(1.dp))
        Box(Modifier.fillMaxWidth().padding(horizontal = 7.dp).height(3.dp).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(if (course) Accent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)))
        Spacer(Modifier.height(1.dp))
        val frame = if (course) Modifier.border(2.dp, Accent, RoundedCornerShape(8.dp)) else Modifier
        Thumbnail(url, null, 0, frame) {
            Row(
                Modifier.align(Alignment.BottomEnd).padding(6.dp).background(Color(0xCC000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text(label ?: if (count > 0) count.toString() else "", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            if (course) Row(
                Modifier.align(Alignment.TopStart).padding(6.dp).background(Accent, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Verified, null, tint = Color.Black, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(stringResource(R.string.course), color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** A playlist as a card (Home rows, hubs, recommendations). */
@Composable
fun PlaylistCard(
    name: String, channel: String, thumbnail: String?, count: Long, width: Dp = 230.dp,
    progressLabel: String? = null, progress: Float? = null, onLongClick: (() -> Unit)? = null, onClick: () -> Unit,
) {
    val course = isCourse(name, count)
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    Column(Modifier.width(width).combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        PlaylistThumbnail(thumbnail, count, course, label = progressLabel)
        if (progress != null) LinearProgressIndicator(progress = { progress }, color = Accent,
            modifier = Modifier.fillMaxWidth().padding(top = 3.dp).height(3.dp).clip(RoundedCornerShape(2.dp)))
        Spacer(Modifier.height(6.dp))
        TitleText(name, maxLines = 2, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
        Text(channel, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The gold pin: tap to make this course a main one (top of Home, "Your path"), tap again to take it off.
 * When the place is taken (one series per subject, two books), it says so; a long press offers to replace.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@androidx.compose.runtime.Composable
fun PinControl(ref: com.durus.app.data.model.PlaylistRef, channel: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 40.dp,
               subject: String? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val version by com.durus.app.data.hub.Pins.changed.collectAsState()
    val pinned = androidx.compose.runtime.remember(version, ref.url) { com.durus.app.data.hub.Pins.isPinned(ref.url) }
    var replaceWith by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.durus.app.data.hub.Pins.PinnedSeries?>(null) }
    val full = androidx.compose.ui.res.stringResource(
        if ((subject ?: com.durus.app.data.hub.Pins.subjectFor(ref.name)).startsWith("book:")) com.durus.app.R.string.pin_full_book else com.durus.app.R.string.pin_full_subject)
    androidx.compose.foundation.layout.Box(modifier.size(size).clip(androidx.compose.foundation.shape.CircleShape)
        .background(if (pinned) com.durus.app.ui.theme.Accent else Color(0x66000000))
        .combinedClickable(onClick = {
            when (com.durus.app.data.hub.Pins.toggle(ref, channel, subject)) {
                com.durus.app.data.hub.Pins.Result.PINNED -> android.widget.Toast.makeText(context, com.durus.app.R.string.pinned, android.widget.Toast.LENGTH_SHORT).show()
                com.durus.app.data.hub.Pins.Result.UNPINNED -> android.widget.Toast.makeText(context, com.durus.app.R.string.unpinned, android.widget.Toast.LENGTH_SHORT).show()
                com.durus.app.data.hub.Pins.Result.FULL -> android.widget.Toast.makeText(context, full, android.widget.Toast.LENGTH_LONG).show()
            }
        }, onLongClick = { if (!pinned) replaceWith = com.durus.app.data.hub.Pins.conflict(ref.name, subject) }),
        contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            androidx.compose.ui.res.stringResource(if (pinned) com.durus.app.R.string.unpin else com.durus.app.R.string.pin_series),
            tint = if (pinned) Color.Black else com.durus.app.ui.theme.Accent, modifier = Modifier.size(size * 0.5f))
    }
    replaceWith?.let { old ->
        androidx.compose.material3.AlertDialog(onDismissRequest = { replaceWith = null },
            title = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.durus.app.R.string.pin_replace_title)) },
            text = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.durus.app.R.string.pin_replace_text,
                com.durus.app.ui.components.rememberTitle(old.ref.name), com.durus.app.ui.components.rememberTitle(ref.name))) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = {
                com.durus.app.data.hub.Pins.replace(ref, channel, subject); replaceWith = null
                android.widget.Toast.makeText(context, com.durus.app.R.string.pinned, android.widget.Toast.LENGTH_SHORT).show()
            }) { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.durus.app.R.string.replace)) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { replaceWith = null }) {
                androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.durus.app.R.string.cancel)) } })
    }
}

/**
 * A course to choose: whole title (in the user's language), the scholar's door and Latin name, its
 * length, and the gold pin. Used where the user picks his main book or series.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@androidx.compose.runtime.Composable
fun CourseRow(p: com.durus.app.data.model.PlaylistRef, channel: String, nav: com.durus.app.ui.navigation.Navigator,
              subject: String? = null, progress: Float? = null, onClick: () -> Unit) {
    val scholar = androidx.compose.runtime.remember(channel) {
        com.durus.app.core.AppGraph.catalog.channels.value.firstOrNull { it.name == channel }?.dedicatedTo
    }
    var menu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    LongPressMenu(menu, playlistMenu(p.url, p.name), header = p.name) { menu = false }
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = { menu = true })
        .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top) {
        androidx.compose.foundation.layout.Box(Modifier.width(132.dp)) {
            PlaylistThumbnail(p.thumbnail, p.count, true, Modifier.fillMaxWidth())
            if (progress != null) androidx.compose.foundation.layout.Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp)
                .background(Color(0x66FFFFFF))) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(progress).height(3.dp).background(com.durus.app.ui.theme.Accent))
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            TitleText(p.name, maxLines = 5, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp)
            androidx.compose.foundation.layout.Spacer(Modifier.height(6.dp))
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                if (scholar != null) com.durus.app.ui.scholar.ScholarMedallion(scholar, nav, width = 26.dp, showName = false)
                androidx.compose.foundation.layout.Spacer(Modifier.width(6.dp))
                androidx.compose.material3.Text(scholar?.let { scholarLabel(it) } ?: channel, fontSize = 13.sp,
                    color = com.durus.app.ui.theme.Accent, maxLines = 2, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            }
            if (p.count > 0) androidx.compose.material3.Text(
                androidx.compose.ui.res.stringResource(com.durus.app.R.string.lessons_count, p.count.toInt()), fontSize = 12.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        }
        PinControl(p, channel, Modifier.padding(start = 6.dp), size = 38.dp, subject = subject)
    }
}
