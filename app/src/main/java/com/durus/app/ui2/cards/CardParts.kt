package com.durus.app.ui2.cards

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.durus.app.R
import com.durus.app.ui2.component.youtubeImages
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.OnPicture
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.design.pressScale
import com.durus.core.words.ArabicForm
import com.durus.core.words.SubtitleWords

/** « Sens possible », « depuis la vidéo »… */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) = Row(
    modifier.background(Durus.colors.surface2, Radius.badge).heightIn(min = 24.dp).padding(horizontal = Space.s, vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalAlignment = Alignment.CenterVertically,
) {
    if (icon != null) Icon(icon, null, Modifier.size(15.dp), tint = Durus.colors.text2)
    Text(text, color = Durus.colors.text2, style = Type.tiny)
}

/** Arabic in the middle of the screen. */
@Composable
fun BigArabic(text: String, size: Int, modifier: Modifier = Modifier, color: Color = Durus.colors.text) =
    Text(text, modifier.fillMaxWidth(), color = color, style = Type.arabic(1).copy(fontSize = size.sp2, lineHeight = (size * 1.65f).sp2, textAlign = TextAlign.Center))

private val Int.sp2 get() = androidx.compose.ui.unit.TextUnit(toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
private val Float.sp2 get() = androidx.compose.ui.unit.TextUnit(this, androidx.compose.ui.unit.TextUnitType.Sp)

/** Where [word] is in [sentence]: exactly as written, else the same letters without the vowels. */
fun wordRange(sentence: String, word: String): IntRange? {
    val words = SubtitleWords.words(sentence)
    val found = words.firstOrNull { it.text == word } ?: ArabicForm.of(word).let { bare -> words.firstOrNull { bare.isNotEmpty() && ArabicForm.of(it.text) == bare } }
    return found?.let { it.start until it.end }
}

/** The whole sentence, its new word underlined in amber. A long one is smaller: it stays on the screen. */
@Composable
fun SentenceText(sentence: String, word: String?, size: Int, modifier: Modifier = Modifier, onWord: (() -> Unit)? = null) {
    val range = remember(sentence, word) { word?.let { wordRange(sentence, it) } }
    val huge = Durus.textSize.isHuge
    val fit = (when { sentence.length > 130 -> size - 8; sentence.length > 70 -> size - 4; else -> size }).let { if (huge) minOf(it, 21) else it }.coerceAtLeast(17)
    val amber = Durus.colors.amber
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val tapped by rememberUpdatedState(onWord)
    Text(
        sentence,
        modifier.fillMaxWidth()
            .drawBehind {
                val l = layout ?: return@drawBehind
                if (range == null || range.last >= l.layoutInput.text.length) return@drawBehind
                for (line in l.getLineForOffset(range.first)..l.getLineForOffset(range.last)) {
                    val boxes = (maxOf(range.first, l.getLineStart(line))..minOf(range.last, l.getLineEnd(line) - 1)).map(l::getBoundingBox).filter { it.width > 0 }
                    if (boxes.isEmpty()) continue
                    val left = boxes.minOf { it.left }; val right = boxes.maxOf { it.right }
                    val y = minOf(l.getLineBaseline(line) + l.layoutInput.style.fontSize.toPx() * 0.48f, l.getLineBottom(line) - 3.dp.toPx())
                    drawRoundRect(amber, Offset(left, y), Size(right - left, 3.dp.toPx()), CornerRadius(2.dp.toPx()))
                }
            }
            .then(if (onWord == null || range == null) Modifier else Modifier.pointerInput(range) {
                // « Voir le sens » does the same: this is one more way, not a button to announce.
                detectTapGestures { at -> layout?.getOffsetForPosition(at)?.let { if (it in range.first..range.last + 1) tapped?.invoke() } }
            }),
        style = Type.arabic(1).copy(fontSize = fit.sp2, lineHeight = (fit * 1.75f).sp2, textAlign = TextAlign.Center),
        onTextLayout = { layout = it }, color = Durus.colors.text,
    )
}

/** The picture of the lesson; without one, the name of the scholar on green, or the green alone. */
@Composable
fun CardPicture(videoId: String, imagePath: String?, scholarAr: String?, modifier: Modifier, small: Boolean = false, images: List<String> = remember(videoId, imagePath) { listOfNotNull(imagePath) + if (videoId.isBlank()) emptyList() else youtubeImages(videoId) }) {
    val c = Durus.colors
    var attempt by remember(images) { mutableIntStateOf(0) }
    val url = images.getOrNull(attempt)
    Box(modifier.clip(if (small) Radius.tile else Radius.card).background(if (url == null) c.seal else OnPicture.empty), contentAlignment = Alignment.Center) {
        if (url != null) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, onError = { attempt++ })
        else if (scholarAr != null) Text(scholarAr, Modifier.padding(horizontal = Space.m), color = c.onSeal, style = Type.calligraphy(if (small || Durus.textSize.isHuge) 16 else 28), maxLines = 2, overflow = TextOverflow.Ellipsis)
        else Icon(DurusIcons.Words, null, Modifier.size(if (small) 28.dp else 40.dp), tint = c.onSeal.copy(alpha = 0.7f))
    }
}

/** « Lent » · « Réécouter » · « En boucle ». [main]: the size of the amber button, 72 dp in front and 56 behind. */
@Composable
fun SoundButtons(sound: SoundUi, main: Dp, onSlow: () -> Unit, onReplay: () -> Unit, onLoop: () -> Unit, modifier: Modifier = Modifier) {
    val on = stringResource(R.string.ui2_cards_on); val off = stringResource(R.string.ui2_cards_off)
    val slowly: @Composable (Modifier) -> Unit = { m ->
        Choice(stringResource(R.string.ui2_cards_slow), sound.slow, if (sound.slow) on else off, onSlow, m) { color -> Text(stringResource(R.string.ui2_cards_slow_x), Modifier.clearAndSetSemantics { }, color = color, style = fixed(Type.tiny)) }
    }
    val again: @Composable () -> Unit = { Replay(sound, main, onReplay, Modifier.widthIn(min = main + 36.dp)) }
    val looped: @Composable (Modifier) -> Unit = { m -> Choice(stringResource(R.string.ui2_cards_loop), sound.loop, if (sound.loop) on else off, onLoop, m) { color -> Icon(DurusIcons.Repeat, null, Modifier.size(22.dp), tint = color) } }
    // Very big letters: three names do not fit on one line.
    if (Durus.textSize.isHuge) Column(modifier.widthIn(max = 420.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        again(); Row { slowly(Modifier.weight(1f)); looped(Modifier.weight(1f)) }
    } else Row(modifier.widthIn(max = 420.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { slowly(Modifier.weight(1f)); again(); looped(Modifier.weight(1f)) }
}

/** Inside a round button the text does not grow: its name is written under it. */
@Composable
private fun fixed(style: androidx.compose.ui.text.TextStyle) = with(androidx.compose.ui.platform.LocalDensity.current) { style.copy(fontSize = 13.dp.toSp(), lineHeight = 18.dp.toSp()) }

@Composable
private fun Choice(label: String, chosen: Boolean, state: String, onClick: () -> Unit, modifier: Modifier, inside: @Composable (Color) -> Unit) {
    val c = Durus.colors
    val touch = remember { MutableInteractionSource() }
    Column(
        modifier.pressScale(touch).clip(Radius.button).toggleable(chosen, touch, ripple(), role = Role.Switch) { onClick() }.semantics { stateDescription = state }.padding(vertical = Space.xs),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(52.dp).background(if (chosen) c.text else Color.Transparent, Radius.pill).border(1.5.dp, if (chosen) c.text else c.line, Radius.pill),
            contentAlignment = Alignment.Center,
        ) { inside(if (chosen) c.background else c.text2) }
        Text(label, color = if (chosen) c.text else c.text2, style = Type.tiny, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Replay(sound: SoundUi, size: Dp, onClick: () -> Unit, modifier: Modifier) {
    val c = Durus.colors
    val touch = remember { MutableInteractionSource() }
    val waiting = sound.step == SoundStep.WAITING
    val playing = sound.step == SoundStep.PLAYING
    // Waiting: the edge breathes. Never a wheel.
    val breath = if (waiting && !Durus.reducedMotion) rememberInfiniteTransition(label = "wait").animateFloat(0.25f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "wait") else null
    Column(
        modifier.pressScale(touch).clip(Radius.tile).clickable(touch, ripple(), role = Role.Button, onClick = onClick).padding(vertical = Space.xs),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(size + 12.dp).drawBehind {
                if (waiting || playing) drawCircle(c.amber.copy(alpha = breath?.value ?: 1f), this.size.minDimension / 2 - 1.5.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
            }.padding(6.dp).background(c.amber, Radius.pill),
            contentAlignment = Alignment.Center,
        ) { Icon(DurusIcons.Sound, null, Modifier.size(size * 0.42f), tint = c.onAmber) }
        Text(stringResource(R.string.ui2_cards_replay), color = c.text, style = Type.tiny, textAlign = TextAlign.Center)
    }
}

/** One line under the buttons, always at its place: nothing jumps when it changes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundLine(sound: SoundUi, help: Boolean, onPhone: () -> Unit, modifier: Modifier = Modifier) {
    val c = Durus.colors
    val text = when {
        sound.step == SoundStep.FAILED -> stringResource(R.string.ui2_cards_sound_failed)
        sound.phone -> stringResource(R.string.ui2_cards_phone_voice)
        help -> stringResource(R.string.ui2_cards_loop_help)
        sound.step == SoundStep.WAITING -> stringResource(R.string.ui2_cards_coming)
        sound.step == SoundStep.SILENCE -> stringResource(R.string.ui2_cards_repeat, sound.round.toString(), CardSound.ROUNDS.toString())
        sound.loop -> stringResource(R.string.ui2_cards_listen, sound.round.toString(), CardSound.ROUNDS.toString())
        else -> null
    }
    FlowRow(
        modifier.fillMaxWidth().heightIn(min = 32.dp), horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (text != null) Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = c.text, style = Type.tiny, textAlign = TextAlign.Center)
        if (sound.step == SoundStep.FAILED && sound.phoneExists) PhoneVoiceButton(onPhone)
        else if (!sound.phone && sound.clip?.inPhone == false) Tag(stringResource(R.string.ui2_cards_from_video), icon = DurusIcons.Cloud)
    }
}

/** Case 3 of the sound: the card stays whole, with one short line. [offline]: say why. */
@Composable
fun NoSound(sound: SoundUi, offline: Boolean, onPhone: () -> Unit, modifier: Modifier = Modifier) = Column(
    modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs),
) {
    if (offline) Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        Icon(DurusIcons.CloudOff, null, Modifier.size(20.dp), tint = Durus.colors.text2)
        Text(stringResource(R.string.ui2_cards_no_sound), color = Durus.colors.text2, style = Type.small)
    }
    if (sound.phoneExists) PhoneVoiceButton(onPhone, sound.phone && sound.step == SoundStep.PLAYING)
}

@Composable
fun PhoneVoiceButton(onClick: () -> Unit, speaking: Boolean = false) = com.durus.app.ui2.component.InkChip(stringResource(R.string.ui2_cards_phone_voice), speaking, onClick, icon = DurusIcons.Sound, maxLines = 2)

/** The lines at the top: one per card, the present one in amber, the middle one a little bigger. */
@Composable
fun SessionLines(size: Int, done: Int, milestone: Int?, again: Boolean, label: String, modifier: Modifier = Modifier, ink: Color = Durus.colors.text) {
    val c = Durus.colors
    Row(
        modifier.widthIn(max = 210.dp).fillMaxWidth().heightIn(min = 8.dp).clearAndSetSemantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(if (size > 12) 2.dp else 4.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until size) Box(
            Modifier.weight(1f).heightIn(min = if (i + 1 == milestone) 7.dp else 4.dp)
                .background(if (i < done) ink else if (i == done && !again) c.amber else c.line, Radius.pill),
        )
    }
}
