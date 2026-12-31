package com.durus.app.ui2.screen

import com.durus.app.ui2.component.InkIconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.data.TitleBook
import com.durus.app.ui2.component.ArabicText
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.Query
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.part

@Immutable data class ChannelPageUi(
    val id: String, val name: String, val nameAr: String?, val official: Boolean, val url: String, val image: String?, val scholars: List<NameUi>, val followed: Boolean, val books: List<BookRowUi>, val lessons: LessonsUi,
)

class ChannelViewModel(study: Study, language: String, private val id: String) : PageViewModel<ChannelPageUi>(study, language) {
    override suspend fun make(w: Crossed, online: Boolean): ChannelPageUi? {
        val c = w.shelf.channels[id] ?: return null
        val found = w.lessons.find(Query(channels = listOf(id)), FOUND)
        val library = w.marks.library(found, w.person)
        // The newest first: this is what a channel is.
        val lessons = library.videos.filter { !library.isDismissed(it) }.sortedByDescending { it.date ?: 0 }
        val scholars = w.shelf.scholars.values.filter { id in it.channels }.sortedBy { it.id != c.scholar }
        val total = maxOf(lessons.size, c.count ?: 0)
        return ChannelPageUi(
            id, c.label(language), c.name.takeIf { it != c.label(language) && Study.isArabic(it) }, c.official, c.url, c.avatar, scholars.map { NameUi(it.id, it.name(language), it.ar) }, w.person.follows("channel", id),
            bookRows(w, w.shelf.books.keys, language, channel = id), lessons(w, lessons, online, "lessons", found.size >= FOUND && total > lessons.size, start = 20),
        )
    }

    override fun translated(page: ChannelPageUi, titles: TitleBook) = page.copy(lessons = page.lessons.translated(titles))
}

@Composable
fun ChannelScreen(id: String) {
    val (vm, page) = pageModel("channel-$id") { s, l -> ChannelViewModel(s, l, id) }
    ChannelContent(page, { vm.more("lessons") }, LocalStudy.current::retry)
}

@Composable
fun ChannelContent(page: Page<ChannelPageUi>, onMore: () -> Unit, onRetry: () -> Unit) {
    val hands = rememberHands(); val online = LocalOnline.current; val c = Durus.colors
    val p = (page as? Page.Ready)?.value
    val sharing = rememberSharing()
    ScreenFrame(
        p?.name, above = { Text(stringResource(R.string.ui2_channel), color = c.text2, style = Type.kicker) },
        trailing = { if (p != null) Row(verticalAlignment = Alignment.CenterVertically) { InkIconButton(DurusIcons.Share, stringResource(R.string.ui2_share), { sharing.link(p.name, p.url) }); FollowChip(p.followed) { hands.follow("channel", p.id, !p.followed, p.name, p.image, p.url) } } },
    ) {
        if (p == null) { otherwise(page, online, onRetry); return@ScreenFrame }
        part("top") {
            p.nameAr?.let { ArabicText(it, latinSize = 16) }
            if (p.official) Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                Icon(DurusIcons.Verified, null, Modifier.size(20.dp), tint = c.success)
                Text(stringResource(R.string.ui2_channel_official), color = c.text2, style = Type.kicker)
            }
        }
        if (p.scholars.isNotEmpty()) part("scholars") {
            SectionTitle(stringResource(if (p.scholars.size == 1) R.string.ui2_scholar else R.string.ui2_scholars))
            for (s in p.scholars.take(6)) OpenRow(s.name, { hands.go(Route.Scholar(s.id)) }, icon = DurusIcons.Pen)
        }
        if (p.books.isNotEmpty()) part("books") { SectionTitle(stringResource(R.string.ui2_books)); for (b in p.books) BookLine(b, hands) }
        if (p.lessons.count == 0) part("none") { EmptyState(DurusIcons.Layers, stringResource(R.string.ui2_channel_empty)) }
        section("ch", p.lessons, hands, onMore) { CountTitle(stringResource(R.string.ui2_newest), p.lessons) }
    }
}
