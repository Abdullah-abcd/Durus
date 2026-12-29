package com.durus.app.ui2.screen

import androidx.activity.compose.LocalActivity
import com.durus.app.data.repo.SurahChain
import coil.compose.AsyncImage
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.data.islamic.Surahs
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.OfflineState
import com.durus.app.ui2.component.SearchBox
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.VideoRow
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.part
import com.durus.core.rec.OpenedFrom

/** The name of surah [n] in the language of the interface: as the old interface writes it, nothing else of the Qur'an is written here. */
@Composable
fun surahName(n: Int): String = Surahs.names[n - 1].let { (ar, latin) -> if (uiLanguage() == "ar") ar else latin }

/** What the three pages share: the reciters, and a touch on a surah that ends in the player. */
private class QuranHands(val state: QuranUi, val seek: Seek?, val play: (QueueItem) -> Unit, val resume: (RecitationUi) -> Unit, val ask: (Reciter, Int) -> Unit, val choose: (String) -> Unit)

@Composable
private fun quranHands(here: Route): QuranHands {
    val source = LocalQuran.current; val study = LocalStudy.current; val shell = LocalShell.current; val messages = LocalMessages.current; val online = LocalOnline.current
    val vm = viewModel(key = "quran") { QuranModel(source) }
    val state by vm.state.collectAsStateWithLifecycle(); val seek by vm.seek.collectAsStateWithLifecycle()
    val none = stringResource(R.string.ui2_quran_no_surah); val failed = stringResource(R.string.ui2_quran_failed); val network = stringResource(R.string.ui2_quran_network)
    val instead = stringResource(R.string.ui2_quran_instead); val language = uiLanguage()
    // With its surah and its reciter, the next surah follows by itself at the end.
    val start: (QueueItem, String?, Int?) -> Unit = { item, reciter, n ->
        val list = if (reciter != null && n != null) SurahChain.list(reciter, n, item) else QueueContext.single(item)
        study.act("quran") { study.hands.play(list, 0, OpenedFrom.ELSEWHERE) }; shell.openPlayer()
    }
    // A recitation of the phone, or an old one: its surah and reciter are read from it.
    val play: (QueueItem) -> Unit = { item -> state.surahOf(item).let { start(item, it?.first?.key, it?.second) } }
    // Whoever left the page is not brought to the player later; turning the phone is not leaving.
    val activity = LocalActivity.current
    DisposableEffect(vm) { onDispose { if (activity?.isChangingConfigurations != true) vm.leave() } }
    LaunchedEffect(seek) {
        seek.found?.let {
            vm.answered()
            if (shell.current == here) {
                seek.other?.let { r -> messages.show(instead.format(r.label(language))) }
                start(it, seek.asked?.reciter, seek.asked?.surah)
            }
        }
        seek.end?.let { vm.answered(); messages.show(if (it == SeekEnd.NONE) none else failed) }
    }
    val resume: (RecitationUi) -> Unit = {
        val recent = state.recent?.takeIf { r -> r.recitation.item.videoId == it.item.videoId }
        if (it.video.needsNetwork) messages.show(network) else if (recent != null) start(it.item, recent.reciter, recent.surah) else play(it.item)
    }
    return QuranHands(state, seek.now, play, resume, { reciter, n ->
        val saved = state.here(reciter, n)
        if (saved != null) start(saved.item, reciter.key, n) else if (!online) messages.show(network) else vm.seek(reciter, n, state.instead(reciter, n))
    }, vm::choose)
}

/** No reciter yet: the catalogue is on its way, or needs the internet. */
private fun LazyListScope.noReciter(state: QuranUi, online: Boolean, onRetry: () -> Unit) = part("none") {
    if (state.waiting) LoadingState() else if (online) Coming(onRetry) else OfflineState()
}

@Composable
fun QuranScreen() {
    val hands = quranHands(Route.Quran); val shell = LocalShell.current; val online = LocalOnline.current; val study = LocalStudy.current
    var text by rememberSaveable { mutableStateOf("") }
    var touched by rememberSaveable { mutableStateOf<String?>(null) }
    val state = hands.state; val language = uiLanguage()
    val found = remember(text, state.reciters) { if (text.isBlank()) null else QuranFound.of(text, state.reciters) }
    val reciter = state.reciter(touched)
    val here = remember(state.saved, reciter) { if (reciter == null || state.saved.isEmpty()) emptySet() else (1..Surahs.names.size).filterTo(HashSet()) { state.here(reciter, it) != null } }
    val columns = if (Durus.textSize.isHuge) 2 else 3
    ScreenFrame(
        stringResource(R.string.ui2_quran), above = { Text(stringResource(R.string.ui2_quran_kick), color = Durus.colors.text2, style = Type.kicker) },
        head = { SearchBox(text, stringResource(R.string.ui2_quran_hint), { text = it }, Modifier.fillMaxWidth().padding(top = Space.m, bottom = Space.xs)) },
    ) {
        if (state.reciters.isEmpty() || reciter == null) { noReciter(state, online, study::retry); return@ScreenFrame }
        if (found != null) {
            if (found.surahs.isEmpty() && found.reciters.isEmpty()) { part("nothing") { EmptyState(DurusIcons.Wave, stringResource(R.string.ui2_quran_nothing), text = stringResource(R.string.ui2_quran_try)) }; return@ScreenFrame }
            if (found.surahs.isNotEmpty()) {
                part("surahs-title", "title") { SectionTitle(stringResource(R.string.ui2_quran_surahs)) }
                items(found.surahs, { "s$it" }, { "surah" }) { n -> SurahRow(n, { shell.open(Route.Surah(n)) }, After.OPEN, line = n != found.surahs.last()) }
            }
            if (found.reciters.isNotEmpty()) reciters(found.reciters, language) { shell.open(Route.Reciter(it.key)) }
            return@ScreenFrame
        }
        val recent = state.recent
        val last = state.last
        if (recent != null) part("continue") { Continue(recent, state.reciters.firstOrNull { it.key == recent.reciter }) { hands.resume(recent.recitation) } }
        else if (last != null) {
            part("last-title", "title") { SectionTitle(stringResource(R.string.ui2_day_resume_here)) }
            part("last", "recitation") { VideoRow(last.video, { hands.resume(last) }) }
        }
        // Without internet, first what plays.
        if (!online) saved(state.saved, hands)
        part("faces", "faces") { Faces(state.ordered, reciter, language) { touched = it.key; hands.choose(it.key) } }
        val rows = (1..Surahs.names.size).chunked(columns)
        items(rows, { "g${it.first()}" }, { "grid" }) { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen).padding(bottom = Space.s).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                row.forEach { n ->
                    Tile(n, when { hands.seek?.surah == n -> After.SEEKING; n in here -> After.HERE; else -> After.PLAY }, n !in here && (!online || reciter.lacks(n)), Modifier.weight(1f).fillMaxHeight()) { hands.ask(reciter, n) }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (online) saved(state.saved, hands)
    }
}

private fun LazyListScope.saved(saved: List<RecitationUi>, hands: QuranHands) {
    if (saved.isEmpty()) return
    part("saved-title", "title") { SectionTitle(stringResource(R.string.ui2_thread_here)) }
    items(saved, { "d" + it.item.videoId }, { "recitation" }) { r ->
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen)) { VideoRow(r.video, { hands.play(r.item) }) }
    }
}

/** The face of a reciter; without a picture, the first letter of his Arabic name. */
@Composable
private fun Face(r: Reciter?, size: Dp, on: Boolean = false) = Box(
    Modifier.size(size).border(if (on) 3.dp else 1.dp, if (on) Durus.colors.amber else Durus.colors.line, Radius.pill).padding(3.dp).clip(Radius.pill).background(Durus.colors.surface2),
    contentAlignment = Alignment.Center,
) {
    Text((r?.ar ?: r?.name).orEmpty().take(1), style = Type.arabic(20, FontWeight.Bold))
    r?.photo?.let { AsyncImage(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop) }
}

/** One touch, nothing to read: the face, the number, and a large triangle. */
@Composable
private fun Continue(recent: Recent, reciter: Reciter?, onClick: () -> Unit) {
    val words = stringResource(R.string.ui2_quran_continue)
    Row(
        Modifier.padding(top = Space.m).fillMaxWidth().clip(Radius.card).background(Durus.colors.surface)
            .clickable(role = Role.Button, onClickLabel = words, onClick = onClick).testTag("quran-continue").padding(Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
    ) {
        Face(reciter, 56.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(words, color = Durus.colors.text2, style = Type.kicker)
            Text(sameOrder(recent.surah.toString() + " · " + surahName(recent.surah)), style = Type.section)
            Text(sameOrder(recent.recitation.video.scholar), color = Durus.colors.text2, style = Type.small)
        }
        Box(Modifier.size(64.dp).background(Durus.colors.amber, Radius.pill), contentAlignment = Alignment.Center) { Icon(DurusIcons.PlayFilled, null, Modifier.size(32.dp), tint = Durus.colors.onAmber) }
    }
}

/** Who recites: a touch on a face, and the numbers below play with him. */
@Composable
private fun Faces(all: List<Reciter>, on: Reciter, language: String, choose: (Reciter) -> Unit) = Column {
    SectionTitle(stringResource(R.string.ui2_quran_reciters))
    val first = remember { all.indexOfFirst { it.key == on.key }.coerceAtLeast(0) }
    LazyRow(state = rememberLazyListState(first), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        items(all, { it.key }) { r ->
            Column(
                Modifier.width(92.dp).clip(Radius.card).selectable(r.key == on.key, role = Role.RadioButton) { choose(r) }.testTag("reciter-${r.key}").padding(vertical = Space.xs),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Face(r, 72.dp, r.key == on.key)
                Text(sameOrder(r.label(language)), style = Type.tiny, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Spacer(Modifier.height(Space.m))
}

/** One surah in the grid: its number, large, then its name and what a touch does. */
@Composable
private fun Tile(n: Int, after: After, dim: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val seeking = if (after == After.SEEKING) stringResource(R.string.ui2_quran_seeking) else null
    Column(
        modifier.clip(Radius.card).background(Durus.colors.surface).clickable(role = Role.Button, onClick = onClick).testTag("surah-$n")
            .alpha(if (dim) DIM else 1f).semantics { if (seeking != null) stateDescription = seeking }.padding(Space.s),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Text(n.toString(), style = Type.title)
        Text(surahName(n), color = Durus.colors.text2, style = Type.small, textAlign = TextAlign.Center)
        Mark(after)
    }
}

private fun LazyListScope.reciters(all: List<Reciter>, language: String, onOpen: (Reciter) -> Unit) {
    if (all.isEmpty()) return
    part("reciters-title", "title") { SectionTitle(stringResource(R.string.ui2_quran_reciters)) }
    items(all, { "r" + it.key }, { "reciter" }) { r ->
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen)) {
            OpenRow(r.label(language), { onOpen(r) }, icon = DurusIcons.Wave)
            if (r !== all.last()) HorizontalDivider(color = Durus.colors.line)
        }
    }
}

/** One reciter: the 114 surahs. */
@Composable
fun ReciterScreen(key: String) {
    val hands = quranHands(Route.Reciter(key)); val online = LocalOnline.current; val study = LocalStudy.current; val language = uiLanguage()
    var text by rememberSaveable { mutableStateOf("") }
    val state = hands.state; val reciter = state.reciters.firstOrNull { it.key == key }
    val surahs = remember(text) { if (text.isBlank()) (1..Surahs.names.size).toList() else Surahs.find(text) }
    val here = remember(state, reciter) { if (reciter == null || state.saved.isEmpty()) emptySet() else (1..Surahs.names.size).filterTo(HashSet()) { state.here(reciter, it) != null } }
    ScreenFrame(
        reciter?.label(language), above = { Text(stringResource(R.string.ui2_quran_reciter), color = Durus.colors.text2, style = Type.kicker) },
        head = if (reciter == null) null else ({ SearchBox(text, stringResource(R.string.ui2_quran_one), { text = it }, Modifier.fillMaxWidth().padding(top = Space.m, bottom = Space.xs)) }),
    ) {
        if (state.reciters.isEmpty()) { noReciter(state, online, study::retry); return@ScreenFrame }
        if (reciter == null) { otherwise(Page.Missing, online, study::retry); return@ScreenFrame }
        if (surahs.isEmpty()) part("nothing") { EmptyState(DurusIcons.Search, stringResource(R.string.ui2_quran_nothing), text = stringResource(R.string.ui2_quran_try)) }
        items(surahs, { it }, { "surah" }) { n ->
            SurahRow(n, { hands.ask(reciter, n) }, when { hands.seek?.surah == n -> After.SEEKING; n in here -> After.HERE; else -> After.PLAY }, dim = n !in here && (!online || reciter.lacks(n)), line = n != surahs.last())
        }
    }
}

/** One surah: who recites it, and where to read it. */
@Composable
fun SurahScreen(n: Int) {
    val hands = quranHands(Route.Surah(n)); val online = LocalOnline.current; val study = LocalStudy.current; val language = uiLanguage(); val go = rememberLinks()
    val state = hands.state; val known = n in 1..Surahs.names.size
    ScreenFrame(if (known) surahName(n) else null, above = { if (known) Text(stringResource(R.string.ui2_quran_surah, n.toString()), color = Durus.colors.text2, style = Type.kicker) }) {
        if (!known) { otherwise(Page.Missing, online, study::retry); return@ScreenFrame }
        if (language != "ar") part("arabic") { Text(Surahs.names[n - 1].first, style = Type.arabic(20, FontWeight.Bold)) }
        if (online) part("read") { OpenRow(stringResource(R.string.ui2_quran_read), { go("https://quran.com/$n") }, icon = DurusIcons.OpenBook, text = "quran.com") }
        if (state.reciters.isEmpty()) { noReciter(state, online, study::retry); return@ScreenFrame }
        part("title") { SectionTitle(stringResource(R.string.ui2_quran_listen)) }
        items(state.ordered, { "r" + it.key }, { "reciter" }) { r ->
            val here = remember(state, r) { state.here(r, n) != null }
            Line(if (here || online && !r.lacks(n)) 1f else DIM, { hands.ask(r, n) }, line = r !== state.ordered.last()) {
                Text(sameOrder(r.label(language)), Modifier.weight(1f), style = Type.strong)
                Mark(when { hands.seek?.reciter == r.key -> After.SEEKING; here -> After.HERE; else -> After.PLAY })
            }
        }
    }
}

// ---- the lines ----

/** At the end of a line: what a touch does, or what is happening. */
private enum class After { OPEN, PLAY, SEEKING, HERE }

@Composable
private fun Mark(after: After) = when (after) {
    After.SEEKING -> CircularProgressIndicator(Modifier.size(22.dp), color = Durus.colors.amber, strokeWidth = 2.dp)
    After.OPEN -> Icon(DurusIcons.Right, null, Modifier.size(18.dp), tint = Durus.colors.text2)
    After.PLAY -> Icon(DurusIcons.Play, null, Modifier.size(22.dp), tint = Durus.colors.text2)
    After.HERE -> Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Icon(DurusIcons.Download, stringResource(R.string.ui2_thread_here), Modifier.size(20.dp), tint = Durus.colors.text2)
        Icon(DurusIcons.PlayFilled, null, Modifier.size(22.dp), tint = Durus.colors.text)
    }
}

@Composable
private fun SurahRow(n: Int, onClick: () -> Unit, after: After, dim: Boolean = false, line: Boolean = true) {
    val (ar, latin) = Surahs.names[n - 1]; val arabic = uiLanguage() == "ar"; val huge = Durus.textSize.isHuge
    val seeking = if (after == After.SEEKING) stringResource(R.string.ui2_quran_seeking) else null
    Line(if (dim) DIM else 1f, onClick, line, seeking) {
        Box(Modifier.sizeIn(minWidth = 36.dp, minHeight = 36.dp).background(Durus.colors.surface2, Radius.pill), contentAlignment = Alignment.Center) { Text(n.toString(), Modifier.padding(horizontal = Space.xs), style = Type.chip) }
        if (arabic) Text(ar, Modifier.weight(1f), style = Type.arabic(16, FontWeight.Bold))
        else if (huge) Column(Modifier.weight(1f)) { Text(latin, style = Type.strong); Text(ar, color = Durus.colors.text2, style = Type.arabic(15)) }
        else { Text(latin, Modifier.weight(1f), style = Type.strong); Text(ar, Modifier.widthIn(max = 120.dp), color = Durus.colors.text2, style = Type.arabic(15)) }
        Mark(after)
    }
}

@Composable
private fun Line(alpha: Float, onClick: () -> Unit, line: Boolean, state: String? = null, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) = Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen)) {
    Row(
        Modifier.fillMaxWidth().clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(vertical = Space.s).alpha(alpha).semantics { if (state != null) stateDescription = state },
        horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically, content = content,
    )
    if (line) HorizontalDivider(color = Durus.colors.line)
}

private const val DIM = 0.55f
