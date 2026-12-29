package com.durus.app.ui2.screen

import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.rememberUpdatedState
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.Study
import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.player.Playback
import com.durus.app.player2.Pip
import com.durus.app.ui2.component.ActionRow
import com.durus.app.ui2.component.ActionUi
import com.durus.app.ui2.component.ArabicText
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.MiniUi
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.ScholarLine
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.VideoRow
import com.durus.app.ui2.component.VideoThumb
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.component.eventName
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.part
import com.durus.core.rec.OpenedFrom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What a finger can do under the picture. */
class PlayerActions(
    val picture: PictureActions = PictureActions(), val open: (String) -> Unit = {}, val openPlan: (String) -> Unit = {}, val toPlan: () -> Unit = {}, val toDraw: () -> Unit = {},
    val keep: (VideoUi) -> Unit = {}, val plan: PlanActions = PlanActions(), val download: () -> Unit = {}, val share: () -> Unit = {},
    val jump: (Int) -> Unit = {}, val whole: () -> Unit = {},
    val cards: () -> Unit = {}, val cardsLater: () -> Unit = {}, val setSpeed: (Float) -> Unit = {},
)

/** The layer over the tabs, not a [Route]. [playing]: what the small player shows, until the page knows more. */
@Composable
fun PlayerScreen(playing: MiniUi?) {
    val learner = LocalLearner.current
        ?: return PlayerContent(PlayerUi(if (playing == null) Stage.NOTHING else Stage.PAUSED, playing?.video), MutableStateFlow(Place()), PlayerActions(LocalShell.current.let { s -> PictureActions(small = s::closePlayer) }))
    val shell = LocalShell.current
    val messages = LocalMessages.current
    val context = LocalContext.current
    val study = LocalStudy.current
    val model = viewModel { PlayerModel(learner, study) }
    val state by model.state.collectAsStateWithLifecycle()
    val asked by Playback.fullscreen.collectAsStateWithLifecycle()
    val bare by Pip.showing.collectAsStateWithLifecycle()
    val config = LocalConfiguration.current
    // The button, or the phone turned on its side (a tablet has the room for both).
    val full = asked || config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenHeightDp < 600
    FullScreen(full || bare)
    BackHandler(asked) { Playback.setFullscreen(context, false) }
    val activity = context as? Activity
    val tomorrow = stringResource(R.string.ui2_day_planned).let { it.format(stringResource(R.string.ui2_day_tomorrow)) }
    val video = state.video
    var sharingAt by rememberSaveable { mutableStateOf<Int?>(null) }
    PlayerContent(
        state, model.place, full = full || bare, bare = bare,
        actions = playerActions(
            state, learner, study,
            picture = PictureActions(
                small = shell::closePlayer, toggle = Playback::togglePlay, seek = { Playback.player?.seekTo(it) },
                jump = { s -> Playback.player?.let { p -> p.seekTo((p.currentPosition + s * 1_000L).coerceAtLeast(0)) } },
                hold = { Playback.player?.setPlaybackSpeed(if (it) 2f else Playback.speed.value) },
                next = Playback::next, previous = Playback::previous, subtitles = { Playback.setSubtitles(!state.subtitles) },
                window = activity?.takeIf { Pip.supported(it) }?.let { a -> { Pip.open(a, Playback.sessionPlayer?.videoSize?.let { it.width to it.height } ?: (0 to 0)) } },
                full = { if (full && !asked) shell.closePlayer() else Playback.setFullscreen(context, !asked) },
                retry = model::retry, official = model::official, again = model::again,
                tomorrow = { video?.let { learner.schedule(it.id, state.today.plusDays(1)); Playback.player?.pause(); shell.closePlayer(); messages.show(tomorrow) } },
                downloads = { learner.showDownloads.value = true; shell.open(Route.Thread) }, nextNow = Playback::playUpNextNow, stopNext = Playback::cancelUpNext,
            ),
            setSpeed = Playback::setSpeed, place = { model.place.value }, jump = Playback::jumpTo,
        ) { at -> sharingAt = at },
        picture = { RealPicture(state, it) }, subtitles = { m, onWord -> if (state.subtitles) Subtitles(m, onWord) },
        passage = { at, word, onClosed -> video?.let { AddCardSheet(state.piece?.id?.video ?: it.id, at + (state.piece?.id?.startSec ?: 0) * 1000L, onClosed, word) } },
    )
    sharingAt?.let { at -> if (video != null) ShareSheet(video, at, rememberSharing()) { sharingAt = null } }
}

/** Everything under the film: written through the one [Learner], as in all the other screens. */
@Composable
internal fun playerActions(state: PlayerUi, learner: Learner, study: Study, picture: PictureActions, setSpeed: (Float) -> Unit, place: () -> Place = { Place() }, jump: (Int) -> Unit = {}, shareAt: (Int) -> Unit = {}): PlayerActions {
    val sharing = rememberSharing()
    val shell = LocalShell.current; val messages = LocalMessages.current; val context = LocalContext.current
    val downloading = stringResource(R.string.ui2_play_download_begins); val gone = stringResource(R.string.ui2_day_removed); val kept = stringResource(R.string.ui2_day_kept)
    val video = state.video
    return PlayerActions(
        picture,
        open = { learner.play(it, OpenedFrom.RECOMMENDED, state.below.event) }, openPlan = { learner.play(it, OpenedFrom.PLAN) },
        // The plan again: the lessons that follow one another are counted from zero.
        toPlan = { learner.change { it.copy(chain = 0, draw = null) }; shell.open(Route.Today) },
        // Explorer opens on the card that was touched.
        toDraw = { study.backToDraw.value = learner.now.value?.choices?.draw; shell.open(Route.Explore) },
        keep = { v -> if (v.kept) { learner.remove(v.id); messages.show(gone) } else { learner.keep(v.id); messages.show(kept) } },
        plan = PlanActions(learner::schedule, learner::later, learner::remove, learner::keep),
        download = { video?.let { learner.download(it.id); messages.show(downloading) } },
        share = {
            val at = place()
            when {
                video == null -> Unit
                state.piece != null -> sharing.extract(video.title, video.scholar, state.piece.id)
                // In the middle: from the beginning or from here. Near its start, or ended: nothing to ask.
                state.stage != Stage.ENDED && at.at >= 30_000 && at.at < at.length - 10_000 -> shareAt((at.at / 1000).toInt())
                else -> sharing.lesson(video)
            }
        },
        jump = jump, whole = { state.piece?.let { p -> p.whole?.let { study.act("compilation_whole") { study.hands.playFrom(it, p.id.startSec * 1000L) } } } },
        cards = { shell.open(Route.Cards(video?.id?.takeIf { state.lessonCards })) }, cardsLater = { learner.change { it.copy(wordsLater = learner.today().toEpochDay()) } }, setSpeed = setSpeed,
    )
}

@Composable
fun PlayerContent(
    state: PlayerUi, place: StateFlow<Place>, actions: PlayerActions = PlayerActions(), full: Boolean = false, bare: Boolean = false,
    picture: @Composable (Modifier) -> Unit = { m -> state.video?.let { VideoThumb(it, m, badges = false, shape = RectangleShape) } },
    /** The words over the film; a touch on one gives it (null: on none of them). */
    subtitles: @Composable (Modifier, onWord: (String?) -> Unit) -> Unit = { _, _ -> },
    /** « Garder ce passage », at that moment of the lesson. */
    passage: @Composable (positionMs: Long, word: String?, onClosed: () -> Unit) -> Unit = { _, _, _ -> },
) {
    var speeds by rememberSaveable { mutableStateOf(false) }
    var planning by rememberSaveable { mutableStateOf(false) }
    var passageAt by rememberSaveable { mutableStateOf<Long?>(null) }
    var word by rememberSaveable { mutableStateOf<String?>(null) }
    var goesOn by rememberSaveable { mutableStateOf(false) }
    // The lesson waits while the sheet is open, and goes on after it only if it was playing.
    val playing by rememberUpdatedState(state.stage == Stage.PLAYING)
    val stopped by rememberUpdatedState(state.stage == Stage.PAUSED)
    val keepPassage: (String?) -> Unit = { w -> goesOn = playing; if (playing) actions.picture.toggle(); word = w; passageAt = place.value.at }
    val on = remember(actions) { actions.picture.withSpeed { speeds = true } }
    // Cards are offered: the next lesson of the path waits for a touch, or the offer would go away after a few seconds.
    // Only the first card ever: for who has cards, the next lesson of a book starts as before.
    val offers = state.stage == Stage.ENDED && state.firstCard
    LaunchedEffect(offers, state.countdown != null) { if (offers && state.countdown != null) actions.picture.stopNext() }
    val list = rememberLazyListState()
    LaunchedEffect(state.video?.id) { list.scrollToItem(0) }
    // The lesson ends: what comes next (the way back, the cards) is at the top of the page, wherever it had been read to.
    LaunchedEffect(state.stage == Stage.ENDED) { if (state.stage == Stage.ENDED) list.scrollToItem(0) }
    // « Garder ce passage » comes when the lesson begins to play, above a title that stays where it is: it would be there, unseen.
    val canKeep = (state.stage == Stage.PLAYING || state.stage == Stage.PAUSED) && (state.piece == null || state.piece.whole != null)
    LaunchedEffect(canKeep) { if (canKeep && list.firstVisibleItemIndex <= 1 && list.firstVisibleItemScrollOffset == 0) list.scrollToItem(0) }
    // Very large words over the picture: it scrolls with the page, or it would take the whole screen.
    val scrolls = !full && Durus.textSize.isHuge && state.stage in setOf(Stage.BLOCKED, Stage.ENDED, Stage.NO_NETWORK)
    val film: @Composable () -> Unit = { PlayerPicture(state, place, full, bare, on, if (full) Modifier.fillMaxSize() else Modifier.fillMaxWidth(), { subtitles(it, keepPassage) }, picture) }
    val video = state.video
    if (video == null) Column(Modifier.fillMaxSize().statusBarsPadding()) {
        InkIconButton(DurusIcons.Down, stringResource(R.string.ui2_player_small), on.small, Modifier.padding(Space.s))
        if (state.stage == Stage.NOTHING) EmptyState(DurusIcons.Play, stringResource(R.string.ui2_play_nothing), action = stringResource(R.string.ui2_play_to_plan), onAction = actions.toPlan)
    }
    else if (full) film()
    else Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().background(Durus.colors.background)) {
        if (!scrolls) film()
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, contentPadding = PaddingValues(bottom = Space.xl)) {
            if (scrolls) item("film") { film() }
            if (state.stage == Stage.ENDED && state.fromDraw) part("back") { BackPair(actions) }
            if (canKeep) part("passage") {
                InkChip(stringResource(R.string.ui2_cards_add), false, { keepPassage(null) }, Modifier.padding(top = Space.m), icon = DurusIcons.Words, maxLines = 2)
            }
            part("titles") { Titles(video, state) }
            if (state.piece != null) { piece(state.piece, state.stage == Stage.ENDED, actions); return@LazyColumn }
            part("actions") { Actions(state, video, actions) { planning = true } }
            if (state.stage == Stage.ENDED && state.cards > 0) part("cards") { Cards(state, actions) }
            if (state.stage == Stage.ENDED && state.firstCard) part("first-card") { FirstCard({ keepPassage(null) }, actions.cardsLater) }
            belowLesson(state, actions)
        }
    }
    passageAt?.let { at -> if (video != null) passage(at, word) { passageAt = null; if (goesOn && stopped) actions.picture.toggle(); goesOn = false } }
    if (planning && video != null) PlanSheet(video.id, state.today, video.kept, state.day, actions.plan) { planning = false }
    if (speeds) SpeedSheet(state.speed, actions.setSpeed) { speeds = false }
}

private fun PictureActions.withSpeed(open: () -> Unit) =
    PictureActions(small, toggle, seek, jump, hold, next, previous, open, subtitles, window, full, retry, official, tomorrow, again, downloads, nextNow, stopNext)

/** Under an extract: its lesson, sharing, and the other extracts. */
private fun LazyListScope.piece(p: PieceUi, ended: Boolean, actions: PlayerActions) {
    part("piece-actions") {
        ActionRow(
            listOfNotNull(
                ActionUi(DurusIcons.Play, stringResource(R.string.ui2_comp_whole), actions.whole).takeIf { p.whole != null },
                ActionUi(DurusIcons.Share, stringResource(R.string.ui2_share), actions.share),
            ),
            Modifier.padding(top = Space.s),
        )
    }
    part("piece-title") { SectionTitle(stringResource(R.string.ui2_comp_here)); Text(sameOrder(p.title), color = Durus.colors.text2, style = Type.small) }
    p.items.forEachIndexed { i, item ->
        part(item.videoId, "extract") { ExtractRow(i + 1, item.title, item.channelName, item.durationSec, ended || i < p.index, !ended && i == p.index, { actions.jump(i) }) }
    }
}

@Composable
private fun Titles(video: VideoUi, state: PlayerUi) {
    val shell = LocalShell.current
    state.surah?.let { Text(sameOrder(it.toString() + " · " + surahName(it)), Modifier.padding(top = Space.l).testTag("player-surah"), color = Durus.colors.amber, style = Type.title) }
    Text(sameOrder(video.title), Modifier.padding(top = if (state.surah == null) Space.l else Space.xs).semantics { heading() }, style = Type.title)
    video.titleAr?.let { ArabicText(it, latinSize = 14) }
    ScholarLine(video.scholar, state.scholarId?.let { id -> { shell.open(Route.Scholar(id)) } })
    state.book?.let { b ->
        Row(
            Modifier.clip(Radius.button).clickable(role = Role.Button) { shell.open(Route.Book(b.id)) }.heightIn(min = Space.touch).padding(end = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(DurusIcons.Book, null, Modifier.size(20.dp), tint = Durus.colors.text2)
            Text(sameOrder(b.lesson?.let { stringResource(R.string.ui2_play_book, b.title, it.toString()) } ?: b.title), Modifier.weight(1f, fill = false), color = Durus.colors.text2, style = Type.chip)
            Icon(DurusIcons.Right, null, Modifier.size(16.dp), tint = Durus.colors.text2)
        }
    }
}

@Composable
private fun Actions(state: PlayerUi, video: VideoUi, actions: PlayerActions, onPlan: () -> Unit) = ActionRow(
    listOf(
        ActionUi(if (video.kept) DurusIcons.KeepFilled else DurusIcons.Keep, stringResource(if (video.kept) R.string.ui2_play_kept else R.string.ui2_play_keep), { actions.keep(video) }, video.kept),
        ActionUi(DurusIcons.Calendar, stringResource(R.string.ui2_day_plan), onPlan, state.day != null),
        when (state.saved) {
            Saved.YES -> ActionUi(DurusIcons.Check, stringResource(R.string.ui2_play_downloaded), actions.picture.downloads, on = true)
            Saved.RUNNING -> ActionUi(DurusIcons.Download, stringResource(R.string.ui2_play_percent, state.percent.toString()), actions.picture.downloads, on = true)
            Saved.FAILED -> ActionUi(DurusIcons.Retry, stringResource(R.string.ui2_retry), actions.download, enabled = state.online)
            Saved.NO -> ActionUi(DurusIcons.Download, stringResource(R.string.ui2_play_download), actions.download, enabled = state.online)
        },
        ActionUi(DurusIcons.Share, stringResource(R.string.ui2_play_share), actions.share),
    ),
    Modifier.padding(top = Space.s),
)

@Composable
private fun Cards(state: PlayerUi, actions: PlayerActions) = Column(
    Modifier.padding(top = Space.m).fillMaxWidth().background(Durus.colors.surface, Radius.card).padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m),
) {
    Text(stringResource(if (state.lessonCards) R.string.ui2_play_lesson_words else R.string.ui2_play_cards, state.cards.toString()), style = Type.section)
    PrimaryButton(stringResource(R.string.ui2_play_cards_see), actions.cards, icon = DurusIcons.Words)
    QuietButton(stringResource(R.string.ui2_day_later), actions.cardsLater)
}

/** No card yet: the first one is kept from the lesson that has just been heard. */
@Composable
private fun FirstCard(add: () -> Unit, later: () -> Unit) = Column(
    Modifier.padding(top = Space.m).fillMaxWidth().background(Durus.colors.surface, Radius.card).padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m),
) {
    Text(stringResource(R.string.ui2_play_first_card), style = Type.section)
    PrimaryButton(stringResource(R.string.ui2_cards_add), add, icon = DurusIcons.Words)
    QuietButton(stringResource(R.string.ui2_day_later), later)
}

/** The two ways back, side by side; one under the other when the words are large. */
@Composable
private fun BackPair(actions: PlayerActions) {
    val draw: @Composable (Modifier) -> Unit = { QuietButton(stringResource(R.string.ui2_play_to_draw), actions.toDraw, it, DurusIcons.Shuffle) }
    val plan: @Composable (Modifier) -> Unit = { QuietButton(stringResource(R.string.ui2_play_to_plan), actions.toPlan, it, DurusIcons.Today) }
    if (Durus.textSize.isLarge) Column(Modifier.padding(top = Space.m)) { draw(Modifier); plan(Modifier) }
    else Row(Modifier.padding(top = Space.m), horizontalArrangement = Arrangement.spacedBy(Space.xs)) { draw(Modifier.weight(1f)); plan(Modifier.weight(1f)) }
}

/** The event first, then the plan when three lessons followed one another, then what goes with this one. Never anything seen. */
private fun LazyListScope.belowLesson(state: PlayerUi, actions: PlayerActions) {
    val b = state.below
    if (b.eventLessons.isNotEmpty() && b.event != null) {
        part("event") { SectionTitle(stringResource(eventName(b.event))) }
        b.eventLessons.forEach { line(it, actions) }
    }
    val plan = b.plan
    if (b.planFirst && plan != null) part("plan-first") {
        SectionTitle(stringResource(R.string.ui2_play_your_plan))
        VideoRow(plan, { actions.openPlan(plan.id) })
        PrimaryButton(stringResource(R.string.ui2_play_plan_go), { actions.openPlan(plan.id) }, Modifier.padding(top = Space.s), DurusIcons.PlayFilled)
    }
    if (b.any) part("from") { SectionTitle(stringResource(R.string.ui2_play_from_here)) }
    b.next?.let { v -> part("l1", "label") { Label(R.string.ui2_play_what_follows) }; line(v, actions) }
    if (b.further.isNotEmpty()) { part("l2", "label") { Label(R.string.ui2_play_further) }; b.further.forEach { line(it, actions) } }
    if (b.complement.isNotEmpty()) { part("l3", "label") { Label(R.string.ui2_play_complement) }; b.complement.forEach { line(it, actions) } }
    if (state.fromDraw) { if (state.stage != Stage.ENDED) part("back") { BackPair(actions) } }
    else part("to-plan") { QuietButton(stringResource(R.string.ui2_play_to_plan), actions.toPlan, Modifier.padding(top = Space.m), DurusIcons.Today) }
}

@Composable
private fun Label(text: Int) = Text(stringResource(text), Modifier.padding(top = Space.s), color = Durus.colors.text2, style = Type.kicker)

private fun LazyListScope.line(v: VideoUi, actions: PlayerActions) = part("v:${v.id}", "video") {
    VideoRow(v, { if (!v.needsNetwork) actions.open(v.id) }) {
        InkIconButton(
            if (v.kept) DurusIcons.KeepFilled else DurusIcons.Keep, stringResource(if (v.kept) R.string.ui2_play_kept else R.string.ui2_play_keep), { actions.keep(v) },
            tint = if (v.kept) Durus.colors.amber else Color.Unspecified,
        )
    }
}

private val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedSheet(speed: Float, onSpeed: (Float) -> Unit, onClosed: () -> Unit) = InkSheet(stringResource(R.string.ui2_play_speed), onClosed) { close ->
    FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = 3, horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        speeds.forEach { s -> Box(Modifier.weight(1f)) { InkChip(speedText(s, uiLanguage()), s == speed, { onSpeed(s); close() }, fill = true) } }
    }
}
