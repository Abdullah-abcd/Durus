package com.durus.app.ui2.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.ui2.data.TitleBook
import com.durus.app.ui2.component.AmberDot
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.SubjectBar
import com.durus.app.ui2.component.SubjectUi
import com.durus.app.ui2.component.durationText
import com.durus.app.ui2.component.subjectIcon
import com.durus.app.ui2.data.KnownSubjects
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.Query
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.Tab
import com.durus.app.ui2.nav.part
import com.durus.core.discover.SubjectsAlive
import kotlinx.coroutines.flow.first

@Immutable data class CompilationUi(val id: String, val title: String, val parts: Int, val seconds: Long)
@Immutable data class SubjectPageUi(
    val subjects: List<SubjectUi>, val counts: Map<String, Int>, val name: String, val week: Int, val seenCount: Int,
    val new: LessonsUi, val unseen: LessonsUi, val seen: LessonsUi, val books: List<BookRowUi>, val compilations: List<CompilationUi>,
)

class SubjectViewModel(study: Study, language: String, private val id: String) : PageViewModel<SubjectPageUi>(study, language) {
    /** « Nouveau » is worked out from the visit before this one, as long as the page is there. */
    private var before: com.durus.app.ui2.data.Marks? = null

    override suspend fun make(w: Crossed, online: Boolean): SubjectPageUi? {
        val subject = w.shelf.subjects.firstOrNull { it.id == id } ?: return null
        val first = before == null
        val marks = before ?: study.marksNow.first().also { before = it }
        val found = w.lessons.find(Query(subject = id), FOUND)
        val here = found.mapTo(HashSet()) { it.id }
        val library = w.marks.library(found + w.library.videos.filter { id in it.subjects && it.id !in here }, w.person)
        val alive = SubjectsAlive(library, study.clock, study.zone(), marks.firstOpenSec, marks.visits)
        val page = alive.page(id, w.taste)
        if (first) study.visit(alive.visit(id))
        val all = SubjectsAlive(w.library, study.clock, study.zone(), marks.firstOpenSec, marks.visits).all(w.shelf.subjectIds).associateBy { it.subject }
        val cut = found.size >= FOUND
        return SubjectPageUi(
            w.shelf.subjects.map { s -> SubjectUi(s.id, s.label(language), subjectIcon(s.id), s.id != id && all[s.id]?.dot == true) }, all.mapValues { it.value.seen }, subject.label(language),
            alive.all(listOf(id)).single().thisWeek, page.seen.size, lessons(w, page.new, online, "new"), lessons(w, page.unseen, online, "unseen", cut, start = 20), lessons(w, page.seen, online, "seen"),
            w.shelf.books.values.filter { it.subject == id }.let { books -> bookRows(w, books.mapTo(HashSet()) { it.id }, language) }.take(BOOKS),
            w.shelf.compilations.filter { it.subject == id }.map { CompilationUi(it.id, it.title(language), it.parts, it.seconds.toLong()) },
        )
    }

    override fun translated(page: SubjectPageUi, titles: TitleBook) = page.copy(new = page.new.translated(titles), unseen = page.unseen.translated(titles), seen = page.seen.translated(titles))
    private companion object { const val BOOKS = 5 }
}

@Composable
fun SubjectScreen(id: String) {
    // Another subject touched in the bar takes the place of this one: « Retour » still goes back to Explorer.
    var now by rememberSaveable { mutableStateOf(id) }
    val (vm, page) = pageModel("subject-$now") { s, l -> SubjectViewModel(s, l, now) }
    SubjectContent(page, now, { now = it }, vm::more, LocalStudy.current::retry)
}

@Composable
fun SubjectContent(page: Page<SubjectPageUi>, id: String, onSubject: (String) -> Unit, onMore: (String) -> Unit, onRetry: () -> Unit) {
    val shell = LocalShell.current; val hands = rememberHands(); val online = LocalOnline.current; val language = uiLanguage()
    val p = (page as? Page.Ready)?.value
    // The bar is there in every state, before the catalogue too.
    val subjects = p?.subjects ?: KnownSubjects.all.map { SubjectUi(it.id, it.label(language), subjectIcon(it.id)) }
    var sheet by rememberSaveable { mutableStateOf(false) }
    ScreenFrame(
        subjects.firstOrNull { it.id == id }?.label,
        above = { Text(stringResource(R.string.ui2_subject), color = Durus.colors.text2, style = Type.kicker) },
        fixed = { SubjectBar(subjects, id, { if (it == null) shell.open(Tab.EXPLORE.root) else onSubject(it) }, { sheet = true }) },
    ) {
        if (p == null) { otherwise(page, online, onRetry); return@ScreenFrame }
        part("life") { SubjectLine(p.week, p.seenCount, Modifier.padding(top = Space.m)) }
        if (p.new.count + p.unseen.count + p.seen.count == 0) part("empty") { EmptyState(DurusIcons.Layers, stringResource(R.string.ui2_subject_empty)) }
        if (p.new.count + p.unseen.count == 0 && p.seen.count > 0) part("all-seen") { EmptyState(DurusIcons.Verified, stringResource(R.string.ui2_draw_all_seen)) }
        section("new", p.new, hands, { onMore("new") }) { CountTitle(stringResource(R.string.ui2_section_new), p.new, dot = true) }
        section("unseen", p.unseen, hands, { onMore("unseen") }) { CountTitle(stringResource(R.string.ui2_section_unseen), p.unseen) }
        if (p.compilations.isNotEmpty()) part("compilations") {
            SectionTitle(stringResource(R.string.ui2_compilations))
            for (c in p.compilations) CompilationRow(c, hands)
        }
        if (p.books.isNotEmpty()) part("books") { SectionTitle(stringResource(R.string.ui2_books)); for (b in p.books) BookLine(b, hands) }
        section("seen", p.seen, hands, { onMore("seen") }) { CountTitle(stringResource(R.string.ui2_seen), p.seen) }
    }
    if (sheet) SubjectsSheet(Ask(subject = id), ExploreUiState(subjects = subjects, counts = p?.counts.orEmpty()), { it?.let(onSubject) }, hands) { sheet = false }
}

@Composable
fun CountTitle(text: String, list: LessonsUi, dot: Boolean = false) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
    if (dot) AmberDot(Modifier.padding(top = Space.l))
    SectionTitle(text, Modifier.weight(1f))
    Text("${list.count}${if (list.more) "+" else ""}", Modifier.padding(top = Space.l), color = Durus.colors.text2, style = Type.kicker)
}

@Composable
fun CompilationRow(c: CompilationUi, hands: LessonHands) = OpenRow(
    c.title, { hands.go(Route.Compilation(c.id)) }, icon = DurusIcons.Layers,
    text = androidx.compose.ui.res.pluralStringResource(R.plurals.ui2_extracts, c.parts, c.parts.toString()) + if (c.seconds > 0) " · " + durationText(c.seconds) else "",
)
