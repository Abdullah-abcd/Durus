package com.durus.app.ui2.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.ErrorState
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.Segments
import com.durus.app.ui2.component.VideoRow
import com.durus.app.ui2.component.appLocale
import com.durus.app.ui2.component.dayAndMonth
import com.durus.app.ui2.component.dayWord
import com.durus.app.ui2.component.durationText
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalLearner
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
import com.durus.core.rec.OpenedFrom
import java.time.LocalDate

enum class ThreadPart { COMING, DONE }
enum class ThreadFilter { ALL, BOOKS, SAVED }

class ThreadActions(
    val play: (id: String, planned: Boolean) -> Unit = { _, _ -> }, val plan: PlanActions = PlanActions(), val retry: () -> Unit = {},
    val erase: (String) -> Unit = {}, val download: (String) -> Unit = {},
)

@Composable
fun ThreadScreen() {
    val learner = LocalLearner.current ?: return ThreadContent(ThreadUi())
    val shell = LocalShell.current
    val model = viewModel { ThreadModel(learner) }
    val state by model.state.collectAsStateWithLifecycle()
    val asked by learner.showDownloads.collectAsStateWithLifecycle()
    ThreadContent(
        state, ThreadActions(
            play = { id, planned -> learner.play(id, if (planned) OpenedFrom.PLAN else OpenedFrom.ELSEWHERE); shell.openPlayer() },
            plan = PlanActions(learner::schedule, learner::later, learner::remove, learner::keep), retry = learner::retry, erase = learner::erase, download = learner::download,
        ),
        asked,
    ) { learner.showDownloads.value = false }
}

/** [showSaved]: the player asked for the downloads. */
@Composable
fun ThreadContent(state: ThreadUi, actions: ThreadActions = ThreadActions(), showSaved: Boolean = false, onShown: () -> Unit = {}) {
    var part by rememberSaveable { mutableStateOf(ThreadPart.COMING) }
    var filter by rememberSaveable { mutableStateOf(ThreadFilter.ALL) }
    var planning by rememberSaveable { mutableStateOf<String?>(null) }
    var erasing by rememberSaveable { mutableStateOf<String?>(null) }
    var pastShown by rememberSaveable { mutableIntStateOf(PAGE) }
    LaunchedEffect(showSaved) { if (showSaved) { part = ThreadPart.COMING; filter = ThreadFilter.SAVED; onShown() } }
    val list = rememberLazyListState()
    val shell = LocalShell.current
    // In a narrow phone, the words before the picture.
    val thumb = if (LocalConfiguration.current.screenWidthDp < 400) 88.dp else 108.dp
    ScreenFrame(stringResource(R.string.ui2_thread), tab = Tab.THREAD, list = list) {
        when (state.phase) {
            Phase.LOADING -> { part("loading") { LoadingState() }; return@ScreenFrame }
            Phase.BROKEN -> { part("broken") { ErrorState(actions.retry) }; return@ScreenFrame }
            Phase.READY -> Unit
        }
        part("parts") {
            Segments(
                listOf(ThreadPart.COMING to stringResource(R.string.ui2_thread_coming), ThreadPart.DONE to stringResource(R.string.ui2_thread_done)), part, { part = it },
                Modifier.padding(top = Space.m, bottom = Space.s),
            )
        }
        if (part == ThreadPart.DONE) past(state, actions, pastShown, { pastShown += PAGE }, { shell.open(Route.Today) }, { shell.open(Route.Book(it)) })
        else {
            part("filters") { Filters(filter) { filter = it } }
            when (filter) {
                ThreadFilter.ALL -> coming(state, actions, thumb, { planning = it }) { shell.open(Route.Explore) }
                ThreadFilter.BOOKS ->
                    if (state.books.isEmpty()) part("no-book") {
                        EmptyState(DurusIcons.Book, stringResource(R.string.ui2_thread_no_book), text = stringResource(R.string.ui2_thread_no_book_text), action = stringResource(R.string.ui2_thread_find_book), onAction = { shell.open(Route.Explore) })
                    } else state.books.forEach { b -> part("b:${b.id}", "book") { BookLine(b) { shell.open(Route.Book(b.id)) } } }
                ThreadFilter.SAVED -> saved(state.saved, actions, { erasing = it }) { shell.open(Route.Explore) }
            }
        }
    }
    planning?.let { id -> PlanSheet(id, state.today, true, state.coming.firstOrNull { d -> d.videos.any { it.id == id } }?.day, actions.plan) { planning = null } }
    erasing?.let { id ->
        InkSheet(stringResource(R.string.ui2_thread_erase_title), { erasing = null }, footer = { close -> PrimaryButton(stringResource(R.string.ui2_thread_erase), { actions.erase(id); close() }, icon = DurusIcons.Trash) }) {
            state.saved.firstOrNull { it.video.id == id }?.let { Text(sameOrder(it.video.title), style = Type.strong) }
            Text(stringResource(R.string.ui2_thread_erase_text), Modifier.padding(top = Space.xs, bottom = Space.m), color = Durus.colors.text2, style = Type.small)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filters(filter: ThreadFilter, onFilter: (ThreadFilter) -> Unit) = FlowRow(Modifier.padding(bottom = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
    InkChip(stringResource(R.string.ui2_everything), filter == ThreadFilter.ALL, { onFilter(ThreadFilter.ALL) }, maxLines = 2)
    InkChip(stringResource(R.string.ui2_thread_books), filter == ThreadFilter.BOOKS, { onFilter(ThreadFilter.BOOKS) }, maxLines = 2)
    InkChip(stringResource(R.string.ui2_thread_saved), filter == ThreadFilter.SAVED, { onFilter(ThreadFilter.SAVED) }, maxLines = 2)
}

// ---- « À venir » ----

private fun LazyListScope.coming(state: ThreadUi, actions: ThreadActions, thumb: androidx.compose.ui.unit.Dp, onPlan: (String) -> Unit, onFind: () -> Unit) {
    if (state.coming.isEmpty()) {
        part("nothing") {
            EmptyState(DurusIcons.Thread, stringResource(R.string.ui2_thread_nothing), text = stringResource(R.string.ui2_thread_nothing_text), action = stringResource(R.string.ui2_day_find), onAction = onFind)
        }
        return
    }
    // Today is always the first point, even with nothing: the line starts here.
    val days = if (state.coming.first().day == state.today) state.coming else listOf(DayLines(state.today, emptyList())) + state.coming
    days.forEachIndexed { i, d ->
        val last = i == days.lastIndex
        part("d:${d.day}", "day") { DayHead(d.day, state.today, if (d.day == state.today) Point.TODAY else Point.EMPTY, first = i == 0, last = last) }
        if (d.videos.isEmpty()) part("d:free", "free") {
            Rail(last) { Text(stringResource(R.string.ui2_thread_today_free), Modifier.padding(bottom = Space.l), color = Durus.colors.text2, style = Type.small) }
        }
        d.videos.forEachIndexed { n, v ->
            part("v:${v.id}", "video") {
                Rail(last && n == d.videos.lastIndex) {
                    VideoRow(v, { actions.play(v.id, true) }, Modifier.padding(bottom = Space.s), thumb) { InkIconButton(DurusIcons.Calendar, stringResource(R.string.ui2_day_plan), { onPlan(v.id) }) }
                }
            }
        }
    }
}

private enum class Point { TODAY, EMPTY, FULL }

private val INDENT = 28.dp

/** The thread itself: a line on the starting side, joined from one item of the list to the next. */
@Composable
private fun Modifier.thread(point: Point?, first: Boolean = false, last: Boolean = false): Modifier {
    val c = Durus.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return drawBehind {
        val x = 8.dp.toPx().let { if (rtl) size.width - it else it }
        val y = 18.dp.toPx()
        val from = if (first) y else 0f
        val to = if (last) (if (point == null) 0f else y) else size.height
        if (to > from) drawLine(c.line, Offset(x, from), Offset(x, to), 2.dp.toPx())
        if (point == null) return@drawBehind
        val at = Offset(x, y)
        if (point == Point.TODAY) drawCircle(c.amber.copy(alpha = 0.25f), 12.dp.toPx(), at)
        drawCircle(when (point) { Point.TODAY -> c.amber; Point.FULL -> c.text; Point.EMPTY -> c.line }, 8.dp.toPx(), at)
        if (point == Point.EMPTY) drawCircle(c.background, 6.dp.toPx(), at)
    }.padding(start = INDENT)
}

@Composable
private fun Rail(last: Boolean, content: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().thread(null, last = last)) { content() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayHead(day: LocalDate?, today: LocalDate, point: Point, first: Boolean, last: Boolean) = FlowRow(
    Modifier.fillMaxWidth().thread(point, first, last).heightIn(min = 36.dp).padding(top = 7.dp, bottom = Space.xs).semantics(mergeDescendants = true) { heading() },
    horizontalArrangement = Arrangement.spacedBy(Space.s),
) {
    Text(if (day == null) stringResource(R.string.ui2_day_later) else dayWord(day, today), style = Type.strong)
    if (day != null) Text(sameOrder(dayAndMonth(day, appLocale())), color = Durus.colors.text2, style = Type.small.copy(lineHeight = Type.strong.lineHeight))
}

// ---- books, downloads ----

@Composable
private fun BookLine(b: ThreadBook, onClick: () -> Unit) {
    val words: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            Text(sameOrder(b.title), style = Type.strong)
            Text(sameOrder(b.scholar), color = Durus.colors.text2, style = Type.small)
            Text(stringResource(R.string.ui2_thread_book_place, b.done.toString(), b.total.toString()), color = Durus.colors.text2, style = Type.small)
        }
    }
    val box = Modifier.fillMaxWidth().clip(Radius.button).clickable(role = Role.Button, onClick = onClick).padding(vertical = Space.s)
    if (Durus.textSize.isHuge) Column(box, verticalArrangement = Arrangement.spacedBy(Space.s)) { words(Modifier) }
    else Row(box, horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
        Cover(b); words(Modifier.weight(1f)); Ring(b.done, b.total)
    }
}

/** A plain cover with the title of the book: never the picture of a real one. */
@Composable
private fun Cover(b: ThreadBook) = Box(
    Modifier.size(56.dp, 76.dp).clip(Radius.badge).background(Durus.colors.seal).drawBehind {
        drawLine(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f), Offset(5.dp.toPx(), 0f), Offset(5.dp.toPx(), size.height), 1.dp.toPx())
    }.padding(start = 9.dp, end = 5.dp),
    contentAlignment = Alignment.Center,
) {
    if (b.titleAr != null) Text(b.titleAr, color = Durus.colors.onSeal, style = Type.calligraphy(12), maxLines = 3, overflow = TextOverflow.Ellipsis)
    else Icon(DurusIcons.Book, null, tint = Durus.colors.onSeal)
}

/** The share of the book; the numbers are written beside it. */
@Composable
private fun Ring(done: Int, total: Int) {
    val c = Durus.colors
    val share = if (total > 0) done.toFloat() / total else 0f
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize().padding(3.dp)) {
            drawArc(c.line, 0f, 360f, false, style = Stroke(5.dp.toPx()))
            if (share > 0) drawArc(c.text, -90f, 360 * share, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        }
        if (total in 1..done) Icon(DurusIcons.Check, null, Modifier.size(20.dp))
    }
}

private fun LazyListScope.saved(lines: List<SavedLine>, actions: ThreadActions, onErase: (String) -> Unit, onFind: () -> Unit) {
    if (lines.isEmpty()) {
        part("no-saved") {
            EmptyState(DurusIcons.Download, stringResource(R.string.ui2_thread_no_saved), text = stringResource(R.string.ui2_thread_no_saved_text), action = stringResource(R.string.ui2_day_find), onAction = onFind)
        }
        return
    }
    val (here, running) = lines.partition { it.state == Saved.YES }
    if (running.isNotEmpty()) {
        part("running") { SectionTitle(stringResource(R.string.ui2_thread_running)) }
        running.forEach { s ->
            part("s:${s.video.id}", "saved") {
                val failed = s.state == Saved.FAILED
                val word = stringResource(if (failed) R.string.ui2_thread_failed else if (s.waiting) R.string.ui2_thread_waiting else R.string.ui2_play_percent, s.percent.toString())
                VideoRow(s.video.copy(scholar = word), { actions.play(s.video.id, false) }) {
                    Row {
                        if (failed) InkIconButton(DurusIcons.Retry, stringResource(R.string.ui2_retry), { actions.download(s.video.id) })
                        else InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_thread_stop), { actions.erase(s.video.id) })
                    }
                }
            }
        }
    }
    if (here.isNotEmpty()) {
        part("here") { SectionTitle(stringResource(R.string.ui2_thread_here)) }
        here.forEach { s ->
            part("s:${s.video.id}", "saved") {
                VideoRow(s.video, { actions.play(s.video.id, false) }) { InkIconButton(DurusIcons.Trash, stringResource(R.string.ui2_thread_erase), { onErase(s.video.id) }) }
            }
        }
    }
}

// ---- « Déjà fait » ----

private fun LazyListScope.past(state: ThreadUi, actions: ThreadActions, shown: Int, onMore: () -> Unit, onToday: () -> Unit, onBook: (String) -> Unit) {
    val d = state.done
    if (d.empty) {
        part("begins") {
            EmptyState(DurusIcons.Thread, stringResource(R.string.ui2_thread_begins), text = stringResource(R.string.ui2_thread_begins_text), action = stringResource(R.string.ui2_day_lesson), onAction = onToday)
        }
        return
    }
    part("totals") { Totals(d) }
    if (d.begun.isNotEmpty()) {
        part("begun") { SectionTitle(stringResource(R.string.ui2_thread_begun)) }
        d.begun.forEach { v -> part("g:${v.id}", "video") { VideoRow(v, { actions.play(v.id, false) }) } }
    }
    val books = state.books.filter { it.done > 0 }
    if (books.isNotEmpty()) {
        part("books") { SectionTitle(stringResource(R.string.ui2_thread_books_title)) }
        books.forEach { b -> part("b:${b.id}", "book") { BookLine(b) { onBook(b.id) } } }
    }
    if (d.subjects.isNotEmpty()) part("subjects") { SectionTitle(stringResource(R.string.ui2_thread_subjects)); d.subjects.forEach { SubjectBarLine(it) } }
    if (d.days.isNotEmpty()) {
        part("line") { SectionTitle(stringResource(R.string.ui2_thread_line)) }
        val days = d.days.take(shown)
        days.forEachIndexed { i, day ->
            // One item per day: a long history stays light.
            part("p:${day.day}", "past") { Past(day, state.today, i == 0, i == days.lastIndex) { actions.play(it, false) } }
        }
        if (d.days.size > shown) part("more") { QuietButton(stringResource(R.string.ui2_thread_more), onMore) }
    }
    part("private") {
        Row(Modifier.fillMaxWidth().padding(top = Space.l), Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Icon(DurusIcons.Lock, null, Modifier.size(16.dp), tint = Durus.colors.text2)
            Text(stringResource(R.string.ui2_thread_private), color = Durus.colors.text2, style = Type.small)
        }
    }
}

@Composable
private fun Totals(d: DoneUi) {
    val title = when {
        d.week > 0 -> pluralStringResource(R.plurals.ui2_thread_week, d.week, d.week.toString())
        d.comesBack -> stringResource(R.string.ui2_thread_back)
        else -> stringResource(R.string.ui2_thread_so_far)
    }
    Text(title, Modifier.padding(top = Space.m, bottom = Space.m).semantics { heading() }, style = Type.title)
    val tiles = listOfNotNull(
        d.lessons.toString() to stringResource(R.string.ui2_thread_lessons), durationText(d.listenedSec) to stringResource(R.string.ui2_thread_listened),
        if (d.words > 0) d.words.toString() to stringResource(R.string.ui2_thread_words) else null,
    )
    if (Durus.textSize.isLarge) Column(verticalArrangement = Arrangement.spacedBy(Space.s)) { tiles.forEach { (n, t) -> Tile(n, t, Modifier.fillMaxWidth()) } }
    else Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.s)) { tiles.forEach { (n, t) -> Tile(n, t, Modifier.weight(1f).fillMaxHeight()) } }
}

@Composable
private fun Tile(number: String, text: String, modifier: Modifier) = Column(
    modifier.background(Durus.colors.surface, Radius.tile).padding(horizontal = Space.s, vertical = Space.m).semantics(mergeDescendants = true) { },
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
) {
    Text(sameOrder(number), style = Type.title, textAlign = TextAlign.Center)
    Text(text, color = Durus.colors.text2, style = Type.tiny, textAlign = TextAlign.Center)
}

@Composable
private fun SubjectBarLine(s: SubjectTime) = Column(Modifier.fillMaxWidth().padding(vertical = Space.s).semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val c = Durus.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(s.name, Modifier.weight(1f), style = Type.chip)
        Text(sameOrder(durationText(s.seconds)), color = c.text2, style = Type.small)
    }
    Box(
        Modifier.fillMaxWidth().height(6.dp).clip(Radius.pill).background(c.surface2).drawBehind {
            val w = size.width * s.share.coerceIn(0.02f, 1f)
            drawRect(c.text2, Offset(if (rtl) size.width - w else 0f, 0f), Size(w, size.height))
        },
    )
}

@Composable
private fun Past(d: PastDay, today: LocalDate, first: Boolean, last: Boolean, onLesson: (String) -> Unit) {
    DayHead(d.day, today, if (d.day == today) Point.TODAY else Point.FULL, first, last)
    Rail(last) {
        d.lessons.forEach { l ->
            val state = stringResource(if (l.finished) R.string.ui2_thread_finished else R.string.ui2_thread_heard)
            PastLine(if (l.finished) DurusIcons.Check else DurusIcons.Play, sameOrder(l.title), Modifier.clip(Radius.button).clickable(role = Role.Button) { onLesson(l.id) }.heightIn(min = Space.touch), state)
        }
        d.books.forEach { PastLine(DurusIcons.Book, stringResource(R.string.ui2_thread_book_done, sameOrder(it))) }
        if (d.words > 0) PastLine(DurusIcons.Star, stringResource(R.string.ui2_thread_words_learnt, d.words.toString()))
        if (d.cards > 0) PastLine(DurusIcons.Words, stringResource(R.string.ui2_thread_cards, d.cards.toString()))
        Box(Modifier.height(Space.s))
    }
}

@Composable
private fun PastLine(icon: ImageVector, text: String, modifier: Modifier = Modifier, state: String? = null) = Row(
    Modifier.fillMaxWidth().then(modifier).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically,
) {
    Icon(icon, null, Modifier.size(18.dp).then(if (state != null) Modifier.semantics { contentDescription = state } else Modifier), tint = Durus.colors.text2)
    Text(text, Modifier.weight(1f), style = Type.body.copy(lineHeight = Type.strong.lineHeight), maxLines = if (Durus.textSize.isHuge) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
}

private const val PAGE = 30
