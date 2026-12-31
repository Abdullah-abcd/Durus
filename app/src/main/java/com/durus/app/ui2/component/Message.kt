package com.durus.app.ui2.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.durus.app.ui2.design.DarkInk
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.LightInk
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import kotlinx.coroutines.delay

class Message(val text: String, val action: String? = null, val onAction: () -> Unit = {}, val stays: Boolean = false)

/** The message of the moment: 4 s, one action at most (« Annuler »). A new one takes the place of the old one. Main thread. */
@Stable
class Messages {
    var current by mutableStateOf<Message?>(null)
        private set

    fun show(text: String, action: String? = null, onAction: () -> Unit = {}) { current = Message(text, action, onAction) }
    /** Until it is dismissed or another one comes. */
    fun showUntilDone(text: String, action: String? = null, onAction: () -> Unit = {}): Message = Message(text, action, onAction, stays = true).also { current = it }
    fun dismiss(message: Message) { if (current === message) current = null }
}

val LocalMessages = staticCompositionLocalOf { Messages() }

/**
 * In the flow of the page, never over it: the content becomes a little shorter, so the message cannot hide a button.
 * [com.durus.app.ui2.nav.Shell] already has it above the tabs; screens only call `LocalMessages.current.show(…)`.
 */
@Composable
fun MessageBar(modifier: Modifier = Modifier) {
    val messages = LocalMessages.current
    val now = messages.current
    val time = LocalAccessibilityManager.current
    LaunchedEffect(now) {
        if (now == null || now.stays) return@LaunchedEffect
        // Longer when the person asked Android for it (or uses TalkBack).
        delay(time?.calculateRecommendedTimeoutMillis(4_000, containsIcons = false, containsText = true, containsControls = now.action != null) ?: 4_000)
        messages.dismiss(now)
    }
    // Still drawn while it goes away.
    val last = remember { arrayOfNulls<Message>(1) }.also { if (now != null) it[0] = now }[0]
    AnimatedVisibility(now != null, modifier, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        if (last == null) return@AnimatedVisibility
        val box = Modifier.padding(horizontal = Space.s, vertical = 6.dp).fillMaxWidth().background(Durus.colors.text, Radius.button).heightIn(min = 52.dp)
            .padding(start = Space.l, end = Space.xs, top = 2.dp, bottom = 2.dp)
        val done = { messages.dismiss(last); last.onAction() }
        if (Durus.textSize.isHuge) Column(box) { Words(last.text); if (last.action != null) Action(last.action, done) }
        else Row(box, verticalAlignment = Alignment.CenterVertically) { Words(last.text, Modifier.weight(1f)); if (last.action != null) Action(last.action, done) }
    }
}

@Composable
private fun Words(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.padding(vertical = Space.s).semantics { liveRegion = LiveRegionMode.Polite }, color = Durus.colors.background, style = Type.chip)

@Composable
private fun Action(text: String, onClick: () -> Unit) = Box(
    Modifier.clip(Radius.button).clickable(role = Role.Button, onClick = onClick).heightIn(min = Space.touch).padding(horizontal = 14.dp), contentAlignment = Alignment.Center,
) { Text(text, color = if (Durus.colors.isDark) LightInk.amberText else DarkInk.amber, style = Type.button) }
