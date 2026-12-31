package com.durus.app.ui2.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type

/** Nothing here: what happened in a few words, and always a way out. */
@Composable
fun EmptyState(icon: ImageVector, title: String, modifier: Modifier = Modifier, text: String? = null, action: String? = null, onAction: () -> Unit = {}) = Column(
    modifier.fillMaxWidth().padding(start = Space.l, end = Space.l, top = 40.dp, bottom = Space.xl).semantics { liveRegion = LiveRegionMode.Polite },
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.m),
) {
    Icon(icon, null, Modifier.size(40.dp), tint = Durus.colors.text2)
    Text(title, style = Type.strong, textAlign = TextAlign.Center)
    if (text != null) Text(text, color = Durus.colors.text2, style = Type.small, textAlign = TextAlign.Center)
    if (action != null) PrimaryButton(action, onAction, Modifier.padding(top = Space.s))
}

/** Something failed. Never a technical word; [onRetry] always there. */
@Composable
fun ErrorState(onRetry: () -> Unit, modifier: Modifier = Modifier, title: String = stringResource(R.string.ui2_error), text: String? = null) =
    EmptyState(DurusIcons.Retry, title, modifier, text, stringResource(R.string.ui2_retry), onRetry)

/** Offline, and nothing of this screen is in the phone. Elsewhere the content stays, under an [OfflineLine]. */
@Composable
fun OfflineState(modifier: Modifier = Modifier, text: String? = null, action: String? = null, onAction: () -> Unit = {}) =
    EmptyState(DurusIcons.CloudOff, stringResource(R.string.ui2_offline_title), modifier, text ?: stringResource(R.string.ui2_offline_text), action, onAction)

/** The thin line under the title of every screen while there is no internet. [ScreenFrame] puts it there by itself. */
@Composable
fun OfflineLine(modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().padding(vertical = Space.xs).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    horizontalArrangement = Arrangement.spacedBy(Space.s),
) {
    Icon(DurusIcons.CloudOff, null, Modifier.size(18.dp), tint = Durus.colors.text2)
    Text(stringResource(R.string.ui2_offline_line), Modifier.weight(1f), color = Durus.colors.text2, style = Type.tiny)
}

/** Only when there is nothing to show yet: what was there before stays while it is refreshed. */
@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.ui2_loading)
    LinearProgressIndicator(
        modifier.fillMaxWidth().padding(vertical = Space.xl).semantics { contentDescription = label },
        color = Durus.colors.amber, trackColor = Durus.colors.line,
    )
}

/** « Ensuite », with its link at the other side. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, link: String? = null, onLink: () -> Unit = {}) = Row(
    modifier.fillMaxWidth().padding(top = Space.l), verticalAlignment = Alignment.CenterVertically,
) {
    Text(text, Modifier.weight(1f).padding(vertical = Space.m).semantics { heading() }, style = Type.section)
    if (link != null) ScholarLine(link, onLink)
}
