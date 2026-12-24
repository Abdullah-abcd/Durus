package com.durus.app.ui2.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Type

/** Arabic to read: right to left and on the right, even in the French interface. [latinSize]: the size of the Latin text beside it. */
@Composable
fun ArabicText(
    text: String, modifier: Modifier = Modifier, latinSize: Int = 14, color: Color = Durus.colors.text2,
    weight: FontWeight = FontWeight.Normal, maxLines: Int = Int.MAX_VALUE,
) = Text(text, modifier.fillMaxWidth(), color = color, style = Type.arabic(latinSize, weight), maxLines = maxLines, overflow = TextOverflow.Ellipsis)

/**
 * A French title or a name inside the Arabic interface: its own order (« 15 Rajab 1448 », the quotes at their place), but still on the
 * right like the rest. For every text that comes from the data, not from strings.xml.
 */
@Composable
fun sameOrder(text: String): String = if (LocalLayoutDirection.current == LayoutDirection.Rtl) "\u2068$text\u2069" else text

/** The name of a scholar, calligraphed on green: the top of his page. Never a drawn face. */
@Composable
fun NameBlock(nameAr: String, modifier: Modifier = Modifier) {
    val c = Durus.colors
    Box(
        modifier.fillMaxWidth().clip(Radius.card).background(c.seal).drawBehind {
            val y = size.height - 17.dp.toPx()
            drawLine(c.onSeal.copy(alpha = 0.25f), Offset(20.dp.toPx(), y), Offset(size.width - 20.dp.toPx(), y), 2.dp.toPx())
            drawCircle(c.amber, 5.dp.toPx(), Offset(size.width / 2, y))
        }.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
        contentAlignment = Alignment.Center,
    ) { Text(nameAr, color = c.onSeal, style = Type.calligraphy(if (Durus.textSize.isHuge) 28 else 40)) }
}
