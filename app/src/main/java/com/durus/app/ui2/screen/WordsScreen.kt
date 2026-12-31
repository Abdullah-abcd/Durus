package com.durus.app.ui2.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.durus.app.R
import com.durus.app.ui2.cards.BigArabic
import com.durus.app.ui2.cards.LocalCardKit
import com.durus.app.ui2.cards.Tag
import com.durus.app.ui2.cards.WordUi
import com.durus.app.ui2.cards.WordsModel
import com.durus.app.ui2.cards.WordsUi
import com.durus.app.ui2.component.ArabicText
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.ErrorState
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.LocalMessages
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
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.Tab
import com.durus.app.ui2.nav.part

/** The tab Mots: the cards of the evening, then the words, the newest first. Never a number of cards « en retard ». */
@Composable
fun WordsScreen() {
    val kit = LocalCardKit.current
    val lang = answerLanguage()
    val model: WordsModel = viewModel(factory = viewModelFactory { initializer { WordsModel(kit, lang) } })
    val ui by model.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }
    val shell = LocalShell.current
    val messages = LocalMessages.current
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var allKnown by rememberSaveable { mutableStateOf(false) }

    val undo = stringResource(R.string.ui2_words_undo)
    val nowKnown = stringResource(R.string.ui2_words_now_known); val back = stringResource(R.string.ui2_words_back_to_learn)
    val know: (WordUi) -> Unit = { w -> model.know(w) { messages.show(nowKnown, undo, it) } }

    ScreenFrame(stringResource(R.string.ui2_words), tab = Tab.WORDS) {
        when (ui.phase) {
            WordsUi.Phase.LOADING -> part("loading") { LoadingState() }
            WordsUi.Phase.FAILED -> part("failed") { ErrorState(model::retry) }
            WordsUi.Phase.READY -> {
                if (ui.learn.isEmpty() && ui.known.isEmpty()) {
                    part("empty") { EmptyState(DurusIcons.Words, stringResource(R.string.ui2_words_empty), action = stringResource(R.string.ui2_words_see_lesson), onAction = { shell.open(Route.Today) }) }
                    return@ScreenFrame
                }
                part("tonight") { Tonight(ui) { shell.open(Route.Cards()) } }
                if (ui.learn.isNotEmpty()) {
                    part("learn", "title") { Count(stringResource(R.string.ui2_words_learn), ui.learn.size) }
                    part("swipe", "hint") {
                        Row(Modifier.fillMaxWidth().padding(bottom = Space.xs), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(DurusIcons.Swipe, null, Modifier.size(18.dp), tint = Durus.colors.text2)
                            Text(stringResource(R.string.ui2_words_swipe), color = Durus.colors.text2, style = Type.small)
                        }
                    }
                    for ((i, w) in ui.learn.withIndex()) part("learn-" + w.key, "word") { SwipeWord(w, { opened = w.key }, { know(w) }); if (i < ui.learn.lastIndex) HorizontalDivider(color = Durus.colors.line) }
                }
                if (ui.known.isNotEmpty()) {
                    part("known", "title") { Count(stringResource(R.string.ui2_words_known), ui.known.size) }
                    val shown = if (allKnown) ui.known else ui.known.take(SHOWN)
                    for ((i, w) in shown.withIndex()) part("known-" + w.key, "word") { Word(w, { opened = w.key }); if (i < shown.lastIndex) HorizontalDivider(color = Durus.colors.line) }
                    if (shown.size < ui.known.size) part("all") { QuietButton(stringResource(R.string.ui2_words_show_all), { allKnown = true }) }
                }
            }
        }
    }

    val key = opened ?: return
    val learning = ui.learn.firstOrNull { it.key == key }
    val word = learning ?: ui.known.firstOrNull { it.key == key }
    if (word == null) { if (ui.phase == WordsUi.Phase.READY) LaunchedEffect(key) { opened = null }; return }
    InkSheet(stringResource(if (word.phrase) R.string.ui2_words_sentence else R.string.ui2_words), { opened = null }, footer = { close ->
        if (learning != null) PrimaryButton(stringResource(R.string.ui2_words_i_know), { know(word); close() }, icon = DurusIcons.Check)
        else SecondaryButton(stringResource(R.string.ui2_words_again), { model.relearn(word) { messages.show(back, undo, it) }; close() }, icon = DurusIcons.Repeat)
    }) { WordDetail(word) }
}

/** The word, its sense, and the sentence where it was met. Shared with the sheet « Garder ». */
@Composable
internal fun WordDetail(word: WordUi) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
    BigArabic(word.arabic, if (word.phrase) 24 else 40)
    if (word.sense.isNotBlank()) Text(sameOrder(word.sense), style = Type.title, textAlign = TextAlign.Center)
    if (word.from != null) Text(stringResource(R.string.ui2_words_from, "\u2068${word.from}\u2069"), color = Durus.colors.text2, style = Type.small)
    if (word.possible) Tag(stringResource(R.string.ui2_words_possible))
    if (word.sentence != null) com.durus.app.ui2.cards.SentenceText(word.sentence, word.arabic, 20, Modifier.padding(top = Space.m))
    if (word.translation != null) Text(sameOrder(word.translation), color = Durus.colors.text2, style = Type.small, textAlign = TextAlign.Center)
}

@Composable
private fun Tonight(ui: WordsUi, onReview: () -> Unit) = Column(
    Modifier.padding(top = Space.m).fillMaxWidth().background(Durus.colors.surface, Radius.card).padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs),
) {
    val c = Durus.colors
    Text(stringResource(R.string.ui2_words_tonight), color = c.text2, style = Type.kicker)
    when {
        ui.tonight == 0 -> Text(stringResource(R.string.ui2_words_all_seen), style = Type.title)
        ui.doneToday -> {
            // The evening is done: more is an offer, not a debt.
            Text(stringResource(R.string.ui2_words_done), style = Type.title)
            Text(stringResource(R.string.ui2_words_if_you_like), color = c.text2, style = Type.small)
            SecondaryButton(stringResource(R.string.ui2_words_review), onReview, Modifier.padding(top = Space.s), icon = DurusIcons.Words)
        }
        else -> {
            Text(if (ui.tonight == 1) stringResource(R.string.ui2_words_entry_one) else stringResource(R.string.ui2_words_entry, ui.tonight.toString(), ui.minutes.toString()), style = Type.title)
            PrimaryButton(stringResource(R.string.ui2_words_review), onReview, Modifier.padding(top = Space.s), icon = DurusIcons.Words)
        }
    }
}

@Composable
private fun Count(text: String, n: Int) = Row(Modifier.fillMaxWidth().padding(top = Space.xl, bottom = Space.xs), verticalAlignment = Alignment.CenterVertically) {
    Text(text, Modifier.weight(1f).semantics { heading() }, style = Type.section)
    Text(n.toString(), color = Durus.colors.text2, style = Type.chip)
}

/** Pulled to the end of the line: « Je le connais ». The other way there is nothing. */
@Composable
private fun SwipeWord(word: WordUi, onClick: () -> Unit, onKnow: () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    val label = stringResource(R.string.ui2_words_i_know)
    LaunchedEffect(state.currentValue) { if (state.currentValue == SwipeToDismissBoxValue.StartToEnd) { onKnow(); state.snapTo(SwipeToDismissBoxValue.Settled) } }
    SwipeToDismissBox(
        state,
        backgroundContent = {
            if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Row(
                Modifier.fillMaxSize().background(Durus.colors.surface2, Radius.button).padding(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically,
            ) { Icon(DurusIcons.Check, null, Modifier.size(22.dp), tint = Durus.colors.success); Text(label, style = Type.chip) }
        },
        // The same without the gesture, for TalkBack.
        modifier = Modifier.semantics { customActions = listOf(CustomAccessibilityAction(label) { onKnow(); true }) },
        enableDismissFromEndToStart = false,
    ) { Word(word, onClick, Modifier.background(Durus.colors.background)) }
}

@Composable
private fun Word(word: WordUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Durus.colors
    val touch = modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 64.dp).padding(vertical = Space.s)
    val latin: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            if (word.sense.isNotBlank()) Text(sameOrder(word.sense), style = if (word.phrase) Type.small else Type.strong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (word.from != null) Text(stringResource(R.string.ui2_words_from, "\u2068${word.from}\u2069"), color = c.text2, style = Type.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (word.phrase || Durus.textSize.isHuge) Column(touch) { ArabicText(word.arabic, latinSize = 16, color = c.text, maxLines = 2); latin(Modifier.fillMaxWidth()) }
    else Row(touch, horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
        // The Arabic on the side of the start: all the words under one another, as in the mockup.
        Box(Modifier.width(100.dp), contentAlignment = Alignment.CenterEnd) { Text(word.arabic, Modifier.fillMaxWidth(), color = c.text, style = Type.arabic(18), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        latin(Modifier.weight(1f))
    }
}

private const val SHOWN = 5
