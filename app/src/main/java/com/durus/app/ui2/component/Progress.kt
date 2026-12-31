package com.durus.app.ui2.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Motion
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type

/** The point of the line: today has an amber halo, a day done is full. */
@Composable
private fun LinePoint(filled: Boolean, today: Boolean, size: Int, check: Boolean = false, last: Boolean = false, over: androidx.compose.ui.graphics.Color = Durus.colors.background) {
    val c = Durus.colors
    val fill by animateFloatAsState(if (filled) 1f else 0f, Motion.soft(), label = "point")
    val full = if (today && !check || last) c.amber else c.text
    Box(
        Modifier.size(size.dp)
            .drawBehind { if (today) drawCircle(c.amber.copy(alpha = 0.25f), this.size.minDimension / 2 + 4.dp.toPx()) }
            .background(over, Radius.pill)
            .drawBehind { drawCircle(full, this.size.minDimension / 2 * fill.coerceAtLeast(0f)) }
            .border(2.dp, if (filled) full else if (today) c.amber else c.line, Radius.pill),
        contentAlignment = Alignment.Center,
    ) { if (check && filled) Icon(DurusIcons.Check, null, Modifier.size((size * 0.65f).dp), tint = over) }
}

@Immutable
data class DayUi(
    /** « L », « M »… in the person's language. */
    val letter: String,
    /** « lundi », for TalkBack. */
    val name: String,
    val done: Boolean,
    val today: Boolean = false,
)

/** The week: a full point per day with a lesson, amber = today. Never a red day, never a count of missed days. */
@Composable
fun WeekLine(days: List<DayUi>, modifier: Modifier = Modifier) {
    val c = Durus.colors
    val done = days.filter { it.done }.joinToString { it.name }
    val label = if (done.isEmpty()) stringResource(R.string.ui2_week_empty) else stringResource(R.string.ui2_week, done)
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label }.drawBehind {
            val y = 13.dp.toPx(); val side = size.width / days.size.coerceAtLeast(1) / 2
            drawLine(c.line, Offset(side, y), Offset(size.width - side, y), 2.dp.toPx())
        }.padding(top = 4.dp),
    ) {
        for (d in days) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LinePoint(d.done, d.today, 18)
            Text(d.letter, color = if (d.today) c.text else c.text2, style = Type.tiny)
        }
    }
}

enum class StepState { DONE, CURRENT, LATER }

@Immutable
data class StepUi(val label: String, val state: StepState, val onClick: (() -> Unit)? = null)

/** The day in three steps: Regarder, Les cartes, C'est fait (two when there is no card). Upright with a very large text. */
@Composable
fun DayPath(steps: List<StepUi>, modifier: Modifier = Modifier) {
    val c = Durus.colors
    val upright = Durus.textSize.isHuge
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val box = modifier.fillMaxWidth().background(c.surface, Radius.card).drawBehind {
        if (upright) { val x = 23.dp.toPx().let { if (rtl) size.width - it else it }; drawLine(c.line, Offset(x, 28.dp.toPx()), Offset(x, size.height - 28.dp.toPx()), 2.dp.toPx()) }
        else {
            val side = 8.dp.toPx() + (size.width - 16.dp.toPx()) / steps.size.coerceAtLeast(1) / 2; val y = 27.dp.toPx()
            drawLine(c.line, Offset(side, y), Offset(size.width - side, y), 2.dp.toPx())
        }
    }
    if (upright) Column(box.padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        steps.forEachIndexed { i, s ->
            Row(Modifier.fillMaxWidth().step(s).heightIn(min = Space.touch), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                StepPoint(s, i == steps.lastIndex); StepText(s, TextAlign.Start)
            }
        }
    } else Row(box.padding(start = Space.s, end = Space.s, top = Space.s, bottom = Space.xs)) {
        steps.forEachIndexed { i, s ->
            Column(
                Modifier.weight(1f).step(s).heightIn(min = 60.dp).padding(horizontal = Space.xs, vertical = Space.s),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) { StepPoint(s, i == steps.lastIndex); StepText(s, TextAlign.Center) }
        }
    }
}

@Composable
private fun Modifier.step(s: StepUi): Modifier {
    val state = stringResource(when (s.state) { StepState.DONE -> R.string.ui2_step_done; StepState.CURRENT -> R.string.ui2_step_now; StepState.LATER -> R.string.ui2_step_later })
    val touch = if (s.onClick != null && s.state != StepState.DONE) Modifier.clickable(role = Role.Button, onClick = s.onClick) else Modifier.semantics(mergeDescendants = true) { }
    return clip(Radius.button).then(touch).semantics { stateDescription = state }
}

@Composable
private fun StepPoint(s: StepUi, last: Boolean) =
    LinePoint(s.state == StepState.DONE, s.state == StepState.CURRENT, 22, check = true, last = last && s.state == StepState.DONE, over = Durus.colors.surface)

@Composable
private fun StepText(s: StepUi, align: TextAlign) =
    Text(s.label, color = if (s.state == StepState.CURRENT) Durus.colors.text else Durus.colors.text2, style = Type.kicker, textAlign = align)
