package com.durus.app.ui2.cards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.Motion
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.core.cards.Card
import com.durus.core.cards.CardFace
import com.durus.core.cards.CardState
import com.durus.core.words.SenseState

/*
 * « 2 Serré », the layout of the card the owner approved (docs/refonte/CARTE-VALIDEE.md, maquettes-10/v5).
 * Two blocks almost touching, the picture tucked into the first one. The front is the back with things
 * not shown: everything has the same place on both, nothing moves when the answer comes.
 */

/** His settings of the picture: 16 % cut off the width, 12 % off the height, corners 30 %. */
private const val KEPT_WIDTH = 0.84f
private const val KEPT_HEIGHT = 0.88f
private const val PICTURE_RATIO = 16f / 9f * KEPT_WIDTH / KEPT_HEIGHT
private const val CORNERS = 0.30f

/** The green of the word learnt, everywhere it is; [fresh] is that of a new word, a little lighter and stronger. */
private data class Greens(val word: Color, val fresh: Color, val onFresh: Color)

@Composable
private fun greens() = if (Durus.colors.isDark) Greens(Color(0xFF4ED08B), Color(0xFF62E79C), Color(0xFF06140C))
else Greens(Color(0xFF0B7A45), Color(0xFF078A48), Color.White)

/** The sizes of the mockup, by the height there is. */
private class Sizes(
    val slot: Dp, val top: Dp, val bottom: Dp, val foot: Dp, val tuck: Dp,
    val word: Int, val sense: Int, val sentence: Int, val translation: Int,
)

private val Large = Sizes(80.dp, 122.dp, 217.dp, 44.dp, 16.dp, 54, 17, 29, 17)
private val Medium = Sizes(68.dp, 108.dp, 195.dp, 40.dp, 14.dp, 48, 16, 26, 16)
private val Small = Sizes(50.dp, 94.dp, 181.dp, 34.dp, 12.dp, 42, 15, 24, 15)

private val GAP = 3.dp
private val RING = 3.dp

private fun sizesFor(space: Dp) = when {
    space >= 470.dp -> Large
    space >= 418.dp -> Medium
    else -> Small
}

/**
 * One card, at least [space] high. [onPicture]: the passage again, by a touch on the picture.
 * [onWord]: a touch on the word in the sentence, in front.
 */
@Composable
fun SerreCard(ui: CardsUi, lang: String, hearable: Boolean, space: Dp, onPicture: (() -> Unit)?, onWord: (() -> Unit)?, modifier: Modifier = Modifier) {
    val card = ui.card ?: return
    val s = sizesFor(space)
    val open = ui.open
    val new = card.state == CardState.NEW
    val alone = card.face == CardFace.WORD_ONLY
    // Pure listening: what is written would give the answer away, it comes with it.
    val written = open || ui.show.sentence || !hearable
    Layout(
        content = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                if (ui.show.image) Picture(card, ui.scholarAr, s, onPicture)
            }
            if (card.isPhrase && !alone) Block(s.top + GAP + s.bottom, top = true, bottom = true, new, s.tuck) { Phrase(card, ui, s, written) }
            else {
                Block(s.top, top = true, bottom = false, new, s.tuck) { Word(card, lang, s, open, written || alone) }
                Block(s.bottom, top = false, bottom = true, new) { if (!alone) Sentence(card, lang, ui, s, written, onWord) }
            }
            if (card.isPhrase && !alone) Box(Modifier)
            Foot(card, s, open)
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val full = Constraints(minWidth = width, maxWidth = width)
        val merged = card.isPhrase && !alone
        val first = measurables[1].measure(full)
        val second = if (merged) null else measurables[2].measure(full)
        val foot = measurables.last().measure(full)
        val gap = if (second == null) 0 else GAP.roundToPx()
        val rest = first.height + gap + (second?.height ?: 0) + foot.height
        // The same empty room above and below; above, never less than the place of the picture.
        val slot = maxOf(s.slot.roundToPx(), (constraints.minHeight - rest) / 2)
        val tuck = s.tuck.roundToPx()
        val picture = measurables[0].measure(Constraints(minWidth = width, maxWidth = width, maxHeight = slot + tuck - 4.dp.roundToPx()))
        layout(width, maxOf(constraints.minHeight, slot + rest)) {
            first.place(0, slot)
            second?.place(0, slot + first.height + gap)
            foot.place(0, slot + first.height + gap + (second?.height ?: 0))
            picture.place(0, slot + tuck - picture.height, zIndex = 1f)
        }
    }
}

@Composable
private fun Picture(card: Card, scholarAr: String?, s: Sizes, onClick: (() -> Unit)?) = BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
    val height = min(min(maxHeight - RING, maxWidth / PICTURE_RATIO), if (Durus.textSize.isHuge) 96.dp else 128.dp)
    val corner = height * CORNERS / 2
    val label = stringResource(R.string.ui2_cards_replay)
    Box(
        Modifier.testTag("card_picture").background(Durus.colors.background, RoundedCornerShape(corner + RING)).padding(RING)
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onClick).semantics { contentDescription = label }),
    ) {
        CardPicture(
            card.videoId, card.imagePath, scholarAr, Modifier.size(height * PICTURE_RATIO, height),
            small = height < 100.dp, shape = RoundedCornerShape(corner), zoom = 1f / KEPT_HEIGHT,
        )
    }
}

@Composable
private fun Block(height: Dp, top: Boolean, bottom: Boolean, new: Boolean, tuck: Dp? = null, content: @Composable () -> Unit) {
    val big = 22.dp
    val little = 8.dp
    val shape = RoundedCornerShape(topStart = if (top) big else little, topEnd = if (top) big else little, bottomStart = if (bottom) big else little, bottomEnd = if (bottom) big else little)
    val green = greens()
    Box(
        Modifier.fillMaxWidth().heightIn(min = height).background(Durus.colors.surface, shape)
            .then(if (new) Modifier.border(1.dp, green.fresh.copy(alpha = 0.5f), shape) else Modifier),
    ) {
        Box(Modifier.align(Alignment.Center).fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = tuck ?: 6.dp, bottom = if (tuck == null) 6.dp else 0.dp), contentAlignment = Alignment.Center) { content() }
        // Over the first block, under the picture, in its corner.
        if (new && top) Text(
            stringResource(R.string.ui2_serre_new),
            Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 6.dp).background(green.fresh, RoundedCornerShape(9.dp)).padding(horizontal = 9.dp),
            color = green.onFresh, style = Type.tiny.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
        )
    }
}

/** There, at its place, but not yet for the eyes nor for TalkBack. */
@Composable
private fun Modifier.later(shown: Boolean): Modifier {
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(if (shown && !Durus.reducedMotion) Motion.PRESS else 0), label = "later")
    return if (shown) alpha(alpha) else alpha(0f).clearAndSetSemantics { }
}

/** The big word, and what it means. */
@Composable
private fun Word(card: Card, lang: String, s: Sizes, open: Boolean, written: Boolean) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    val green = greens()
    val size = if (Durus.textSize.isHuge) 30 else if (card.surface.length > 14) s.word - 12 else s.word
    Text(
        card.surface, Modifier.fillMaxWidth().later(written), color = green.word,
        style = Type.arabic(1).copy(fontSize = size.sp, lineHeight = (size * 1.35f).sp, textAlign = TextAlign.Center),
    )
    Text(
        sameOrder(card.sense(lang)), Modifier.later(open).semantics { liveRegion = LiveRegionMode.Polite },
        color = green.word, style = Type.body.copy(fontSize = s.sense.sp, lineHeight = (s.sense * 1.4f).sp), textAlign = TextAlign.Center,
    )
}

private fun fit(text: String, size: Int, huge: Boolean): Int =
    (when { text.length > 130 -> size - 8; text.length > 70 -> size - 4; else -> size }).let { if (huge) minOf(it, 21) else it }.coerceAtLeast(17)

/** The sentence, its word in green; then its translation. */
@Composable
private fun Sentence(card: Card, lang: String, ui: CardsUi, s: Sizes, written: Boolean, onWord: (() -> Unit)?) = Column(
    Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs),
) {
    val green = greens()
    val range = remember(card.sentenceAr, card.surface) { wordRange(card.sentenceAr, card.surface) }
    ArabicSentence(card.sentenceAr, range, fit(card.sentenceAr, s.sentence, Durus.textSize.isHuge), written, onWord)
    card.sentenceTr?.takeIf { it.isNotBlank() }?.let { translation ->
        val text = sameOrder(translation)
        val marked = remember(text, card.senseFr, card.senseEn, lang, green.word) { marked(text, card.sense(lang), green.word) }
        Text(
            marked, Modifier.later(ui.open), color = Durus.colors.text2,
            style = Type.body.copy(fontSize = s.translation.sp, lineHeight = (s.translation * 1.45f).sp), textAlign = TextAlign.Center,
        )
        if (!ui.byPerson) Automatic(ui.open)
    }
}

/** « Garder la phrase »: the sentence itself is what is asked, both blocks are one. */
@Composable
private fun Phrase(card: Card, ui: CardsUi, s: Sizes, written: Boolean) = Column(
    Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.m),
) {
    ArabicSentence(card.sentenceAr, null, fit(card.sentenceAr, s.sentence, Durus.textSize.isHuge), written, null)
    card.sentenceTr?.takeIf { it.isNotBlank() }?.let {
        Text(
            sameOrder(it), Modifier.later(ui.open).semantics { liveRegion = LiveRegionMode.Polite },
            style = if (it.length > 90) Type.strong else Type.title, textAlign = TextAlign.Center,
        )
        if (!ui.byPerson) Automatic(ui.open)
    }
}

@Composable
private fun Automatic(shown: Boolean) =
    Text(stringResource(R.string.ui2_cards_auto_translation), Modifier.later(shown), color = Durus.colors.text2, style = Type.tiny, textAlign = TextAlign.Center)

@Composable
private fun ArabicSentence(sentence: String, range: IntRange?, size: Int, shown: Boolean, onWord: (() -> Unit)?) {
    val green = greens().word
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val tapped by rememberUpdatedState(onWord)
    val text = remember(sentence, range, green) {
        buildAnnotatedString {
            append(sentence)
            if (range != null && range.last < sentence.length) addStyle(SpanStyle(color = green), range.first, range.last + 1)
        }
    }
    Text(
        text,
        Modifier.fillMaxWidth().later(shown).then(
            if (onWord == null || range == null) Modifier else Modifier.pointerInput(range) {
                // « Voir le sens » does the same: this is one more way, not a button to announce.
                detectTapGestures { at -> layout?.getOffsetForPosition(at)?.let { if (it in range.first..range.last + 1) tapped?.invoke() } }
            },
        ),
        style = Type.arabic(1).copy(fontSize = size.sp, lineHeight = (size * 1.62f).sp, textAlign = TextAlign.Center),
        onTextLayout = { layout = it }, color = Durus.colors.text,
    )
}

private val ARTICLES = Regex("^(?:(?:un|une|le|la|les|des|du|a|an|the|to) |l[’'])", RegexOption.IGNORE_CASE)

/** [translation] with the meaning of the word in [color], only where it is written as such: nothing is guessed. */
internal fun marked(translation: String, sense: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(translation)
    val found = sense.split(',', '/', ';').asSequence().map { it.trim().replace(ARTICLES, "") }.filter { it.length > 1 }
        .mapNotNull { Regex("(?<![\\p{L}\\p{M}])" + Regex.escape(it) + "(?![\\p{L}\\p{M}])", RegexOption.IGNORE_CASE).find(translation) }.firstOrNull()
    if (found != null) addStyle(SpanStyle(color = color), found.range.first, found.range.last + 1)
}

/** Under the blocks: where the word comes from, and whether its meaning is sure. Its place is kept without them. */
@Composable
private fun Foot(card: Card, s: Sizes, open: Boolean) = Column(
    Modifier.fillMaxWidth().heightIn(min = s.foot).later(open).padding(start = 14.dp, end = 14.dp, top = Space.xs),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
) {
    if (card.isPhrase) return@Column
    origin(card)?.let {
        Text(stringResource(R.string.ui2_serre_note), color = greens().word, style = Type.tiny.copy(fontSize = 11.sp, lineHeight = 15.sp))
        Text(stringResource(R.string.ui2_words_from, "\u2068$it\u2069"), color = Durus.colors.text2, style = Type.tiny.copy(fontWeight = FontWeight.Normal), textAlign = TextAlign.Center)
    }
    if (card.senseState == SenseState.POSSIBLE) Text(stringResource(R.string.ui2_words_possible), color = Durus.colors.text2, style = Type.tiny, textAlign = TextAlign.Center)
}
