@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.durus.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Translate
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.durus.app.player.Playback
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.ui.theme.Accent
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.durus.app.R

@Composable
fun Thumbnail(
    url: String?,
    progress: Float?,
    durationSec: Long,
    modifier: Modifier = Modifier,
    overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {},
) {
    Box(
        modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize())
        if (durationSec > 0) {
            Text(
                formatDuration(durationSec * 1000), fontSize = 11.sp, color = Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp)
            )
        }
        if (progress != null && progress > 0.01f) {
            // Gold bar with a dot at its end: easy to spot from afar, and shows exactly where you stopped.
            androidx.compose.foundation.Canvas(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(10.dp)) {
                val y = size.height - 2.dp.toPx()
                val bar = 3.dp.toPx()
                val end = size.width * progress.coerceIn(0f, 1f)
                val r = 4.5.dp.toPx()
                drawLine(Color(0x88FFFFFF), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), bar)
                drawLine(Accent, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(end, y), bar)
                val dot = androidx.compose.ui.geometry.Offset(end.coerceIn(r, size.width - r), y - 0.5f)
                drawCircle(Color(0xCC000000), r + 1.dp.toPx(), dot)
                drawCircle(Accent, r, dot)
            }
        }
        overlay()
    }
}

/**
 * A video title in the language chosen in Settings (original, French, English).
 * Shows the original until the translation arrives. Keeps a "12. " numbering in front.
 */
@Composable
fun rememberTitle(original: String): String {
    val lang by com.durus.app.data.translate.TitleTranslator.language.collectAsStateWithLifecycle()
    val map by com.durus.app.data.translate.TitleTranslator.translations.collectAsStateWithLifecycle()
    val number = androidx.compose.runtime.remember(original) { Regex("^\\d+\\. ").find(original)?.value.orEmpty() }
    val core = original.removePrefix(number)
    val retry by com.durus.app.data.translate.TitleTranslator.retry.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(core, lang, retry) { if (lang != null) com.durus.app.data.translate.TitleTranslator.request(core) }
    return if (lang == null) original else number + (map[core] ?: core)
}

/** Title in the chosen language; a tiny "translated" mark at its end when it was translated. */
@Composable
fun TitleText(original: String, maxLines: Int, fontWeight: FontWeight, lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
              fontSize: androidx.compose.ui.unit.TextUnit = 14.sp, color: Color = Color.Unspecified, minLines: Int = 1) {
    val shown = rememberTitle(original)
    val translated = shown != original
    val text = androidx.compose.ui.text.buildAnnotatedString {
        append(shown)
        if (translated) { append(" "); appendInlineContent("tr", "[tr]") }
    }
    val inline = if (!translated) emptyMap() else mapOf("tr" to androidx.compose.foundation.text.InlineTextContent(
        androidx.compose.ui.text.Placeholder(12.sp, 12.sp, androidx.compose.ui.text.PlaceholderVerticalAlign.TextCenter)
    ) {
        Icon(Icons.Filled.Translate, contentDescription = stringResource(R.string.translated),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.fillMaxSize())
    })
    Text(text, inlineContent = inline, maxLines = maxLines, minLines = minLines, overflow = TextOverflow.Ellipsis, fontSize = fontSize,
        fontWeight = fontWeight, lineHeight = lineHeight, color = color)
}

/** Big one-tap "Watch later" button drawn on a thumbnail. */
@Composable
fun androidx.compose.foundation.layout.BoxScope.WatchLaterBadge(added: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.align(Alignment.TopEnd).padding(4.dp).size(40.dp).clip(CircleShape)
            .background(Color(0xB3000000)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (added) Icons.Filled.WatchLater else Icons.Outlined.WatchLater,
            contentDescription = stringResource(if (added) R.string.remove_watch_later else R.string.add_watch_later),
            tint = if (added) Accent else Color.White
        )
    }
}

/** Keys of everything in the user's lists (likes, watch later, subscriptions, playlists). */
@Composable
fun rememberLibraryKeys(): Set<String> {
    val favs by com.durus.app.core.AppGraph.library.favorites.collectAsStateWithLifecycle()
    return androidx.compose.runtime.remember(favs) { favs.mapTo(HashSet()) { it.key } }
}

fun toggleWatchLater(item: com.durus.app.data.model.QueueItem) =
    com.durus.app.core.AppGraph.library.toggleFavorite(com.durus.app.data.model.Favorite.watchLater(item))

fun shareVideo(context: android.content.Context, videoId: String, title: String) {
    // Sharing says the user liked it: it counts for the suggestions.
    (com.durus.app.player.Playback.state.value.context?.items?.firstOrNull { it.videoId == videoId }
        ?: com.durus.app.data.model.QueueItem(videoId, title, ""))
        .let { com.durus.app.data.hub.Signals.record("share", it) }
    val text = "$title\nhttps://youtu.be/$videoId"
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_TEXT, text)
    context.startActivity(android.content.Intent.createChooser(send, null))
}

@Composable
fun VideoCard(
    title: String,
    subtitle: String,
    thumbnail: String?,
    progress: Float?,
    durationSec: Long = 0,
    width: Dp = 230.dp,
    watchLater: Boolean? = null,
    onWatchLater: () -> Unit = {},
    date: Long = 0,
    menu: List<MenuAction> = emptyList(),
    /** The video itself: adds download / watch later / share to the long-press menu. */
    item: com.durus.app.data.model.QueueItem? = null,
    onClick: () -> Unit,
) {
    // List-specific actions (separated) go last, after the usual ones.
    val menu = if (item != null) menu.filter { !it.separated } + videoMenu(item) + menu.filter { it.separated } else menu
    val original = title
    var menuOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(
        Modifier.width(width).combinedClickable(
            onClick = onClick,
            onLongClick = if (menu.isNotEmpty()) ({ menuOpen = true }) else null,
        )
    ) {
        LongPressMenu(menuOpen, menu, header = original, onDismiss = { menuOpen = false }, scholar = if (menuOpen) item?.let { scholarFor(it) } else null)
        Thumbnail(thumbnail, progress, durationSec, Modifier.fillMaxWidth()) {
            if (watchLater != null) WatchLaterBadge(watchLater, onWatchLater)
        }
        Spacer(Modifier.height(6.dp))
        TitleText(original, maxLines = 2, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
        MetaLine(subtitle, date)
    }
}

/** Thin gold scroll bar: shows where you are in a long list and how long it is. */
fun Modifier.scrollbar(state: androidx.compose.foundation.lazy.LazyListState): Modifier = drawWithContent {
    drawContent()
    val info = state.layoutInfo
    val total = info.totalItemsCount
    val visible = info.visibleItemsInfo
    if (total == 0 || visible.isEmpty() || visible.size >= total) return@drawWithContent
    val thumb = (size.height * visible.size / total).coerceAtLeast(36.dp.toPx())
    val firstSize = visible.first().size.toFloat().coerceAtLeast(1f)
    val position = state.firstVisibleItemIndex + state.firstVisibleItemScrollOffset / firstSize
    val progress = (position / (total - visible.size).coerceAtLeast(1)).coerceIn(0f, 1f)
    drawRoundRect(
        color = Accent.copy(alpha = 0.7f),
        topLeft = androidx.compose.ui.geometry.Offset(size.width - 5.dp.toPx(), progress * (size.height - thumb)),
        size = androidx.compose.ui.geometry.Size(3.dp.toPx(), thumb),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
    )
}

/** Id of the video loaded in the player (to highlight it in lists). */
@Composable
fun rememberPlayingId(): String? {
    val s by Playback.state.collectAsStateWithLifecycle()
    return s.playing?.current?.videoId
}

/** One entry of a long-press menu. */
class MenuAction(
    val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String,
    /** A thin line above this action: sets apart an action that belongs to one list (e.g. history). */
    val separated: Boolean = false,
    val onClick: () -> Unit,
)

/** The small menu opened by a long press (remove from a list, share...): rounded, with gold icons. */
@Composable
fun LongPressMenu(
    open: Boolean, items: List<MenuAction>, header: String? = null,
    /** Shows the scholar's door (tap = biography) to check who speaks before watching. */
    scholar: String? = null,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.DropdownMenu(
        expanded = open, onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        // Long titles are cut in lists: the long press shows the whole title on top of the menu
        // (and the original one under it when it was translated).
        if (header != null) {
            val shown = rememberTitle(header)
            Column(Modifier.widthIn(max = 300.dp).padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 8.dp)) {
                Text(shown, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
                if (shown != header) Text(header, fontSize = 13.sp, lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            val nav = com.durus.app.ui.navigation.LocalNav.current
            if (scholar != null && nav != null) Box(Modifier.padding(start = 18.dp, bottom = 8.dp)) {
                com.durus.app.ui.scholar.ScholarMedallion(scholar, nav, width = 30.dp)
            }
            androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 12.dp))
        }
        items.forEach { a ->
            if (a.separated) androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(a.label, fontSize = 15.sp) },
                leadingIcon = { Icon(a.icon, contentDescription = null, tint = Accent) },
                onClick = { onDismiss(); a.onClick() },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 4.dp),
            )
        }
    }
}

/** Short age of a video: "today", "3 d", "2 w", "5 mo", "1 y" (always fits, in every language). */
@Composable
fun shortAge(date: Long): String {
    if (date <= 0) return ""
    val days = ((System.currentTimeMillis() - date) / 86_400_000L).coerceAtLeast(0)
    return when {
        days < 1 -> stringResource(R.string.age_today)
        days < 7 -> stringResource(R.string.age_days, days.toInt())
        days < 30 -> stringResource(R.string.age_weeks, (days / 7).toInt())
        days < 365 -> stringResource(R.string.age_months, (days / 30).toInt())
        else -> stringResource(R.string.age_years, (days / 365).toInt())
    }
}

/** Channel name (shortened if needed) + age that is always visible. */
@Composable
fun MetaLine(subtitle: String, date: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f, fill = false))
        val age = shortAge(date)
        if (age.isNotEmpty()) Text(" · $age", maxLines = 1, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Background of a home section: a soft rounded block, slightly different from the page. */
@Composable
fun sectionColor(): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) Color(0xFF161613) else Color(0xFFF1EBDD)
}

fun Modifier.sectionTop(color: Color) = this.padding(start = 8.dp, end = 8.dp, top = 10.dp)
    .background(color, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))

fun Modifier.sectionBottom(color: Color) = this.padding(horizontal = 8.dp)
    .background(color, RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
    .padding(bottom = 14.dp)

/** Subscribe / Subscribed: visible but compact. */
@Composable
fun SubscribeButton(subscribed: Boolean, onClick: () -> Unit) {
    val pad = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp)
    val mod = Modifier.padding(start = 12.dp).height(32.dp).widthIn(min = 96.dp)
    // Text centred exactly in the button (the default line height pushed it down).
    val style = androidx.compose.ui.text.TextStyle(
        fontSize = 12.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold,
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
            androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
            androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
        ),
    )
    if (subscribed) androidx.compose.material3.OutlinedButton(onClick = onClick, contentPadding = pad, modifier = mod) {
        Text(stringResource(R.string.subscribed), style = style, maxLines = 1)
    } else androidx.compose.material3.Button(onClick = onClick, contentPadding = pad, modifier = mod) {
        Text(stringResource(R.string.subscribe), style = style, maxLines = 1)
    }
}

/** Mark of a real official channel (scholar's own channel, institution, government). */
@Composable
fun OfficialBadge(modifier: Modifier = Modifier) {
    Icon(
        androidx.compose.ui.res.painterResource(R.drawable.ic_official),
        contentDescription = null, tint = Color.Unspecified, modifier = modifier.padding(start = 4.dp).size(16.dp)
    )
}

/** A full-width row used in lists (channel page, playlist page, player queue). */
@Composable
fun VideoRow(
    title: String,
    subtitle: String,
    thumbnail: String?,
    progress: Float?,
    durationSec: Long,
    highlighted: Boolean = false,
    watchLater: Boolean? = null,
    onWatchLater: () -> Unit = {},
    date: Long = 0,
    menu: List<MenuAction> = emptyList(),
    item: com.durus.app.data.model.QueueItem? = null,
    onClick: () -> Unit,
) {
    // List-specific actions (separated) go last, after the usual ones.
    val menu = if (item != null) menu.filter { !it.separated } + videoMenu(item) + menu.filter { it.separated } else menu
    val original = title
    var menuOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .background(if (highlighted) Accent.copy(alpha = 0.14f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = if (menu.isNotEmpty()) ({ menuOpen = true }) else null)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LongPressMenu(menuOpen, menu, header = original, onDismiss = { menuOpen = false }, scholar = if (menuOpen) item?.let { scholarFor(it) } else null)
        Thumbnail(thumbnail, progress, durationSec, Modifier.width(150.dp)) {
            if (watchLater != null) WatchLaterBadge(watchLater, onWatchLater)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            TitleText(original, maxLines = 3, fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium)
            MetaLine(subtitle, date)
        }
    }
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    boxed: Boolean = false,
    /** A different title colour for the section of the moment (e.g. the Islamic season). */
    color: Color = Color.Unspecified,
    /** A small picture instead of the gold mark: an icon of the section, or a channel's picture. */
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val box = if (boxed) Modifier.sectionTop(sectionColor()) else Modifier.padding(top = 12.dp)
    Row(
        modifier.then(box).fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Small gold mark (or the section's own icon): easy to spot without reading.
        if (leading != null) leading()
        else Box(Modifier.size(width = 3.dp, height = 18.dp).background(Accent, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = color,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing?.invoke()
    }
}

@Composable
fun Avatar(url: String?, size: Dp = 32.dp) {
    AsyncImage(
        model = url, contentDescription = null, contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
fun MiniPlayer(state: Playback.UiState, onOpen: () -> Unit) {
    val ctx = state.playing ?: return
    val item = ctx.current ?: return
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(model = item.thumbnail, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.width(80.dp).aspectRatio(16f / 9f)
                .onGloballyPositioned { com.durus.app.ui.player.PlayerExit.mini = it.boundsInRoot() }
                // Hidden while the video is flying to this place.
                .graphicsLayer { alpha = if (com.durus.app.ui.player.PlayerExit.shot != null) 0f else 1f }
                .clip(RoundedCornerShape(6.dp)))
        Column(Modifier.weight(1f)) {
            Text(rememberTitle(item.title), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp,
                fontWeight = FontWeight.Medium)
            Text(ctx.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.loading && state.playing == state.context) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        } else {
            IconButton(onClick = { Playback.togglePlay() }) {
                Icon(if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
            }
        }
        if (ctx.index < ctx.items.lastIndex) {
            IconButton(onClick = { Playback.next() }) { Icon(Icons.Filled.SkipNext, contentDescription = null) }
        }
    }
}

fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

@Composable
fun TopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
    leading: @Composable (() -> Unit)? = null,
    badge: @Composable () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().padding(end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        leading?.let { it(); Spacer(Modifier.width(10.dp)) }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false))
            badge()
        }
        actions()
    }
}

/** "⋮" button opening a small menu (report, share...): takes no room on screen. */
@Composable
fun MoreMenu(items: List<MenuAction>) {
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more))
        }
        LongPressMenu(open, items) { open = false }
    }
}

@Composable
fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = stringResource(if (isFavorite) R.string.remove_favorite else R.string.add_favorite),
            tint = if (isFavorite) Accent else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun MoreButton(loading: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        if (loading) CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
        else TextButton(onClick = onClick) { Text(stringResource(R.string.load_more)) }
    }
}

/** "See more": opens the whole list of a row. */
@Composable
fun SeeAll(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.see_all)) }
}

@Composable
fun CenteredMessage(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

/** "Cheikh 'Abd al-'Azîz Ibn Bâz" (French / English), or his Arabic name in Arabic. */
@Composable
fun scholarLabel(name: String): String {
    if (com.durus.app.core.AppGraph.catalog.isGroup(name)) return name
    if (java.util.Locale.getDefault().language == "ar") {
        return androidx.compose.runtime.remember(name) { com.durus.app.core.AppGraph.scholars.get(name)?.nameAr } ?: name
    }
    return stringResource(R.string.scholar_prefix) + " " + name.substringBefore(" (").trim()
}

/** The scholar speaking in a video, when sure (named in the title, or his own channel). */
fun scholarFor(item: com.durus.app.data.model.QueueItem): String? {
    val catalog = com.durus.app.core.AppGraph.catalog
    val channel = catalog.channels.value.firstOrNull { it.id == item.channelId } ?: return null
    if (channel.isHaramImam) return null
    return catalog.scholarOf(
        com.durus.app.data.model.Video(item.videoId, item.title, item.channelId, item.channelName, item.publishedAt), channel)
        ?.takeIf { com.durus.app.core.AppGraph.scholars.get(it) != null }
}

/** A section's icon: thin, gold, small — recognised before reading the title. */
@Composable
fun SectionIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) =
    Icon(icon, contentDescription = null, tint = Accent, modifier = Modifier.size(20.dp))

/** Values kept in memory while the app is open, so a page comes back instantly and does not jump. */
object MemCache {
    class Entry(val at: Long, val keys: Int, val value: Any?)
    val map = com.durus.app.core.BoundedMap<String, Entry>(60)
}

/**
 * Like produceState, but the last value is kept in memory: coming back to a page shows it at once
 * (same place, nothing moves). It is loaded again when [keys] change or it is older than [ttlMs].
 */
@Composable
fun <T> rememberCached(
    key: String, initial: T, vararg keys: Any?, ttlMs: Long = 15 * 60_000L, load: suspend () -> T,
): androidx.compose.runtime.State<T> {
    @Suppress("UNCHECKED_CAST")
    val cached = MemCache.map[key]?.value as T?
    val hash = keys.toList().hashCode()
    return androidx.compose.runtime.produceState(cached ?: initial, *keys) {
        val entry = MemCache.map[key]
        val v0 = entry?.value
        // An empty result (e.g. before the catalog loaded) is always tried again.
        val notEmpty = when (v0) { null -> false; is Collection<*> -> v0.isNotEmpty(); is Map<*, *> -> v0.isNotEmpty(); else -> true }
        if (entry != null && notEmpty && entry.keys == hash && System.currentTimeMillis() - entry.at < ttlMs) return@produceState
        val v = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { load() }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // One row that could not be prepared never closes the app: it keeps what it had.
            com.durus.app.core.BackgroundErrors.note("row $key", e)
            return@produceState
        }
        MemCache.map[key] = MemCache.Entry(System.currentTimeMillis(), hash, v)
        value = v
    }
}

/** A long press on an icon shows what it does (like a tooltip), so no button is a mystery. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun Tip(label: String, content: @Composable () -> Unit) {
    androidx.compose.material3.TooltipBox(
        positionProvider = androidx.compose.material3.TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            androidx.compose.material3.Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.inverseSurface) {
                Text(label, color = MaterialTheme.colorScheme.inverseOnSurface, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        },
        state = androidx.compose.material3.rememberTooltipState(),
    ) { content() }
}

/**
 * The short name everybody knows: "Ibn Bâz", "Al-Fawzân", "Ibn 'Outheymine" (the name in brackets when
 * there is one). Two scholars with the same short name keep their first name too ("Rabî' Al-Madkhalî").
 */
fun scholarShort(name: String): String {
    if (com.durus.app.core.AppGraph.catalog.isGroup(name)) return name
    val ar = java.util.Locale.getDefault().language == "ar"
    return ScholarShort.get(name, ar)
}

private object ScholarShort {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile private var built: Map<String, String>? = null

    private fun raw(full: String, ar: Boolean): String {
        if (!ar && "(" in full) return full.substringAfter("(").substringBefore(")").trim()
        val t = full.substringBefore(" (").trim().split(Regex("\\s+"))
        if (t.size < 2) return full.trim()
        val prev = t[t.size - 2]
        val joiners = if (ar) setOf("بن", "ابن", "آل", "أبو", "أبي") else setOf("Ibn", "Ibnou", "Abou", "Âl", "Aal", "Abû", "Abu")
        return if (prev in joiners) "${if (ar && prev == "بن") "ابن" else prev} ${t.last()}" else t.last()
    }

    fun get(name: String, ar: Boolean): String {
        val key = "$ar|$name"
        cache[key]?.let { return it }
        val dir = com.durus.app.core.AppGraph.scholars
        val full = if (ar) dir.get(name)?.nameAr ?: name else name
        var short = raw(full, ar)
        // Same short name as another scholar: add his first name.
        val clash = dir.all.count { other -> other != name && raw(if (ar) dir.get(other)?.nameAr ?: other else other, ar) == short } > 0
        if (clash) short = full.substringBefore(" (").trim().split(Regex("\\s+")).first() + " " + short
        cache[key] = short
        return short
    }
}
