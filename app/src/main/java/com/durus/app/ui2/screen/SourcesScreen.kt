package com.durus.app.ui2.screen

import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.durus.app.R
import com.durus.app.ui2.component.ArabicText
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.SecondaryButton
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.part
import com.durus.core.scholar.ScholarPage
import com.durus.core.scholar.ShownProof

/** His proofs, for « Biographie » and « Toutes les sources ». */
@Immutable data class ProofsUi(val name: String, val page: ScholarPage)

class ProofsViewModel(study: Study, language: String, private val id: String) : PageViewModel<ProofsUi>(study, language) {
    override suspend fun make(w: Crossed, online: Boolean): ProofsUi? = study.proofs.page(id)?.let { p ->
        ProofsUi(w.shelf.scholars[id]?.name(language) ?: (if (language == "ar") p.nameAr else if (language == "en") p.nameEn else p.nameFr) ?: p.nameFr ?: p.nameAr.orEmpty(), p)
    }
}

/** Opens an address in the browser; says it when the phone has none. */
@Composable
fun rememberLinks(): (String) -> Unit {
    val links = LocalUriHandler.current; val messages = LocalMessages.current; val none = stringResource(R.string.ui2_link_failed)
    return remember(links, messages, none) { { url ->
        try { links.openUri(url) } catch (_: IllegalArgumentException) { messages.show(none) } catch (_: ActivityNotFoundException) { messages.show(none) }
    } }
}

@Composable
fun SourcesScreen(scholarId: String, point: Int? = null) {
    val (_, page) = pageModel("proofs-$scholarId") { s, l -> ProofsViewModel(s, l, scholarId) }
    SourcesContent(page, point, LocalStudy.current::retry)
}

@Composable
fun SourcesContent(page: Page<ProofsUi>, at: Int?, onRetry: () -> Unit) {
    val hands = rememberHands(); val online = LocalOnline.current; val go = rememberLinks()
    val p = (page as? Page.Ready)?.value
    val point = at?.let { p?.page?.points?.getOrNull(it) }
    val shown = point?.proofs ?: p?.page?.sources.orEmpty()
    ScreenFrame(
        stringResource(when { point == null -> R.string.ui2_sources_title; shown.size == 1 -> R.string.ui2_source_one; else -> R.string.ui2_source_many }),
        above = { p?.let { Text(sameOrder(it.name), color = Durus.colors.text2, style = Type.kicker) } },
    ) {
        if (p == null) { otherwise(page, online, onRetry); return@ScreenFrame }
        if (point != null) part("point") { Text(sameOrder(point.text), Modifier.padding(top = Space.s), style = Type.strong) }
        for (s in shown) part("s-${s.n}", "source") { SourceCard(s, online) { go(s.url) } }
        if (point != null && p.page.sources.size > shown.size) part("all") { QuietButton(stringResource(R.string.ui2_sources_all, p.page.sources.size.toString()), { hands.go(Route.Sources(p.page.id)) }, Modifier.padding(top = Space.m), icon = DurusIcons.Link) }
    }
}

@Composable
private fun SourceCard(s: ShownProof, online: Boolean, onOpen: () -> Unit) {
    val c = Durus.colors
    var whole by rememberSaveable(s.n) { mutableStateOf(false) }
    var cut by remember(s.n) { mutableStateOf(false) }
    Column(Modifier.padding(top = Space.m).fillMaxWidth().background(c.surface, Radius.card).padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(
            s.quoteAr, Modifier.fillMaxWidth(), style = Type.arabic(16, FontWeight.Normal), maxLines = if (whole) Int.MAX_VALUE else 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            onTextLayout = { if (!whole) cut = it.hasVisualOverflow },
        )
        if (cut || whole) QuietButton(stringResource(if (whole) R.string.ui2_arabic_less else R.string.ui2_arabic_all), { whole = !whole })
        s.quoteFr?.let { Text(sameOrder(it), Modifier.padding(vertical = Space.s), style = Type.body) }
        Text(sameOrder(s.by), style = Type.strong)
        s.source?.let { if (Study.isArabic(it)) ArabicText(it) else Text(sameOrder(it), color = c.text2, style = Type.small) }
        listOfNotNull(s.page, s.date).takeIf { it.isNotEmpty() }?.let { Text(sameOrder(it.joinToString(" · ")), color = c.text2, style = Type.small) }
        SecondaryButton(stringResource(R.string.ui2_source_open), onOpen, Modifier.padding(top = Space.s), icon = DurusIcons.Link, enabled = online)
        if (!online) Text(stringResource(R.string.ui2_source_offline), color = c.text2, style = Type.small)
    }
}
