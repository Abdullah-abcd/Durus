package com.durus.app.ui2

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import com.durus.app.data.repo.SettingsRepository.ThemeMode
import com.durus.app.data.settings.Shell as ShellChoice
import com.durus.app.player.Playback
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui2.component.MiniUi
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.InkTheme
import com.durus.app.ui2.nav.MiniActions
import com.durus.app.ui2.nav.Shell
import com.durus.app.ui2.nav.rememberShellState
import com.durus.app.ui2.screen.PlayerScreen
import com.durus.app.ui2.screen.ScreenOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The switch. The new interface needs both: a phone that receives the trial versions (7 taps on the version, in Settings), and the
 * choice made there. The family is never on the trial channel: whatever is written in its settings, the old interface opens.
 */
object Ui2Switch {
    fun isOn(trialPhone: Boolean, choice: ShellChoice): Boolean = trialPhone && choice == ShellChoice.NEW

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
    InkTheme(dark) {
        val shell = rememberShellState()
        val online by NetworkState.online.collectAsStateWithLifecycle()
        val playback by Playback.state.collectAsStateWithLifecycle()
        val item = playback.playing?.current
        // The cross: paused, and out of the way until something plays again.
        var closed by rememberSaveable { mutableStateOf<String?>(null) }
        LaunchedEffect(playback.isPlaying) { if (playback.isPlaying) closed = null }
        val mini = item?.takeIf { it.videoId != closed }?.let { MiniUi(remember(it) { VideoUi(it.videoId, it.title, it.channelName, it.durationSec) }, playback.isPlaying) }
        // A link or the notification asked the old navigator for the player: it opens here.
        LaunchedEffect(links.current) { if (links.current == Screen.Player) { links.back(); shell.openPlayer() } }
        CompositionLocalProvider(LocalLeaveUi2 provides { Ui2Switch.set(false) }, com.durus.app.ui2.data.LocalStudy provides com.durus.app.ui2.data.AppStudy.study) {
            Box(Modifier.fillMaxSize().background(Durus.colors.background)) {
                Shell(shell, online, mini, MiniActions(onPlayPause = { Playback.togglePlay() }, onClose = { Playback.player?.pause(); closed = item?.videoId }), player = { PlayerScreen(mini) }) { ScreenOf(it) }
            }
        }
    }
}
