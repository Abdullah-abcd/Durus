package com.durus.app.ui2.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.OfflineLine
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type

/** Is there internet? What needs it turns grey, nothing goes empty. */
val LocalOnline = staticCompositionLocalOf { true }

/**
 * The frame of a screen with a title: margins, « Retour » when there is a screen behind, the offline line, back to the top on a second
 * touch of its [tab] (for the first screen of a tab). The content is a lazy list: `item(key, contentType) { … }`.
 * [fixed] stays at the top while the list scrolls (the bar of the subjects); no side margin inside it.
 */
@Composable
fun ScreenFrame(
    title: String?, modifier: Modifier = Modifier, tab: Tab? = null, list: LazyListState = rememberLazyListState(),
    above: (@Composable () -> Unit)? = null, trailing: @Composable () -> Unit = {}, fixed: (@Composable () -> Unit)? = null,
    /** Under the title, and it goes away with it: a search field. */
    head: (@Composable () -> Unit)? = null, content: LazyListScope.() -> Unit,
) {
    val shell = LocalShell.current
    val online = LocalOnline.current
    if (tab != null) OnTabAgain(tab) { list.animateScrollToItem(0) }
    LazyColumn(modifier.fillMaxSize().statusBarsPadding(), list, contentPadding = PaddingValues(bottom = Space.xl)) {
        item("frame-head", "head") {
            Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen).padding(top = Space.l)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 0.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (tab == null) InkIconButton(DurusIcons.Back, stringResource(R.string.ui2_back), { shell.back() }, Modifier.offset(x = (-12).dp))
                    Box(Modifier.weight(1f)) { above?.invoke() }
                    Box(Modifier.offset(x = 8.dp)) { trailing() }
                }
                if (title != null) Text(title, Modifier.fillMaxWidth().padding(top = Space.xs).semantics { heading() }, style = if (title.any { it in '\u0600'..'\u06FF' }) Type.screenTitle.copy(letterSpacing = TextUnit.Unspecified) else Type.screenTitle)
                if (!online) OfflineLine()
                head?.invoke()
            }
        }
        if (fixed != null) stickyHeader("frame-fixed", "fixed") { fixed() }
        content()
    }
}

/** A part of a [ScreenFrame], with the side margins of the screen. */
fun LazyListScope.part(key: Any, type: Any? = key, content: @Composable () -> Unit) =
    item(key, type) { Column(Modifier.animateItem().fillMaxWidth().padding(horizontal = Space.screen)) { content() } }
