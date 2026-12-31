package com.durus.app.ui2.screen

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.player.Playback
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.durationText
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.COMPILATION_KEY
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.info
import com.durus.app.ui2.data.wholeLesson
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.part
import com.durus.core.catalog.ExtractId
import com.durus.core.rec.OpenedFrom

/** One extract. [label] is in French only for now: null elsewhere, and it has its number instead. [whole]: null when its lesson is not in the white list. */
@Immutable data class ExtractUi(val id: ExtractId, val label: String?, val scholar: String, val whole: QueueItem?, val needsNetwork: Boolean = false) {
    fun words(context: Context) = label ?: context.getString(R.string.ui2_comp_extract, (id.index + 1).toString())
}

@Immutable data class CompilationPageUi(val id: String, val title: String, val seconds: Long, val extracts: List<ExtractUi>) {
    /** The list of the player: each extract under its own name, never that of its lesson. */
    fun list(context: Context, from: Int = 0) = QueueContext(COMPILATION_KEY + id, title, extracts.map { QueueItem(it.id.toString(), it.words(context), it.scholar, it.id.seconds.toLong()) }, from)
}

class CompilationViewModel(study: Study, language: String, private val id: String) : PageViewModel<CompilationPageUi>(study, language) {
    override suspend fun make(w: Crossed, online: Boolean): CompilationPageUi? {
        val c = study.compilations.get(id) ?: return null
        return CompilationPageUi(c.id, c.info().title(language), c.segments.sumOf { it.e - it.s }.toLong(), c.segments.mapIndexed { i, s ->
            val label = (s.labelFr ?: s.label)?.takeIf { language == "fr" }?.replaceFirstChar(Char::uppercase)
            // The catalogue may give the id of a scholar where the app has a name.
            val scholar = s.scholar?.let { w.shelf.scholars[it]?.name(language) ?: it } ?: s.channel?.let { w.shelf.channels[it]?.label(language) }.orEmpty()
            ExtractUi(ExtractId.of(c, i), label, scholar, study.wholeLesson(w, s.v, s.channel, s.labelFr?.replaceFirstChar(Char::uppercase) ?: scholar), !online && s.v !in w.person.downloaded)
        })
    }
}

@Composable
fun CompilationScreen(id: String) {
    val (_, page) = pageModel("compilation-$id") { s, l -> CompilationViewModel(s, l, id) }
    val study = LocalStudy.current; val shell = LocalShell.current; val messages = LocalMessages.current; val context = LocalContext.current
    val playing by study.playing.collectAsStateWithLifecycle(null)
    val offline = stringResource(R.string.ui2_comp_offline)
    CompilationContent(
        page, playing?.let(ExtractId::of)?.takeIf { it.compilation == id }?.index, onRetry = study::retry,
        onPlay = { p, i ->
            if (playing == p.extracts[i].id.toString()) { Playback.playOrRecover(); shell.openPlayer() }
            else if (p.extracts[i].needsNetwork) messages.show(offline)
            else { study.act("compilation") { study.hands.play(p.list(context, i), i, OpenedFrom.ELSEWHERE) }; shell.openPlayer() }
        },
        onWhole = { e -> e.whole?.let { study.act("compilation_whole") { study.hands.playFrom(it, e.id.startSec * 1000L) }; shell.openPlayer() } },
    )
}

/** [now]: the extract in the player. */
@Composable
fun CompilationContent(page: Page<CompilationPageUi>, now: Int?, onRetry: () -> Unit, onPlay: (CompilationPageUi, Int) -> Unit, onWhole: (ExtractUi) -> Unit) {
    val online = LocalOnline.current; val sharing = rememberSharing(); val context = LocalContext.current
    val p = (page as? Page.Ready)?.value
    ScreenFrame(
        p?.title, above = { Text(stringResource(R.string.ui2_compilations), color = Durus.colors.text2, style = Type.kicker) },
        trailing = { if (p != null) InkIconButton(DurusIcons.Share, stringResource(R.string.ui2_share), { sharing.compilation(p.title, p.extracts) }) },
    ) {
        if (p == null) { otherwise(page, online, onRetry); return@ScreenFrame }
        part("size") {
            Text(
                pluralStringResource(R.plurals.ui2_extracts, p.extracts.size, p.extracts.size.toString()) + " · " + durationText(p.seconds),
                Modifier.padding(top = Space.xs), color = Durus.colors.text2, style = Type.body,
            )
            val from = now ?: 0
            PrimaryButton(stringResource(if (now == null) R.string.ui2_comp_play else R.string.ui2_comp_go_on), { onPlay(p, from) }, Modifier.padding(top = Space.l, bottom = Space.m), DurusIcons.PlayFilled, enabled = !p.extracts[from].needsNetwork)
        }
        itemsIndexed(p.extracts, { _, e -> e.id.toString() }, { _, _ -> "extract" }) { i, e ->
            Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen)) {
                ExtractRow(i + 1, remember(e) { e.words(context) }, e.scholar, e.id.seconds.toLong(), false, i == now, { onPlay(p, i) }, dim = e.needsNetwork)
                if (e.whole != null) WholeLesson({ onWhole(e) })
                if (i < p.extracts.lastIndex) HorizontalDivider(color = Durus.colors.line)
            }
        }
    }
}

/** A numbered line: an amber ring around the one that plays, a tick on those already heard. Shared with the player. */
@Composable
fun ExtractRow(number: Int, words: String, scholar: String, seconds: Long, done: Boolean, now: Boolean, onClick: () -> Unit, dim: Boolean = false) {
    val c = Durus.colors
    val state = if (now) stringResource(R.string.ui2_comp_playing) else if (done) stringResource(R.string.ui2_seen) else null
    Row(
        Modifier.fillMaxWidth().clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = 64.dp).padding(vertical = Space.s)
            .alpha(if (dim) 0.55f else 1f).semantics { if (state != null) stateDescription = state },
        horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.sizeIn(minWidth = 36.dp, minHeight = 36.dp).background(c.surface2, Radius.pill).then(if (now) Modifier.border(2.dp, c.amber, Radius.pill) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(DurusIcons.Check, null, Modifier.size(18.dp), tint = c.text2) else Text(number.toString(), Modifier.padding(horizontal = Space.xs), style = Type.chip)
        }
        Column(Modifier.weight(1f)) {
            Text(sameOrder(words), style = Type.strong, maxLines = if (Durus.textSize.isLarge) Int.MAX_VALUE else 5, overflow = TextOverflow.Ellipsis)
            if (scholar.isNotBlank()) Text(sameOrder(scholar), color = c.text2, style = Type.small)
            if (Durus.textSize.isHuge) Text(durationText(seconds), color = c.text2, style = Type.small)
        }
        if (!Durus.textSize.isHuge) Text(durationText(seconds), color = c.text2, style = Type.small)
    }
}

/** « Leçon entière › », under an extract. */
@Composable
fun WholeLesson(onClick: () -> Unit, modifier: Modifier = Modifier) = Row(
    modifier.padding(start = 36.dp).clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = Space.touch).padding(horizontal = Space.m),
    horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically,
) {
    Text(stringResource(R.string.ui2_comp_whole), color = Durus.colors.text2, style = Type.chip)
    Icon(DurusIcons.Right, null, Modifier.size(16.dp), tint = Durus.colors.text2)
}
