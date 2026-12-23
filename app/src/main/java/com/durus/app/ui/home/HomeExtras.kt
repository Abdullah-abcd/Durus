package com.durus.app.ui.home

import com.durus.app.data.islamic.info
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.data.islamic.Book
import com.durus.app.data.islamic.HijriCalendar
import com.durus.app.data.model.Video
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.material.icons.outlined.Event
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** Set before opening the Clips tab from Home: that clip is shown first. */
object ClipsStart {
    val request = MutableStateFlow<Video?>(null)
    /** Where the tap came from: it says how close the next clips stay to this one. */
    @Volatile var origin: ClipOrigin = ClipOrigin.HOME
    /** The words searched, when the clip comes from a search. */
    @Volatile var query: String? = null

    fun open(v: Video, from: ClipOrigin, searched: String? = null) {
        origin = from; query = searched; request.value = v
    }
}

/** A search wants the same subject; Home some variety around it; the Clips tab alone, just the user's taste. */
enum class ClipOrigin { SEARCH, HOME, TAB }

/** "20 Joumada al-Akhira 1448" and, when it matters, the Islamic day that is here or coming. */
@Composable
fun HijriLine(onOpenHub: (com.durus.app.data.hub.Hub) -> Unit) {
    var calendar by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var event by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<HijriCalendar.Event?>(null) }
    if (calendar) HijriCalendarDialog({ calendar = false }, onOpenHub)
    event?.let { e -> EventDialog(e, { event = null }, onOpenHub) }
    val months = stringArrayResource(R.array.hijri_months)
    val today = remember { runCatching { HijriCalendar.of() }.getOrNull() } ?: return
    val next = remember { runCatching { HijriCalendar.upcoming() }.getOrNull() }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        // Tap the date: the month's important days. Tap the gold label: that day explained.
        Text("☾ ${today.day} ${months[today.month - 1]} ${today.year}", fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { calendar = true }.padding(vertical = 4.dp))
        if (next != null) {
            val name = stringResource(eventName(next.event))
            val text = when {
                next.inDays == 0 && next.dayOf > 1 && next.event in setOf(HijriCalendar.Event.RAMADAN, HijriCalendar.Event.LAST_TEN) ->
                    stringResource(R.string.ev_day, name, next.dayOf)
                next.inDays == 0 -> stringResource(R.string.ev_today, name)
                next.inDays == 1 -> stringResource(R.string.ev_tomorrow, name)
                else -> stringResource(R.string.ev_in_days, name, next.inDays)
            }
            // A day in a month not begun yet depends on the moon: marked with *.
            val estimated = next.inDays > 0 && runCatching {
                val d = HijriCalendar.of(java.util.Date(System.currentTimeMillis() + next.inDays * 86_400_000L))
                d.year * 12 + d.month > today.year * 12 + today.month
            }.getOrDefault(false)
            // A gold button (with an arrow), so it is clear that it opens the explanation.
            Row(Modifier.padding(start = 10.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, Accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .clickable { event = next.event }.padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(text + if (estimated) "*" else "", fontSize = 12.sp, color = Accent, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                    tint = Accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

internal fun eventName(e: HijriCalendar.Event) = when (e) {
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
        // Sharpest picture first: the clip's own vertical picture (oar2), then the big 1280×720 one,
        // then the usual one. Landscape pictures have the vertical clip in their middle: they are
        // zoomed so the black side bands are cut; vertical ones are shown as they are.
        val urls = androidx.compose.runtime.remember(v.id) {
            listOf("https://i.ytimg.com/vi/${v.id}/oar2.jpg", "https://i.ytimg.com/vi/${v.id}/maxresdefault.jpg", v.thumbnail)
        }
        var index by androidx.compose.runtime.remember(v.id) { androidx.compose.runtime.mutableIntStateOf(0) }
        var landscape by androidx.compose.runtime.remember(v.id) { androidx.compose.runtime.mutableStateOf(false) }
        coil.compose.AsyncImage(
            model = urls[index], contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { st ->
                val d = st.result.drawable
                // YouTube answers a missing picture with a small grey 120×90 image: try the next one.
                if (d.intrinsicWidth in 1..130 && index < urls.lastIndex) index++
                else landscape = d.intrinsicWidth > d.intrinsicHeight
            },
            onError = { if (index < urls.lastIndex) index++ },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val z = if (landscape) 1.34f else 1f
                scaleX = z; scaleY = z
            },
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
            // Its name in the user's language first (most cannot read Arabic), the Arabic smaller.
            Column(
                Modifier.width(156.dp).height(170.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF24201A), Color(0xFF141210))))
                    .clickable { onOpen(b) }.padding(12.dp)
            ) {
                // Level in colour (green, orange, red): seen at a glance.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(Modifier.size(8.dp).background(Color(b.level.color), androidx.compose.foundation.shape.CircleShape))
                    Text(" " + b.level.title.get(), color = Color(b.level.color), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                Text(b.title.get(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 4, lineHeight = 18.sp,
                    modifier = Modifier.weight(1f))
                Text(b.arabic, color = Accent, fontSize = 12.sp, maxLines = 2, lineHeight = 16.sp)
                b.after?.let { prev ->
                    Text(stringResource(R.string.book_after, prev.title.get()), color = Accent.copy(alpha = 0.8f), fontSize = 10.sp,
                        maxLines = 2, lineHeight = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** The subjects that have complete courses at this level: a tap opens the courses of that subject. */
@Composable
fun CourseSubjectsRow(level: com.durus.app.data.hub.Level, onOpen: (com.durus.app.data.hub.CourseSubject) -> Unit) {
    val list = com.durus.app.data.hub.Courses.subjectsAt(level)
    LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(list, key = { it.id }) { s ->
            Column(
                Modifier.width(112.dp).height(96.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF24201A), Color(0xFF141210))))
                    .clickable { onOpen(s) }.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                androidx.compose.material3.Icon(com.durus.app.ui.series.subjectIcon(s.id), null, tint = Color(level.color), modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(8.dp))
                Text(s.title.get(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 16.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis)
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

/** The Islamic season here or close (10 days): a row of its lessons right under the date. */
fun androidx.compose.foundation.lazy.LazyListScope.eventSection(
    nav: com.durus.app.ui.navigation.Navigator,
    play: com.durus.app.ui.navigation.PlayActions,
    progress: Map<String, Float>,
) {
    val up = runCatching { HijriCalendar.upcoming() }.getOrNull() ?: return
    if (up.inDays > 10) return
    val hub = com.durus.app.data.hub.Hub.of(up.event)
    item(key = "event") {
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val videos by com.durus.app.ui.components.rememberCached("home.event", emptyList<Video>(), up.event, ttlMs = 3_600_000L) {
            com.durus.app.data.hub.HubRepository.videos(com.durus.app.data.hub.Taste.bestSection(hub), 15).take(5)
        }
        if (videos.isEmpty()) return@item
        val section = com.durus.app.data.hub.Taste.bestSection(hub)
        val index = hub.sections.indexOf(section).coerceAtLeast(0)
        val info = androidx.compose.runtime.remember(up.event) { runCatching { up.event.info() }.getOrNull() }
        // A temporary block, and it shows: a frame, "now" / "in 3 days", what the day is, then its videos.
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)).padding(vertical = 12.dp)) {
            Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (up.inDays == 0) stringResource(R.string.event_today) else stringResource(R.string.event_in_days, up.inDays),
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp))
                Spacer(Modifier.weight(1f))
                // "1 / 3 watched": people like a small goal.
                val seen = videos.count { (progress[it.id] ?: 0f) >= 0.9f }
                Text(stringResource(R.string.watched_of, seen, videos.size), fontSize = 12.sp,
                    color = if (seen > 0) Accent else MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.material3.TextButton(onClick = { nav.open(com.durus.app.ui.navigation.Screen.HubSection(hub, index)) }) {
                    Text(stringResource(R.string.see_all))
                }
            }
            Text(stringResource(R.string.videos_about, stringResource(eventName(up.event))), fontSize = 17.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp))
            info?.about?.get()?.let { about ->
                Text(about, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 10.dp))
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(videos, key = { "ev" + it.id }) { v ->
                    com.durus.app.ui.components.VideoCard(v.title, whoSays(v.channelId), v.thumbnail, progress[v.id], v.durationSec,
                        width = 240.dp, date = v.publishedAt, item = v.toQueueItem()) {
                        scope.launch { play.playVideo(v) }
                    }
                }
            }
        }
    }
}

/**
 * The endless feed at the bottom of Home, like YouTube: three lessons, then four clips, again and again,
 * chosen by what the user watches (channels, subjects, subscriptions), never what he already finished.
 */
fun androidx.compose.foundation.lazy.LazyListScope.endlessFeed(
    videos: List<Video>,
    clips: List<Video>,
    blocks: Int,
    progress: Map<String, Float>,
    onMore: () -> Unit,
    onPlay: (Video) -> Unit,
    onClip: (Video) -> Unit,
) {
    if (videos.isEmpty()) return
    item(key = "feed-title") {
        Text(stringResource(R.string.for_you), fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 4.dp))
    }
    val maxBlocks = minOf(blocks, (videos.size + 2) / 3)
    for (b in 0 until maxBlocks) {
        videos.drop(b * 3).take(3).forEach { v ->
            item(key = "feed-v-${v.id}") {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    val width = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp - 32.dp
                    com.durus.app.ui.components.VideoCard(v.title, v.channelName, v.thumbnail, progress[v.id], v.durationSec,
                        width = width, date = v.publishedAt, item = v.toQueueItem()) { onPlay(v) }
                }
            }
        }
        val four = clips.drop(b * 4).take(4)
        if (four.size == 4) item(key = "feed-c-$b") {
            Box(Modifier.padding(vertical = 8.dp)) { ShortsGrid(four, onClip) }
        }
    }
    if (maxBlocks * 3 < videos.size) item(key = "feed-more-$blocks") {
        // Reaching the bottom loads the next part (the list never ends abruptly).
        androidx.compose.runtime.LaunchedEffect(blocks) { onMore() }
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            androidx.compose.material3.CircularProgressIndicator(Modifier.padding(4.dp), strokeWidth = 2.dp)
        }
    }
}

/** Friday only: Surat al-Kahf by several reciters, then the newest Friday sermons (khutbas). */
fun androidx.compose.foundation.lazy.LazyListScope.fridaySection(
    play: com.durus.app.ui.navigation.PlayActions,
    progress: Map<String, Float>,
) {
    if (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.FRIDAY) return
    val kahf = com.durus.app.data.hub.Section(com.durus.app.data.hub.T("Sourate al-Kahf", "Surat al-Kahf", "سورة الكهف"),
        "سورة الكهف", listOf("الكهف"))
    val khutba = com.durus.app.data.hub.Section(com.durus.app.data.hub.T("Khutbas du vendredi", "Friday sermons", "خطب الجمعة"),
        "خطبة الجمعة", listOf("خطبة الجمعة", "خطبة"))
    listOf(kahf to true, khutba to false).forEach { (section, recitation) ->
        item(key = "friday-${section.query}") {
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            val videos by com.durus.app.ui.components.rememberCached("home.friday.${section.query}", emptyList<Video>(), section.query, ttlMs = 3_600_000L) {
                    val list = if (recitation) com.durus.app.data.hub.HubRepository.videos(section, 30,
                        only = com.durus.app.core.AppGraph.catalog.recitationIds)
                    else com.durus.app.data.hub.HubRepository.videos(section, 15, newestFirst = true)
                    // Several reciters: one recitation per reciter first.
                    if (recitation) (list.distinctBy { it.channelId } + list).distinctBy { it.id }.take(15) else list
                }
            if (videos.isEmpty()) return@item
            Column {
                com.durus.app.ui.components.SectionTitle(section.title.get(), boxed = true,
                    leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.Event) })
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(videos, key = { "fr" + it.id }) { v ->
                        com.durus.app.ui.components.VideoCard(v.title, whoSays(v.channelId), v.thumbnail, progress[v.id], v.durationSec,
                            width = 220.dp, date = v.publishedAt, item = v.toQueueItem()) { scope.launch { play.playVideo(v) } }
                    }
                }
            }
        }
    }
}

/** On Home, who speaks (the scholar's short name), not the channel's Arabic name; nothing if unknown. */
fun whoSays(channelId: String): String =
    com.durus.app.core.AppGraph.catalog.channels.value.firstOrNull { it.id == channelId }?.dedicatedTo
        ?.let { com.durus.app.ui.components.scholarShort(it) } ?: ""
