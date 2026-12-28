package com.durus.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.core.AppGraph
import com.durus.app.data.hub.Level

/**
 * Beginner, intermediate, advanced: the same three steps above the books and above the courses.
 * The chosen one is outlined in its colour; the list under it shows only that level.
 */
@Composable
fun LevelPicker(selected: Level, modifier: Modifier = Modifier, levels: List<Level> = Level.entries, onPick: (Level) -> Unit) {
    Row(modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        levels.forEach { l ->
            val on = l == selected
            val color = Color(l.color)
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) Color(0xFF2A2417) else Color(0xFF15130D))
                    .border(if (on) 2.dp else 1.dp, if (on) color else Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .selectable(selected = on, role = Role.Tab) { onPick(l) }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Three rising steps, filled up to the level: easy to read, no words needed.
                Row(Modifier.height(18.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(3) { k ->
                        Box(Modifier.width(6.dp).height((6 + k * 6).dp).clip(RoundedCornerShape(2.dp))
                            .background(if (k <= l.ordinal) color else Color.White.copy(alpha = 0.18f)))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(l.title.get(), color = Color.White.copy(alpha = if (on) 1f else 0.75f), fontSize = with(LocalDensity.current) { (13.dp * fontScale.coerceAtMost(1.15f)).toSp() }, maxLines = 1,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

/** The level chosen last time, kept on the phone (books and courses apart). */
object LevelChoice {
    fun get(key: String): Level =
        runCatching { Level.valueOf(AppGraph.kv.get("level_$key").orEmpty()) }.getOrDefault(Level.BEGINNER)
    fun set(key: String, level: Level) = AppGraph.kv.put("level_$key", level.name)
}
