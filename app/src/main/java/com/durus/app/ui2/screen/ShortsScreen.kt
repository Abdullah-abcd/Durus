package com.durus.app.ui2.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.durus.app.R
import com.durus.app.ui2.component.ArabicText
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.OnPicture
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.LocalShell
import com.durus.core.progress.dayOf
import java.time.LocalDate
import kotlinx.coroutines.launch

/** What a finger can do on a short. */
class ShortsActions(
    val back: () -> Unit = {}, val toggle: (Int) -> Unit = {}, val again: () -> Unit = {}, val keep: (ShortUi) -> Unit = {}, val plan: (ShortUi) -> Unit = {},
    val share: (ShortUi) -> Unit = {}, val who: (ShortUi) -> Unit = {}, val another: () -> Unit = {}, val retry: () -> Unit = {},
)

@Composable
fun ShortsScreen(startId: String?) {
    val study = LocalStudy.current; val source = LocalShorts.current; val shell = LocalShell.current; val messages = LocalMessages.current
    val learner = LocalLearner.current; val hands = rememberHands(); val sharing = rememberSharing(); val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    val model = viewModel(key = "shorts-$language") { ShortsModel(study, source, language, startId) }
    val state by model.state.collectAsStateWithLifecycle()
    val play by source.play.collectAsStateWithLifecycle(ShortPlay())
    val place = remember(source) { source.place }.collectAsStateWithLifecycle(Place())
    // Kept by a rotation and when Android closes the app: the same six, at the same one.
    var ids by rememberSaveable { mutableStateOf(emptyList<String>()) }
    /** After a return, nothing starts before a touch. */
    var touched by remember { mutableStateOf(ids.isEmpty()) }
    LaunchedEffect(model) { model.open(ids) }
    val ui = (state as? Page.Ready)?.value
    LaunchedEffect(ui?.pack?.map { it.item.videoId }) { ui?.let { u -> ids = u.pack.map { it.item.videoId } } }
    val now by rememberUpdatedState(play)
    LaunchedEffect(model) { snapshotFlow { now to place.value }.collect { (p, at) -> p.id?.let { if (p.stage in PLAYED) model.at(it, at, p.stage == Stage.ENDED) } } }
    LifecycleStartEffect(source) { onStopOrDispose { if ((context as? android.app.Activity)?.isChangingConfigurations != true) source.pause() } }
    var planning by rememberSaveable { mutableStateOf<String?>(null) }

    ShortsContent(
        state, play, { place.value },
        ShortsActions(
            back = { shell.back() },
            toggle = { i ->
                touched = true
                if (play.id != ui?.pack?.getOrNull(i)?.item?.videoId || play.stage == Stage.NOTHING) model.start(i)
                else when (play.stage) { Stage.PLAYING, Stage.LOADING -> source.pause(); Stage.PAUSED -> source.resume(); else -> source.again() }
            },
            again = source::again,
            keep = { s -> val on = !s.video.kept; study.inOrder("keep") { study.hands.keep(s.item, on) }; messages.show(context.getString(if (on) R.string.ui2_kept else R.string.ui2_unkept)) },
            plan = { s -> source.pause(); planning = s.item.videoId }, share = { s -> source.pause(); sharing.lesson(s.video) },
            who = { s -> s.who?.let(hands::go) }, another = { touched = true; model.another() }, retry = model::retry,
        ),
        // One already in the player goes on; else it starts, unless the person has just come back to the app.
        onPage = { i -> if (i == null) source.pause() else if (now.id != ui?.pack?.getOrNull(i)?.item?.videoId) { if (touched) model.start(i) else touched = true } },
    ) { source.Film(it) }

    planning?.let { id ->
        val s = ui?.pack?.firstOrNull { it.item.videoId == id }
        if (s == null) { LaunchedEffect(ui) { if (ui != null) planning = null } } else {
            val lessons = learner?.now?.collectAsStateWithLifecycle()?.value
            PlanSheet(
                id, learner?.today() ?: dayOf(study.clock.now(), study.zone()), s.video.kept, lessons?.plannedDay(id)?.day,
                PlanActions(
                    day = { _, day: LocalDate -> study.inOrder("plan") { study.hands.schedule(s.item, day) } }, later = { study.inOrder("plan") { study.hands.keep(s.item, true) } },
                    remove = { study.inOrder("plan") { study.hands.keep(s.item, false) } },
                ),
            ) { planning = null }
        }
    }
}

private val PLAYED = setOf(Stage.PLAYING, Stage.PAUSED, Stage.ENDED)

/** [onPage]: the page that stopped under the eyes; null, the end. [place] is read by the bar alone. [film]: the video, over its picture. */
@Composable
fun ShortsContent(state: Page<ShortsUi>, play: ShortPlay, place: () -> Place, actions: ShortsActions, onPage: (Int?) -> Unit = {}, film: @Composable (Modifier) -> Unit = {}) {
    CompositionLocalProvider(LocalContentColor provides OnPicture.text) {
        Box(Modifier.fillMaxSize().background(Color.Black).testTag("shorts")) {
            when (state) {
                Page.Waiting -> { Top(null, actions); Turn(Modifier.align(Alignment.Center)) }
                Page.Failed -> { Top(null, actions); Middle(DurusIcons.Retry, stringResource(R.string.ui2_error), null, stringResource(R.string.ui2_retry), actions.retry) }
                is Page.Ready -> Pack(state.value, play, place, actions, onPage, film)
                else -> {
                    Top(null, actions)
                    val online = LocalOnline.current
                    Middle(if (online) DurusIcons.Short else DurusIcons.CloudOff, stringResource(if (online) R.string.ui2_short_none else R.string.ui2_short_offline), stringResource(R.string.ui2_short_none_text), if (online) stringResource(R.string.ui2_retry) else null, actions.retry)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.Pack(ui: ShortsUi, play: ShortPlay, place: () -> Place, actions: ShortsActions, onPage: (Int?) -> Unit, film: @Composable (Modifier) -> Unit) {
    val scope = rememberCoroutineScope(); val reduced = Durus.reducedMotion
    val n = ui.pack.size
    val pager = rememberPagerState { n + 1 }
    val settled by rememberUpdatedState(onPage)
    val key = ui.pack.first().item.videoId
    // Another six: from the first one.
    var shown by rememberSaveable { mutableStateOf(key) }
    LaunchedEffect(key) {
        if (shown != key) { pager.scrollToPage(0); shown = key }
        snapshotFlow { pager.settledPage }.collect { settled(it.takeIf { p -> p < n }) }
    }
    fun go(page: Int) { scope.launch { if (reduced) pager.scrollToPage(page) else pager.animateScrollToPage(page) } }
    VerticalPager(pager, Modifier.fillMaxSize(), key = { i -> ui.pack.getOrNull(i)?.item?.videoId ?: "end" }) { page ->
        val s = ui.pack.getOrNull(page)
        if (s == null) End(ui.more, actions) else {
            val here = play.id == s.item.videoId
            One(s, if (here) play else ShortPlay(), if (here) place else ({ Place() }), page, n, actions, film.takeIf { here }) { go(page + 1) }
        }
    }
    Top(if (pager.currentPage < n) (pager.currentPage + 1) to n else null, actions)
}

/** One short: its picture, the film over it, the words at the bottom. It stops at its end; only a touch goes on. */
@Composable
private fun One(s: ShortUi, play: ShortPlay, place: () -> Place, page: Int, count: Int, actions: ShortsActions, film: (@Composable (Modifier) -> Unit)?, onNext: () -> Unit) {
    val huge = Durus.textSize.isHuge
    /** The phone on its side. */
    val low = LocalConfiguration.current.screenHeightDp < 480
    // The words waiting for a player that holds something else are those of a pause.
    val stage = if (!LocalOnline.current && s.video.needsNetwork && play.stage !in listOf(Stage.PLAYING, Stage.PAUSED, Stage.ENDED)) Stage.NO_NETWORK else play.stage
    val toggle = stringResource(R.string.ui2_short_toggle); val number = stringResource(R.string.ui2_short_number, (page + 1).toString(), count.toString())
    Box(Modifier.fillMaxSize().clip(androidx.compose.ui.graphics.RectangleShape).semantics { contentDescription = number }) {
        Still(s)
        film?.invoke(Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Shade))
        // Over the film, under the buttons: a touch anywhere stops it, or plays.
        if (stage != Stage.OFFICIAL && stage != Stage.NO_NETWORK) Box(Modifier.matchParentSize().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = toggle, role = Role.Button) { actions.toggle(page) })
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(top = Space.touch + Space.s)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.align(Alignment.Center).padding(horizontal = 64.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    when {
                        stage == Stage.NO_NETWORK -> { Icon(DurusIcons.CloudOff, null, Modifier.size(32.dp)); Said(stringResource(R.string.ui2_short_offline), true); Said(stringResource(R.string.ui2_short_offline_text), false) }
                        stage == Stage.BLOCKED -> {
                            Icon(DurusIcons.Retry, null, Modifier.size(32.dp)); Said(stringResource(if (play.gone) R.string.ui2_short_gone else R.string.ui2_play_refused), true)
                            if (!play.gone) Pill(stringResource(R.string.ui2_retry), actions.again)
                        }
                        stage == Stage.LOADING || play.buffering && stage == Stage.PLAYING -> Turn()
                        stage == Stage.PAUSED || stage == Stage.NOTHING || stage == Stage.ENDED -> Big(if (stage == Stage.ENDED) DurusIcons.Repeat else DurusIcons.PlayFilled, stringResource(if (stage == Stage.ENDED) R.string.ui2_play_again else R.string.ui2_play)) { actions.toggle(page) }
                    }
                }
                val buttons = @Composable {
                    Side(if (s.video.kept) DurusIcons.KeepFilled else DurusIcons.Keep, stringResource(if (s.video.kept) R.string.ui2_keep_remove else R.string.ui2_keep), if (s.video.kept) Amber else OnPicture.text) { actions.keep(s) }
                    Side(DurusIcons.Calendar, stringResource(R.string.ui2_day_plan)) { actions.plan(s) }
                    Side(DurusIcons.Share, stringResource(R.string.ui2_share)) { actions.share(s) }
                }
                if (low) Row(Modifier.align(Alignment.TopEnd).padding(end = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) { buttons() }
                else Column(Modifier.align(if (huge) Alignment.TopEnd else Alignment.BottomEnd).padding(end = Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) { buttons() }
            }
            Column(Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.screen, top = Space.m, bottom = Space.l)) {
                Column(if (huge) Modifier.heightIn(max = if (low) 48.dp else 150.dp).verticalScroll(rememberScrollState()) else Modifier) {
                    Text(sameOrder(s.video.title), color = OnPicture.text, style = Type.section, maxLines = if (huge) Int.MAX_VALUE else if (low) 1 else 3, overflow = TextOverflow.Ellipsis)
                    s.video.titleAr?.takeIf { !huge && !low }?.let { ArabicText(it, color = OnPicture.text.copy(alpha = 0.85f), maxLines = 1) }
                }
                if (s.video.scholar.isNotBlank()) Row(
                    (if (s.who != null) Modifier.clip(Radius.button).clickable(role = Role.Button) { actions.who(s) } else Modifier).heightIn(min = Space.touch),
                    horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(sameOrder(s.video.scholar), Modifier.weight(1f, fill = false), color = OnPicture.text, style = Type.kicker, maxLines = if (huge) 2 else 1, overflow = TextOverflow.Ellipsis)
                    if (s.who != null) Icon(DurusIcons.Right, null, Modifier.size(16.dp), tint = OnPicture.text)
                }
                Line(place)
                val done = stage == Stage.ENDED
                Wide(stringResource(R.string.ui2_short_next), if (done) Amber else Color(0x29FFFFFF), if (done) OnAmber else OnPicture.text, onNext, DurusIcons.Down)
            }
        }
    }
}

/** The black bands of YouTube around an upright picture go out of the screen. */
@Composable
private fun BoxScope.Still(s: ShortUi) {
    var attempt by remember(s.item.videoId) { mutableIntStateOf(0) }
    val url = s.video.images.getOrNull(attempt)
    if (url != null) AsyncImage(url, null, Modifier.matchParentSize().graphicsLayer { scaleX = 1.34f; scaleY = 1.34f }, contentScale = ContentScale.Crop, onError = { attempt++ })
    else Box(Modifier.matchParentSize().background(OnPicture.empty), contentAlignment = Alignment.Center) {
        s.video.scholarAr?.let { Text(it, Modifier.padding(bottom = 220.dp, start = Space.xl, end = Space.xl), color = OnPicture.text.copy(alpha = 0.35f), style = Type.calligraphy(32), textAlign = TextAlign.Center) }
    }
}

@Composable
private fun BoxScope.Top(number: Pair<Int, Int>?, actions: ShortsActions) = Row(
    Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(Space.xs), verticalAlignment = Alignment.CenterVertically,
) {
    InkIconButton(DurusIcons.Back, stringResource(R.string.ui2_back), actions.back, tint = OnPicture.text)
    if (number != null) Text("${number.first} / ${number.second}", Modifier.weight(1f).padding(end = Space.touch), color = OnPicture.text, style = Type.strong, textAlign = TextAlign.Center)
}

/** Clear, and finished: nothing begins again by itself. */
@Composable
private fun End(more: Boolean, actions: ShortsActions) = Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(top = Space.touch), contentAlignment = Alignment.Center) {
    Column(Modifier.widthIn(max = 420.dp).verticalScroll(rememberScrollState()).padding(horizontal = Space.screen), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(DurusIcons.Check, null, Modifier.size(48.dp), tint = Amber)
        Text(stringResource(R.string.ui2_short_end), Modifier.padding(top = Space.m, bottom = Space.xl), color = OnPicture.text, style = Type.section, textAlign = TextAlign.Center)
        Wide(stringResource(R.string.ui2_cards_finish), Amber, OnAmber, actions.back)
        if (more) Wide(stringResource(R.string.ui2_short_more), Color.Transparent, OnPicture.text.copy(alpha = 0.85f), actions.another, modifier = Modifier.padding(top = Space.s))
    }
}

@Composable
private fun BoxScope.Middle(icon: ImageVector, title: String, text: String?, action: String?, onAction: () -> Unit) = Column(
    Modifier.align(Alignment.Center).padding(horizontal = Space.xl, vertical = 64.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.s),
) {
    Icon(icon, null, Modifier.size(40.dp)); Said(title, true); if (text != null) Said(text, false)
    if (action != null) Pill(action, onAction)
}

@Composable private fun Said(text: String, strong: Boolean) = Text(text, color = OnPicture.text, style = if (strong) Type.strong else Type.small, textAlign = TextAlign.Center)
@Composable private fun Turn(modifier: Modifier = Modifier) { val label = stringResource(R.string.ui2_loading); CircularProgressIndicator(modifier.size(44.dp).semantics { contentDescription = label }, color = Amber, strokeWidth = 3.dp) }

@Composable
private fun Big(icon: ImageVector, label: String, onClick: () -> Unit) =
    Box(Modifier.size(72.dp).clip(Radius.pill).background(Dim).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(36.dp)) }

@Composable
private fun Side(icon: ImageVector, label: String, tint: Color = OnPicture.text, onClick: () -> Unit) = InkIconButton(icon, label, onClick, Modifier.background(Dim, Radius.pill), tint = tint)

@Composable
private fun Pill(text: String, onClick: () -> Unit) = Box(
    Modifier.clip(Radius.button).background(Amber).clickable(role = Role.Button, onClick = onClick).heightIn(min = Space.touch).padding(horizontal = Space.xl, vertical = Space.s), contentAlignment = Alignment.Center,
) { Text(text, color = OnAmber, style = Type.chip, textAlign = TextAlign.Center) }

@Composable
private fun Wide(text: String, background: Color, color: Color, onClick: () -> Unit, icon: ImageVector? = null, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().clip(Radius.button).background(background).clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = Space.l, vertical = Space.s),
    horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
) {
    if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = color)
    Text(text, color = color, style = Type.button, textAlign = TextAlign.Center)
}

/** Drawn alone each second. */
@Composable
private fun Line(place: () -> Place) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(Modifier.padding(top = Space.xs, bottom = 14.dp).fillMaxWidth().height(4.dp).drawBehind {
        val r = CornerRadius(size.height); drawRoundRect(Color(0x44FFFFFF), cornerRadius = r)
        val p = place(); val w = if (p.length > 0) size.width * (p.at.toFloat() / p.length).coerceIn(0f, 1f) else 0f
        if (w > 0) drawRoundRect(Amber, Offset(if (rtl) size.width - w else 0f, 0f), Size(w, size.height), r)
    })
}

private val Amber = Color(0xFFF0B04A)
private val OnAmber = Color(0xFF1A1203)
private val Dim = Color(0x73060E0E)
private val Shade = Brush.verticalGradient(0f to Color(0x88000000), 0.2f to Color.Transparent, 0.5f to Color.Transparent, 1f to Color(0xE6000000))
