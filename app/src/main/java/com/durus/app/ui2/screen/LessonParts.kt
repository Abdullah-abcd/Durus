package com.durus.app.ui2.screen

import com.durus.core.rec.OpenedFrom
import com.durus.app.ui2.data.DrawPlace
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.Messages
import com.durus.app.ui2.component.VideoRow
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ShellState

/* What Explorer and the pages behind it share: a lesson and its buttons, a line that opens a page. */

/** The language of the interface: names of subjects, scholars and books follow it. */
@Composable
fun uiLanguage(): String = LocalConfiguration.current.locales[0].language.let { if (it == "fr" || it == "ar") it else "en" }

/** The touches on a lesson, the same everywhere. */
@Stable
class LessonHands(private val study: Study, private val shell: ShellState, private val messages: Messages, private val text: (Int) -> String) {
    /** [list]: the lessons it belongs to, for « suivante ». */
    fun open(video: VideoUi, list: LessonList? = null, from: OpenedFrom = OpenedFrom.ELSEWHERE, draw: DrawPlace? = null) {
        if (video.needsNetwork) { messages.show(text(R.string.ui2_needs_network)); return }
        if (list == null) study.play(video.id, from, draw) else study.playList(list.key, list.title, list.ids, video.id)
        shell.openPlayer()
    }

    fun keep(video: VideoUi) {
        val on = !video.kept
        study.keep(video, on)
        messages.show(text(if (on) R.string.ui2_kept else R.string.ui2_unkept), text(R.string.ui2_undo)) { study.keep(video, !on) }
    }

    fun dismiss(video: VideoUi) {
        study.dismiss(video.id, true)
        messages.show(text(R.string.ui2_dismissed), text(R.string.ui2_undo)) { study.dismiss(video.id, false) }
    }

    fun go(route: Route) = shell.open(route)
    fun follow(kind: String, ref: String, on: Boolean, title: String?, image: String? = null, url: String? = null) {
        study.follow(kind, ref, on, title, image, url)
        messages.show(text(if (on) R.string.ui2_followed else R.string.ui2_unfollowed), text(R.string.ui2_undo)) { study.follow(kind, ref, !on, title, image, url) }
    }
}

class LessonList(val key: String, val title: String, val ids: List<String>)

@Composable
fun rememberHands(): LessonHands {
    val study = LocalStudy.current; val shell = LocalShell.current; val messages = LocalMessages.current; val context = LocalContext.current
    return remember(study, shell, messages, context) { LessonHands(study, shell, messages) { context.getString(it) } }
}

@Composable
fun KeepButton(video: VideoUi, hands: LessonHands) = InkIconButton(
    if (video.kept) DurusIcons.KeepFilled else DurusIcons.Keep, androidx.compose.ui.res.stringResource(if (video.kept) R.string.ui2_keep_remove else R.string.ui2_keep),
    { hands.keep(video) }, tint = if (video.kept) Durus.colors.amber else Durus.colors.text,
)

/** Lessons one under the other, a thin line between them. [onEnd]: the last one is on the screen. */
fun LazyListScope.lessons(rows: List<VideoUi>, hands: LessonHands, prefix: String = "", onEnd: () -> Unit = {}, open: (VideoUi) -> Unit = { hands.open(it) }) =
    items(rows, key = { prefix + it.id }, contentType = { "lesson" }) { v ->
        if (v === rows.last()) androidx.compose.runtime.LaunchedEffect(rows.size) { onEnd() }
        Column(Modifier.animateItem().fillMaxWidth().padding(horizontal = Space.screen)) {
            VideoRow(v, { open(v) }) { KeepButton(v, hands) }
            if (v !== rows.last()) HorizontalDivider(color = Durus.colors.line)
        }
    }

/** « 17 leçons », « 400+ leçons ». Western digits in every language. */
@Composable
fun lessonsText(count: Int, more: Boolean = false): String = pluralStringResource(R.plurals.ui2_lessons, count, "$count${if (more) "+" else ""}")

/** A line that opens a page: icon, words, « › ». */
@Composable
fun OpenRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, text: String? = null, after: (@Composable RowScope.() -> Unit)? = null, before: (@Composable () -> Unit)? = null) = Row(
    modifier.fillMaxWidth().clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(vertical = Space.s),
    horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
) {
    before?.invoke()
    if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = Durus.colors.amberText)
    Column(Modifier.weight(1f)) {
        Text(sameOrder(title), style = Type.strong)
        if (text != null) Text(sameOrder(text), color = Durus.colors.text2, style = Type.small)
    }
    after?.invoke(this)
    Icon(DurusIcons.Right, null, Modifier.size(18.dp), tint = Durus.colors.text2)
}

/** Tiles two by two, one by one with a very large text. */
@Composable
fun <T> Tiles(all: List<T>, modifier: Modifier = Modifier, tile: @Composable (T, Modifier) -> Unit) {
    val perLine = if (Durus.textSize.isLarge) 1 else 2
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        for (line in all.chunked(perLine)) Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            for (t in line) tile(t, Modifier.weight(1f))
            repeat(perLine - line.size) { Box(Modifier.weight(1f)) }
        }
    }
}

@Composable
fun Tile(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, below: String? = null, dot: String? = null, selected: Boolean = false) {
    val c = Durus.colors
    Row(
        modifier.clip(Radius.tile).background(if (selected) c.text else c.surface).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (selected) c.background else c.amberText)
        Column(Modifier.weight(1f)) {
            Text(text, color = if (selected) c.background else c.text, style = Type.chip)
            if (below != null) Text(below, color = if (selected) c.background else c.text2, style = Type.tiny)
        }
        if (dot != null) com.durus.app.ui2.component.AmberDot(Modifier.semantics { contentDescription = dot })
    }
}
