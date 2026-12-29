package com.durus.app.update

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.BuildConfig
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.repo.SettingsRepository.ThemeMode
import com.durus.app.player.Playback
import com.durus.app.ui.theme.DurusTheme
import com.durus.app.ui2.data.Ui2Graph
import com.durus.app.ui2.data.UpdateUi
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The window comes back at each opening. "Later" holds until the app has been left for [away] milliseconds: a look at
 * another app and back is not a new opening.
 */
class Openings(private val away: Long = 60_000L) {
    var closed by mutableStateOf(false)
        private set
    private var leftAt: Long? = null

    fun left(now: Long) { leftAt = now }
    fun back(now: Long) {
        leftAt?.let { if (now - it >= away) closed = false }
        leftAt = null
    }
    fun close() { closed = true }
}

private val openings = Openings()

/**
 * Over every screen: "a new Durus is ready", at each opening until it is installed, and once after the
 * install "you are up to date". Never over a lesson that plays when the app is opened.
 */
@Composable
fun UpdatePrompt(theme: ThemeMode) = DurusTheme(theme) {
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    Updated(language)

    val updates = Ui2Graph.updates
    var opening by remember { mutableIntStateOf(0) }
    LifecycleStartEffect(Unit) {
        openings.back(SystemClock.elapsedRealtime())
        opening++
        onStopOrDispose { openings.left(SystemClock.elapsedRealtime()) }
    }
    var offered by remember { mutableStateOf<Updater.Update?>(null) }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(opening) {
        if (opening == 0 || openings.closed) return@LaunchedEffect
        val since = SystemClock.elapsedRealtime()
        val u = updates.look() ?: return@LaunchedEffect
        // Kept for after the install: the new version shows what it brought.
        AppGraph.kv.put("update_news", "${u.versionCode}\n${u.notes}")
        ready = Updater.isReady(context, u)
        // An answer that comes long after (no network at first) would cut into what the person does: next opening.
        if (Playback.state.value.isPlaying || SystemClock.elapsedRealtime() - since > 60_000) openings.close() else offered = u
    }

    val u = offered ?: return@DurusTheme
    val state by updates.state.collectAsStateWithLifecycle()
    val ui = state ?: return@DurusTheme
    // Another screen of the app is already installing it.
    if (openings.closed || (ui.progress == null && Updater.busy)) return@DurusTheme

    var askReopen by remember { mutableStateOf(false) }
    // Sent to one of Android's settings: the install goes on by itself on the way back.
    var backFromReopen by remember { mutableStateOf(false) }
    var backFromInstalls by remember { mutableStateOf(false) }
    fun install() {
        backFromInstalls = !Updater.canInstall(context)
        updates.install()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // After "come back by itself", the install permission may still be missing: install() asks for it.
        if (backFromReopen) { backFromReopen = false; install() }
        else if (backFromInstalls && Updater.canInstall(context)) { backFromInstalls = false; updates.install() }
    }

    UpdateWindow(
        news = Releases.news(u.notes, language), ready = ready, ui = ui,
        reopens = Settings.canDrawOverlays(context),
        onUpdate = {
            // Asked once: without this permission Android does not let Durus come back by itself.
            val ask = Build.VERSION.SDK_INT >= 29 && !Settings.canDrawOverlays(context) && AppGraph.kv.get("asked_reopen") != "1"
            if (ask) askReopen = true else install()
        },
        onLater = openings::close,
    )
    if (askReopen) AlertDialog(
        onDismissRequest = { askReopen = false },
        title = { Text(stringResource(R.string.reopen_title)) },
        text = { Text(stringResource(R.string.reopen_text)) },
        confirmButton = {
            TextButton(onClick = {
                askReopen = false
                AppGraph.kv.put("asked_reopen", "1")
                backFromReopen = true
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName)))
            }) { Text(stringResource(R.string.allow)) }
        },
        dismissButton = {
            TextButton(onClick = { askReopen = false; AppGraph.kv.put("asked_reopen", "1"); install() }) { Text(stringResource(R.string.later)) }
        },
    )
}

/** The first opening of a new version. */
@Composable
private fun Updated(language: String) {
    var news by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(Unit) {
        val seen = AppGraph.kv.get("seen_version")?.toIntOrNull()
        AppGraph.kv.put("seen_version", BuildConfig.VERSION_CODE.toString())
        if (seen == null || seen >= BuildConfig.VERSION_CODE) return@LaunchedEffect
        val kept = AppGraph.kv.get("update_news").orEmpty()
        val ofThisOne = kept.substringBefore('\n').toIntOrNull() == BuildConfig.VERSION_CODE
        // Installed by a version that did not keep them (the banner of before): asked once, now.
        val notes = if (ofThisOne) kept.substringAfter('\n') else withTimeoutOrNull(5_000) { Updater.notesOf(BuildConfig.VERSION_CODE) }.orEmpty()
        news = Releases.news(notes, language)
    }
    news?.let { UpdatedWindow(it) { news = null } }
}

@Composable
fun UpdateWindow(news: List<String>, ready: Boolean, ui: UpdateUi, reopens: Boolean, onUpdate: () -> Unit, onLater: () -> Unit) =
    Window(
        onLater,
        buttons = {
            if (ui.progress == null) {
                BigButton(stringResource(R.string.prompt_update), onUpdate)
                TextButton(onClick = onLater) { Text(stringResource(R.string.prompt_later)) }
            }
        },
    ) {
        Title(stringResource(R.string.prompt_title))
        if (news.isEmpty()) Line(stringResource(R.string.prompt_plain)) else News(news)
        val progress = ui.progress
        if (progress == null) {
            ui.problem?.let {
                Line(stringResource(if (it == UpdateUi.Problem.NOT_ALLOWED) R.string.prompt_allow else R.string.update_failed))
            }
            if (ready) Line(stringResource(R.string.prompt_ready), small = true)
            Line(stringResource(R.string.prompt_keep), small = true)
        } else {
            if (progress < 0f) LinearProgressIndicator(Modifier.fillMaxWidth())
            else LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Line(
                stringResource(
                    if (progress < 1f) R.string.update_downloading
                    else if (reopens) R.string.prompt_installing else R.string.prompt_installing_closed
                )
            )
        }
    }

@Composable
fun UpdatedWindow(news: List<String>, onContinue: () -> Unit) = Window(
    onContinue, buttons = { BigButton(stringResource(R.string.done_continue), onContinue) },
) {
    Title(stringResource(R.string.done_title))
    Line(stringResource(if (news.isEmpty()) R.string.done_plain else R.string.done_news))
    if (news.isNotEmpty()) News(news)
}

/**
 * A large window: a touch beside it does nothing, only its buttons (and Back) close it. The words scroll when they
 * are too long (large text, small phone); the buttons stay in sight.
 */
@Composable
private fun Window(onBack: () -> Unit, buttons: @Composable () -> Unit, content: @Composable () -> Unit) =
    Dialog(onBack, DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Surface(Modifier.padding(20.dp).fillMaxWidth(), shape = RoundedCornerShape(28.dp), tonalElevation = 6.dp) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) { content() }
                Spacer(Modifier.height(14.dp))
                buttons()
            }
        }
    }

@Composable
private fun Title(text: String) = Text(text, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

@Composable
private fun Line(text: String, small: Boolean = false) = Text(
    text, fontSize = if (small) 14.sp else 17.sp, textAlign = TextAlign.Center,
    color = if (small) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
)

@Composable
private fun News(lines: List<String>) = Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (line in lines) Row {
        Text("✓  ", fontSize = 17.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(line, fontSize = 17.sp)
    }
}

@Composable
private fun BigButton(text: String, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
