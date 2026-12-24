package com.durus.app.ui2.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.core.plan.Planner
import java.time.LocalDate

/** Two or three choices side by side, one chosen. One under the other with a very large text. */
@Composable
fun <T> Segments(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Durus.colors
    val box = modifier.fillMaxWidth().background(c.surface2, Radius.tile).padding(Space.xs).selectableGroup()
    val cell: @Composable (Pair<T, String>, Modifier) -> Unit = { (value, label), m ->
        val on = value == selected
        Box(
            m.clip(Radius.button).background(if (on) c.surface else Color.Transparent)
                .selectable(on, remember { MutableInteractionSource() }, ripple(), role = Role.RadioButton) { onSelect(value) }
                .heightIn(min = Space.touch).padding(horizontal = Space.xs, vertical = Space.s),
            contentAlignment = Alignment.Center,
        ) { Text(label, color = if (on) c.text else c.text2, style = Type.chip, textAlign = TextAlign.Center) }
    }
    if (Durus.textSize.isHuge) Column(box) { options.forEach { cell(it, Modifier.fillMaxWidth()) } }
    else Row(box.height(IntrinsicSize.Min)) { options.forEach { cell(it, Modifier.weight(1f).fillMaxHeight()) } }
}

/** A line that goes somewhere or does something. [text]: a second line, in a few words. */
@Composable
fun SettingLine(icon: ImageVector, title: String, modifier: Modifier = Modifier, text: String? = null, trailing: @Composable () -> Unit = {}) = Row(
    modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = Space.s),
    horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
) {
    Icon(icon, null, Modifier.size(24.dp), tint = Durus.colors.text2)
    Column(Modifier.weight(1f)) {
        Text(title, style = Type.strong)
        if (text != null) Text(text, color = Durus.colors.text2, style = Type.small)
    }
    trailing()
}

/** The whole line is the switch. */
@Composable
fun SwitchLine(icon: ImageVector, title: String, on: Boolean, onChange: (Boolean) -> Unit, text: String? = null) {
    val c = Durus.colors
    SettingLine(icon, title, Modifier.clip(Radius.button).toggleable(on, role = Role.Switch, onValueChange = onChange), text) {
        Switch(
            on, null, colors = SwitchDefaults.colors(
                checkedThumbColor = c.surface, checkedTrackColor = c.seal, uncheckedThumbColor = c.surface, uncheckedTrackColor = c.line,
                uncheckedBorderColor = Color.Transparent, checkedBorderColor = Color.Transparent,
            ),
        )
    }
}

/** « Quand ? » : seven days, « Plus tard », and « Retirer de mon fil » when it is there already. [day] null with [planned]: « Plus tard ». */
@Composable
fun DaySheet(
    today: LocalDate, planned: Boolean, day: LocalDate?, onClosed: () -> Unit, onDay: (LocalDate) -> Unit, onLater: () -> Unit, onRemove: () -> Unit,
) = InkSheet(stringResource(R.string.ui2_day_when), onClosed) { close ->
    val locale = appLocale()
    val shown = day?.let { maxOf(it, today) }
    val cells: List<Triple<String, String?, Pair<Boolean, () -> Unit>>> = Planner.dayChoices(today).map { d ->
        Triple(dayWord(d, today, locale, short = true), shortDate(d, locale), (planned && shown == d) to { onDay(d); close() })
    } + Triple(stringResource(R.string.ui2_day_later), null, (planned && shown == null) to { onLater(); close() })
    val perLine = if (Durus.textSize.isLarge) 2 else 3
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        for (line in cells.chunked(perLine)) Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            for ((name, date, state) in line) DayCell(name, date, state.first, state.second, Modifier.weight(1f).fillMaxHeight())
        }
    }
    if (planned) QuietButton(stringResource(R.string.ui2_day_remove), { onRemove(); close() }, Modifier.padding(top = Space.m), DurusIcons.Close)
}

@Composable
private fun DayCell(name: String, date: String?, on: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = Durus.colors
    Column(
        modifier.clip(Radius.button).background(c.surface).then(if (on) Modifier.border(2.dp, c.amber, Radius.button) else Modifier)
            .selectable(on, role = Role.RadioButton, onClick = onClick).heightIn(min = 60.dp).padding(horizontal = 2.dp, vertical = Space.s),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(name, style = Type.kicker, textAlign = TextAlign.Center)
        if (date != null) Text(date, color = c.text2, style = Type.tiny, textAlign = TextAlign.Center)
    }
}
