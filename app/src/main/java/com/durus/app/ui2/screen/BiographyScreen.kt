package com.durus.app.ui2.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.part
import com.durus.core.scholar.ScholarPage
import java.net.URI

/** A book or a site the biography comes from, and its pages. */
data class BioSource(val name: String, val pages: List<Page>) { data class Page(val name: String, val url: String) }

/** The book of an address is only named when a proof says its name; else the address of the site, as it is. */
fun bioSources(page: ScholarPage): List<BioSource> {
    val book = Regex("/book/(\\d+)")
    fun place(url: String): String = URI(url).let { u -> u.host.removePrefix("www.") + (book.find(u.path.orEmpty())?.value ?: "") }
    val named = page.sources.filter { it.source != null }.groupBy { place(it.url) }.mapValues { (_, all) -> all.map { it.source!! }.distinct().singleOrNull() }
    return page.bio.flatMap { it.sources }.mapNotNull { s -> s.url?.trim()?.let { it to s.page } }.distinct().groupBy { place(it.first) }.map { (at, all) ->
        BioSource(named[at] ?: at, all.map { (url, p) -> BioSource.Page(p?.takeIf { it.isNotBlank() } ?: at, url) })
    }
}

@Composable
fun BiographyScreen(scholarId: String) {
    val (_, page) = pageModel("proofs-$scholarId") { s, l -> ProofsViewModel(s, l, scholarId) }
    BiographyContent(page, LocalStudy.current::retry)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BiographyContent(page: com.durus.app.ui2.screen.Page<ProofsUi>, onRetry: () -> Unit) {
    val online = LocalOnline.current; val go = rememberLinks(); val messages = LocalMessages.current; val needs = stringResource(R.string.ui2_source_offline)
    val p = (page as? com.durus.app.ui2.screen.Page.Ready)?.value
    ScreenFrame(stringResource(R.string.ui2_biography), above = { p?.let { Text(sameOrder(it.name), color = Durus.colors.text2, style = Type.kicker) } }) {
        if (p == null) { otherwise(page, online, onRetry); return@ScreenFrame }
        if (p.page.bio.isEmpty()) { part("empty") { EmptyState(DurusIcons.Clock, stringResource(R.string.ui2_proofs_waiting)) }; return@ScreenFrame }
        p.page.bio.forEachIndexed { i, line -> part("b$i", "line") { Text(sameOrder(line.text), Modifier.padding(top = Space.m), style = Type.body) } }
        part("from") {
            SectionTitle(stringResource(R.string.ui2_biography_from))
            for (s in bioSources(p.page)) Column(Modifier.padding(bottom = Space.m)) {
                Text(sameOrder(s.name), style = Type.strong)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    for (x in s.pages) InkChip(sameOrder(x.name), false, { if (online) go(x.url) else messages.show(needs) }, icon = DurusIcons.Link, maxLines = 2)
                }
            }
        }
    }
}
