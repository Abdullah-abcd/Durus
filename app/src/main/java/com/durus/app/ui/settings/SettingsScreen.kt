package com.durus.app.ui.settings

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
            // Refresh the lists of videos now (it also happens by itself every 30 minutes).
            androidx.compose.material3.IconButton(onClick = {
                android.widget.Toast.makeText(ctx0, R.string.refreshing, android.widget.Toast.LENGTH_SHORT).show()
                AppGraph.io.launch { runCatching { AppGraph.catalog.refresh() } }
            }) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.refresh)) }
        })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            SwitchRow(stringResource(R.string.setting_audio_only), stringResource(R.string.setting_audio_only_desc),
                s.audioOnly) { Playback.setAudioOnly(it) }
            SwitchRow(stringResource(R.string.setting_skip_buttons), stringResource(R.string.setting_skip_buttons_desc),
                s.skipButtons) { repo.setSkipButtons(it) }
            SwitchRow(stringResource(R.string.setting_autoplay), stringResource(R.string.setting_autoplay_desc), s.autoplay) { repo.setAutoplay(it) }
            SwitchRow(stringResource(R.string.setting_episode_buttons), stringResource(R.string.setting_episode_buttons_desc),
                s.episodeButtons) { repo.setEpisodeButtons(it) }
            SwitchRow(stringResource(R.string.setting_sponsorblock), stringResource(R.string.setting_sponsorblock_desc),
                s.sponsorBlock) { repo.setSponsorBlock(it) }

            SectionTitle(stringResource(R.string.title_language))
            listOf(null to R.string.title_original, "fr" to R.string.title_french, "en" to R.string.title_english)
                .forEach { (lang, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { repo.setTitleLanguage(lang) }.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = s.titleLanguage == lang, onClick = { repo.setTitleLanguage(lang) })
                        Text(stringResource(label))
                    }
                }

            SectionTitle(stringResource(R.string.setting_theme))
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

            SectionTitle(stringResource(R.string.download_folder))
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

            SectionTitle(stringResource(R.string.setting_gender))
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

            SectionTitle(stringResource(R.string.about))
            Text(stringResource(R.string.version, BuildConfig.VERSION_NAME),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            Text(
                stringResource(R.string.source_code), color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { uri.openUri("https://github.com/${BuildConfig.GITHUB_REPO}") }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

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
