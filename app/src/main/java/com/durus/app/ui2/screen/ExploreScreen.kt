package com.durus.app.ui2.screen

import com.durus.core.rec.OpenedFrom
import com.durus.app.ui2.data.DrawPlace
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.ErrorState
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.OfflineState
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.SubjectBar
import com.durus.app.ui2.component.VideoRow
import com.durus.app.ui2.component.VideoThumb
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.component.bigPicture
import com.durus.app.ui2.component.durationText
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.OnTabAgain
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.ShelfKind
import com.durus.app.ui2.nav.Tab
import com.durus.app.ui2.nav.part
import com.durus.core.discover.Why
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val AskSaver: Saver<Ask, Any> = listSaver({ listOf(it.text, it.subject, it.seen, it.length?.name, it.scholar) }, { l ->
    Ask(l[0] as String, l[1] as String?, l[2] as Boolean, (l[3] as String?)?.let { n -> Length.entries.firstOrNull { it.name == n } }, l[4] as String?)
})

@Composable
fun ExploreScreen() {
    val study = LocalStudy.current; val language = uiLanguage(); val online = LocalOnline.current
    val vm = viewModel(key = "explore-$language") { ExploreViewModel(study, language) }
    val state by vm.state.collectAsStateWithLifecycle()
    var ask by rememberSaveable(stateSaver = AskSaver) { mutableStateOf(Ask()) }
    LaunchedEffect(vm, ask, online) { vm.ask(ask, online) }
    LifecycleResumeEffect(vm) {
        if (vm.isLate() && study.backToDraw.value == null) ask = Ask()
        onPauseOrDispose { vm.leave() }
    }
    // « Revenir au tirage », in the player: the draw of that lesson, without search or filter.
    val back by study.backToDraw.collectAsStateWithLifecycle()
    LaunchedEffect(back) { back?.let { ask = Ask(subject = it.subject) } }
    ExploreContent(state, ask, { ask = it }, rememberHands(), study::retry, vm::newDraw, vm::more, back) { study.backToDraw.value = null }
}

/** Where the card of [video] is in the list: the head, the bar, the chosen subject, the title, then each card and what follows it. */
private fun placeOf(video: String, state: ExploreUiState, draw: DrawUi): Int {
    val title = 2 + (if (state.chosen != null) 1 else 0)
    val at = draw.cards.indexOfFirst { it.video.id == video }
    return if (at < 0) title else title + 1 + at + draw.cards.take(at).count { it.after != null }
}

@Composable
fun ExploreContent(state: ExploreUiState, ask: Ask, onAsk: (Ask) -> Unit, hands: LessonHands, onRetry: () -> Unit, onNewDraw: () -> Unit, onMore: () -> Unit, back: DrawPlace? = null, onBack: () -> Unit = {}) {
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val list = rememberLazyListState(); val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val online = LocalOnline.current
    // Another subject, another list: from its beginning, under the bar that does not move.
    val ask2: (Ask) -> Unit = { now -> onAsk(now); if (list.firstVisibleItemIndex > 1) scope.launch { list.scrollToItem(1) } }
    LaunchedEffect(back, state.draw, ask) {
        val draw = state.draw?.takeIf { back != null && ask == Ask(subject = back.subject) && it.subject == back.subject } ?: return@LaunchedEffect
        // Under the bar that does not move.
        val bar = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "frame-fixed" }?.size ?: 0
        list.scrollToItem(placeOf(back!!.video, state, draw), -bar)
        onBack()
    }
    OnTabAgain(Tab.EXPLORE) { focus.clearFocus(); onAsk(Ask()) }
    ScreenFrame(
        stringResource(R.string.ui2_explore), tab = Tab.EXPLORE, list = list,
        head = { SearchField(ask, { onAsk(ask.copy(text = it)) }) { sheet = "filters" } },
        fixed = { SubjectBar(state.subjects, ask.subject, { focus.clearFocus(); ask2(ask.copy(subject = it)) }, { focus.clearFocus(); sheet = "subjects" }) },
    ) {
        if (ask.filters > 0) part("active") { ActiveFilters(ask, state, ask2) }
        val results = state.results
        when {
            state.stage == ExploreStage.FAILED -> part("error") { ErrorState(onRetry) }
            state.stage == ExploreStage.EMPTY && !online -> part("offline") { OfflineState() }
            state.stage == ExploreStage.EMPTY -> part("coming") { Coming(onRetry) }
            state.stage == ExploreStage.WAITING -> part("loading") { LoadingState() }
            results != null -> results(results, state, ask2, hands, onMore)
            state.draw != null -> {
                state.chosen?.let { c -> part("chosen") { ChosenSubject(c) { hands.go(Route.Subject(c.id)) } } }
                draw(state.draw, ask.subject, hands, { scope.launch { list.scrollToItem(0) }; onNewDraw() }) { ask2(Ask()) }
                shelves(state, hands)
            }
        }
    }
    when (sheet) {
        "filters" -> FiltersSheet(ask, state, onAsk) { sheet = null }
        "subjects" -> SubjectsSheet(ask, state, { ask2(ask.copy(subject = it)) }, hands) { sheet = null }
    }
}

// ---- the top ----

@Composable
private fun SearchField(ask: Ask, onText: (String) -> Unit, onFilters: () -> Unit) {
    val c = Durus.colors; val focus = LocalFocusManager.current
    val hint = stringResource(R.string.ui2_search_hint)
    Row(Modifier.fillMaxWidth().padding(top = Space.m, bottom = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clip(Radius.tile).background(c.surface).heightIn(min = 52.dp).padding(start = Space.l), verticalAlignment = Alignment.CenterVertically) {
            Icon(DurusIcons.Search, null, Modifier.size(24.dp), tint = c.text2)
            BasicTextField(
                ask.text, onText, Modifier.weight(1f).heightIn(min = 52.dp).semantics { contentDescription = hint },
                textStyle = Type.body.copy(color = c.text), cursorBrush = SolidColor(c.amber), singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                decorationBox = { field ->
                    // The margins are inside: the whole height is touched.
                    Box(Modifier.heightIn(min = 52.dp).padding(horizontal = Space.m, vertical = Space.s), contentAlignment = Alignment.CenterStart) {
                        if (ask.text.isEmpty()) Text(hint, color = c.text2, style = Type.body, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        field()
                    }
                },
            )
            if (ask.text.isNotEmpty()) InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_search_clear), { onText("") }, tint = c.text2)
        }
        val filters = stringResource(R.string.ui2_filters)
        Box(Modifier.offset(x = 8.dp)) {
            InkIconButton(DurusIcons.Filter, if (ask.filters == 0) filters else filters + " · " + ask.filters, { focus.clearFocus(); onFilters() })
            if (ask.filters > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 2.dp).size(20.dp).background(c.amber, Radius.pill), contentAlignment = Alignment.Center) {
                Text(ask.filters.toString(), color = c.onAmber, style = Type.tiny.copy(fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toSp() }))
            }
        }
    }
}

/** Each one in words, with its cross. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveFilters(ask: Ask, state: ExploreUiState, onAsk: (Ask) -> Unit) = FlowRow(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
    if (ask.seen) InkChip(stringResource(R.string.ui2_scholar_seen), true, { onAsk(ask.copy(seen = false)) }, trailing = DurusIcons.Close)
    ask.length?.let { InkChip(stringResource(it.label), true, { onAsk(ask.copy(length = null)) }, trailing = DurusIcons.Close) }
    ask.scholar?.let { id -> InkChip(sameOrder(state.scholars.firstOrNull { it.id == id }?.name ?: id), true, { onAsk(ask.copy(scholar = null)) }, trailing = DurusIcons.Close) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChosenSubject(c: ChosenUi, onAll: () -> Unit) = FlowRow(Modifier.fillMaxWidth().padding(top = Space.m), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(Space.xs), itemVerticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f, fill = false).padding(end = Space.m)) {
        Text(c.name, style = Type.strong)
        SubjectLine(c.week, c.seen)
    }
    InkChip(stringResource(R.string.ui2_see_all), false, onAll, trailing = DurusIcons.Right)
}

/** « 12 nouvelles cette semaine · ✓ 4 vues ». Nothing when both are zero. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectLine(week: Int, seen: Int, modifier: Modifier = Modifier) {
    if (week == 0 && seen == 0) return
    val c = Durus.colors
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Space.s), itemVerticalAlignment = Alignment.CenterVertically) {
        if (week > 0) Text(pluralStringResource(R.plurals.ui2_new_week, week, week.toString()), color = c.text2, style = Type.small)
        if (seen > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Icon(DurusIcons.Check, null, Modifier.size(15.dp), tint = c.success)
            Text(pluralStringResource(R.plurals.ui2_seen_count, seen, seen.toString()), style = Type.kicker)
        }
    }
}

/** First start: the lessons are on their way. The way to ask again comes only if it is long. */
@Composable
internal fun Coming(onRetry: () -> Unit) {
    var long by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(12_000); long = true }
    Column {
        LoadingState()
        Text(stringResource(R.string.ui2_lessons_coming), Modifier.fillMaxWidth(), color = Durus.colors.text2, style = Type.small, textAlign = TextAlign.Center)
        if (long) QuietButton(stringResource(R.string.ui2_retry), { long = false; onRetry() }, icon = DurusIcons.Retry)
    }
}

// ---- the draw ----

private fun LazyListScope.draw(draw: DrawUi, subject: String?, hands: LessonHands, onNew: () -> Unit, onEverything: () -> Unit) {
    if (draw.cards.isEmpty()) {
        part("draw-empty") {
            if (draw.offline) EmptyState(DurusIcons.CloudOff, stringResource(R.string.ui2_draw_offline))
            else EmptyState(DurusIcons.Verified, stringResource(R.string.ui2_draw_all_seen), action = if (subject != null) stringResource(R.string.ui2_see_everything) else null, onAction = onEverything)
        }
        return
    }
    part("draw-title", "title") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.ui2_discover), Modifier.weight(1f))
            Text(lessonsText(draw.cards.size), Modifier.padding(top = Space.l), color = Durus.colors.text2, style = Type.kicker)
        }
    }
    for (card in draw.cards) {
        part("draw-${card.video.id}", "drawn") { DrawnCard(card, hands, DrawPlace(card.video.id, subject)) }
        card.after?.let { a -> part("after-${card.video.id}", "after") { AfterLesson(a, hands, DrawPlace(card.video.id, subject)) } }
    }
    part("draw-end", "draw-end") { DrawEnd(draw, onNew) { hands.go(Route.Today) } }
}

@Composable
private fun DrawnCard(card: DrawnUi, hands: LessonHands, place: DrawPlace) {
    val c = Durus.colors; val v = card.video
    Column(Modifier.fillMaxWidth().padding(bottom = Space.xl)) {
        VideoThumb(v, Modifier.align(Alignment.CenterHorizontally).bigPicture().clip(Radius.card).clickable(role = Role.Button, onClickLabel = v.title) { hands.open(v, draw = place) }, big = true)
        val words: @Composable (Modifier) -> Unit = { m ->
            Column(m.clickable(role = Role.Button) { hands.open(v, draw = place) }.heightIn(min = Space.touch).padding(top = 10.dp)) {
                Text(sameOrder(v.title), style = Type.strong)
                Text(sameOrder(v.scholar), color = c.text2, style = Type.small)
                // The length is on the picture: said again only when there is no subject to say.
                Text(listOfNotNull(card.subject, v.durationSec.takeIf { it > 0 }?.let { durationText(it) }).joinToString(" · "), color = c.text2, style = Type.small)
            }
        }
        val buttons: @Composable () -> Unit = {
            Row(Modifier.offset(x = 12.dp)) {
                KeepButton(v, hands)
                InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_not_for_me), { hands.dismiss(v) }, tint = c.text2)
            }
        }
        if (Durus.textSize.isHuge) { words(Modifier.fillMaxWidth()); buttons() }
        else Row { words(Modifier.weight(1f)); buttons() }
        val (icon, why) = whyText(card)
        Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp), tint = c.amberText)
            Text(why, color = c.amberText, style = Type.kicker)
        }
    }
}

@Composable
private fun whyText(card: DrawnUi): Pair<ImageVector, String> = when {
    card.offline -> DurusIcons.Download to stringResource(R.string.ui2_why_phone)
    card.why == Why.LIKED_SUBJECT && card.subject != null -> DurusIcons.Thread to stringResource(R.string.ui2_why_liked, card.subject)
    card.why == Why.NEAR_SUBJECT && card.subject != null -> DurusIcons.Thread to stringResource(R.string.ui2_why_near)
    card.why == Why.AFTER_LESSON -> DurusIcons.Thread to stringResource(R.string.ui2_why_after)
    card.why == Why.NEW_SCHOLAR -> DurusIcons.Pen to stringResource(R.string.ui2_why_scholar)
    else -> DurusIcons.Shuffle to stringResource(R.string.ui2_why_random)
}

/** « À partir de cette leçon »: five lines at most. Also for the page of the lesson. */
@Composable
fun AfterLesson(after: AfterUi, hands: LessonHands, place: DrawPlace? = null, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth().padding(bottom = Space.xl).background(Durus.colors.surface, Radius.card).padding(Space.l)) {
    Text(stringResource(R.string.ui2_after_title), Modifier.semantics { heading() }, style = Type.section)
    for ((name, rows) in listOf(R.string.ui2_after_next to listOfNotNull(after.next), R.string.ui2_after_further to after.further, R.string.ui2_after_complement to after.complement)) {
        if (rows.isEmpty()) continue
        Text(stringResource(name), Modifier.padding(top = Space.m), color = Durus.colors.amberText, style = Type.kicker)
        for (v in rows) VideoRow(v, { hands.open(v, from = OpenedFrom.RECOMMENDED, draw = place) }) { KeepButton(v, hands) }
    }
}

@Composable
private fun DrawEnd(draw: DrawUi, onNew: () -> Unit, onPlan: () -> Unit) = Column(
    Modifier.fillMaxWidth().background(Durus.colors.surface, Radius.card).padding(Space.l), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.m),
) {
    Icon(DurusIcons.Verified, null, Modifier.size(32.dp), tint = Durus.colors.text2)
    Text(stringResource(R.string.ui2_draw_seen), style = Type.strong, textAlign = TextAlign.Center)
    val plan = stringResource(R.string.ui2_back_to_plan)
    when {
        draw.offline -> PrimaryButton(plan, onPlan)
        draw.planFirst -> { PrimaryButton(plan, onPlan); QuietButton(stringResource(R.string.ui2_draw_again), onNew, icon = DurusIcons.Shuffle) }
        else -> { PrimaryButton(stringResource(R.string.ui2_draw_new), onNew, icon = DurusIcons.Shuffle); QuietButton(plan, onPlan) }
    }
}

private data class ShelfTile(val label: Int, val icon: ImageVector, val route: Route)

private fun tiles(state: ExploreUiState) = listOfNotNull(
    ShelfTile(R.string.ui2_books, DurusIcons.Book, Route.Shelf(ShelfKind.BOOKS)).takeIf { ShelfKind.BOOKS in state.shelves },
    ShelfTile(R.string.ui2_shorts, DurusIcons.Short, Route.Shorts()), ShelfTile(R.string.ui2_quran, DurusIcons.Wave, Route.Quran),
    ShelfTile(R.string.ui2_scholars, DurusIcons.Pen, Route.Shelf(ShelfKind.SCHOLARS)).takeIf { ShelfKind.SCHOLARS in state.shelves },
    ShelfTile(R.string.ui2_compilations, DurusIcons.Layers, Route.Shelf(ShelfKind.COMPILATIONS)).takeIf { ShelfKind.COMPILATIONS in state.shelves },
)

private fun LazyListScope.shelves(state: ExploreUiState, hands: LessonHands) = part("shelves") {
    SectionTitle(stringResource(R.string.ui2_shelves), Modifier.padding(top = Space.s))
    Tiles(tiles(state)) { t, m -> Tile(stringResource(t.label), t.icon, { hands.go(t.route) }, m) }
}

// ---- the results ----

private fun LazyListScope.results(r: ResultsUi, state: ExploreUiState, onAsk: (Ask) -> Unit, hands: LessonHands, onMore: () -> Unit) {
    val names = r.subjects.size + r.scholars.size + r.books.size + r.compilations.size
    if (r.count == 0 && names == 0) {
        part("nothing") {
            EmptyState(
                DurusIcons.Search, if (r.ask.text.isNotBlank()) stringResource(R.string.ui2_nothing_for, sameOrder(r.ask.text.trim())) else stringResource(R.string.ui2_nothing_filters),
                text = state.chosen?.let { stringResource(R.string.ui2_subject_chosen, it.name) }, action = stringResource(R.string.ui2_clear_all), onAction = { onAsk(Ask()) },
            )
        }
        return
    }
    if (names > 0) part("names") {
        if (r.subjects.isNotEmpty()) { SectionTitle(stringResource(R.string.ui2_subjects)); for (s in r.subjects) OpenRow(s.label, { hands.go(Route.Subject(s.id)) }, icon = s.icon) }
        if (r.scholars.isNotEmpty()) { SectionTitle(stringResource(R.string.ui2_scholars)); for (s in r.scholars) OpenRow(s.name, { hands.go(Route.Scholar(s.id)) }, icon = DurusIcons.Pen) }
        if (r.books.isNotEmpty()) { SectionTitle(stringResource(R.string.ui2_books)); for (s in r.books) OpenRow(s.name, { hands.go(Route.Book(s.id)) }, icon = DurusIcons.Book) }
        if (r.compilations.isNotEmpty()) { SectionTitle(stringResource(R.string.ui2_compilations)); for (s in r.compilations) OpenRow(s.name, { hands.go(Route.Compilation(s.id)) }, icon = DurusIcons.Layers) }
    }
    if (r.elsewhere) part("elsewhere") { Text(stringResource(R.string.ui2_elsewhere, state.chosen?.name.orEmpty()), Modifier.padding(top = Space.l), style = Type.body) }
    part("results-title", "title") { 
        Row(verticalAlignment = Alignment.Bottom) {
            SectionTitle(lessonsText(r.count, r.more), Modifier.weight(1f))
            InkChip(stringResource(R.string.ui2_clear_all), false, { onAsk(Ask()) }, trailing = DurusIcons.Close)
        }
    }
    lessons(r.rows, hands, "r-", onMore)
}

// ---- the sheets ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiltersSheet(ask: Ask, state: ExploreUiState, onAsk: (Ask) -> Unit, onClosed: () -> Unit) {
    val r = state.results
    InkSheet(stringResource(R.string.ui2_filters), onClosed, footer = { close ->
        PrimaryButton(when { ask.filters == 0 || r == null -> stringResource(R.string.ui2_close); r.count == 0 || r.elsewhere -> stringResource(R.string.ui2_no_lesson); else -> pluralStringResource(R.plurals.ui2_see_lessons, r.count, "${r.count}${if (r.more) "+" else ""}") }, close)
    }) {
        if (state.canSee || ask.seen) Row(
            Modifier.fillMaxWidth().clip(Radius.button).toggleable(ask.seen, role = Role.Switch) { onAsk(ask.copy(seen = it)) }.heightIn(min = 56.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(DurusIcons.Eye, null, Modifier.size(24.dp), tint = Durus.colors.text2)
            Text(stringResource(R.string.ui2_scholar_seen), Modifier.weight(1f), style = Type.strong)
            InkSwitch(ask.seen)
        }
        SheetTitle(R.string.ui2_length)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            for (l in Length.entries) InkChip(stringResource(l.label), ask.length == l, { onAsk(ask.copy(length = l.takeIf { ask.length != l })) }, maxLines = 2)
        }
        if (state.scholars.isNotEmpty()) {
            SheetTitle(R.string.ui2_scholar)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                for (s in state.scholars) InkChip(sameOrder(s.name), ask.scholar == s.id, { onAsk(ask.copy(scholar = s.id.takeIf { ask.scholar != s.id })) }, maxLines = 2)
            }
        }
    }
}

@Composable
private fun SheetTitle(text: Int) = Text(stringResource(text), Modifier.padding(top = Space.l, bottom = Space.xs), color = Durus.colors.text2, style = Type.kicker)

/** Only drawn: the whole line is what is touched. */
@Composable
fun InkSwitch(on: Boolean) = Switch(
    on, null, colors = SwitchDefaults.colors(
        checkedTrackColor = Durus.colors.success, checkedThumbColor = Durus.colors.onSuccess, uncheckedTrackColor = Durus.colors.surface2, uncheckedThumbColor = Durus.colors.text2, uncheckedBorderColor = Durus.colors.text2,
    ),
)

@Composable
fun SubjectsSheet(ask: Ask, state: ExploreUiState, onSelect: (String?) -> Unit, hands: LessonHands, onClosed: () -> Unit) = InkSheet(stringResource(R.string.ui2_subjects), onClosed) { close ->
    val fresh = stringResource(R.string.ui2_new)
    Tiles(state.subjects) { s, m ->
        val n = state.counts[s.id] ?: 0
        Tile(s.label, s.icon, { onSelect(s.id); close() }, m, below = if (n > 0) pluralStringResource(R.plurals.ui2_seen_count, n, n.toString()) else null, dot = fresh.takeIf { s.isNew }, selected = s.id == ask.subject)
    }
    SheetTitle(R.string.ui2_shelves)
    Tiles(tiles(state)) { t, m -> Tile(stringResource(t.label), t.icon, { close(); hands.go(t.route) }, m) }
}
