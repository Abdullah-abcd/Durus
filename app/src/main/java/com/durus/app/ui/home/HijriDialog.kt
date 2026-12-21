package com.durus.app.ui.home

import androidx.compose.foundation.background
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
@Composable
fun EventDialog(event: HijriCalendar.Event, onClose: () -> Unit, onOpenHub: (Hub) -> Unit) {
    val info = remember(event) { event.info() }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(eventName(event)), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(info.about.get(), fontSize = 15.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(14.dp))
                Text(info.arabic, fontSize = 19.sp, lineHeight = 30.sp, color = Accent, textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth())
                Text(info.source, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth())
                val meaning = info.meaning.get()
                if (meaning.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(meaning, fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(info.sourceLatin, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = { Button(onClick = { onClose(); onOpenHub(Hub.of(event)) }) { Text(stringResource(R.string.event_lessons)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
    )
}
