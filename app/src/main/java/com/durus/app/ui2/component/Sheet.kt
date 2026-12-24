package com.durus.app.ui2.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import kotlinx.coroutines.launch

/**
 * The sheet of the bottom (Material's own: back, swipe down, touch outside, TalkBack), always with « Fermer ». Compose it only while
 * it is open. [footer] stays on the screen under a long content: the button of the sheet. `close` in [content] ends with the movement.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InkSheet(title: String, onClosed: () -> Unit, footer: (@Composable (close: () -> Unit) -> Unit)? = null, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onClosed() } }
    val c = Durus.colors
    val density = LocalDensity.current // a sheet is another window: it would forget the size chosen in « Réglages »
    ModalBottomSheet(
        onDismissRequest = onClosed, sheetState = state, shape = Radius.sheet, containerColor = c.background, contentColor = c.text,
        scrimColor = Color(0x80040A0A), tonalElevation = 0.dp,
        dragHandle = null, // Material's is a button without a name; this one is only drawn, and the whole sheet can be pulled
    ) {
        CompositionLocalProvider(LocalDensity provides density) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = Space.m).size(40.dp, 4.dp).background(c.line, Radius.pill))
            Row(Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.s), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f).semantics { heading() }, style = Type.section)
                InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_close), close)
            }
            MessageBar() // a message sent from the sheet is seen: the bar of the screen is behind
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = Space.screen).padding(top = Space.xs, bottom = Space.l)) { content(close) }
            if (footer != null) Box(Modifier.padding(horizontal = Space.screen).padding(top = Space.xs, bottom = Space.l)) { footer(close) }
        }
    }
}
