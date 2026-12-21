package com.durus.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.data.hub.Hub
import com.durus.app.data.islamic.HijriCalendar
import com.durus.app.data.islamic.info
import com.durus.app.ui.theme.Accent
import java.util.Date

/** [estimated]: in a month not begun yet, the day depends on the sighting of the moon. */
private class DayRow(val date: Date, val hijriDay: Int, val event: HijriCalendar.Event, val isToday: Boolean, val past: Boolean,
                     val estimated: Boolean)

/** The important days of a Hijri month (arrows: previous / next month); a tap opens the day. */
private fun monthRows(offset: Int): Triple<Int, Int, List<DayRow>> {
    val day = 86_400_000L
    val now = Date()
    val todayH = HijriCalendar.of(now)
    // Find the first day of the wanted month by walking from today.
    var target = todayH.month - 1 + offset
    var year = todayH.year + Math.floorDiv(target, 12)
    target = Math.floorMod(target, 12) + 1
    var start = now.time - (todayH.day - 1) * day + offset * 29L * day - 3 * day
    while (HijriCalendar.of(Date(start)).let { it.month != target || it.year != year }) start += day
    val rows = ArrayList<DayRow>()
    var previous = emptySet<HijriCalendar.Event>()
    var t = start
    while (true) {
        val d = HijriCalendar.of(Date(t))
        if (d.month != target) break
        val events = HijriCalendar.eventsOn(d).map { it.first }
        // One line when a period starts (Ramadan, the ten days…) or for one-day events.
        events.filter { it !in previous }.forEach { e ->
            rows += DayRow(Date(t), d.day, e, isToday = d == todayH, past = t < now.time - day,
                estimated = d.year * 12 + d.month > todayH.year * 12 + todayH.month)
        }
        previous = events.toSet()
        t += day
    }
    return Triple(target, year, rows)
}

@Composable
fun HijriCalendarDialog(onClose: () -> Unit, onOpenHub: (Hub) -> Unit) {
    var offset by remember { mutableIntStateOf(0) }
    var opened by remember { mutableStateOf<HijriCalendar.Event?>(null) }
    val months = stringArrayResource(R.array.hijri_months)
    val (month, year, rows) = remember(offset) { runCatching { monthRows(offset) }.getOrDefault(Triple(1, 1, emptyList())) }
    val fmt = remember { java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM) }
    val event = opened
    if (event != null) { EventDialog(event, { opened = null }, onOpenHub); return }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { offset-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null) }
                Text("${months[month - 1]} $year", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                IconButton(onClick = { offset++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (rows.isEmpty()) Text(stringResource(R.string.no_events), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (rows.any { it.estimated }) Text(stringResource(R.string.date_estimated), fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                rows.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().clickable { opened = r.event }
                            .background(if (r.isToday) Accent.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val star = if (r.estimated) "*" else ""
                        Text("${r.hijriDay}$star", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (r.past) Color.Gray else Accent,
                            modifier = Modifier.width(36.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(eventName(r.event)), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                color = if (r.past) Color.Gray else MaterialTheme.colorScheme.onSurface)
                            Text(fmt.format(r.date) + star, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
    )
}

/** One day: what it is, a verse or hadith about it, and its lessons. */
/** An eight-pointed star (two squares), the ornament of the Islamic days. */
@Composable
internal fun IslamicStar(size: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color = Accent) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val c = center; val r = this.size.minDimension / 2f
        for (turn in listOf(0f, 45f)) rotate(turn, c) {
            drawRect(color, topLeft = androidx.compose.ui.geometry.Offset(c.x - r * 0.7f, c.y - r * 0.7f),
                size = androidx.compose.ui.geometry.Size(r * 1.4f, r * 1.4f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.12f))
        }
        drawCircle(color, radius = r * 0.18f, center = c)
    }
}

/** The day explained: ornament, title, why it matters, then the text (hadith or verse) and its translation. */
@Composable
fun EventDialog(event: HijriCalendar.Event, onClose: () -> Unit, onOpenHub: (Hub) -> Unit) {
    val info = remember(event) { event.info() }
    // A source like "البقرة: 183" is a verse; the others are hadiths.
    val verse = ":" in info.source
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        androidx.compose.material3.Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.5f))) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(Modifier.width(40.dp).height(1.dp).background(Accent.copy(alpha = 0.5f)))
                    Spacer(Modifier.width(10.dp)); IslamicStar(26.dp); Spacer(Modifier.width(10.dp))
                    androidx.compose.foundation.layout.Box(Modifier.width(40.dp).height(1.dp).background(Accent.copy(alpha = 0.5f)))
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(eventName(event)), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Accent,
                    textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(info.about.get(), fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                // The text itself, in a soft gold frame.
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Accent.copy(alpha = 0.08f))
                    .padding(14.dp)) {
                    Text(stringResource(if (verse) R.string.label_verse else R.string.label_hadith), fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.Black,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Accent).padding(horizontal = 8.dp, vertical = 2.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(info.arabic, fontSize = 20.sp, lineHeight = 34.sp, color = Accent, textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth())
                    Text(info.source, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                    val meaning = info.meaning.get()
                    if (meaning.isNotBlank()) {
                        androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Accent.copy(alpha = 0.25f))
                        Text(stringResource(R.string.label_translation), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text("« $meaning »", fontSize = 14.sp, lineHeight = 21.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                        Text(info.sourceLatin, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(onClick = { onClose(); onOpenHub(Hub.of(event)) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.event_lessons))
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
            }
        }
    }
}
