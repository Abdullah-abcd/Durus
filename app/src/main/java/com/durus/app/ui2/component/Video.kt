package com.durus.app.ui2.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.durus.app.R
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.data.RawTitle
import com.durus.app.ui2.design.OnPicture
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type

/** All a card shows, ready to draw: titles translated, progress read. Made by the ViewModel, never by the card (I10). */
@Immutable
data class VideoUi(
    val id: String,
    val title: String,
    val scholar: String,
    val durationSec: Long,
    val titleAr: String? = null,
    /** For the picture when there is none: his name on green. */
    val scholarAr: String? = null,
    /** Tried one after the other. */
    val images: List<String> = youtubeImages(id),
    /** Class V of the ranking: the scholar is filmed. */
    val scholarSeen: Boolean = false,
    /** 0 to 1. */
    val progress: Float = 0f,
    val done: Boolean = false,
    /** Offline, and not in the phone: grey, with the crossed cloud. */
    val needsNetwork: Boolean = false,
    val kept: Boolean = false,
    /** What [title] and [titleAr] were made from, to make them again when a translation arrives. */
    val names: RawTitle? = null,
)

/** hq and mq always exist; the 4:3 bands of hq go away in the 16:9 frame. */
fun youtubeImages(id: String) = com.durus.core.catalog.ExtractId.videoOf(id).let { listOf("https://i.ytimg.com/vi/$it/hqdefault.jpg", "https://i.ytimg.com/vi/$it/mqdefault.jpg") }

/** « 45 s », « 9 min », « 1 h 33 ». Western digits in every language. */
@Composable
fun durationText(seconds: Long): String {
    val minutes = (seconds + 30) / 60
    return when {
        seconds < 60 -> stringResource(R.string.ui2_seconds, seconds.toString())
        minutes < 60 -> stringResource(R.string.ui2_minutes, minutes.toString())
        else -> stringResource(R.string.ui2_hours, (minutes / 60).toString(), (minutes % 60).toString().padStart(2, '0'))
    }
}

private val grey = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * The picture, in a place kept from the first frame (nothing jumps when it arrives). [big]: the label « On voit le savant » in full;
 * with a very large text, a band of 96 dp.
 */
@Composable
fun VideoThumb(video: VideoUi, modifier: Modifier = Modifier, big: Boolean = false, badges: Boolean = true, shape: Shape = if (big) Radius.card else Radius.button, length: String? = null) {
    val c = Durus.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var attempt by remember(video.id) { mutableIntStateOf(0) }
    val url = video.images.getOrNull(attempt)
    Box(
        modifier.then(if (big && Durus.textSize.isHuge) Modifier.fillMaxWidth().height(96.dp) else Modifier.aspectRatio(16f / 9f)).clip(shape)
            .background(if (url == null) c.seal else OnPicture.empty)
            .drawWithContent {
                drawContent()
                if (badges && !video.done && video.progress > 0.02f) {
                    val w = size.width * video.progress.coerceAtMost(1f); val h = 4.dp.toPx()
                    drawRect(c.amber, Offset(if (rtl) size.width - w else 0f, size.height - h), Size(w, h))
                }
            },
    ) {
        if (url != null) AsyncImage(
            url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = if (video.needsNetwork) 0.5f else 1f,
            colorFilter = if (video.needsNetwork) grey else null, onError = { attempt++ },
        ) else if (video.scholarAr != null) Text(
            video.scholarAr, Modifier.align(if (big) Alignment.Center else BiasAlignment(0f, -0.7f)) /* above the badges */.padding(horizontal = 8.dp), color = c.onSeal,
            style = Type.calligraphy(if (big) 28 else 14), maxLines = if (big) 2 else 1, overflow = TextOverflow.Ellipsis,
        )
        if (!badges) return@Box
        when {
            video.needsNetwork -> Badge(Alignment.TopStart, OnPicture.veil, OnPicture.text, DurusIcons.CloudOff, stringResource(R.string.ui2_needs_network))
            video.scholarSeen && url != null -> stringResource(R.string.ui2_scholar_seen).let {
                if (big) Badge(Alignment.TopStart, c.amber, c.onAmber, DurusIcons.Eye, null, it) else Badge(Alignment.TopStart, c.amber, c.onAmber, DurusIcons.Eye, it)
            }
        }
        if (video.done) Badge(Alignment.BottomStart, c.success, c.onSuccess, DurusIcons.Check, stringResource(R.string.ui2_seen))
        if (video.durationSec > 0) Badge(Alignment.BottomEnd, OnPicture.veil, OnPicture.text, text = length ?: durationText(video.durationSec))
    }
}

@Composable
private fun BoxScope.Badge(place: Alignment, background: Color, color: Color, icon: ImageVector? = null, label: String? = null, text: String? = null) = Row(
    Modifier.align(place).padding(6.dp).background(background, Radius.badge).heightIn(min = 24.dp)
        .padding(horizontal = if (text == null) 5.dp else 8.dp, vertical = 2.dp)
        .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
    horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalAlignment = Alignment.CenterVertically,
) {
    if (icon != null) Icon(icon, null, Modifier.size(15.dp), tint = color)
    if (text != null) Text(text, color = color, style = Type.tiny, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** The whole width; on a phone lying on its side, no higher than the screen. */
@Composable
fun Modifier.bigPicture(): Modifier {
    val screen = LocalConfiguration.current
    val low = screen.screenHeightDp < 600 && screen.screenWidthDp > screen.screenHeightDp
    return (if (low) widthIn(max = (screen.screenHeightDp * 0.85f).dp) else this).fillMaxWidth()
}

/** The big card: picture, French title, Arabic title, scholar. [below]: the buttons of the screen. */
@Composable
fun VideoCard(
    video: VideoUi, onClick: () -> Unit, modifier: Modifier = Modifier, onScholar: (() -> Unit)? = null, length: String? = null, below: @Composable () -> Unit = {},
) = Column(modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().clip(Radius.card).clickable(role = Role.Button, onClick = onClick)) {
        VideoThumb(video, Modifier.align(Alignment.CenterHorizontally).bigPicture(), big = true, length = length)
        Text(sameOrder(video.title), Modifier.padding(top = 14.dp), style = Type.title)
        video.titleAr?.let { ArabicText(it, latinSize = 14) }
    }
    ScholarLine(video.scholar, onScholar)
    below()
}

@Composable
fun ScholarLine(name: String, onClick: (() -> Unit)?, modifier: Modifier = Modifier) = Row(
    modifier.clip(Radius.button).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
        .heightIn(min = Space.touch).padding(end = Space.s),
    horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically,
) {
    Text(sameOrder(name), Modifier.weight(1f, fill = false), style = Type.chip)
    if (onClick != null) Icon(DurusIcons.Right, null, Modifier.size(16.dp), tint = Durus.colors.text2)
}

/** A line of a list. [trailing]: one [InkIconButton] at most. With a very large text the picture goes above. */
@Composable
fun VideoRow(video: VideoUi, onClick: () -> Unit, modifier: Modifier = Modifier, thumb: Dp = 108.dp, trailing: @Composable () -> Unit = {}) {
    val words: @Composable (Modifier) -> Unit = { m ->
        val huge = Durus.textSize.isHuge
        Column(m) {
            Text(sameOrder(video.title), style = Type.strong, maxLines = if (huge) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
            Text(sameOrder(video.scholar), color = Durus.colors.text2, style = Type.small, maxLines = if (huge) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
        }
    }
    if (Durus.textSize.isHuge) Column(modifier.fillMaxWidth().padding(vertical = Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VideoThumb(video, Modifier.width(140.dp).clip(Radius.button).clickable(role = Role.Button, onClickLabel = video.title, onClick = onClick))
            Spacer(Modifier.weight(1f))
            trailing()
        }
        words(Modifier.fillMaxWidth().heightIn(min = Space.touch).clickable(role = Role.Button, onClick = onClick))
    } else Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = 64.dp).padding(vertical = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
        ) {
            VideoThumb(video, Modifier.width(thumb))
            words(Modifier.weight(1f))
        }
        trailing()
    }
}
