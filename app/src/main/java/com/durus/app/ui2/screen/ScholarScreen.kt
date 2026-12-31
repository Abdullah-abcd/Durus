package com.durus.app.ui2.screen

import com.durus.app.ui2.component.InkIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.data.TitleBook
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.NameBlock
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.SecondaryButton
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.NoProofs
import com.durus.app.ui2.data.Query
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
import com.durus.core.rank.rank
import com.durus.core.scholar.ScholarPage

@Immutable data class ScholarPageUi(
    val id: String, val name: String, val nameAr: String?, val followed: Boolean,
    /** Null: nothing received for him. */
    val proofs: ScholarPage?,
    /** The app receives proofs: only then does it speak of them. */
    val proofsOn: Boolean,
    val start: VideoUi?, val books: List<BookRowUi>, val lessons: LessonsUi,
    /** His own channel on YouTube, the official one first: what is shared. Null: none is only his. */
    val url: String? = null,
)

class ScholarViewModel(study: Study, language: String, private val id: String) : PageViewModel<ScholarPageUi>(study, language) {
    override suspend fun make(w: Crossed, online: Boolean): ScholarPageUi? {
        val scholar = w.shelf.scholars[id]
        val proofs = study.proofs.page(id)
        if (scholar == null && proofs == null) return null
        val his = scholar?.channels.orEmpty()
        val found = if (his.isEmpty()) emptyList() else w.lessons.find(Query(channels = his), FOUND)
        val known = found.mapTo(HashSet()) { it.id }
        // Only what is known to be his: a channel can have several scholars.
        val lessons = (found + w.library.videos.filter { it.id !in known }).filter { it.scholar == id }
        val library = w.marks.library(lessons, w.person)
        val sorted = rank(library, w.taste, study.clock, study.zone()) { !library.isDismissed(it) }
        val start = sorted.filter { !library.isSeen(it) }.let { fresh -> fresh.filter { online || it.id in w.person.downloaded }.ifEmpty { fresh } }.firstOrNull()
        val names = listOfNotNull(proofs?.nameFr.takeIf { language == "fr" }, proofs?.nameEn.takeIf { language == "en" }, proofs?.nameAr.takeIf { language == "ar" })
        return ScholarPageUi(
            id, scholar?.name(language) ?: names.firstOrNull() ?: proofs?.nameFr ?: proofs?.nameAr ?: return null, scholar?.ar ?: proofs?.nameAr, w.person.follows("scholar", id),
            proofs, study.proofs !== NoProofs, start?.let { study.cards(w, listOf(it), online, language).firstOrNull() },
            bookRows(w, w.shelf.books.keys, language, who = id), lessons(w, sorted, online, "lessons", found.size >= FOUND, start = 20),
            his.mapNotNull { w.shelf.channels[it] }.filter { it.scholar == id }.sortedByDescending { it.official }.firstOrNull()?.url,
        )
    }

    override fun translated(page: ScholarPageUi, titles: TitleBook) = page.copy(lessons = page.lessons.translated(titles), start = page.start?.translated(titles))
}

@Composable
fun ScholarScreen(id: String) {
    val (vm, page) = pageModel("scholar-$id") { s, l -> ScholarViewModel(s, l, id) }
    ScholarContent(page, { vm.more("lessons") }, LocalStudy.current::retry)
}

@Composable
fun FollowChip(followed: Boolean, onClick: () -> Unit) =
    InkChip(stringResource(if (followed) R.string.ui2_following else R.string.ui2_follow), followed, onClick, Modifier.padding(end = Space.s), icon = if (followed) DurusIcons.Check else null)

@Composable
fun ScholarContent(page: Page<ScholarPageUi>, onMore: () -> Unit, onRetry: () -> Unit) {
    val hands = rememberHands(); val online = LocalOnline.current; val c = Durus.colors
    val p = (page as? Page.Ready)?.value
    val sharing = rememberSharing()
    ScreenFrame(null, trailing = { if (p != null) Row(verticalAlignment = Alignment.CenterVertically) { p.url?.let { url -> InkIconButton(DurusIcons.Share, stringResource(R.string.ui2_share), { sharing.link(p.name, url) }) }; FollowChip(p.followed) { hands.follow("scholar", p.id, !p.followed, p.name) } } }) {
        if (p == null) { otherwise(page, online, onRetry); return@ScreenFrame }
        part("name") {
            p.nameAr?.let { NameBlock(it, Modifier.padding(top = Space.xs)) }
            Text(sameOrder(p.name), Modifier.fillMaxWidth().padding(top = Space.l).semantics { heading() }, style = Type.screenTitle)
            val checked = p.proofs?.points?.isNotEmpty() == true
            if (p.proofsOn) Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (checked) DurusIcons.Verified else DurusIcons.Clock, null, Modifier.size(20.dp), tint = if (checked) c.success else c.text2)
                Text(stringResource(if (checked) R.string.ui2_proofs_checked else R.string.ui2_proofs_waiting), color = c.text2, style = Type.kicker)
            }
        }
        p.proofs?.let { proofs ->
            if (proofs.bio.isNotEmpty()) part("bio") {
                SectionTitle(stringResource(R.string.ui2_biography))
                Column(Modifier.fillMaxWidth().clip(Radius.card).background(c.surface).clickable(role = Role.Button) { hands.go(Route.Biography(p.id)) }.padding(horizontal = Space.l).padding(top = Space.l, bottom = Space.xs)) {
                    Text(sameOrder(proofs.bio.joinToString(" ") { it.text }), style = Type.body, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.fillMaxWidth().heightIn(min = Space.touch), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.ui2_biography_read), Modifier.weight(1f), style = Type.strong)
                        Icon(DurusIcons.Right, null, Modifier.size(18.dp))
                    }
                }
            }
            if (proofs.points.isNotEmpty()) part("points") {
                SectionTitle(stringResource(R.string.ui2_trust))
                Column(Modifier.fillMaxWidth().background(c.surface, Radius.card).padding(horizontal = Space.l, vertical = Space.xs)) {
                    proofs.points.forEachIndexed { i, point ->
                        if (i > 0) HorizontalDivider(color = c.line)
                        OpenRow(point.text, { hands.go(Route.Sources(p.id, i)) }, text = point.by, before = { Icon(DurusIcons.Verified, null, Modifier.size(24.dp), tint = c.success) })
                    }
                }
                SecondaryButton(stringResource(R.string.ui2_sources_all, proofs.sources.size.toString()), { hands.go(Route.Sources(p.id)) }, Modifier.padding(top = Space.m), icon = DurusIcons.Link)
            }
        }
        p.start?.let { v -> part("start") { PrimaryButton(stringResource(R.string.ui2_scholar_start), { hands.open(v) }, Modifier.padding(top = if (p.proofs?.points.isNullOrEmpty()) Space.l else Space.s), icon = DurusIcons.PlayFilled, enabled = !v.needsNetwork) } }
        if (p.books.isNotEmpty()) part("books") { SectionTitle(stringResource(R.string.ui2_his_books)); for (b in p.books) BookLine(b, hands, withWho = false) }
        if (p.lessons.count == 0) part("none") { EmptyState(DurusIcons.Layers, stringResource(R.string.ui2_scholar_empty)) }
        section("his", p.lessons, hands, onMore) { CountTitle(stringResource(R.string.ui2_his_lessons), p.lessons) }
    }
}
