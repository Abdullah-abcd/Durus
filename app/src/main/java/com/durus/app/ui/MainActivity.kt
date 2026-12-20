package com.durus.app.ui

import android.Manifest
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.durus.app.core.AppGraph
import com.durus.app.player.Playback
import com.durus.app.player.PlaybackService
import com.durus.app.ui.channel.ChannelScreen
import com.durus.app.ui.components.MiniPlayer
import com.durus.app.ui.home.HomeScreen
import com.durus.app.ui.home.HomeViewModel
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.PlayActions
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.player.PlayerScreen
import com.durus.app.ui.playlist.PlaylistScreen
import com.durus.app.ui.scholar.ScholarScreen
import com.durus.app.ui.search.SearchScreen
import com.durus.app.ui.settings.SettingsScreen
import com.durus.app.ui.theme.DurusTheme
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : ComponentActivity() {
    private val nav: Navigator by viewModels()
    private var controller: ListenableFuture<MediaController>? = null

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 && AppGraph.kv.get("asked_notifications") == null) {
            AppGraph.kv.put("asked_notifications", "1")
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val play = PlayActions(nav)
        setContent { DurusTheme { DurusRoot(nav, play) } }
    }

    override fun onStart() {
        super.onStart()
        // Connecting starts the playback service (needed for background audio).
        controller = MediaController.Builder(
            this, SessionToken(this, ComponentName(this, PlaybackService::class.java))
        ).buildAsync()
        Playback.setForeground(true)
    }

    override fun onStop() {
        Playback.setForeground(false)
        controller?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onStop()
    }
}

@Composable
private fun DurusRoot(nav: Navigator, play: PlayActions, home: HomeViewModel = viewModel()) {
    val playback by Playback.state.collectAsStateWithLifecycle()
    val message by home.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val screen = nav.current

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            home.message.value = null
        }
    }
    BackHandler(enabled = nav.canGoBack) { nav.back() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (screen != Screen.Player && playback.context != null) MiniPlayer(playback) { nav.open(Screen.Player) }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (screen) {
                Screen.Home -> HomeScreen(nav, play, home)
                is Screen.ChannelPage -> ChannelScreen(screen.channel, nav, play)
                is Screen.PlaylistPage -> PlaylistScreen(screen.ref, screen.channelName, nav, play)
                is Screen.ScholarPage -> ScholarScreen(screen.name, nav, play)
                Screen.Player -> PlayerScreen(nav)
                Screen.Settings -> SettingsScreen(nav)
                Screen.Search -> SearchScreen(nav, play)
            }
        }
    }
}
