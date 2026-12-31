package com.durus.app.ui.settings

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.SystemUpdate
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.BuildConfig
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.repo.SettingsRepository.Gender
import com.durus.app.data.repo.SettingsRepository.ThemeMode
import com.durus.app.player.Playback
import com.durus.app.ui.components.SectionTitle
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.navigation.Navigator

@Composable
fun SettingsScreen(nav: Navigator) {
    val repo = AppGraph.settings
    val s by repo.settings.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current

    Column(Modifier.fillMaxSize()) {
        val ctx0 = androidx.compose.ui.platform.LocalContext.current
        val refreshProgress by AppGraph.catalog.refreshProgress.collectAsStateWithLifecycle()
        TopBar(stringResource(R.string.settings), nav::back, actions = {
            // Same counter as on Home: shows the refresh working.
            refreshProgress?.let { (done, total) ->
                Text("$done / $total", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Check for a new version (and fetch the new lessons). Found: "Install" right here.
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            var checking by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            var found by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.durus.app.update.Updater.Update?>(null) }
            var installing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Float?>(null) }
            found?.let { u ->
                androidx.compose.material3.Button(onClick = {
                    installing = -1f
                    scope.launch {
                        runCatching { com.durus.app.update.Updater.downloadAndInstall(ctx0, u) { installing = it } }
                        installing = null
                    }
                }, enabled = installing == null, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)) {
                    val p = installing
                    Text(if (p == null) stringResource(R.string.install) else if (p < 0f) stringResource(R.string.preparing)
                        else "${(p * 100).toInt()} %", fontSize = 13.sp)
                }
            }
            androidx.compose.material3.TextButton(onClick = {
                checking = true
                AppGraph.io.launch { runCatching { AppGraph.catalog.refresh() } }
                scope.launch {
                    val u = runCatching { com.durus.app.update.Updater.check() }.getOrNull()
                    checking = false; found = u
                    if (u == null) android.widget.Toast.makeText(ctx0, R.string.up_to_date, android.widget.Toast.LENGTH_SHORT).show()
                }
            }) {
                if (checking) androidx.compose.material3.CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.SystemUpdate, null, modifier = Modifier.size(18.dp))
                androidx.compose.foundation.layout.Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.check_updates), fontSize = 13.sp)
            }
        })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            SwitchRow(stringResource(R.string.setting_audio_only), stringResource(R.string.setting_audio_only_desc),
                s.audioOnly) { Playback.setAudioOnly(it) }
            SwitchRow(stringResource(R.string.setting_skip_buttons), stringResource(R.string.setting_skip_buttons_desc),
                s.skipButtons) { repo.setSkipButtons(it) }
            SwitchRow(stringResource(R.string.setting_small_window), stringResource(R.string.setting_small_window_desc),
                s.smallWindow) { repo.setSmallWindow(it) }
            SwitchRow(stringResource(R.string.setting_autoplay), stringResource(R.string.setting_autoplay_desc), s.autoplay) { repo.setAutoplay(it) }
            SwitchRow(stringResource(R.string.setting_episode_buttons), stringResource(R.string.setting_episode_buttons_desc),
                s.episodeButtons) { repo.setEpisodeButtons(it) }
            SwitchRow(stringResource(R.string.setting_sponsorblock), stringResource(R.string.setting_sponsorblock_desc),
                s.sponsorBlock) { repo.setSponsorBlock(it) }

            SectionTitle(stringResource(R.string.app_language), leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.Translate) })
            // The whole app changes language (titles translated in French or English; Arabic keeps them as they are).
            val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
            fun choose(lang: String?) {
                repo.setTitleLanguage(lang)
                AppGraph.kv.put("app_language", lang ?: "ar")
                activity?.recreate()
            }
            listOf("fr" to "Français", "en" to "English", null to "العربية")
                .forEach { (lang, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { choose(lang) }.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = s.titleLanguage == lang, onClick = { choose(lang) })
                        Text(label)
                    }
                }

            SectionTitle(stringResource(R.string.setting_theme), leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.Palette) })
            listOf(
                ThemeMode.SYSTEM to R.string.theme_system,
                ThemeMode.DARK to R.string.theme_dark,
                ThemeMode.LIGHT to R.string.theme_light,
            ).forEach { (t, label) ->
                Row(
                    Modifier.fillMaxWidth().clickable { repo.setTheme(t) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = s.theme == t, onClick = { repo.setTheme(t) })
                    Text(stringResource(label))
                }
            }

            SectionTitle(stringResource(R.string.download_folder), leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.Folder) })
            val context = androidx.compose.ui.platform.LocalContext.current
            val picker = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
            ) { picked ->
                if (picked != null) {
                    // Keep the right to write there after a restart.
                    context.contentResolver.takePersistableUriPermission(picked,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    repo.setDownloadFolder(picked.toString())
                }
            }
            Row(
                Modifier.fillMaxWidth().clickable { repo.setDownloadFolder(null) }.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = s.downloadFolder == null, onClick = { repo.setDownloadFolder(null) })
                Text(stringResource(R.string.default_folder))
            }
            Row(
                Modifier.fillMaxWidth().clickable { picker.launch(null) }.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = s.downloadFolder != null, onClick = { picker.launch(null) })
                Text(
                    s.downloadFolder?.let { android.net.Uri.decode(it).substringAfterLast(':').ifEmpty { "/" } }
                        ?: stringResource(R.string.choose_folder)
                )
            }

            SectionTitle(stringResource(R.string.setting_gender), leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.Person) })
            Text(stringResource(R.string.setting_gender_desc), fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
            listOf(
                Gender.MALE to R.string.gender_male,
                Gender.FEMALE to R.string.gender_female,
                Gender.UNSET to R.string.gender_unset,
            ).forEach { (g, label) ->
                Row(
                    Modifier.fillMaxWidth().clickable { repo.setGender(g) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = s.gender == g, onClick = { repo.setGender(g) })
                    Text(stringResource(label))
                }
            }

            // Lets Android reopen Durus by itself right after an update.
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                var canReopen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(android.provider.Settings.canDrawOverlays(ctx)) }
                androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                    canReopen = android.provider.Settings.canDrawOverlays(ctx)
                    onPauseOrDispose { }
                }
                SwitchRow(stringResource(R.string.setting_reopen), stringResource(R.string.setting_reopen_desc), canReopen) {
                    ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:" + ctx.packageName)))
                }
            }

            SectionTitle(stringResource(R.string.about), leading = { com.durus.app.ui.components.SectionIcon(androidx.compose.material.icons.Icons.Outlined.Info) })
            // 7 quick taps: this phone receives the trial versions, or no longer does.
            val taps = androidx.compose.runtime.remember { longArrayOf(0, 0) } // how many, time of the last one
            Text(stringResource(if (s.trialVersions) R.string.version_trial else R.string.version, BuildConfig.VERSION_NAME),
                modifier = Modifier.hiddenTaps {
                    val now = android.os.SystemClock.elapsedRealtime()
                    taps[0] = if (now - taps[1] < 1_000) taps[0] + 1 else 1
                    taps[1] = now
                    if (taps[0] == 7L) { taps[0] = 0; repo.setTrialVersions(!repo.current.trialVersions) }
                }.padding(horizontal = 16.dp, vertical = 4.dp))
            // Only on a phone that receives the trial versions: the interface of the rebuild (step B9).
            if (s.trialVersions) SwitchRow(stringResource(R.string.ui2_try_title), stringResource(R.string.ui2_try_text), false) { com.durus.app.ui2.Ui2Switch.set(true) }
            Text(
                stringResource(R.string.source_code), color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { uri.openUri("https://github.com/${BuildConfig.GITHUB_REPO}") }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/** Taps without any visible or spoken sign: only for those who were told. */
private fun Modifier.hiddenTaps(onTap: () -> Unit) =
    pointerInput(Unit) { detectTapGestures { onTap() } }

@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            Text(description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
