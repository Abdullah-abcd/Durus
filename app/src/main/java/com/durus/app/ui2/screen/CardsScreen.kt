package com.durus.app.ui2.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.durus.app.R
import com.durus.app.ui2.cards.BigArabic
import com.durus.app.ui2.cards.CardKit
import com.durus.app.ui2.cards.CardPicture
import com.durus.app.ui2.cards.CardsModel
import com.durus.app.ui2.cards.CardsUi
import com.durus.app.ui2.cards.LocalCardKit
import com.durus.app.ui2.cards.NoSound
import com.durus.app.ui2.cards.SentenceText
import com.durus.app.ui2.cards.SessionLines
import com.durus.app.ui2.cards.SoundButtons
import com.durus.app.ui2.cards.SoundLine
import com.durus.app.ui2.cards.SoundUi
import com.durus.app.ui2.cards.Tag
import com.durus.app.ui2.cards.origin
import com.durus.app.ui2.cards.sense
import com.durus.app.ui2.component.DayUi
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.ErrorState
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.SecondaryButton
import com.durus.app.ui2.component.WeekLine
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Motion
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.core.cards.Answer
import com.durus.core.cards.Card
import com.durus.core.cards.CardFace
import com.durus.core.cards.SentenceFault
import com.durus.core.words.SenseState
import java.time.format.TextStyle
import kotlin.math.abs
import kotlinx.coroutines.launch

/** "fr" or "en": the two languages in which the words are explained. */
@Composable
internal fun answerLanguage(): String = if (LocalConfiguration.current.locales[0].language == "fr") "fr" else "en"

/** The cards of the evening, or « les mots de cette leçon » ([videoId]). One screen, one card, one full button. */
@Composable
fun CardsScreen(videoId: String?) {
    val kit: CardKit = LocalCardKit.current
    val lang = answerLanguage()
    var saved by rememberSaveable { mutableStateOf<String?>(null) }
    val model: CardsModel = viewModel(factory = viewModelFactory { initializer { CardsModel(kit, videoId, lang, saved) } })
    val ui by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(ui.session, ui.open) { saved = model.save() }
    // Silence as soon as the screen is not in front any more.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (ui.phase == CardsUi.Phase.CARD) model.sound.stop() }
    DisposableEffect(model) { onDispose { if (model.state.value.phase == CardsUi.Phase.CARD) model.sound.stop() } }
    val shell = LocalShell.current
    LaunchedEffect(shell.playerOpen) { if (shell.playerOpen && ui.phase == CardsUi.Phase.CARD) model.sound.stop() }

    // « Sans regarder » starts, plays and answers only here, in front of the person.
    LifecycleResumeEffect(model, shell.playerOpen) { model.inFront(!shell.playerOpen); onPauseOrDispose { model.inFront(false) } }

    val eyes = ui.eyesFree
    if (EyesFreeWindow(eyes != null && !shell.playerOpen)) { Box(Modifier.fillMaxSize().background(Color.Black)); return }
    if (eyes != null) { model.eyesFree?.let { EyesFreeScreen(eyes, it) }; return }
    ui.noEyesFree?.let { NoEyesFreeSheet(it, model::noEyesFreeSeen) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        when (ui.phase) {
            CardsUi.Phase.CARD -> OneCard(ui, model, lang)
            CardsUi.Phase.END -> End(ui.end, lang, onMore = model::more, onClose = { shell.back() })
            else -> {
                Box(Modifier.fillMaxWidth().padding(horizontal = Space.s, vertical = Space.xs)) { InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_cards_leave), { shell.back() }) }
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.screen)) {
                    when (ui.phase) {
                        CardsUi.Phase.LOADING -> LoadingState()
                        CardsUi.Phase.FAILED -> ErrorState(model::retry)
                        else -> EmptyState(DurusIcons.Words, stringResource(R.string.ui2_words_empty), action = stringResource(R.string.ui2_words_see_lesson), onAction = { shell.open(Route.Today) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.OneCard(ui: CardsUi, model: CardsModel, lang: String) {
    val session = ui.session ?: return
    val card = session.current ?: return
    val sound by model.sound.state.collectAsStateWithLifecycle()
    val shell = LocalShell.current
    val messages = LocalMessages.current
    var options by rememberSaveable { mutableStateOf(false) }
    var wrong by rememberSaveable(card.guid) { mutableStateOf(false) }

    val place = if (session.isAgain) stringResource(R.string.ui2_cards_once_more) else stringResource(R.string.ui2_cards_position, session.position.toString(), session.size.toString())
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Space.s), verticalAlignment = Alignment.CenterVertically) {
        InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_cards_leave), { shell.back() })
        Column(Modifier.weight(1f).padding(horizontal = Space.s), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            SessionLines(session.size, session.done, session.milestone, session.isAgain, place)
            Text(place, color = Durus.colors.text2, style = Type.small, textAlign = TextAlign.Center)
        }
        InkIconButton(DurusIcons.Settings, stringResource(R.string.ui2_cards_options), { options = true })
    }

    // Another card, another drawing: its scroll and its place start again.
    AnimatedContent(
        card.guid to session.isAgain, Modifier.weight(1f), transitionSpec = { fadeIn(tween(Motion.LEAVE)) togetherWith fadeOut(tween(Motion.PRESS)) }, label = "card",
    ) { (guid, _) ->
        // The one that goes away keeps what it showed.
        val shown = remember { arrayOfNulls<CardsUi>(1) }.also { if (card.guid == guid) it[0] = ui }[0] ?: return@AnimatedContent
        CardBody(shown, sound, model, lang, onWrong = { wrong = true }, onLesson = { model.openLesson(); shell.openPlayer() })
    }

    if (options) {
        val need = stringResource(R.string.ui2_cards_need_one)
        InkSheet(stringResource(R.string.ui2_cards_options), { options = false }, footer = { close -> PrimaryButton(stringResource(R.string.ui2_close), close) }) {
            val s = ui.show
            Toggle(stringResource(R.string.ui2_cards_image), s.image) { on -> model.show { it.copy(image = on) } }
            HorizontalDivider(color = Durus.colors.line)
            Toggle(stringResource(R.string.ui2_cards_sound), s.sound) { on -> if (!model.show { it.withSound(on) }) messages.show(need) }
            HorizontalDivider(color = Durus.colors.line)
            Toggle(stringResource(R.string.ui2_cards_written), s.sentence) { on -> if (!model.show { it.withSentence(on) }) messages.show(need) }
            HorizontalDivider(color = Durus.colors.line)
            Toggle(stringResource(R.string.ui2_cards_auto), s.autoPlay, enabled = s.sound) { on -> model.show { it.copy(autoPlay = on) } }
        }
    }
    if (wrong) {
        val thanks = stringResource(R.string.ui2_cards_aside); val undo = stringResource(R.string.ui2_words_undo)
        InkSheet(stringResource(R.string.ui2_cards_wrong), { wrong = false }) { close ->
            val choose: (SentenceFault) -> Unit = { f -> val back = model.fault(f); messages.show(thanks, undo, back); close() }
            Fault(DurusIcons.Text, stringResource(R.string.ui2_cards_wrong_arabic)) { choose(SentenceFault.ARABIC_NOT_AS_SAID) }
            HorizontalDivider(color = Durus.colors.line)
            Fault(DurusIcons.Arabic, stringResource(R.string.ui2_cards_wrong_translation)) { choose(SentenceFault.WRONG_TRANSLATION) }
            HorizontalDivider(color = Durus.colors.line)
            Fault(DurusIcons.Sound, stringResource(R.string.ui2_cards_wrong_sound)) { choose(SentenceFault.SOUND_CUT) }
        }
    }
}

@Composable
private fun CardBody(ui: CardsUi, sound: SoundUi, model: CardsModel, lang: String, onWrong: () -> Unit, onLesson: () -> Unit) {
    val card = ui.card ?: return
    val online = LocalOnline.current
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val slide = remember(card.guid) { Animatable(0f) }
    val open by rememberUpdatedState(ui.open)
    val answer: (Answer) -> Unit = { model.answer(card.guid, it) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight && maxHeight < 420.dp
        val height = maxHeight
        // Pulled up, further than the content goes: the answer.
        val far = with(androidx.compose.ui.platform.LocalDensity.current) { 72.dp.toPx() }
        val pull = remember(card.guid, far) {
            object : NestedScrollConnection {
                var up = 0f
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput || open) return Offset.Zero
                    up = if (available.y < 0) up - available.y else 0f
                    if (up > far) { up = 0f; model.open() }
                    return Offset.Zero
                }
                override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity) = androidx.compose.ui.unit.Velocity.Zero.also { up = 0f }
            }
        }
        val swipe = if (!ui.open) Modifier else Modifier.pointerInput(card.guid, rtl) {
            val far = 96.dp.toPx()
            detectHorizontalDragGestures(
                onDragEnd = {
                    val x = slide.value
                    // To the end of the line: « Je sais ». In Arabic the line ends on the left, as the buttons do.
                    if (abs(x) > far) answer(if (x > 0 != rtl) Answer.KNOW else Answer.REVIEW_AGAIN) else scope.launch { slide.animateTo(0f) }
                },
                onDragCancel = { scope.launch { slide.animateTo(0f) } },
            ) { change, d -> change.consume(); scope.launch { slide.snapTo(slide.value + d) } }
        }
        val soundPart: @Composable (Modifier) -> Unit = { m -> SoundPart(ui, sound, model, online, m) }
        Box(Modifier.fillMaxSize().nestedScroll(pull).then(swipe).graphicsLayer { translationX = slide.value; rotationZ = slide.value / size.width.coerceAtLeast(1f) * 4 }) {
            if (wide) Row(Modifier.fillMaxSize().padding(horizontal = Space.screen), horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
                Column(Modifier.weight(1.2f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) { Picture(ui, sound, model, height * 0.42f, minOf(height * 0.42f, 80.dp)); Words(ui, sound, model, lang) }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = Space.m).navigationBarsPadding(), verticalArrangement = Arrangement.Center) {
                    soundPart(Modifier); Bottom(ui, model, answer); if (ui.open) Links(card, onWrong, onLesson, online, sound)
                }
            } else Column(Modifier.fillMaxSize()) {
                // Very big letters: the two small links scroll with the card, the answers stay.
                val huge = Durus.textSize.isHuge
                BoxWithConstraints(Modifier.weight(1f)) {
                    val space = maxHeight
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Space.screen)) {
                        Column(Modifier.fillMaxWidth().heightIn(min = space), verticalArrangement = if (ui.open) Answered else Asked, horizontalAlignment = Alignment.CenterHorizontally) {
                            Picture(ui, sound, model, if (huge) 96.dp else minOf(180.dp, height * 0.28f), if (height < 620.dp) 64.dp else 96.dp)
                            Words(ui, sound, model, lang)
                            Column(Modifier.fillMaxWidth()) { soundPart(Modifier.padding(top = Space.m)); if (huge && ui.open) Links(card, onWrong, onLesson, online, sound) }
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen).padding(top = Space.xs, bottom = Space.m).navigationBarsPadding()) { Bottom(ui, model, answer); if (!huge && ui.open) Links(card, onWrong, onLesson, online, sound) }
            }
        }
    }
}

/** In front: the picture at the top, the sound at the bottom, the sentence in the middle of what is left. */
private object Asked : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        if (sizes.size != 3) return with(Arrangement.SpaceBetween) { arrange(totalSize, sizes, outPositions) }
        outPositions[0] = 0; outPositions[2] = totalSize - sizes[2]
        outPositions[1] = sizes[0] + (outPositions[2] - sizes[0] - sizes[1]) / 2
    }
}

/** Behind: everything from the top, the sound at the bottom. */
private object Answered : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        var y = 0
        for (i in sizes.indices) { outPositions[i] = if (i == sizes.lastIndex) totalSize - sizes[i] else y; y += sizes[i] }
    }
}

private fun hearable(ui: CardsUi, sound: SoundUi) = ui.show.sound && (sound.clip != null || !sound.looked) && ui.card?.face != CardFace.WORD_ONLY

/** Big in front, [behind] high with the answer. */
@Composable
private fun Picture(ui: CardsUi, sound: SoundUi, model: CardsModel, picture: Dp, behind: Dp) {
    val card = ui.card ?: return
    val hearable = hearable(ui, sound)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        if (ui.show.image) {
            val high by animateDpAsState(if (ui.open) minOf(behind, picture) else picture, tween(if (Durus.reducedMotion) 0 else Motion.LEAVE), label = "picture")
            val label = stringResource(R.string.ui2_cards_replay)
            CardPicture(
                card.videoId, card.imagePath, ui.scholarAr,
                Modifier.then(if (ui.open || high < picture) Modifier.widthIn(max = maxOf(high * 2, 0.dp)) else Modifier.widthIn(max = 560.dp)).fillMaxWidth().height(high)
                    .then(if (hearable && sound.clip != null) Modifier.clickable(role = Role.Button, onClickLabel = label) { model.sound.replay() }.semantics { contentDescription = label } else Modifier),
                small = ui.open || picture < 110.dp,
            )
        }
    }
}

/** The sentence; then the answer. */
@Composable
private fun Words(ui: CardsUi, sound: SoundUi, model: CardsModel, lang: String) {
    val card = ui.card ?: return
    val alone = card.face == CardFace.WORD_ONLY
    val hearable = hearable(ui, sound)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            alone -> BigArabic(card.surface, 40, Modifier.padding(top = Space.l))
            // Pure listening: the sentence comes with the answer.
            ui.open || ui.show.sentence || !hearable -> SentenceText(card.sentenceAr, card.surface.takeIf { !card.isPhrase }, if (ui.open) 22 else 28, Modifier.padding(top = if (ui.open) Space.s else Space.m), onWord = model::open.takeIf { !ui.open })
            else -> Spacer(Modifier.height(Space.xl))
        }
        if (ui.open) Column(Modifier.fillMaxWidth().padding(top = Space.xs).semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            if (!card.isPhrase) {
                if (!alone) BigArabic(card.surface, 36)
                Text(sameOrder(card.sense(lang)), style = Type.title, textAlign = TextAlign.Center)
                origin(card)?.let { Text(stringResource(R.string.ui2_words_from, "\u2068$it\u2069"), color = Durus.colors.text2, style = Type.small, textAlign = TextAlign.Center) }
                if (card.senseState == SenseState.POSSIBLE) Tag(stringResource(R.string.ui2_words_possible))
            }
            if (!alone) card.sentenceTr?.takeIf { it.isNotBlank() }?.let {
                Text(sameOrder(it), Modifier.padding(top = Space.xs), color = if (card.isPhrase) Durus.colors.text else Durus.colors.text2, style = when { !card.isPhrase -> Type.body; it.length > 90 -> Type.strong; else -> Type.title }, textAlign = TextAlign.Center)
                if (!ui.byPerson) Tag(stringResource(R.string.ui2_cards_auto_translation))
            }
        }
    }
}

@Composable
private fun SoundPart(ui: CardsUi, sound: SoundUi, model: CardsModel, online: Boolean, modifier: Modifier) {
    val card = ui.card ?: return
    if (!ui.show.sound) return
    val alone = card.face == CardFace.WORD_ONLY
    when {
        alone || sound.looked && sound.clip == null -> NoSound(sound, offline = !online && !alone, model.sound::speak, modifier.padding(vertical = Space.s))
        else -> Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val pure = !ui.open && !ui.show.sentence
            SoundButtons(sound, if (ui.open) 56.dp else if (pure) 96.dp else 72.dp, model::slow, model.sound::replay, model::loop)
            SoundLine(sound, ui.loopHelp && sound.loop, model.sound::speak, Modifier.padding(vertical = Space.xs))
        }
    }
}

@Composable
private fun Bottom(ui: CardsUi, model: CardsModel, answer: (Answer) -> Unit) {
    if (!ui.open) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { PrimaryButton(stringResource(R.string.ui2_cards_see), model::open); EyesFreeLink(model, ui.entering) }
        return
    }
    // The same height, also when one text takes two lines.
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        SecondaryButton(stringResource(R.string.ui2_cards_review_again), { answer(Answer.REVIEW_AGAIN) }, Modifier.weight(1f).fillMaxHeight())
        PrimaryButton(stringResource(R.string.ui2_cards_know), { answer(Answer.KNOW) }, Modifier.weight(1f).fillMaxHeight())
    }
}

/** « La phrase est fausse » · « Voir dans la leçon ». */
@Composable
private fun Links(card: Card, onWrong: () -> Unit, onLesson: () -> Unit, online: Boolean, sound: SoundUi) {
    // Nothing of the sentence is left: nothing to report, and no place to go to.
    if (card.face != CardFace.SENTENCE) return
    val wrong: @Composable (Modifier) -> Unit = { Link(stringResource(R.string.ui2_cards_wrong), true, onWrong, it) }
    val lesson: @Composable (Modifier) -> Unit = { Link(stringResource(R.string.ui2_cards_in_lesson), online || sound.clip?.inPhone == true, onLesson, it) }
    if (Durus.textSize.isHuge) Column { wrong(Modifier.fillMaxWidth()); lesson(Modifier.fillMaxWidth()) }
    else Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s)) { wrong(Modifier.weight(1f)); lesson(Modifier.weight(1f)) }
}

/** A small text to touch: two fit side by side on a small phone. */
@Composable
private fun Link(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) = Box(
    modifier.clip(Radius.button).clickable(enabled = enabled, role = Role.Button, onClick = onClick).heightIn(min = Space.touch).padding(horizontal = 2.dp, vertical = Space.xs), contentAlignment = Alignment.Center,
) { Text(text, color = Durus.colors.text2.copy(alpha = if (enabled) 1f else 0.55f), style = Type.tiny, textAlign = TextAlign.Center) }

@Composable
private fun Toggle(text: String, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange).heightIn(min = 60.dp),
    horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
) {
    val c = Durus.colors
    Text(text, Modifier.weight(1f), color = if (enabled) c.text else c.text2, style = Type.strong)
    Switch(on && enabled, null, enabled = enabled, colors = SwitchDefaults.colors(checkedTrackColor = c.success, checkedThumbColor = c.onSuccess, uncheckedTrackColor = c.surface2, uncheckedBorderColor = c.line, uncheckedThumbColor = c.text2))
}

@Composable
private fun Fault(icon: ImageVector, text: String, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp).padding(vertical = Space.s),
    horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
) {
    Icon(icon, null, Modifier.size(24.dp), tint = Durus.colors.text2)
    Text(text, Modifier.weight(1f), style = Type.strong)
}

/** « C'est fait. »: always an end, always a way to go on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.End(end: CardsUi.End?, lang: String, onMore: () -> Unit, onClose: () -> Unit) {
    if (end == null) return
    val locale = LocalConfiguration.current.locales[0]
    // The point of today fills in front of the person.
    var filled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(350); filled = true }
    val days = remember(end.week, filled, locale) {
        end.week.dots.map { DayUi(it.day.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale).uppercase(locale), it.day.dayOfWeek.getDisplayName(TextStyle.FULL, locale), it.done && (filled || !it.today), it.today) }
    }
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(Space.screen), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically),
    ) {
        WeekLine(days, Modifier.widthIn(max = 420.dp))
        Text(stringResource(if (end.cards > 0) R.string.ui2_words_done else R.string.ui2_words_all_seen), Modifier.padding(top = Space.s).semantics { heading() }, style = Type.screenTitle, textAlign = TextAlign.Center)
        val words = end.new.filter { !it.isPhrase }
        if (end.cards > 0) Text(
            when {
                end.cards == 1 -> stringResource(R.string.ui2_cards_end_one)
                words.isEmpty() -> stringResource(R.string.ui2_cards_end_count_plain, end.cards.toString())
                words.size == 1 -> stringResource(R.string.ui2_cards_end_count_one, end.cards.toString())
                else -> stringResource(R.string.ui2_cards_end_count, end.cards.toString(), words.size.toString())
            },
            color = Durus.colors.text2, style = Type.kicker, textAlign = TextAlign.Center,
        )
        if (words.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (w in words) Text(w.surface, Modifier.background(Durus.colors.surface, Radius.pill).padding(horizontal = 14.dp, vertical = 2.dp), style = Type.arabic(16))
        }
        if (end.cards > 0 && !end.more) Text(stringResource(R.string.ui2_words_all_seen), color = Durus.colors.text2, style = Type.body, textAlign = TextAlign.Center)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen).padding(bottom = Space.m).navigationBarsPadding()) {
        PrimaryButton(stringResource(R.string.ui2_cards_finish), onClose)
        if (end.more) QuietButton(stringResource(R.string.ui2_words_more), onMore)
    }
}
