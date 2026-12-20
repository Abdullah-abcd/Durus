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
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.durus.app.data.Store
import com.durus.app.player.Playback
import com.durus.app.player.PlaybackService
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private var controller: ListenableFuture<MediaController>? = null

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 && Store.getString("asked_notifications") == null) {
            Store.putString("asked_notifications", "1")
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { DurusTheme { DurusRoot(vm) } }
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
fun DurusRoot(vm: AppViewModel) {
    val playback by Playback.state.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val screen = vm.backStack.last()

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.message.value = null
        }
    }

    BackHandler(enabled = vm.backStack.size > 1) { vm.back() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (screen != AppViewModel.Screen.Player && playback.context != null) {
                MiniPlayer(playback) { vm.open(AppViewModel.Screen.Player) }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (screen) {
                AppViewModel.Screen.Home -> HomeScreen(vm)
                is AppViewModel.Screen.ChannelPage -> ChannelScreen(vm, screen.channel)
                is AppViewModel.Screen.PlaylistPage -> PlaylistScreen(vm, screen.ref)
                is AppViewModel.Screen.ScholarPage -> ScholarScreen(vm, screen.name)
                AppViewModel.Screen.Player -> PlayerScreen(vm)
            }
        }
    }
}
