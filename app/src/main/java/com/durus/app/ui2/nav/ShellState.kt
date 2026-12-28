package com.durus.app.ui2.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Where the person is: one stack of screens per tab, and the player over them. Main thread only. No Android here: tested alone. */
@Stable
class ShellState internal constructor(saved: Saved? = null) {
    @Serializable
    internal data class Saved(val tab: Tab, val stacks: Map<Tab, List<Route>>, val player: Boolean)

    var tab by mutableStateOf(saved?.tab ?: Tab.TODAY)
        private set
    var playerOpen by mutableStateOf(saved?.player ?: false)
        private set

    private val stacks: Map<Tab, SnapshotStateList<Route>> = Tab.entries.associateWith { t ->
        // The first screen of a tab is always its own.
        mutableStateListOf<Route>(t.root).apply { addAll(saved?.stacks?.get(t).orEmpty().drop(1).distinct()) }
    }
    fun stack(tab: Tab): List<Route> = stacks.getValue(tab)
    val current: Route get() = stack(tab).last()
    /** The first screen of the tab of the shorts: black, but with the tabs under it. */
    val atShortsTab: Boolean get() = tab == Tab.SHORTS && stack(tab).size == 1
    /** No tabs, no mini-player. */
    val fullScreen: Boolean get() = current.fullScreen && !atShortsTab

    private val _again = MutableSharedFlow<Tab>(extraBufferCapacity = 1)
    /** The tab touched again on its first screen: back to the top (Explorer: search and filters away too). See [OnTabAgain]. */
    val again: SharedFlow<Tab> = _again.asSharedFlow()

    /** Another screen in this tab. Already in the stack: back to it, never twice the same. The player goes small. */
    fun open(route: Route) {
        playerOpen = false
        // The shorts opened from a page are a page over it (« retour » comes back there): their tab is only reached by its button.
        Tab.entries.firstOrNull { it != Tab.SHORTS && it.root == route }?.let { tab = it; popToRoot(it); return }
        val stack = stacks.getValue(tab)
        val at = stack.indexOf(route)
        if (at < 0) stack.add(route) else stack.removeRange(at + 1, stack.size)
    }

    fun openPlayer() { playerOpen = true }
    fun closePlayer() { playerOpen = false }

    /** Another tab: as it was left. The same: its first screen, then its top. */
    fun select(to: Tab) {
        if (to != tab) { tab = to; return }
        if (stack(to).size > 1) popToRoot(to) else _again.tryEmit(to)
    }

    val canGoBack: Boolean get() = playerOpen || stack(tab).size > 1 || tab != Tab.TODAY

    /** The player first, then the screens of the tab, then Aujourd'hui. False: Android closes the app. */
    fun back(): Boolean {
        when {
            playerOpen -> playerOpen = false
            stack(tab).size > 1 -> stacks.getValue(tab).let { it.removeAt(it.lastIndex) }
            tab != Tab.TODAY -> tab = Tab.TODAY
            else -> return false
        }
        return true
    }

    private fun popToRoot(t: Tab) = stacks.getValue(t).let { if (it.size > 1) it.removeRange(1, it.size) }

    internal fun save(): String = json.encodeToString(Saved.serializer(), Saved(tab, stacks.mapValues { it.value.toList() }, playerOpen))

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Written by another version of the app, or damaged: the app starts on Aujourd'hui. */
        internal fun restore(text: String): ShellState =
            try { ShellState(json.decodeFromString(Saved.serializer(), text)) } catch (_: SerializationException) { ShellState() } catch (_: IllegalArgumentException) { ShellState() }

        internal val Keeper = Saver<ShellState, String>(save = { it.save() }, restore = { restore(it) })
    }
}

/** Kept by a rotation, and when Android closes the app behind. */
@Composable
fun rememberShellState(): ShellState = rememberSaveable(saver = ShellState.Keeper) { ShellState() }

val LocalShell = staticCompositionLocalOf<ShellState> { error("No Shell around this screen") }

/** In the first screen of [tab]: `OnTabAgain(Tab.WORDS) { list.animateScrollToItem(0) }`. [ScreenFrame] scrolls by itself. */
@Composable
fun OnTabAgain(tab: Tab, action: suspend () -> Unit) {
    val shell = LocalShell.current
    LaunchedEffect(shell, tab) { shell.again.collect { if (it == tab) action() } }
}
