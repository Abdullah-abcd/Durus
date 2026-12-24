package com.durus.app.ui2.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.ui2.cards.AddCard
import com.durus.app.ui2.cards.AddUi
import com.durus.app.ui2.cards.LocalCardKit
import com.durus.app.ui2.cards.Tag
import com.durus.app.ui2.cards.WordUi
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.ErrorState
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.OfflineState
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.SecondaryButton
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.core.words.ArabicForm
import com.durus.core.words.SenseState

/**
 * Keeps a word or a whole sentence of a lesson as a card.
 *
 * For the player: pause the lesson, then compose this while it is open. [positionMs]: where the lesson is. [word]: a word touched in
 * the subtitles, as it is written there; null opens on the sentence. [onClosed]: take it away (and play again if it was playing).
 * It reads the text of the lesson by itself, writes in `user.db`, says « Gardé » in the message bar, and closes.
 */
@Composable
fun AddCardSheet(videoId: String, positionMs: Long, onClosed: () -> Unit, word: String? = null) {
    val kit = LocalCardKit.current
    val lang = answerLanguage()
    val scope = rememberCoroutineScope()
    val add = remember(kit, videoId, positionMs, word, lang) { AddCard(kit, scope, videoId, positionMs, word, lang) }
    val ui by add.state.collectAsStateWithLifecycle()
    val messages = LocalMessages.current
    val shell = LocalShell.current
    val kept = stringResource(R.string.ui2_cards_add_done); val mine = stringResource(R.string.ui2_cards_add_mine); val known = stringResource(R.string.ui2_words_now_known)

    InkSheet(stringResource(R.string.ui2_cards_add), onClosed, footer = if (ui.phase != AddUi.Phase.READY) null else { close ->
        val done = { messages.show(kept, mine) { shell.open(Route.Words) }; close() }
        Actions(ui, add.canKeepWord, onWord = { add.keepWord(done) }, onSentence = { add.keepSentence(done) }, onKnow = { add.know { messages.show(known); close() } })
    }) { close ->
        when (ui.phase) {
            AddUi.Phase.LOADING -> LoadingState()
            AddUi.Phase.NONE -> EmptyState(DurusIcons.Text, stringResource(R.string.ui2_cards_add_none), text = stringResource(R.string.ui2_cards_add_none_text), action = stringResource(R.string.ui2_close), onAction = close)
            AddUi.Phase.OFFLINE -> OfflineState(text = stringResource(R.string.ui2_cards_add_offline), action = stringResource(R.string.ui2_retry), onAction = add::load)
            AddUi.Phase.FAILED -> ErrorState(add::load)
            AddUi.Phase.READY -> Passage(ui, add, lang)
        }
    }
}

@Composable
private fun Passage(ui: AddUi, add: AddCard, lang: String) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.s)) {
    val c = Durus.colors
    val word = ui.word
    if (word != null) {
        val senses = if (lang == "fr") word.sensesFr.ifEmpty { word.sensesEn } else word.sensesEn.ifEmpty { word.sensesFr }
        WordDetail(WordUi(word.key, word.surface, senses.joinToString(" / "), word.key.takeIf { word.lemmas.isNotEmpty() && ArabicForm.of(it) != word.form }, word.senseState == SenseState.POSSIBLE))
        if (word.senseState == SenseState.MISSING) Text(stringResource(R.string.ui2_cards_add_missing), color = c.text2, style = Type.body, textAlign = TextAlign.Center)
        if (ui.known) Text(stringResource(R.string.ui2_cards_add_known), color = c.text2, style = Type.small, textAlign = TextAlign.Center)
        HorizontalDivider(Modifier.padding(vertical = Space.xs), color = c.line)
    }
    Words(ui, add::choose, small = word != null)
    when {
        ui.translation != null -> {
            Text(sameOrder(ui.translation), color = c.text2, style = Type.body, textAlign = TextAlign.Center)
            if (!ui.byPerson) Tag(stringResource(R.string.ui2_cards_auto_translation))
        }
        ui.translating -> Text(stringResource(R.string.ui2_cards_add_translating), color = c.text2, style = Type.small, textAlign = TextAlign.Center)
        else -> {
            Text(stringResource(R.string.ui2_cards_add_no_translation), color = c.text2, style = Type.small, textAlign = TextAlign.Center)
            QuietButton(stringResource(R.string.ui2_retry), add::retranslate, icon = DurusIcons.Retry)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val before: @Composable () -> Unit = { InkIconButton(DurusIcons.Right, stringResource(R.string.ui2_cards_add_before), { add.move(-1) }, Modifier.graphicsLayer { scaleX = -1f }, enabled = !ui.first) }
        val after: @Composable () -> Unit = { InkIconButton(DurusIcons.Right, stringResource(R.string.ui2_cards_add_after), { add.move(1) }, enabled = !ui.last) }
        before()
        Text(if (ui.anySense && word == null) stringResource(R.string.ui2_cards_add_touch) else "", Modifier.weight(1f), color = c.text2, style = Type.small, textAlign = TextAlign.Center)
        after()
    }
}

/** The sentence, word by word. Those whose sense is known have the amber line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Words(ui: AddUi, onWord: (Int) -> Unit, small: Boolean) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    val c = Durus.colors
    val style = Type.arabic(if (small || Durus.textSize.isHuge) 15 else 19)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
        ui.pieces.forEachIndexed { i, p ->
            if (!p.piece.isWord) { if (p.piece.text.isNotBlank()) Text(p.piece.text.trim(), color = c.text2, style = style); return@forEachIndexed }
            val on = ui.chosen == i
            Box(
                Modifier.widthIn(min = Space.touch).heightIn(min = Space.touch).clip(Radius.badge)
                    .clickable(remember { MutableInteractionSource() }, ripple(), role = Role.Button) { onWord(i) }.semantics { selected = on }
                    .drawBehind {
                        if (on) drawRoundRect(c.amber.copy(alpha = 0.25f), cornerRadius = CornerRadius(8.dp.toPx()))
                        if (p.hasSense) drawRoundRect(c.amber, Offset(5.dp.toPx(), size.height - 5.dp.toPx()), Size(size.width - 10.dp.toPx(), 3.dp.toPx()), CornerRadius(2.dp.toPx()))
                    }.padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) { Text(p.piece.text, color = c.text, style = style) }
        }
    }
}

@Composable
private fun Actions(ui: AddUi, canKeepWord: Boolean, onWord: () -> Unit, onSentence: () -> Unit, onKnow: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
    if (ui.kept) SecondaryButton(stringResource(R.string.ui2_cards_add_kept), {}, icon = DurusIcons.KeepFilled, enabled = false)
    else if (canKeepWord) PrimaryButton(stringResource(R.string.ui2_cards_add_keep), onWord, icon = DurusIcons.Keep)
    else PrimaryButton(stringResource(R.string.ui2_cards_add_sentence), onSentence, icon = DurusIcons.Keep, enabled = ui.translation != null)
    if (ui.word != null && !ui.known) QuietButton(stringResource(R.string.ui2_words_i_know), onKnow)
}
