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
import kotlinx.coroutines.flow.distinctUntilChanged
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
        setContent {
            val settings by AppGraph.settings.settings.collectAsStateWithLifecycle()
            DurusTheme(settings.theme) {
                androidx.compose.runtime.CompositionLocalProvider(com.durus.app.ui.navigation.LocalNav provides nav) { DurusRoot(nav, play) }
            }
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
        // The small window (WhatsApp on top, the video goes on): Android is told in advance.
        lifecycleScope.launch {
            kotlinx.coroutines.flow.combine(Playback.state, AppGraph.settings.settings, Playback.videoSize,
                androidx.compose.runtime.snapshotFlow { nav.current }, Playback.going) { s, set, size, screen, going ->
                com.durus.app.player.Pip.wanted(s, set.smallWindow, set.audioOnly, screen == Screen.Player, screen == Screen.Clips, going) to size
            }.distinctUntilChanged().collect { (wanted, size) ->
                pipWanted = wanted
                com.durus.app.player.Pip.prepare(this@MainActivity, wanted, size)
            }
        }
        handleLink(intent)
    }

    private var pipWanted = false
    /** The small window went away while the app was not on screen: closed, unless the app comes back. */
    private var pipLeft = false

    private var ownScreenAt = -10_000L
    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        ownScreenAt = android.os.SystemClock.elapsedRealtime()
        super.startActivityForResult(intent, requestCode, options)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Android also says "the user leaves" when the app itself opens a screen over the video ("Share").
        if (pipWanted && android.os.SystemClock.elapsedRealtime() - ownScreenAt > 1_500) com.durus.app.player.Pip.enter(this, Playback.videoSize.value)
    }

    override fun onPictureInPictureModeChanged(isIn: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isIn, newConfig)
        com.durus.app.player.Pip.active.value = isIn
        val now = lifecycle.currentState
        when {
            isIn -> pipLeft = false
            // Closed with its cross: the lesson stops too (a voice that goes on alone would surprise).
            now == androidx.lifecycle.Lifecycle.State.CREATED -> Playback.player?.pause()
            now != androidx.lifecycle.Lifecycle.State.RESUMED -> pipLeft = true
        }
    }

    override fun onResume() {
        super.onResume()
        pipLeft = false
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
        // The last link wins: on a cut network, the title of an older one could arrive later and take its place.
        linkJob?.cancel()
        linkJob = lifecycleScope.launch { play.playById(id) }
    }
    private var linkJob: kotlinx.coroutines.Job? = null

    override fun onStart() {
        super.onStart()
        // Connecting starts the playback service (needed for background audio).
        controller = MediaController.Builder(
            this, SessionToken(this, ComponentName(this, PlaybackService::class.java))
        ).buildAsync()
        Playback.setForeground(true)
        com.durus.app.core.AppVisibility.foreground = true
        // Back in the app while Android's install screen was left without an answer (Home button).
        lifecycleScope.launch {
            kotlinx.coroutines.delay(1_500)
            if (lifecycle.currentState == androidx.lifecycle.Lifecycle.State.RESUMED) Updater.confirmLeft(this@MainActivity)
        }
    }

    override fun onStop() {
        if (pipLeft) { pipLeft = false; Playback.player?.pause() }
        Playback.setForeground(false)
        com.durus.app.core.AppVisibility.foreground = false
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
    // In the small window: the video alone, no bars.
    val pip by com.durus.app.player.Pip.active.collectAsStateWithLifecycle()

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
    CrashReportDialog()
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
            if (pip) Unit
            else if (screen != Screen.Player) Column {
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
    ) { bars ->
        val padding = if (pip) androidx.compose.foundation.layout.PaddingValues() else bars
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
                is Screen.SeriesPage -> com.durus.app.ui.series.SeriesScreen(screen.level, nav, screen.subject)
                is Screen.LibraryPage -> com.durus.app.ui.mylist.LibraryScreen(screen.kind, nav, play)
                Screen.ScholarPrefs -> com.durus.app.ui.series.ScholarPrefsScreen(nav)
                Screen.ForYou -> com.durus.app.ui.foryou.ForYouScreen(nav, play)
                Screen.Quran -> com.durus.app.ui.quran.QuranScreen(nav, play)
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

/** "Durus stopped last time": share the technical report (to send it to the developer). */
@Composable
private fun CrashReportDialog() {
    // Crash and freeze reports are now sent automatically (see core/Telemetry), no question asked.
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.durus.app.core.CrashReporter.pendingReport(context)?.let { report ->
                val kind = if (report.startsWith("CRASH")) "crash" else "anr"
                com.durus.app.core.Telemetry.send(kind, com.durus.app.core.Telemetry.shorten(report))
            }
        }
    }
}
