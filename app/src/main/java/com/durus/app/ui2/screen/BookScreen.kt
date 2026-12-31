package com.durus.app.ui2.screen

import com.durus.app.ui2.data.TitleBook
import com.durus.app.ui2.data.Learner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.ScholarLine
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.component.durationText
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.BookLink
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.SeriesInfo
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.data.translated
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.part
import com.durus.core.rank.Lesson
import com.durus.core.rank.SeriesKey
import com.durus.core.rank.SeriesTrack
import com.durus.core.rank.Visual

// ---- a book in a list ----

@Immutable data class BookRowUi(val id: String, val title: String, val titleAr: String?, val who: String, val channel: String?, val done: Int, val lessons: Int)

/** « Suivre ce livre » is about one explanation. */
fun bookRef(channel: String, book: String) = "$channel:$book"

/** One line per explanation of [books] ([who]: of that scholar only): the followed first, then the ones begun, then the easiest. */
fun bookRows(w: Crossed, books: Set<String>, language: String, who: String? = null, channel: String? = null): List<BookRowUi> {
    val done = HashMap<Pair<String, String>, Int>()
    for (v in w.person.watched) if (v.done) w.library.find(v.videoId)?.let { r -> r.book?.let { done.merge(r.channel to it, 1, Int::plus) } }
    fun SeriesInfo.done() = done[this.channel to book] ?: 0
    return w.shelf.series.filter { s -> s.book in books && (who == null || s.scholar == who) && (channel == null || s.channel == channel) }
        .groupBy { it.book }.flatMap { (book, all) ->
            // A list of books shows each once; the page of a scholar or of a channel only has theirs.
            val best = all.sortedWith(compareBy<SeriesInfo> { !w.person.follows("book", bookRef(it.channel, book)) }.thenByDescending { it.done() }.thenByDescending { it.lessons }.thenBy { it.id })
            if (who == null && channel == null) best.take(1) else best
        }.sortedWith(
            compareBy<SeriesInfo> { !w.person.follows("book", bookRef(it.channel, it.book)) }.thenBy { it.done() == 0 }.thenBy { w.shelf.books[it.book]?.level ?: 9 }.thenByDescending { it.lessons }.thenBy { it.id },
        ).mapNotNull { s ->
            val b = w.shelf.books[s.book] ?: return@mapNotNull null
            BookRowUi(b.id, b.title(language), b.ar, s.scholar?.let { w.shelf.scholars[it]?.name(language) } ?: w.shelf.channels[s.channel]?.label(language).orEmpty(), s.channel, s.done(), s.lessons)
        }
}

@Composable
fun BookLine(b: BookRowUi, hands: LessonHands, withWho: Boolean = true) =
    BookLine(b.title, b.titleAr, listOf(listOfNotNull(b.who.takeIf { withWho && it.isNotBlank() }, lessonsText(b.lessons)).joinToString(" · ")), b.done, b.lessons) { hands.go(Route.Book(b.id, b.channel)) }

/** A book in a list, the same in every screen: cover, title, [lines], and how far one is. */
@Composable
fun BookLine(title: String, titleAr: String?, lines: List<String>, done: Int, lessons: Int, onClick: () -> Unit) {
    val words: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            Text(sameOrder(title), style = Type.strong)
            for (l in lines) if (l.isNotBlank()) Text(sameOrder(l), color = Durus.colors.text2, style = Type.small)
        }
    }
    val box = Modifier.fillMaxWidth().clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(vertical = Space.s)
    if (Durus.textSize.isHuge) Column(box, verticalArrangement = Arrangement.spacedBy(Space.s)) { words(Modifier) }
    else Row(box, horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
        Cover(titleAr ?: title, 56); words(Modifier.weight(1f)); if (done > 0) Ring(done, lessons)
    }
}

/** A drawn cover: the title, calligraphed. Never the picture of a real one. */
@Composable
fun Cover(title: String, width: Int, modifier: Modifier = Modifier) {
    val c = Durus.colors
    Box(
        modifier.width(width.dp).height((width * 1.35f).dp).clip(Radius.badge).background(c.seal)
            .drawBehind { val x = size.width * 0.07f; drawLine(c.onSeal.copy(alpha = 0.3f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx()) }.clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) { Text(title, Modifier.padding(start = (width * 0.13f).dp, end = (width * 0.07f).dp), color = c.onSeal, style = Type.calligraphy(if (width > 80) 20 else 12), textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun Ring(done: Int, all: Int, modifier: Modifier = Modifier) {
    val c = Durus.colors
    val says = stringResource(R.string.ui2_book_progress, done.toString(), all.toString())
    Box(modifier.size(44.dp).clearAndSetSemantics { contentDescription = says }.drawBehind {
        val w = 4.dp.toPx(); val at = Offset(w / 2, w / 2); val box = Size(size.width - w, size.height - w)
        drawArc(c.line, 0f, 360f, false, at, box, style = Stroke(w))
        drawArc(c.text, -90f, 360f * (done.toFloat() / all.coerceAtLeast(1)).coerceAtMost(1f), false, at, box, style = Stroke(w, cap = StrokeCap.Round))
    }, contentAlignment = Alignment.Center) { if (all in 1..done) Icon(DurusIcons.Check, null, Modifier.size(20.dp)) else Text(done.toString(), style = Type.tiny) }
}

// ---- the page ----

@Immutable data class BookLessonUi(val key: String, val number: Int?, /** Null: « introuvable ». */ val video: VideoUi?, val current: Boolean, /** Several missing one after the other: the last of them. */ val until: Int? = null)
@Immutable data class ExplainerUi(val channel: String, val name: String, val lessons: Int, val done: Int)
@Immutable data class BookPageUi(
    val id: String, val title: String, val titleAr: String?, val author: String?, val level: Int?, val subject: String?, val subjectId: String?,
    val channel: String, val scholar: String?, val who: String, val explainers: List<ExplainerUi>,
    val done: Int, val total: Int, val lessons: List<BookLessonUi>, val next: BookLessonUi?, val begun: Boolean,
    val followed: Boolean, val hasBook: Boolean, val links: List<BookLink>, val listKey: String,
)

class BookViewModel(study: Study, language: String, private val id: String, private val asked: String?) : PageViewModel<BookPageUi>(study, language) {
    fun choose(channel: String) { choice.value = channel }

    override suspend fun make(w: Crossed, online: Boolean): BookPageUi? {
        val book = w.shelf.books[id] ?: return null
        val videos = w.lessons.lessonsOf(id)
        val library = w.marks.library(videos, w.person)
        val series = w.shelf.series.filter { it.book == id }
        val tracks = (series.map { it.channel } + videos.map { it.channel }).distinct().mapNotNull { c -> library.track(SeriesKey(c, id)) }
            .associateBy { it.key.channel }
        fun done(t: SeriesTrack) = t.progress(library).done
        val best = tracks.values.sortedWith(
            compareBy<SeriesTrack> { !w.person.follows("book", bookRef(it.key.channel, id)) }.thenByDescending(::done)
                .thenByDescending { t -> t.videos.count { it.visual == Visual.SCHOLAR } * 2 >= t.videos.size }.thenByDescending { w.shelf.channels[it.key.channel]?.official == true }.thenByDescending { it.videos.size }.thenBy { it.key.channel },
        )
        val track = tracks[choice.value ?: asked] ?: best.firstOrNull() ?: return null
        val channel = track.key.channel
        val info = series.filter { it.channel == channel }.maxByOrNull { it.lessons }
        // The catalogue says how many there should be: the ones missing at the end are said too.
        fun whole(t: SeriesTrack): List<Lesson> {
            val last = t.lessons.mapNotNull { it.number }.maxOrNull(); val said = series.filter { it.channel == t.key.channel }.maxOfOrNull { it.lessons }
            return t.lessons + if (last == null || said == null || t.lessons.any { it.number == null }) emptyList() else (last + 1..said).map { Lesson(it, null) }
        }
        val all = whole(track)
        val cards = study.cards(w, track.videos, online, language).associateBy { it.id }
        val todo = track.firstTodo(library)
        val rows = all.mapIndexed { i, l -> BookLessonUi(l.video?.id ?: "gap-$i", l.number ?: (i + 1), l.video?.let { cards[it.id] }, l.video != null && l.video!!.id == todo?.id) }
            // Twenty missing lessons are one line, not twenty.
            .fold(ArrayList<BookLessonUi>()) { out, l ->
                val before = out.lastOrNull()
                if (l.video == null && before != null && before.video == null) out[out.lastIndex] = before.copy(until = l.number) else out += l
                out
            }
        val scholar = info?.scholar ?: track.videos.firstOrNull()?.scholar
        fun name(channel: String) = (series.firstOrNull { it.channel == channel }?.scholar ?: tracks[channel]?.videos?.firstOrNull()?.scholar)?.let { w.shelf.scholars[it]?.name(language) } ?: w.shelf.channels[channel]?.label(language).orEmpty()
        val subject = w.shelf.subjects.firstOrNull { it.id == book.subject }
        return BookPageUi(
            id, book.title(language), book.ar, book.author, book.level, subject?.label(language), subject?.id, channel, scholar?.takeIf { it in w.shelf.scholars }, name(channel),
            best.map { t -> ExplainerUi(t.key.channel, name(t.key.channel), whole(t).size, done(t)) }, done(track), all.size, rows, rows.firstOrNull { it.current },
            todo != null && library.isBegun(todo), w.person.follows("book", bookRef(channel, id)), w.person.saved["book:$id"]?.hasBook == true, book.links,
            Learner.bookKey(channel, id),
        )
    }

    override fun translated(page: BookPageUi, titles: TitleBook): BookPageUi {
        fun BookLessonUi.t() = copy(video = video?.translated(titles))
        return page.copy(lessons = page.lessons.map { it.t() }, next = page.next?.t())
    }
}

@Composable
fun BookScreen(id: String, channel: String? = null) {
    var chosen by rememberSaveable { mutableStateOf(channel) }
    val (vm, page) = pageModel("book-$id") { s, l -> BookViewModel(s, l, id, channel) }
    LaunchedEffect(vm, chosen) { chosen?.let(vm::choose) }
    BookContent(page, { chosen = it }, LocalStudy.current::retry)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookContent(page: Page<BookPageUi>, onExplainer: (String) -> Unit, onRetry: () -> Unit) {
    val hands = rememberHands(); val study = LocalStudy.current; val online = LocalOnline.current; val c = Durus.colors
    val p = (page as? Page.Ready)?.value
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val open: (VideoUi) -> Unit = { v -> p?.let { b -> hands.open(v, LessonList(b.listKey, b.title, b.lessons.mapNotNull { it.video?.id })) } }
    ScreenFrame(p?.title, above = { Text(stringResource(R.string.ui2_book), color = c.text2, style = Type.kicker) }) {
        if (p == null) { otherwise(page, online, onRetry); return@ScreenFrame }
        part("top") {
            val words: @Composable (Modifier) -> Unit = { m ->
                Column(m, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    p.author?.let { Text(sameOrder(stringResource(R.string.ui2_book_author, it)), color = c.text2, style = Type.small) }
                    ScholarLine(p.who, p.scholar?.let { s -> { hands.go(Route.Scholar(s)) } } ?: { hands.go(Route.Channel(p.channel)) })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        levelName(p.level)?.let { Tag(it) }
                        p.subject?.let { Tag(it) }
                    }
                    Text(stringResource(R.string.ui2_book_progress, p.done.toString(), p.total.toString()), style = Type.kicker)
                    Bar(p.done, p.total)
                }
            }
            if (Durus.textSize.isHuge) Column(Modifier.padding(top = Space.m), verticalArrangement = Arrangement.spacedBy(Space.m)) { Cover(p.titleAr ?: p.title, 104); words(Modifier.fillMaxWidth()) }
            else Row(Modifier.padding(top = Space.m), horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) { Cover(p.titleAr ?: p.title, 104); words(Modifier.weight(1f)) }
            if (p.explainers.size > 1) InkChip(stringResource(R.string.ui2_book_other), false, { sheet = "explainers" }, Modifier.padding(top = Space.s), trailing = DurusIcons.Down, maxLines = 2)
        }
        part("go") {
            val next = p.next?.video
            Box(Modifier.padding(top = Space.l)) {
                if (next != null) PrimaryButton(
                    stringResource(if (p.begun) R.string.ui2_book_resume else if (p.done == 0) R.string.ui2_book_start else R.string.ui2_book_next, p.next.number.toString()), { open(next) }, icon = DurusIcons.PlayFilled, enabled = !next.needsNetwork,
                ) else Row(Modifier.fillMaxWidth().heightIn(min = Space.touch), horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    Icon(DurusIcons.Verified, null, Modifier.size(22.dp), tint = c.success); Text(stringResource(R.string.ui2_book_done), style = Type.strong)
                }
            }
            if (next?.needsNetwork == true) Text(stringResource(R.string.ui2_needs_network), Modifier.fillMaxWidth().padding(top = Space.xs), color = c.text2, style = Type.small, textAlign = TextAlign.Center)
        }
        part("follow") {
            Row(
                Modifier.padding(top = Space.m).fillMaxWidth().clip(Radius.tile).background(c.surface).toggleable(p.followed, role = Role.Switch) { on -> hands.follow("book", bookRef(p.channel, p.id), on, p.title) }.heightIn(min = 60.dp).padding(horizontal = Space.l, vertical = Space.s),
                horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) { Text(stringResource(R.string.ui2_book_follow), style = Type.strong); Text(stringResource(R.string.ui2_book_follow_text), color = c.text2, style = Type.small) }
                InkSwitch(p.followed)
            }
            FlowRow(Modifier.padding(top = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                InkChip(stringResource(R.string.ui2_book_have), p.hasBook, { study.follow("book", p.id, !p.hasBook, p.title, hasBook = true) }, icon = if (p.hasBook) DurusIcons.Check else DurusIcons.Book)
                if (p.links.isNotEmpty() && !p.hasBook) InkChip(stringResource(R.string.ui2_book_find), false, { sheet = "links" }, icon = DurusIcons.Link)
            }
        }
        part("lessons-title", "title") { SectionTitle(lessonsText(p.total)) }
        items(p.lessons, key = { "l-${it.key}" }, contentType = { if (it.video == null) "gap" else "line" }) { l ->
            Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen)) { BookLesson(l, open); if (l !== p.lessons.last()) HorizontalDivider(color = c.line) }
        }
    }
    val go = rememberLinks()
    if (p == null) return
    if (sheet == "explainers") InkSheet(stringResource(R.string.ui2_book_other), { sheet = null }) { close ->
        for (e in p.explainers) OpenRow(
            e.name, { onExplainer(e.channel); close() }, text = stringResource(R.string.ui2_book_progress, e.done.toString(), e.lessons.toString()),
            before = { Box(Modifier.size(22.dp)) { if (e.channel == p.channel) Icon(DurusIcons.Check, stringResource(R.string.ui2_step_now), tint = c.amberText) } },
        )
    }
    if (sheet == "links") InkSheet(stringResource(R.string.ui2_book_find), { sheet = null }) { _ ->
        for (l in p.links) OpenRow(l.shop, { go(l.url) }, icon = DurusIcons.Link)
    }
}

@Composable
private fun BookLesson(l: BookLessonUi, open: (VideoUi) -> Unit) {
    val c = Durus.colors; val v = l.video
    val now = stringResource(R.string.ui2_step_now); val done = stringResource(R.string.ui2_seen)
    Row(
        Modifier.fillMaxWidth().clip(Radius.button).then(if (v != null) Modifier.clickable(role = Role.Button) { open(v) } else Modifier)
            .semantics(mergeDescendants = true) { if (l.current) stateDescription = now else if (v?.done == true) stateDescription = done }.heightIn(min = 60.dp).padding(vertical = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).background(if (v?.done == true) c.success else if (l.current) c.amber else c.surface2, Radius.pill), contentAlignment = Alignment.Center) {
            if (v?.done == true) Icon(DurusIcons.Check, null, Modifier.size(18.dp), tint = c.onSuccess)
            else Text(if (l.until != null) "…" else l.number?.toString().orEmpty(), color = if (l.current) c.onAmber else c.text2, style = with(androidx.compose.ui.platform.LocalDensity.current) { Type.tiny.copy(fontSize = 13.dp.toSp(), lineHeight = 16.dp.toSp()) })
        }
        Column(Modifier.weight(1f)) {
            if (v == null) Text(if (l.until == null) stringResource(R.string.ui2_book_missing, l.number?.toString().orEmpty()) else stringResource(R.string.ui2_book_missing_many, l.number.toString(), l.until.toString()), color = c.text2, style = Type.small)
            else {
                Text(sameOrder(v.title), color = if (v.needsNetwork) c.text2 else c.text, style = Type.strong, maxLines = if (Durus.textSize.isHuge) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
                if (v.durationSec > 0) Text(durationText(v.durationSec), color = c.text2, style = Type.small)
                if (!v.done && v.progress > 0.02f) Bar((v.progress * 100).toInt(), 100)
            }
        }
        if (v?.needsNetwork == true) Icon(DurusIcons.CloudOff, stringResource(R.string.ui2_needs_network), Modifier.size(20.dp), tint = c.text2)
        else if (v != null && l.current) Icon(DurusIcons.PlayFilled, null, Modifier.size(20.dp), tint = c.amberText)
    }
}

@Composable
private fun Bar(done: Int, all: Int) {
    val c = Durus.colors
    Box(Modifier.padding(vertical = Space.xs).fillMaxWidth().height(4.dp).background(c.line, Radius.pill)) {
        Box(Modifier.fillMaxWidth((done.toFloat() / all.coerceAtLeast(1)).coerceIn(0f, 1f)).fillMaxHeight().background(c.amber, Radius.pill))
    }
}

@Composable
private fun Tag(text: String) = Text(text, Modifier.background(Durus.colors.surface2, Radius.badge).padding(horizontal = Space.s, vertical = 3.dp), style = Type.tiny)

@Composable
fun levelName(level: Int?): String? = when (level) { 1 -> R.string.ui2_level_1; 2 -> R.string.ui2_level_2; 3 -> R.string.ui2_level_3; else -> null }?.let { stringResource(it) }
