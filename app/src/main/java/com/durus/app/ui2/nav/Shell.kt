package com.durus.app.ui2.nav

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.MessageBar
import com.durus.app.ui2.component.Messages
import com.durus.app.ui2.component.MiniPlayer
import com.durus.app.ui2.component.MiniUi
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.Motion
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.SystemBarIcons
import com.durus.app.ui2.design.Type

class MiniActions(val onPlayPause: () -> Unit = {}, val onClose: () -> Unit = {})

/**
 * The new interface around the screens: content, mini-player, message, tabs, one under the other; the player over all of it.
 * It knows nothing of the data: [Ui2Root][com.durus.app.ui2.Ui2Root] gives it the real things, the tests give false ones.
 */
@Composable
fun Shell(
    state: ShellState, online: Boolean, mini: MiniUi?, miniActions: MiniActions = MiniActions(), messages: Messages = remember { Messages() },
    player: @Composable () -> Unit, screen: @Composable (Route) -> Unit,
) {
    CompositionLocalProvider(LocalShell provides state, LocalMessages provides messages, LocalOnline provides online) {
        val light = !Durus.colors.isDark
        // Under the tab of the shorts, the buttons of Android sit on the tabs, not on black.
        SystemBarIcons(darkIcons = light && !state.playerOpen && !state.current.onBlack, darkNavigation = light && !state.playerOpen && (!state.current.onBlack || state.atShortsTab))
        val full = state.fullScreen
        val typing = keyboardOpen()
        // Opened from a search: the keyboard would stay over half of the lesson.
        val focus = LocalFocusManager.current; val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(state.playerOpen) { if (state.playerOpen) { focus.clearFocus(); keyboard?.hide() } }
        Box(Modifier.fillMaxSize().background(Durus.colors.background)) {
            Column(Modifier.fillMaxSize().imePadding()) {
                // The tabs already stand above the buttons of Android: the shorts must not keep that space a second time.
                val above = if (state.atShortsTab && !typing) Modifier.consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)) else Modifier
                Screens(state, Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(sides).then(above), screen)
                if (mini != null && !full && !state.atShortsTab && !state.playerOpen && !typing) MiniPlayer(mini, state::openPlayer, miniActions.onPlayPause, miniActions.onClose, Modifier.windowInsetsPadding(sides))
                // The player and an open sheet have their own bar.
                if (!state.playerOpen) MessageBar(if (full && !typing) Modifier.navigationBarsPadding() else Modifier)
                if (!full && !typing) TabBar(state)
            }
            val reduced = Durus.reducedMotion
            AnimatedVisibility(state.playerOpen, enter = Motion.layerIn(reduced), exit = Motion.layerOut(reduced)) {
                // Only while it is there: this one then comes before the back of the screens.
                BackHandler(enabled = state.playerOpen) { state.back() }
                Column(
                    // Touches never go through to the screen behind.
                    Modifier.testTag("player").fillMaxSize().background(Durus.colors.background).pointerInput(Unit) { detectTapGestures { } }
                        .windowInsetsPadding(sides).imePadding(),
                ) {
                    Box(Modifier.weight(1f)) { player() }
                    MessageBar(Modifier.navigationBarsPadding())
                }
            }
        }
    }
}

/** Left and right only: each screen deals with the status bar itself ([ScreenFrame] does), a picture may go under it. */
private val sides @Composable get() = WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)

@Composable
private fun keyboardOpen(): Boolean {
    val ime = rememberUpdatedState(WindowInsets.ime)
    val density = LocalDensity.current
    return remember(density) { derivedStateOf { ime.value.getBottom(density) > 0 } }.value
}

/** One NavDisplay. The stacks of the tabs stay ready behind, with their scroll, their texts and their ViewModels. */
@Composable
private fun Screens(state: ShellState, modifier: Modifier, screen: @Composable (Route) -> Unit) {
    val entries = Tab.entries.associateWith { tab ->
        key(tab) {
            rememberDecoratedNavEntries(
                backStack = state.stack(tab),
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
                // The tab in the name: the same page open in two tabs is two pages.
                entryProvider = { route -> NavEntry<Route>(route, contentKey = "$tab/$route") { screen(it) } },
            )
        }
    }
    // Under another tab there is Aujourd'hui: this is where « retour » goes, and what its gesture shows.
    val shown = entries.getValue(Tab.TODAY).let { today -> if (state.tab == Tab.TODAY) today else today.take(1) + entries.getValue(state.tab) }
    val reduced = Durus.reducedMotion
    val change = remember(reduced) { Motion.screenIn(reduced) togetherWith Motion.screenOut(reduced) }
    NavDisplay(
        entries = shown, modifier = modifier, onBack = { state.back() },
        transitionSpec = { change }, popTransitionSpec = { change }, predictivePopTransitionSpec = { change },
    )
}

@Composable
private fun TabBar(state: ShellState) {
    val c = Durus.colors
    Row(
        Modifier.testTag("tabs").fillMaxWidth().background(c.surface).drawBehind { drawLine(c.line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = 2.dp, vertical = 4.dp).selectableGroup(),
    ) {
        for (tab in Tab.entries) {
            val on = tab == state.tab
            // The five words stay whole and on one line: their size stops at 12 dp (11 on a narrow phone), the rest of the page follows the person's choice.
            val density = LocalDensity.current
            val most = if (LocalConfiguration.current.screenWidthDp < 340) 11.dp else 12.dp
            val size = with(density) { if (Type.tiny.fontSize.toPx() > most.toPx()) most.toSp() else Type.tiny.fontSize }
            Column(
                Modifier.weight(1f).clip(Radius.button)
                    .selectable(on, remember { MutableInteractionSource() }, ripple(), role = Role.Tab) { state.select(tab) }
                    .heightIn(min = 56.dp).padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Icon(tab.icon, null, Modifier.size(24.dp), tint = if (on) c.text else c.text2)
                Text(
                    stringResource(tab.label), color = if (on) c.text else c.text2, style = Type.tiny.copy(fontSize = size, lineHeight = size * 1.35f),
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
                Box(Modifier.size(6.dp).then(if (on) Modifier.background(c.amber, Radius.pill) else Modifier))
            }
        }
    }
}
