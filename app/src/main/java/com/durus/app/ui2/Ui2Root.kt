package com.durus.app.ui2

import com.durus.app.ui2.data.LocalUpdates
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.data.repo.SettingsRepository.ThemeMode
import com.durus.app.data.settings.Shell as ShellChoice
import com.durus.app.player.Playback
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.Screen
import com.durus.app.R
import com.durus.app.ui2.component.Messages
import com.durus.app.ui2.component.MiniUi
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.InkTheme
import com.durus.app.player2.Pip
import com.durus.app.work.Reminder
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.AppStudy
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.pathOpens
import com.durus.app.ui2.data.RawTitle
import com.durus.app.ui2.data.TextChoice
import com.durus.app.ui2.data.translated
import com.durus.app.ui2.data.Ui2Graph
import com.durus.app.ui2.nav.MiniActions
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.Shell
import com.durus.app.ui2.nav.rememberShellState
import com.durus.app.ui2.screen.LocalQuran
import com.durus.app.ui2.screen.LocalShorts
import com.durus.app.ui2.screen.PlayerScreen
import com.durus.app.ui2.screen.RealQuran
import com.durus.app.ui2.screen.RealShorts
import com.durus.app.ui2.screen.ScreenOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The switch. The new interface needs both: a phone that receives the trial versions (7 taps on the version, in Settings), and the
 * choice made there. The family is never on the trial channel: whatever is written in its settings, the old interface opens.
 */
object Ui2Switch {
    fun isOn(trialPhone: Boolean, choice: ShellChoice): Boolean = trialPhone && choice == ShellChoice.NEW

    suspend fun isOnNow(): Boolean = AppGraph.settings.settings.value.trialVersions && AppGraph.settingsStore.settings.first().shell == ShellChoice.NEW

    fun set(on: Boolean) {
        AppGraph.io.launch { AppGraph.settingsStore.update { it.copy(shell = if (on) ShellChoice.NEW else ShellChoice.OLD) } }
    }
}

/** Back to the old interface (Settings of the new one). */
val LocalLeaveUi2 = staticCompositionLocalOf<() -> Unit> { {} }

/** [old] for the family, at once and without reading anything more. On a trial phone, the interface chosen in Settings. */
@Composable
fun ChooseInterface(
    trialPhone: Boolean, old: @Composable () -> Unit, new: @Composable () -> Unit, choices: () -> Flow<ShellChoice> = { AppGraph.settingsStore.settings.map { it.shell } },
) {
    if (!trialPhone) { old(); return }
    val written = remember { choices() }
    val choice by written.collectAsState(null) // read from a file, off the main thread (I8): a moment without anything
    choice?.let { if (Ui2Switch.isOn(trialPhone, it)) new() else old() }
}

/** The new interface with the real player and the real network. [links]: where the links opened from outside still arrive. */
@Composable
fun Ui2Root(theme: ThemeMode, links: Navigator) {
    val dark = when (theme) { ThemeMode.DARK -> true; ThemeMode.LIGHT -> false; ThemeMode.SYSTEM -> isSystemInDarkTheme() }
    val learner = Ui2Graph.learner
    val choices by Ui2Graph.choices.choices.collectAsStateWithLifecycle(null)
    val language = LocalConfiguration.current.locales[0].language
    LaunchedEffect(language) { learner.language.value = language }
    // The reminder follows what is written: after a copy brought back, or a stay in the old interface.
    val reminder = choices?.let { it.reminder to it.moment }
    LaunchedEffect(reminder) { reminder?.let { (on, moment) -> withContext(Dispatchers.IO) { Reminder.set(AppGraph.app, on, moment) } } }
    LaunchedEffect(Unit) { Ui2Graph.updates.follow() }
    // Nothing starts by itself here, except the next lesson of a book.
    DisposableEffect(Unit) { Playback.onlyBooksFollow = true; onDispose { Playback.onlyBooksFollow = false } }
    DisposableEffect(learner) { Playback.mayOpen = { list, i -> pathOpens(list, i, learner.now.value?.person?.progress.orEmpty()) }; onDispose { Playback.mayOpen = { _, _ -> true } } }
    // The size chosen in « Réglages » comes on top of the phone's own.
    val density = LocalDensity.current
    val scale = (choices?.text ?: TextChoice.NORMAL).scale
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * scale), LocalLearner provides learner, LocalStudy provides AppStudy.study, LocalShorts provides RealShorts, LocalQuran provides RealQuran, LocalUpdates provides Ui2Graph.updates, LocalLeaveUi2 provides { Ui2Switch.set(false) }) {
        InkTheme(dark) { Ready(links, learner, choices) }
    }
}

@Composable
private fun Ready(links: Navigator, learner: Learner, choices: Choices?) {
    val shell = rememberShellState()
    val online by NetworkState.online.collectAsStateWithLifecycle()
    val playback by Playback.state.collectAsStateWithLifecycle()
    val now by learner.now.collectAsStateWithLifecycle()
    // A short asked for, not loaded yet: the lesson is already leaving.
    val item = playback.playing?.current?.takeIf { playback.playing?.key != LibraryRepository.SHORTS && playback.context?.key != LibraryRepository.SHORTS }
    // The cross: paused, and out of the way until something plays again.
    var closed by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(playback.isPlaying) { if (playback.isPlaying) closed = null }
    val video = remember(item, now) { item?.let { now?.ui(it.videoId)?.copy(needsNetwork = false) ?: VideoUi(it.videoId, it.title, it.channelName, it.durationSec, names = RawTitle(it.title)).let { v -> now?.let { l -> v.translated(l.titles) } ?: v } } }
    val mini = video?.takeIf { it.id != closed }?.let { MiniUi(it, playback.isPlaying) }
    // A link or the notification asked the old navigator for the player: it opens here.
    LaunchedEffect(links.current) {
        if (links.current != Screen.Player) return@LaunchedEffect
        links.back()
        // Asked now: what was drawn may still be the short that played before this link.
        val clip = shortOf(Playback.state.value)
        if (clip == null) shell.openPlayer() else if (shell.current !is Route.Shorts) shell.open(Route.Shorts(clip))
    }
    val messages = remember { Messages() }
    LinkWords(links, messages) { if (shell.playerOpen) Screen.Player else shell.current }
    LaunchedEffect(shell.playerOpen) { Pip.playerOpen.value = shell.playerOpen }
    DisposableEffect(Unit) { onDispose { Pip.playerOpen.value = false } }
    // The very first time. Someone who already used Durus is not asked anything.
    val first = choices?.welcomed == false && now?.let { it.person.progress.isEmpty() && it.person.plan.isEmpty() } == true
    LaunchedEffect(first) {
        if (first && !shell.playerOpen && shell.current == Route.Today) shell.open(Route.Welcome)
    }
    Box(Modifier.fillMaxSize().background(Durus.colors.background)) {
        Shell(shell, online, mini, MiniActions(onPlayPause = { Playback.togglePlay() }, onClose = { Playback.player?.pause(); closed = item?.videoId }), messages, player = { PlayerScreen(mini) }) { ScreenOf(it) }
    }
}

/** A short has no small player: it lives on its own screen. */
private fun shortOf(state: Playback.UiState): String? = state.context?.takeIf { it.key == LibraryRepository.SHORTS }?.current?.videoId

/**
 * « On vérifie ce lien… » at once, for as long as it takes; then the answer, or nothing when the player opens. The answer is never missed:
 * it stays until it is touched, another message comes, or the person goes to another [page] (the welcome comes by itself: it is not one).
 */
@Composable
internal fun LinkWords(links: Navigator, messages: Messages, page: () -> Any? = { null }) {
    DisposableEffect(links) { links.saysLinkWords = true; onDispose { links.saysLinkWords = false } }
    val words = links.linkWords ?: return
    val turn = links.linkTurn
    val text = stringResource(words)
    val checking = words == R.string.ui2_link_checking
    val retry = words == R.string.link_not_checked
    val action = if (checking) null else stringResource(if (retry) R.string.ui2_retry else R.string.ui2_close)
    val here by rememberUpdatedState(page)
    DisposableEffect(words, text, turn) {
        val shown = messages.showUntilDone(text, action) { links.linkWords = null; if (retry) links.links.again() }
        onDispose { messages.dismiss(shown) }
    }
    if (!checking) LaunchedEffect(words, text, turn) {
        val mine = messages.current
        val read = { if (links.linkTurn == turn) links.linkWords = null }
        launch { snapshotFlow { messages.current }.first { it !== mine }; read() }
        snapshotFlow { here() }.filter { it != Route.Welcome }.distinctUntilChanged().drop(1).first(); read()
    }
}
