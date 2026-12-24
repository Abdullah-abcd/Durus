package com.durus.app.ui

import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.durus.app.core.AppGraph
import com.durus.app.core.LinkGate
import com.durus.app.player.Playback
import com.durus.app.player2.Pip
import com.durus.app.player2.PlaybackService
import com.durus.core.player.Visibility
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
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.ui.res.vectorResource
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import com.durus.app.R
import com.durus.app.data.model.videoIdFromUrl
import com.durus.app.ui.mylist.MyListScreen
import com.durus.app.ui.scholars.ScholarsScreen
import com.durus.app.ui.topic.TopicScreen
import kotlinx.coroutines.launch
import androidx.lifecycle.repeatOnLifecycle
import com.durus.app.update.Updater
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : ComponentActivity() {
    // The app's own language (Settings), whatever the phone's language.
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.durus.app.core.AppLocale.wrap(newBase))
    }

    private val nav: Navigator by viewModels()
    private var controller: ListenableFuture<MediaController>? = null
    private lateinit var play: PlayActions
    private var linkAsked: kotlinx.coroutines.Job? = null
    private var linkNumber = 0

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 && AppGraph.kv.get("asked_notifications") == null) {
            AppGraph.kv.put("asked_notifications", "1")
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        play = PlayActions(nav)
        Playback.start()
        // Android had closed the app: the lesson is there again, paused at its place.
        if (savedInstanceState != null) lifecycleScope.launch { Playback.restore() }
        watchSmallWindow()
        setContent {
            val settings by AppGraph.settings.settings.collectAsStateWithLifecycle()
            com.durus.app.ui2.ChooseInterface(settings.trialVersions, old = {
                DurusTheme(settings.theme) {
                    androidx.compose.runtime.CompositionLocalProvider(com.durus.app.ui.navigation.LocalNav provides nav) { DurusRoot(nav, play) }
                }
            }, new = { com.durus.app.ui2.Ui2Root(settings.theme, nav) })
        }
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                Updater.pendingConfirm.collect { confirm ->
                    if (confirm != null) {
                        Updater.pendingConfirm.value = null
                        runCatching { startActivity(confirm) }
                        androidx.core.app.NotificationManagerCompat.from(this@MainActivity).cancel(1003)
                    }
                }
            }
        }
        val fromRecents = (intent?.flags ?: 0) and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (LinkGate.isNew(savedInstanceState != null, fromRecents)) handleLink(intent)
    }

    companion object { const val ACTION_OPEN_PLAYING = "com.durus.app.OPEN_PLAYING" }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLink(intent)
    }

    /** A YouTube link opened or shared with Durus: play it here. */
    private fun handleLink(intent: Intent?) {
        if (intent?.action == com.durus.app.work.Notifier.ACTION_INSTALL_UPDATE) {
            nav.selectTab(Screen.Home)
            // Back to the very top of Home, where the update banner is.
            com.durus.app.ui.navigation.TabReselect.events.tryEmit(Screen.Home)
            Updater.installRequested.value = true
            return
        }
        if (intent?.action == ACTION_OPEN_PLAYING) {
            // From the player notification: a clip opens the Clips tab (its picture, where it is); a lesson the player.
            val ctx = com.durus.app.player.Playback.state.value.context
            if (ctx?.key == com.durus.app.data.repo.LibraryRepository.SHORTS) nav.selectTab(Screen.Clips)
            else if (ctx != null && nav.current != Screen.Player) nav.open(Screen.Player)
            return
        }
        val text = intent?.dataString ?: intent?.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val id = videoIdFromUrl(text) ?: return
        linkAsked?.cancel() // the last link touched wins
        val mine = ++linkNumber
        linkAsked = lifecycleScope.launch {
            nav.linkWords = R.string.ui2_link_checking
            val answer = try { play.playById(id) } finally { if (mine == linkNumber) nav.linkWords = null }
            val message = when (answer) {
                LinkGate.Answer.PLAY -> return@launch
                LinkGate.Answer.NOT_IN_DURUS -> R.string.link_not_in_durus
                LinkGate.Answer.UNKNOWN -> R.string.link_not_checked
            }
            if (nav.saysLinkWords) nav.linkWords = message
            else android.widget.Toast.makeText(this@MainActivity, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    override fun onStart() {
        super.onStart()
        // Connecting starts the playback service (needed for background audio), and with it ExoPlayer: after the first picture.
        window.decorView.post {
            if (controller != null || !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) return@post
            controller = MediaController.Builder(
                this, SessionToken(this, ComponentName(this, PlaybackService::class.java))
            ).buildAsync()
        }
        Playback.visibility(if (isInPictureInPictureMode) Visibility.Pip else Visibility.Foreground)
        com.durus.app.core.AppVisibility.foreground = true
        // Back in the app while Android's install screen was left without an answer (Home button).
        lifecycleScope.launch {
            kotlinx.coroutines.delay(1_500)
            if (lifecycle.currentState == androidx.lifecycle.Lifecycle.State.RESUMED) Updater.confirmLeft(this@MainActivity)
        }
    }

    override fun onStop() {
        Playback.visibility(Visibility.Background) // the small window with the screen off too
        com.durus.app.core.AppVisibility.foreground = false
        controller?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onStop()
    }

    // ---- The small window over the other apps ----

    private var picture = 16 to 9
    private var pipReady = false

    /** Leaving the app while a lesson plays with its picture on screen: the picture stays, in a small window. */
    private fun watchSmallWindow() {
        lifecycleScope.launch {
            kotlinx.coroutines.flow.combine(
                Playback.state, kotlinx.coroutines.flow.combine(androidx.compose.runtime.snapshotFlow { nav.current }, Pip.playerOpen) { screen, open -> open || screen == Screen.Player }, AppGraph.settings.settings,
            ) { state, playerShown, settings ->
                val size = Playback.sessionPlayer?.videoSize
                val shown = with(Playback) { state.showsRequested() } && playerShown && !settings.audioOnly
                Pair(shown && state.isPlaying && size != null && size.width > 0, (size?.width ?: 0) to (size?.height ?: 0))
            }.collect { (ready, size) ->
                if (ready == pipReady && (!ready || size == picture)) return@collect
                pipReady = ready
                if (ready) picture = size
                Pip.update(this@MainActivity, picture, ready)
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (pipReady) Pip.enter(this, picture)
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        Pip.showing.value = isInPictureInPictureMode
        when {
            isInPictureInPictureMode -> Playback.visibility(Visibility.Pip)
            lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) -> Playback.visibility(Visibility.Foreground)
            // The person closed the window: they do not want the sound without it.
            else -> Playback.player?.pause()
        }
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
    // Back: previous screen; from another tab: Home; on Home scrolled down: back to the top; then exit.
    val homeList = androidx.compose.foundation.lazy.rememberLazyListState()
    val backScope = androidx.compose.runtime.rememberCoroutineScope()
    val homeScrolled by androidx.compose.runtime.remember {
        androidx.compose.runtime.derivedStateOf { homeList.firstVisibleItemIndex > 0 || homeList.firstVisibleItemScrollOffset > 0 }
    }
    // First open: choose your scholars (faces), so everything is about them from the start.
    var onboarding by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(AppGraph.kv.get("onboarded") == null) }
    if (onboarding) {
        androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().systemBarsPadding()) {
                com.durus.app.ui.series.ScholarPrefsScreen(nav, onboarding = true) {
                    AppGraph.kv.put("onboarded", "1"); onboarding = false
                }
            }
        }
        return
    }
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    WhatsNewDialog()
    com.durus.app.ui.report.ReportDialogHost()
    BackHandler(enabled = nav.canGoBack || nav.tab != Screen.Home || homeScrolled) {
        when {
            nav.current == Screen.Player -> backScope.launch { com.durus.app.ui.player.PlayerExit.leave(activity, nav) }
            nav.canGoBack -> nav.back()
            nav.tab != Screen.Home -> nav.selectTab(Screen.Home)
            else -> backScope.launch { homeList.animateScrollToItem(0) }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            val showsRequested = with(Playback) { playback.showsRequested() }
            if (screen != Screen.Player) Column {
                val clipOnScreen = screen == Screen.Clips &&
                    playback.playing?.key == com.durus.app.data.repo.LibraryRepository.SHORTS
                // A clip in the mini player opens the Clips tab (where clips belong), a lesson the player.
                if (playback.playing != null && !clipOnScreen) MiniPlayer(playback) {
                    if (playback.playing?.key == com.durus.app.data.repo.LibraryRepository.SHORTS) nav.selectTab(Screen.Clips)
                    else nav.open(Screen.Player)
                }
                BottomTabs(nav)
            } else if (!showsRequested && playback.playing != null) {
                // A new video is loading or failed: what you were listening to stays here, separately.
                MiniPlayer(playback) { }
            }
        }
    ) { padding ->
        val saved = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
        Box(Modifier.fillMaxSize().padding(padding)) {
          // Keeps each screen's state (search text, scroll position...) when coming back to it.
          saved.SaveableStateProvider("${nav.backStack.size}:${screen.hashCode()}") {
            when (screen) {
                Screen.Home -> HomeScreen(nav, play, home, homeList)
                is Screen.ChannelPage -> ChannelScreen(screen.channel, nav, play)
                is Screen.PlaylistPage -> PlaylistScreen(screen.ref, screen.channelName, nav, play, screen.highlight)
                is Screen.ScholarPage -> ScholarScreen(screen.name, nav, play)
                Screen.Player -> PlayerScreen(nav)
                Screen.Settings -> SettingsScreen(nav)
                Screen.Search -> SearchScreen(nav, play)
                Screen.Scholars -> ScholarsScreen(nav)
                Screen.MyList -> MyListScreen(nav, play)
                is Screen.TopicPage -> TopicScreen(screen.topic, nav, play)
                Screen.Clips -> com.durus.app.ui.clips.ClipsScreen(nav)
                Screen.Inbox -> com.durus.app.ui.inbox.InboxScreen(nav, play)
                is Screen.BookPage -> com.durus.app.ui.books.BookScreen(screen.book, nav)
                is Screen.SeriesPage -> com.durus.app.ui.series.SeriesScreen(screen.level, nav)
                Screen.ScholarPrefs -> com.durus.app.ui.series.ScholarPrefsScreen(nav)
                Screen.ForYou -> com.durus.app.ui.foryou.ForYouScreen(nav, play)
                Screen.Quran -> com.durus.app.ui.quran.QuranScreen(nav)
                is Screen.ReciterPage -> com.durus.app.ui.quran.ReciterScreen(screen.name, nav, play)
                is Screen.HubPage -> com.durus.app.ui.hub.HubScreen(screen.hub, nav, play)
                is Screen.HubSection -> com.durus.app.ui.hub.HubSectionScreen(screen.hub, screen.index, nav, play)
            }
          }
        }
    }
    com.durus.app.ui.player.PlayerExitOverlay()
    }
}

/** Netflix-style bottom bar: always shows where you are. */
@Composable
private fun BottomTabs(nav: Navigator) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        listOf(
            Triple(Screen.Home, Icons.Filled.Home, R.string.home),
            Triple(Screen.ForYou, Icons.Filled.VideoLibrary, R.string.for_you),
            Triple(Screen.Clips, androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_clips), R.string.clips),
            Triple(Screen.Quran, androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_quran), R.string.quran_tab),
            Triple(Screen.MyList, Icons.AutoMirrored.Filled.List, R.string.my_list),
        ).forEach { (tab, icon, label) ->
            NavigationBarItem(
                selected = nav.tab == tab,
                onClick = {
                    if (nav.tab == tab && nav.current == tab) com.durus.app.ui.navigation.TabReselect.events.tryEmit(tab)
                    nav.selectTab(tab)
                },
                icon = { Icon(icon, contentDescription = null) },
                label = { Text(stringResource(label)) },
                // Material's own colour for the chosen name is `secondary`, here a background: it could not be read.
                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(selectedTextColor = MaterialTheme.colorScheme.primary),
            )
        }
    }
}

/** After an update: a short list of what changed (shown once per version). */
@Composable
private fun WhatsNewDialog() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val seen = AppGraph.kv.get("seen_version")?.toIntOrNull()
        AppGraph.kv.put("seen_version", com.durus.app.BuildConfig.VERSION_CODE.toString())
        if (seen != null && seen < com.durus.app.BuildConfig.VERSION_CODE) {
            val lang = java.util.Locale.getDefault().language
            text = listOf("whatsnew_$lang.txt", "whatsnew_en.txt").firstNotNullOfOrNull { name ->
                runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }.getOrNull()
            }
        }
    }
    val t = text ?: return
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { text = null },
        title = { Text(stringResource(R.string.whats_new) + " · v" + com.durus.app.BuildConfig.VERSION_NAME) },
        text = { Text(t.trim()) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { text = null }) { Text("OK") } },
    )
}
