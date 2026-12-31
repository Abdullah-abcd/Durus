package com.durus.app.ui2.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Type

@Immutable
data class MiniUi(val video: VideoUi, val playing: Boolean)

/** The lesson that goes on, above the tabs. The cross stops it. */
@Composable
fun MiniPlayer(mini: MiniUi, onOpen: () -> Unit, onPlayPause: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val c = Durus.colors
    Row(
        modifier.testTag("mini").padding(horizontal = 8.dp, vertical = 6.dp).fillMaxWidth().shadow(6.dp, Radius.tile).background(c.text, Radius.tile).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).clickable(role = Role.Button, onClickLabel = stringResource(R.string.ui2_open_player), onClick = onOpen).heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!Durus.textSize.isHuge) VideoThumb(mini.video, Modifier.width(84.dp), badges = false, shape = RoundedCornerShape(11.dp))
            Text(sameOrder(mini.video.title), Modifier.weight(1f), color = c.background, style = Type.chip, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (mini.playing) InkIconButton(DurusIcons.PauseFilled, stringResource(R.string.ui2_pause), onPlayPause, tint = c.background)
        else InkIconButton(DurusIcons.PlayFilled, stringResource(R.string.ui2_play), onPlayPause, tint = c.background)
        InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_close_player), onClose, tint = c.background)
    }
}
