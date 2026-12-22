package com.durus.app.ui.scholar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.theme.Accent

/**
 * A scholar as people know him: his face (in the door), his name in Latin letters, and one short line
 * under it (e.g. "12 lessons · 45 min"). The whole card is one tap. [selected] shows a check.
 */
@Composable
fun ScholarFace(
    name: String, nav: Navigator, modifier: Modifier = Modifier, size: Dp = 64.dp,
    subtitle: String? = null, selected: Boolean = false, onClick: () -> Unit,
) {
    Column(modifier.width(size + 28.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            ScholarMedallion(name, nav, width = size, showName = false, onClick = onClick)
            if (selected) Box(Modifier.align(Alignment.BottomEnd).size(22.dp).background(Accent, CircleShape),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(15.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        // The short name everybody knows (the face does the rest).
        Text(com.durus.app.ui.components.scholarShort(name), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
        if (subtitle != null) Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
            textAlign = TextAlign.Center, lineHeight = 13.sp)
    }
}
