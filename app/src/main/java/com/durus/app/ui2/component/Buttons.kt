package com.durus.app.ui2.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.design.pressScale

/** The one full button of a screen: 56 dp, in the lower third. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) =
    WideButton(text, onClick, modifier, icon, enabled, Durus.colors.brand, Durus.colors.onBrand, 56.dp, Type.button)

/** The other choice beside or under a [PrimaryButton]: same size, pale. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) =
    WideButton(text, onClick, modifier, icon, enabled, Durus.colors.surface2, Durus.colors.text, 56.dp, Type.button)

/** Discreet: only words, with an icon if it helps. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) =
    WideButton(text, onClick, modifier, icon, enabled, Color.Transparent, Durus.colors.text2, Space.touch, Type.chip)

@Composable
private fun WideButton(
    text: String, onClick: () -> Unit, modifier: Modifier, icon: ImageVector?, enabled: Boolean,
    background: Color, color: Color, height: Dp, style: TextStyle,
) {
    val touch = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().pressScale(touch).alpha(if (enabled) 1f else 0.55f).clip(Radius.button).background(background)
            .clickable(touch, ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = height).padding(horizontal = Space.l, vertical = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = color)
        Text(text, Modifier.weight(1f, fill = false), color = color, style = style, textAlign = TextAlign.Center)
    }
}

/** An icon alone always says its name to TalkBack: [label]. */
@Composable
fun InkIconButton(
    icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified, enabled: Boolean = true, badge: Boolean = false,
) {
    val touch = remember { MutableInteractionSource() }
    Box(
        modifier.size(Space.touch).pressScale(touch).clip(Radius.pill)
            .clickable(touch, ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(24.dp).alpha(if (enabled) 1f else 0.55f), tint = if (tint == Color.Unspecified) Durus.colors.text else tint)
        if (badge) AmberDot(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 8.dp))
    }
}

/** « Il y a du nouveau. » */
@Composable
fun AmberDot(modifier: Modifier = Modifier) = Box(modifier.size(8.dp).background(Durus.colors.amber, Radius.pill))

/** A filter, a subject. Seen 44 dp high, touched on 48. [trailing]: a cross for an active filter. [fill]: the whole width, in a grid. */
@Composable
fun InkChip(
    text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    icon: ImageVector? = null, trailing: ImageVector? = null, isNew: Boolean = false, newLabel: String? = null, maxLines: Int = 1, fill: Boolean = false,
) {
    val c = Durus.colors
    val touch = remember { MutableInteractionSource() }
    val color = if (selected) c.background else c.text
    Box(
        // A maximum is needed in a row that scrolls: there the width has no end, and a weight there would give nothing to the text.
        modifier.widthIn(min = Space.touch, max = 320.dp).heightIn(min = Space.touch).pressScale(touch)
            .selectable(selected, touch, indication = null, role = Role.Button, onClick = onClick)
            .semantics { if (isNew && newLabel != null) stateDescription = newLabel },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            (if (fill) Modifier.fillMaxWidth() else Modifier).clip(Radius.pill).background(if (selected) c.text else Color.Transparent)
                .border(BorderStroke(1.5.dp, if (selected) c.text else c.line), Radius.pill)
                .heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, null, Modifier.size(18.dp), tint = color)
            Text(text, Modifier.weight(1f, fill = false), color = color, style = Type.chip, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            if (isNew) AmberDot()
            if (trailing != null) Icon(trailing, null, Modifier.size(16.dp), tint = color)
        }
    }
}

@Immutable
data class ActionUi(
    val icon: ImageVector,
    /** One or two words, under the icon. */
    val label: String,
    val onClick: () -> Unit,
    /** Done, or chosen: in amber. Put the full icon and the new word in [icon] and [label] too (« Gardé »). */
    val on: Boolean = false,
    val enabled: Boolean = true,
)

/** The row under a lesson: Garder, Prévoir, Télécharger, Partager. In two columns when the text is very large. */
@Composable
fun ActionRow(actions: List<ActionUi>, modifier: Modifier = Modifier) {
    val perLine = if (Durus.textSize.isHuge) 2 else actions.size.coerceAtLeast(1)
    Column(modifier.fillMaxWidth()) {
        for (line in actions.chunked(perLine)) Row(Modifier.fillMaxWidth()) {
            for (a in line) ActionItem(a, Modifier.weight(1f))
            repeat(perLine - line.size) { Box(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ActionItem(a: ActionUi, modifier: Modifier) {
    val c = Durus.colors
    val touch = remember { MutableInteractionSource() }
    Column(
        modifier.pressScale(touch).clip(Radius.button).clickable(touch, ripple(), enabled = a.enabled, role = Role.Button, onClick = a.onClick)
            .heightIn(min = 60.dp).widthIn(min = Space.touch).padding(vertical = Space.xs).alpha(if (a.enabled) 1f else 0.55f),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
    ) {
        Icon(a.icon, null, Modifier.size(24.dp), tint = if (a.on) c.amber else c.text2)
        Text(a.label, color = if (a.on) c.amberText else c.text2, style = Type.tiny, textAlign = TextAlign.Center)
    }
}
