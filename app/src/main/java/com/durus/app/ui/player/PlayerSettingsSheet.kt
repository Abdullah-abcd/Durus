package com.durus.app.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.player.Captions
import com.durus.app.player.Playback
import com.durus.app.ui.theme.Accent

/** The gear menu, like YouTube's: quality, audio language, subtitles, speed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettingsSheet(onDismiss: () -> Unit) {
    val settings by AppGraph.settings.settings.collectAsStateWithLifecycle()
    val captions by Captions.state.collectAsStateWithLifecycle()
    val speed by Playback.speed.collectAsStateWithLifecycle()
    var page by remember { mutableStateOf("main") }
    val qualities = remember { Playback.qualityChoices() }
    val audios = remember { Playback.audioChoices() }
    val qualityLabel = if (settings.maxQuality == 0) stringResource(R.string.quality_auto) else "${settings.maxQuality}p"
    val audioLabel = audios.firstOrNull { it.language == Playback.audioLanguage }?.label
        ?: stringResource(R.string.audio_original)
    // Almost all subtitles are made by a machine (YouTube or translation): said, like YouTube does.
    val auto = stringResource(R.string.auto_generated)
    val subsLabel = if (!settings.subtitles) stringResource(R.string.off) else captions.selected?.label?.let { "$it ($auto)" } ?: stringResource(R.string.off)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(bottom = 24.dp)) {
            when (page) {
                "main" -> {
                    MainRow(Icons.Filled.HighQuality, stringResource(R.string.quality), qualityLabel) { page = "quality" }
                    if (audios.size > 1) MainRow(Icons.Filled.RecordVoiceOver, stringResource(R.string.audio_language), audioLabel) { page = "audio" }
                    MainRow(Icons.Filled.ClosedCaption, stringResource(R.string.subtitles), subsLabel) { page = "subs" }
                    MainRow(Icons.Filled.Speed, stringResource(R.string.speed), speedLabel(speed)) { page = "speed" }
                }
                "quality" -> {
                    Back(stringResource(R.string.quality)) { page = "main" }
                    Choice(stringResource(R.string.quality_auto), settings.maxQuality == 0) { Playback.setQuality(0); onDismiss() }
                    qualities.forEach { h -> Choice("${h}p", settings.maxQuality == h) { Playback.setQuality(h); onDismiss() } }
                }
                "audio" -> {
                    Back(stringResource(R.string.audio_language)) { page = "main" }
                    audios.forEach { a ->
                        Choice(a.label + if (a.original) " · " + stringResource(R.string.audio_original) else "",
                            a.language == Playback.audioLanguage) { Playback.setAudioLanguage(a.language); onDismiss() }
                    }
                }
                "subs" -> {
                    Back(stringResource(R.string.subtitles)) { page = "main" }
                    Choice(stringResource(R.string.off), !settings.subtitles) { Playback.setSubtitles(false); onDismiss() }
                    if (captions.tracks.isEmpty()) Text(
                        stringResource(if (captions.loading) R.string.loading else R.string.no_subtitles),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
                    captions.tracks.forEach { t ->
                        Choice("${t.label} ($auto)", settings.subtitles && captions.selected?.url == t.url) {
                            Playback.setSubtitles(true); Captions.select(t); onDismiss()
                        }
                    }
                }
                "speed" -> {
                    Back(stringResource(R.string.speed)) { page = "main" }
                    listOf(1f, 1.25f, 1.5f, 1.75f, 2f, 3f).forEach { s ->
                        Choice(speedLabel(s), speed == s) { Playback.setSpeed(s); onDismiss() }
                    }
                }
            }
        }
    }
}

fun speedLabel(s: Float) = if (s == 1f) "1×" else s.toString().removeSuffix(".0") + "×"

@Composable
private fun MainRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Accent)
        Spacer(Modifier.width(16.dp))
        Text(title, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Back(title: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
        Spacer(Modifier.width(16.dp))
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (selected) Icon(Icons.Filled.Check, null, tint = Accent, modifier = Modifier.size(24.dp))
        else Spacer(Modifier.size(24.dp))
        Text(label, fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(start = 12.dp))
    }
}
