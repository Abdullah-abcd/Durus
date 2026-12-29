package com.durus.app.ui2.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.ui2.component.DayPath
import com.durus.app.ui2.component.DaySheet
import com.durus.app.ui2.component.DayUi
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.ErrorState
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.SecondaryButton
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.Segments
import com.durus.app.ui2.component.StepState
import com.durus.app.ui2.component.StepUi
import com.durus.app.ui2.component.VideoCard
import com.durus.app.ui2.component.VideoRow
import com.durus.app.ui2.component.VideoThumb
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.component.WeekLine
import com.durus.app.ui2.component.appLocale
import com.durus.app.ui2.component.durationText
import com.durus.app.ui2.component.eventText
import com.durus.app.ui2.component.hijriText
import com.durus.app.ui2.component.longDate
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.info
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.ShelfKind
import com.durus.app.ui2.nav.Tab
import com.durus.app.ui2.nav.part
import com.durus.core.hijri.HijriDate
import com.durus.core.progress.PathDot
import com.durus.core.progress.PathState
import com.durus.core.progress.PathStep
import com.durus.core.progress.WeekDot
import com.durus.core.rec.OpenedFrom
import java.time.LocalDate
import java.time.format.TextStyle

/** What a finger can do here. */
class TodayActions(
    val play: () -> Unit = {}, val playEvent: () -> Unit = {}, val playRow: (String) -> Unit = {}, val closeEvent: () -> Unit = {}, val reopenEvent: () -> Unit = {},
    val shift: (Int) -> Unit = {}, val choose: (String?) -> Unit = {}, val retry: () -> Unit = {}, val fetch: () -> Unit = {},
    val plan: PlanActions = PlanActions(),
)

/** The plan, from any screen: a day, « Plus tard », out. */
class PlanActions(val day: (String, LocalDate) -> Unit = { _, _ -> }, val later: (String) -> Unit = {}, val remove: (String) -> Unit = {}, val keep: (String) -> Unit = {})

@Composable
fun TodayScreen() {
    val learner = LocalLearner.current ?: return TodayContent(TodayUi())
    val shell = LocalShell.current
    val assets = androidx.compose.ui.platform.LocalContext.current.applicationContext.assets
    val compilations = LocalStudy.current.compilations
    val model = viewModel { TodayModel(learner, { compilations.all().map { it.info() } }) { assets.open("paths.json").bufferedReader().use { it.readText() } } }
    val state by model.state.collectAsStateWithLifecycle()
    val update = com.durus.app.ui2.data.updateNow()
    LifecycleResumeEffect(model) { model.opened(); onPauseOrDispose { } }
    TodayContent(
        state, TodayActions(
            play = { state.hero?.let { h -> h.list?.let { learner.open(it, OpenedFrom.PLAN) } ?: learner.play(h.video.id, OpenedFrom.PLAN); shell.openPlayer() } },
            playEvent = { state.event?.let { e -> e.lesson?.let { learner.play(it.id, OpenedFrom.ELSEWHERE, e.notice.event); model.watchEvent(); shell.openPlayer() } } },
            playRow = { learner.play(it, OpenedFrom.PLAN); shell.openPlayer() },
            closeEvent = model::closeEvent, reopenEvent = model::reopenEvent, shift = model::shift, choose = model::choose,
            retry = learner::retry, fetch = learner::fetchCatalogue, plan = PlanActions(learner::schedule, learner::later, learner::remove, learner::keep),
        ), update != null,
    )
}

@Composable
fun TodayContent(state: TodayUi, actions: TodayActions = TodayActions(), update: Boolean = false) {
    val shell = LocalShell.current
    val online = LocalOnline.current
    val hands = rememberHands()
    var hijriOpen by rememberSaveable { mutableStateOf(false) }
    /** The lesson whose day is being chosen. */
    var planning by rememberSaveable { mutableStateOf<String?>(null) }
    ScreenFrame(
        stringResource(R.string.ui2_today), tab = Tab.TODAY,
        above = { DateBlock(state.today, state.hijri) { hijriOpen = true } },
        trailing = {
            Row {
            // Seen on opening, without reading: its own icon, its name under it.
            Column(
                Modifier.clip(Radius.button).clickable(role = Role.Button) { shell.open(Route.Quran) }.heightIn(min = Space.touch).widthIn(min = Space.touch)
                    .padding(horizontal = Space.xs).testTag("to-quran"),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Icon(DurusIcons.Wave, null, Modifier.size(24.dp), tint = Durus.colors.text)
                Text(stringResource(R.string.ui2_quran), style = Type.tiny)
            }
            Box {
                InkIconButton(DurusIcons.Settings, stringResource(if (update) R.string.ui2_set_with_update else R.string.ui2_settings), { shell.open(Route.Settings) })
                if (update) com.durus.app.ui2.component.AmberDot(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).size(8.dp))
            }
            }
        },
    ) {
        when (state.phase) {
            Phase.LOADING -> part("loading") { LoadingState() }
            Phase.BROKEN -> part("broken") { ErrorState(actions.retry) }
            Phase.READY -> {
                part("week") { Week(state.week) }
                state.event?.let { e -> part("event") { Event(e, actions) } }
                val hero = state.hero
                if (hero != null) part("hero") { Hero(hero, actions) { planning = hero.video.id } }
                else if (!state.catalogue) part("hero") {
                    if (online) EmptyState(DurusIcons.Layers, stringResource(R.string.ui2_day_coming), text = stringResource(R.string.ui2_day_coming_text), action = stringResource(R.string.ui2_retry), onAction = actions.fetch)
                    else com.durus.app.ui2.component.OfflineState()
                } else part("hero") {
                    EmptyState(DurusIcons.Verified, stringResource(R.string.ui2_day_all_seen), action = stringResource(R.string.ui2_day_find), onAction = { shell.open(Route.Explore) })
                }
                if (hero != null) part("path") { Path(state.path, state.lessonWords, actions.play) }
                // Its own tab before: this is the way to it.
                part("thread") { SecondaryButton(stringResource(R.string.ui2_thread), { shell.open(Route.Thread) }, Modifier.padding(top = Space.m).testTag("to-thread"), DurusIcons.Thread) }
                if (state.subjects.isNotEmpty()) part("ask") { Ask(state.subjects, actions.choose) }
                if (state.next.isNotEmpty()) {
                    part("next") { SectionTitle(stringResource(R.string.ui2_day_next)) }
                    state.next.forEach { (v) ->
                        part("n:${v.id}", "video") { VideoRow(v, { actions.playRow(v.id) }) { InkIconButton(DurusIcons.Calendar, stringResource(R.string.ui2_day_plan), { planning = v.id }) } }
                    }
                }
                // Last, after all the day asks: offered, never required.
                if (state.after.isNotEmpty()) part("after") {
                    Column(Modifier.testTag("after-day")) {
                        SectionTitle(stringResource(R.string.ui2_day_after))
                        for (c in state.after) CompilationRow(c, hands)
                        QuietButton(stringResource(R.string.ui2_day_after_all), { shell.open(Route.Shelf(ShelfKind.COMPILATIONS)) })
                    }
                }
            }
        }
    }
    if (hijriOpen) HijriSheet(state.hijri, state.shift, actions.shift) { hijriOpen = false }
    planning?.let { id ->
        val hero = state.hero?.takeIf { it.video.id == id }
        PlanSheet(id, state.today, hero?.planned ?: true, if (hero != null) hero.day else state.next.firstOrNull { it.video.id == id }?.day, actions.plan) { planning = null }
    }
}

/** The sheet « Quand ? », and what was done said in a few words. */
@Composable
fun PlanSheet(id: String, today: LocalDate, planned: Boolean, day: LocalDate?, actions: PlanActions, onClosed: () -> Unit) {
    val messages = LocalMessages.current
    val locale = appLocale()
    val onDay = stringResource(R.string.ui2_day_planned)
    val later = stringResource(R.string.ui2_day_kept)
    val removed = stringResource(R.string.ui2_day_removed)
    DaySheet(
        today, planned, day, onClosed,
        onDay = { actions.day(id, it); messages.show(onDay.format(longDate(it, locale))) },
        onLater = { actions.later(id); messages.show(later) },
        onRemove = { actions.remove(id); messages.show(removed) },
    )
}

@Composable
private fun DateBlock(today: LocalDate, hijri: HijriDate?, onHijri: () -> Unit) = Column {
    val label = stringResource(R.string.ui2_day_hijri)
    Column(
        (if (hijri != null) Modifier.clip(Radius.button).clickable(onClickLabel = label, role = Role.Button, onClick = onHijri) else Modifier).heightIn(min = Space.touch).padding(end = Space.s),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(sameOrder(longDate(today, appLocale())), style = Type.kicker)
        if (hijri != null) Row(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalAlignment = Alignment.CenterVertically) {
            Text(sameOrder(hijriText(hijri)), Modifier.weight(1f, fill = false), color = Durus.colors.text2, style = Type.small)
            Icon(DurusIcons.Down, null, Modifier.size(14.dp), tint = Durus.colors.text2)
        }
    }
}

@Composable
private fun Week(dots: List<WeekDot>) {
    val locale = appLocale()
    WeekLine(
        dots.map { DayUi(it.day.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale), it.day.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale), it.done, it.today) },
        Modifier.padding(top = Space.m, bottom = 14.dp),
    )
}

/** Open: the thin card of the first opening. Closed: the chip alone. The lesson of the day stays below, whole. */
@Composable
private fun Event(e: EventUi, actions: TodayActions) {
    val c = Durus.colors
    val depends = stringResource(R.string.ui2_day_announced)
    val messages = LocalMessages.current
    val lesson = e.lesson
    if (!e.open || lesson == null) {
        val touch: (() -> Unit)? = if (lesson != null) actions.reopenEvent else if (e.notice.event.announced) ({ messages.show(depends) }) else null
        Row(
            Modifier.padding(bottom = Space.m).clip(Radius.pill).background(c.surface2).then(if (touch != null) Modifier.clickable(role = Role.Button, onClick = touch) else Modifier)
                .heightIn(min = if (touch != null) Space.touch else 40.dp).padding(horizontal = Space.l, vertical = Space.s).testTag("event-chip"),
            horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(DurusIcons.Crescent, null, Modifier.size(18.dp), tint = c.text2)
            Text(eventText(e.notice), Modifier.weight(1f, fill = false), style = Type.chip)
        }
        return
    }
    val huge = Durus.textSize.isHuge
    Row(
        Modifier.padding(bottom = Space.m).fillMaxWidth().clip(Radius.card).background(c.amber.copy(alpha = 0.16f)).testTag("event-card"),
        horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clickable(role = Role.Button, onClick = actions.playEvent).heightIn(min = 96.dp).padding(start = Space.m, top = Space.m, bottom = Space.m),
            horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!huge) VideoThumb(lesson, Modifier.width(88.dp), badges = false)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(eventText(e.notice), color = c.text2, style = Type.tiny)
                Text(sameOrder(lesson.title), style = Type.kicker, maxLines = if (huge) Int.MAX_VALUE else 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalAlignment = Alignment.CenterVertically) {
                    Icon(DurusIcons.PlayFilled, null, Modifier.size(16.dp))
                    Text(watchText(lesson), style = Type.kicker)
                }
                if (e.notice.about) Text(depends, color = c.text2, style = Type.tiny)
            }
        }
        InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_day_event_close), actions.closeEvent, Modifier.align(Alignment.Top))
    }
}

@Composable
private fun watchText(v: VideoUi) = if (v.durationSec > 0) stringResource(R.string.ui2_day_watch, durationText(v.durationSec)) else stringResource(R.string.ui2_day_watch_plain)

@Composable
private fun Hero(h: HeroUi, actions: TodayActions, onPlan: () -> Unit) {
    val shell = LocalShell.current
    Text(
        stringResource(
            when (h.kicker) {
                Kicker.RESUME -> R.string.ui2_day_resume_here
                Kicker.PLANNED -> R.string.ui2_day_for_today
                Kicker.NEXT_LESSON -> R.string.ui2_day_next_lesson
                Kicker.LATER -> R.string.ui2_day_you_kept
                Kicker.SUGGESTED -> R.string.ui2_day_lesson
                Kicker.WELCOME -> R.string.ui2_day_to_begin
                Kicker.FREE -> R.string.ui2_day_free
                Kicker.COMPLETE -> R.string.ui2_day_complete
                Kicker.DOWNLOADED -> R.string.ui2_day_in_phone
            },
        ),
        Modifier.padding(bottom = Space.xs), color = Durus.colors.text2, style = Type.kicker,
    )
    val watch: @Composable () -> Unit = {
        val m = Modifier.testTag("watch")
        val enabled = !h.video.needsNetwork
        if (h.free) SecondaryButton(stringResource(R.string.ui2_day_watch_plain), actions.play, m, DurusIcons.PlayFilled, enabled = enabled)
        else PrimaryButton(
            when {
                h.resume -> stringResource(if (h.piece) R.string.ui2_day_resume_piece else R.string.ui2_day_resume, h.minutes.toString())
                h.piece -> stringResource(R.string.ui2_day_watch, durationText(h.minutes * 60L))
                else -> watchText(h.video)
            },
            actions.play, m, DurusIcons.PlayFilled, enabled = enabled,
        )
    }
    // A long lesson: the picture itself says today asks only a part of it, « 15 min sur 1 h 33 », not a bare 1 h 33.
    val part = if (h.piece && !h.free) stringResource(R.string.ui2_day_piece_of, durationText(h.minutes * 60L), durationText(h.video.durationSec)) else null
    VideoCard(h.video, { if (!h.video.needsNetwork) actions.play() }, onScholar = h.scholarId?.let { id -> { shell.open(Route.Scholar(id)) } }, length = part) {
        watch()
        val other: @Composable (Modifier) -> Unit = { m -> QuietButton(stringResource(R.string.ui2_day_other), { shell.open(Route.Explore) }, m, DurusIcons.Explore) }
        // The path is already the plan: no day to choose for its lesson.
        val plan: @Composable (Modifier) -> Unit = { m -> if (h.list == null) QuietButton(stringResource(R.string.ui2_day_plan), onPlan, m, DurusIcons.Calendar) }
        if (Durus.textSize.isHuge) { other(Modifier); plan(Modifier) }
        else Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s)) { other(Modifier.weight(1f)); plan(Modifier.weight(1f)) }
    }
}

@Composable
private fun Path(dots: List<PathDot>, lessonWords: Boolean, play: () -> Unit) {
    val shell = LocalShell.current
    DayPath(
        dots.map { d ->
            val state = when (d.state) { PathState.DONE -> StepState.DONE; PathState.CURRENT -> StepState.CURRENT; else -> StepState.LATER }
            when (d.step) {
                PathStep.WATCH -> StepUi(stringResource(R.string.ui2_day_step_watch), state, play)
                PathStep.WORDS -> StepUi(stringResource(if (lessonWords) R.string.ui2_day_step_words else R.string.ui2_day_step_cards), state) { shell.open(Route.Cards()) }
                PathStep.FINISHED -> StepUi(stringResource(R.string.ui2_day_step_done), state)
            }
        },
        Modifier.padding(top = Space.m),
    )
}

/** Once in a life: one touch is enough. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ask(subjects: List<SubjectChoice>, choose: (String?) -> Unit) = Column(
    Modifier.padding(top = Space.l).fillMaxWidth().background(Durus.colors.surface, Radius.card).padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m),
) {
    Text(stringResource(R.string.ui2_day_ask), style = Type.section)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        subjects.forEach { s -> InkChip(s.name, false, { choose(s.id) }, maxLines = 2) }
    }
    QuietButton(stringResource(R.string.ui2_day_later), { choose(null) })
}

/** The same choice as in Settings. */
@Composable
fun HijriSheet(date: HijriDate?, shift: Int, onShift: (Int) -> Unit, onClosed: () -> Unit) =
    InkSheet(stringResource(R.string.ui2_day_hijri), onClosed, footer = { close -> PrimaryButton(stringResource(R.string.ui2_close), close) }) {
        if (date != null) Text(sameOrder(hijriText(date)), Modifier.fillMaxWidth().padding(bottom = Space.m), style = Type.title, textAlign = TextAlign.Center)
        HijriChoice(shift, onShift)
    }

@Composable
fun HijriChoice(shift: Int, onShift: (Int) -> Unit) {
    Segments(listOf(-1 to stringResource(R.string.ui2_day_minus), 0 to stringResource(R.string.ui2_day_computed), 1 to stringResource(R.string.ui2_day_plus)), shift, onShift)
    Text(stringResource(R.string.ui2_day_hijri_note), Modifier.padding(top = Space.m), color = Durus.colors.text2, style = Type.small)
}
