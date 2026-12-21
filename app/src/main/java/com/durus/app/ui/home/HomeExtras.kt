package com.durus.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.data.islamic.Book
import com.durus.app.data.islamic.HijriCalendar
import com.durus.app.data.model.Video
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.flow.MutableStateFlow

/** Set before opening the Clips tab from Home: that clip is shown first. */
object ClipsStart {
    val request = MutableStateFlow<Video?>(null)
}

/** "20 Joumada al-Akhira 1448" and, when it matters, the Islamic day that is here or coming. */
@Composable
fun HijriLine() {
    val months = stringArrayResource(R.array.hijri_months)
    val today = remember { runCatching { HijriCalendar.of() }.getOrNull() } ?: return
    val next = remember { runCatching { HijriCalendar.upcoming() }.getOrNull() }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("☾ ${today.day} ${months[today.month - 1]} ${today.year}", fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (next != null) {
            val name = stringResource(eventName(next.event))
            val text = when {
                next.inDays == 0 && next.dayOf > 1 && next.event in setOf(HijriCalendar.Event.RAMADAN, HijriCalendar.Event.LAST_TEN) ->
                    stringResource(R.string.ev_day, name, next.dayOf)
                next.inDays == 0 -> stringResource(R.string.ev_today, name)
                next.inDays == 1 -> stringResource(R.string.ev_tomorrow, name)
                else -> stringResource(R.string.ev_in_days, name, next.inDays)
            }
            Text(text, fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.SemiBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 10.dp).background(Accent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp))
        }
    }
}

private fun eventName(e: HijriCalendar.Event) = when (e) {
    HijriCalendar.Event.RAMADAN -> R.string.ev_ramadan
    HijriCalendar.Event.LAST_TEN -> R.string.ev_last_ten
    HijriCalendar.Event.EID_FITR -> R.string.ev_eid_fitr
    HijriCalendar.Event.SHAWWAL_SIX -> R.string.ev_shawwal_six
    HijriCalendar.Event.DHUL_HIJJAH_TEN -> R.string.ev_dhul_hijjah_ten
    HijriCalendar.Event.ARAFAH -> R.string.ev_arafah
    HijriCalendar.Event.EID_ADHA -> R.string.ev_eid_adha
    HijriCalendar.Event.TASHRIQ -> R.string.ev_tashriq
    HijriCalendar.Event.ASHURA -> R.string.ev_ashura
    HijriCalendar.Event.WHITE_DAYS -> R.string.ev_white_days
}

/** Four clips in a square (2 × 2): picture, title, a tap opens it in the Clips tab. */
@Composable
fun ShortsGrid(clips: List<Video>, onOpen: (Video) -> Unit) {
    if (clips.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        clips.take(4).chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { v -> ShortCell(v, Modifier.weight(1f)) { onOpen(v) } }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ShortCell(v: Video, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.aspectRatio(3f / 4f).clip(RoundedCornerShape(12.dp)).background(Color.Black).clickable(onClick = onClick)) {
        // Sharpest picture YouTube has (1280×720, the vertical clip in its middle); zoomed so the
        // black side bands are cut. The usual 480×360 picture if a clip has no big one.
        coil.compose.AsyncImage(
            model = "https://i.ytimg.com/vi/${v.id}/maxresdefault.jpg", contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.34f; scaleY = 1.34f },
            error = coil.compose.rememberAsyncImagePainter(v.thumbnail),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xDD000000))))
        Column(Modifier.align(Alignment.BottomStart).padding(8.dp)) {
            Text(com.durus.app.ui.components.rememberTitle(v.title), color = Color.White, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp)
            Text(v.channelName, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 1)
        }
    }
}

/** The fundamental books, as gold cards (Arabic title, transliteration). */
@Composable
fun BooksRow(books: List<Book>, onOpen: (Book) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(books, key = { it.name }) { b ->
            Column(
                Modifier.width(150.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF2A220C), Color(0xFF121008))))
                    .clickable { onOpen(b) }.padding(12.dp)
            ) {
                Text(b.arabic, color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, lineHeight = 22.sp)
                Text(b.latin, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 2, lineHeight = 14.sp)
            }
        }
    }
}

/** Small links to My list instead of full rows (watch later, favourites, downloads). */
@Composable
fun MyListChips(entries: List<Pair<String, Int>>, onOpen: () -> Unit) {
    if (entries.isEmpty()) return
    LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(entries, key = { it.first }) { (label, n) ->
            AssistChip(onClick = onOpen, label = { Text("$label · $n") })
        }
    }
}
