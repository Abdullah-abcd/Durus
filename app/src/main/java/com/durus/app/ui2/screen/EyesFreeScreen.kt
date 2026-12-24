package com.durus.app.ui2.screen

import android.app.Activity
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.ui2.cards.BigArabic
import com.durus.app.ui2.cards.CardsModel
import com.durus.app.ui2.cards.CardsUi
import com.durus.app.ui2.cards.EyesFreeRun
import com.durus.app.ui2.cards.EyesFreeWords
import com.durus.app.ui2.cards.SessionLines
import com.durus.app.ui2.cards.sense
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.InkTheme
import com.durus.app.ui2.design.LightInk
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.SystemBarIcons
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalShell
import com.durus.core.cards.EyesFreeState
import com.durus.core.cards.EyesFreeState.Phase
import com.durus.core.cards.Saying
import com.durus.core.cards.spokenWord
import java.util.Locale
import kotlinx.coroutines.delay

private val Grey = Color(0xFF7A7A7A)
private val Edge = Color(0xFF3A3A3A)
private val Dead = Color(0xFF2A2A2A)

/** The sentences of the app, in the language they are spoken in, whatever the language of the screen. */
internal class SpokenWords(private val context: Context) : EyesFreeWords {
    override val arabic = context.resources.configuration.locales[0].language == "ar"
    private val texts = HashMap<String, Context>()
    override fun text(what: Saying, lang: String): String {
        val r = texts.getOrPut(lang) {
            context.createConfigurationContext(android.content.res.Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(lang)) })
        }.resources
        return when (what) {
            Saying.ToHear -> r.getString(R.string.ui2_eyes_hear)
            Saying.IfRight -> r.getString(R.string.ui2_eyes_right)
            Saying.TouchAfter -> r.getString(R.string.ui2_eyes_after)
            Saying.IfNot -> r.getString(R.string.ui2_eyes_miss)
            Saying.ToGoBack -> r.getString(R.string.ui2_eyes_goback)
            Saying.Paused -> r.getString(R.string.ui2_eyes_paused)
            Saying.StillThere -> r.getString(R.string.ui2_eyes_there)
            Saying.NoInternet -> r.getString(R.string.ui2_eyes_nonet)
            is Saying.Done -> r.getString(R.string.ui2_eyes_done, what.known, what.of)
            is Saying.Waiting -> r.getQuantityString(R.plurals.ui2_eyes_waiting, what.cards, what.cards)
        }
    }
}

/** « Sans regarder », under « Voir le sens »: the only way in. */
@Composable
internal fun EyesFreeLink(model: CardsModel, entering: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(
        modifier.clip(Radius.button).clickable(role = Role.Button) { model.withoutLooking(SpokenWords(context), talkBack = { context.explores() }) }
            .heightIn(min = Space.touch).padding(horizontal = Space.l, vertical = Space.xs),
        horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically,
    ) {
        // Heard at once, or a few seconds later on a slow phone: the touch was seen.
        if (entering) CircularProgressIndicator(Modifier.size(20.dp).testTag("eyes_entering"), color = Durus.colors.text2, strokeWidth = 2.dp)
        else Icon(DurusIcons.EyeOff, null, Modifier.size(20.dp), tint = Durus.colors.text2)
        Text(stringResource(R.string.ui2_eyes_link), color = Durus.colors.text2, style = Type.kicker.copy(fontSize = Type.kicker.fontSize * (15f / 14f)), textAlign = TextAlign.Center)
    }
}

private fun Context.explores() = getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true

/** Why it cannot start, or stopped; for the voice, the way to get it. The volume needs no button: the sheet goes when it is raised. */
@Composable
internal fun NoEyesFreeSheet(why: CardsUi.NoEyesFree, onClosed: () -> Unit) {
    val context = LocalContext.current
    if (why == CardsUi.NoEyesFree.QUIET) return InkSheet(stringResource(R.string.ui2_eyes_louder), onClosed) {
        Row(Modifier.fillMaxWidth().padding(vertical = Space.m), horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
            Icon(DurusIcons.Sound, null, Modifier.size(32.dp), tint = Durus.colors.amber)
            Text(stringResource(R.string.ui2_eyes_louder_then), color = Durus.colors.text2, style = Type.body)
        }
    }
    val voice = why == CardsUi.NoEyesFree.VOICE
    InkSheet(stringResource(when (why) { CardsUi.NoEyesFree.VOICE -> R.string.ui2_eyes_novoice; CardsUi.NoEyesFree.BROKEN -> R.string.ui2_eyes_broken; else -> R.string.ui2_eyes_nosound }), onClosed, footer = { close ->
        PrimaryButton(stringResource(if (voice) R.string.ui2_eyes_install else R.string.ui2_close), { if (voice) installVoice(context); close() })
    }) { }
}

/** The page of the voices; some phones only have the settings of the reading voice. */
private fun installVoice(context: Context) {
    for (action in listOf(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA, "com.android.settings.TTS_SETTINGS", android.provider.Settings.ACTION_SETTINGS)) {
        try { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: ActivityNotFoundException) { } catch (_: SecurityException) { }
    }
}

/**
 * Over the locked screen while the mode is [on] the screen, and never longer. True: the mode has just been left on a locked phone, and
 * nothing of the app may be seen before it is unlocked.
 */
@Composable
internal fun EyesFreeWindow(on: Boolean): Boolean {
    val activity = LocalView.current.context as? Activity ?: return false
    val lock = remember(activity) { activity.getSystemService(KeyguardManager::class.java) }
    var hidden by remember { mutableStateOf(false) }
    var was by remember { mutableStateOf(false) }
    // Read while drawing: not one picture of another screen before the lock is back.
    val leaving = was && !on && lock?.isKeyguardLocked == true
    DisposableEffect(on) {
        if (on) { activity.overLock(true); was = true; hidden = false }
        onDispose { if (on) activity.overLock(false) }
    }
    LaunchedEffect(on, leaving) { if (!on && was) { hidden = leaving; was = false } }
    LaunchedEffect(hidden) { while (hidden) { if (lock?.isKeyguardLocked != true) hidden = false else delay(200) } }
    return !on && (hidden || leaving)
}

@Suppress("DEPRECATION")
private fun Activity.overLock(on: Boolean) {
    if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(on)
    else if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED) else window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
}

/** Black, one circle, three places to touch. All it does is in [EyesFreeRun]. */
@Composable
internal fun EyesFreeScreen(state: EyesFreeState, run: EyesFreeRun) = InkTheme(dark = true, reducedMotion = Durus.reducedMotion) {
    val shell = LocalShell.current
    val context = LocalContext.current
    val view = LocalView.current
    val quiet by run.quiet.collectAsStateWithLifecycle()
    SystemBarIcons(darkIcons = false)
    BackHandler(enabled = !shell.playerOpen) { run.leave() }
    DisposableEffect(run) { onDispose { run.cut() } }
    DisposableEffect(state.awake) { view.keepScreenOn = state.awake; onDispose { view.keepScreenOn = false } }

    // TalkBack: two taps anywhere are a click in the middle, at each card.
    val middle = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    LaunchedEffect(state.card?.guid, state.session.done) { if (context.explores()) { focus.clearFocus(); middle.requestFocus() } }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding().semantics { isTraversalGroup = true }) {
        val bottom = minOf(120.dp, maxHeight * 0.2f).coerceAtLeast(72.dp)
        val dead = minOf(40.dp, maxHeight * 0.06f)
        val top = 56.dp
        val height = (maxHeight - top - dead - bottom).coerceAtLeast(48.dp)
        val wide = maxWidth > maxHeight
        Box(Modifier.testTag("eyes_free").fillMaxSize().pointerInput(run, height) { clicks(run, top.toPx(), (top + height).toPx(), (top + height + dead).toPx()) }) {
            // Drawn only: TalkBack has its four buttons, and the app already speaks.
            Box(Modifier.offset(y = top).fillMaxWidth().height(height).clearAndSetSemantics { }) {
                if (wide) Row(Modifier.fillMaxSize().padding(horizontal = Space.screen), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Written(state, height, quiet); Taught(state) }
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) { Circle(state) }
                } else Column(Modifier.fillMaxSize().padding(horizontal = Space.screen)) {
                    Written(state, height, quiet)
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Circle(state) }
                    Taught(state)
                }
            }
            Box(Modifier.offset(y = top + height + dead).fillMaxWidth().height(bottom), contentAlignment = Alignment.Center) {
                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(1.dp).background(Edge))
                Icon(DurusIcons.Undo, null, Modifier.size(32.dp), tint = undoColor(state))
            }
            // For TalkBack, over the same places.
            Box(Modifier.offset(y = top).fillMaxWidth().height(height).focusRequester(middle).focusable().action(stringResource(R.string.ui2_eyes_got), 0f, run::tap))
            Box(Modifier.offset(y = top + height + dead).fillMaxWidth().height(bottom).action(stringResource(R.string.ui2_eyes_back), 1f, run::back))
        }
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            BarButton(DurusIcons.Close, stringResource(R.string.ui2_eyes_close), 3f, run::leave)
            val s = state.session
            val place = if (s.isAgain) stringResource(R.string.ui2_cards_once_more) else stringResource(R.string.ui2_cards_position, minOf(s.position, s.size).toString(), s.size.toString())
            Column(Modifier.weight(1f).padding(horizontal = Space.s).clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SessionLines(s.size, s.done, s.milestone, s.isAgain, place, ink = Grey)
                // The bar keeps its height: this small text stops growing at 18 dp.
                val letters = with(LocalDensity.current) { if (Type.small.fontSize.toPx() > 18.dp.toPx()) 18.dp.toSp() else Type.small.fontSize }
                Text(place, color = Grey, style = Type.small.copy(fontSize = letters, lineHeight = letters * 1.4f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val paused = state.phase == Phase.PAUSED
            BarButton(DurusIcons.Pause, stringResource(if (paused) R.string.ui2_eyes_resume else R.string.ui2_eyes_pause), 2f, run::pause)
        }
    }
}

private fun Modifier.action(label: String, index: Float, act: () -> Unit) = semantics { contentDescription = label; role = Role.Button; traversalIndex = index; onClick { act(); true } }

@Composable
private fun BarButton(icon: ImageVector, label: String, index: Float, onClick: () -> Unit) = Box(
    Modifier.size(Space.touch).clip(Radius.pill).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label; traversalIndex = index }, contentAlignment = Alignment.Center,
) { Icon(icon, null, Modifier.size(24.dp), tint = Grey) }

/** One finger, put down and lifted at once, where it was. All the rest is not a click. */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.clicks(run: EyesFreeRun, from: Float, to: Float, bottom: Float) {
    val far = 24.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        run.touched()
        if (!down.isConsumed && down.position.y in from..to) run.press()
        var good = !down.isConsumed
        var time = down.uptimeMillis
        do {
            val event = awaitPointerEvent()
            // Two fingers, a palm, a slide, or a gesture that Android took for itself.
            if (event.changes.any { it.id != down.id || it.isConsumed || (it.position - down.position).getDistance() >= far }) good = false
            time = event.changes.first().uptimeMillis
        } while (event.changes.any { it.pressed })
        val click = good && time - down.uptimeMillis < 500
        when {
            click && down.position.y >= bottom -> run.back()
            click && down.position.y in from..to -> run.tap()
            else -> run.unpress()
        }
    }
}

/** The word and its sense, for a quick look. A sentence takes less big letters. */
@Composable
private fun Written(state: EyesFreeState, height: Dp, quiet: Boolean) {
    val card = state.card
    val huge = Durus.textSize.isHuge
    Column(Modifier.fillMaxWidth().heightIn(max = height * 0.62f), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 80.dp), contentAlignment = Alignment.Center) {
            if (card != null) {
                val text = if (card.isPhrase) card.sentenceAr else card.spokenWord
                BigArabic(text, when { !card.isPhrase -> if (huge) 26 else 36; huge -> 15; text.length > 70 -> 20; else -> 26 }, color = Grey)
            }
        }
        val shown = remember(card?.guid) { Animatable(0f) }
        LaunchedEffect(card?.guid, state.open) { if (state.open) shown.animateTo(1f, tween(120)) else shown.snapTo(0f) }
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
            if (card != null && state.open) Text(
                sameOrder(card.sense(answerLanguage())), Modifier.alpha(shown.value), color = Grey,
                style = if (huge) Type.small else Type.title, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis,
            )
            // It cannot be said.
            else if (quiet && state.phase == Phase.PAUSED) Text(stringResource(R.string.ui2_eyes_louder), color = Color.White, style = if (huge) Type.small else Type.title, textAlign = TextAlign.Center)
        }
    }
}

/** The lesson only: what the voice says to do, for who looks. */
@Composable
private fun Taught(state: EyesFreeState) {
    val text = when (state.lesson) { 1 -> R.string.ui2_eyes_hear; 2 -> R.string.ui2_eyes_right; 3 -> R.string.ui2_eyes_miss; 4 -> R.string.ui2_eyes_goback; else -> return }
    Text(stringResource(text), Modifier.testTag("eyes_taught").fillMaxWidth().padding(top = Space.m), color = Color.White, style = if (Durus.textSize.isHuge) Type.small else Type.body, textAlign = TextAlign.Center)
}

/** In a look: listen (ear), touch if you know (check), known (full), stopped (white triangle). */
@Composable
private fun Circle(state: EyesFreeState) = BoxWithConstraints(contentAlignment = Alignment.Center) {
    val size = minOf(200.dp, maxWidth, maxHeight)
    val amber = Durus.colors.amber
    val still = Durus.reducedMotion
    val paused = state.phase == Phase.PAUSED
    // The time that is left to touch.
    val left = remember { Animatable(0f) }
    LaunchedEffect(state.phase, state.session.done, state.card?.guid) {
        if (state.phase == Phase.WAIT) { left.snapTo(1f); if (!still) left.animateTo(0f, tween(state.waitMs.toInt(), easing = LinearEasing)) } else left.snapTo(0f)
    }
    val beat = if (state.lesson !in 1..2 || still) 1f else rememberInfiniteTransition(label = "beat").animateFloat(1f, 0.4f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "beat").value
    var full by remember { mutableStateOf(false) }
    LaunchedEffect(state.good) { full = state.good; if (full) { delay(300); full = false } }
    val filled = state.good && full
    Box(Modifier.size(size).alpha(beat), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val line = 4.dp.toPx()
            val r = this.size.minDimension / 2 - line / 2
            if (filled) return@Canvas drawCircle(LightInk.brand, this.size.minDimension / 2)
            drawCircle(Grey, r, style = Stroke(line))
            if (left.value > 0f) drawArc(amber, -90f, 360f * left.value, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(line * 1.5f, cap = StrokeCap.Round))
        }
        val icon = when (state.phase) {
            Phase.PAUSED -> DurusIcons.PlayFilled
            Phase.LESSON -> if (state.lesson == 1) DurusIcons.Ear else DurusIcons.Check
            Phase.ENTRY, Phase.QUESTION, Phase.THINK, Phase.BACK -> DurusIcons.Ear
            else -> DurusIcons.Check
        }
        Icon(icon, null, Modifier.size(minOf(64.dp, size * 0.5f)), tint = if (paused || filled) Color.White else Grey)
    }
}

/** Almost black while there is nothing to take back; white for a moment when the voice speaks of it. */
@Composable
private fun undoColor(state: EyesFreeState): Color {
    var lit by remember { mutableStateOf(false) }
    LaunchedEffect(state.lesson) { lit = state.lesson == 4; if (lit) { delay(800); lit = false } }
    return when { lit -> Color.White; state.canGoBack && state.phase != Phase.PAUSED -> Grey; else -> Dead }
}
