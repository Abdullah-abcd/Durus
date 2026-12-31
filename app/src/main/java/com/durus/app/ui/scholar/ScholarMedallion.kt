package com.durus.app.ui.scholar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.ui.components.Avatar
import com.durus.app.ui.components.OfficialBadge
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.theme.Accent

/** Shape of a mosque door (pointed arch): used only for scholars, never for channels. */
val ArchShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, h)
    lineTo(0f, h * 0.42f)
    cubicTo(0f, h * 0.15f, w * 0.35f, h * 0.05f, w / 2f, 0f)
    cubicTo(w * 0.65f, h * 0.05f, w, h * 0.15f, w, h * 0.42f)
    lineTo(w, h)
    close()
}

/**
 * The scholar speaking, in a mosque-door frame: his photo when known, otherwise his name in Arabic.
 * Tap: his biography and channels.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScholarMedallion(name: String, nav: Navigator, width: Dp = 38.dp, showName: Boolean = true, nameColor: Color = Color.Unspecified,
                     onClick: (() -> Unit)? = null) {
    val scholar = remember(name) { AppGraph.scholars.get(name) }
    // Not a person ("Quran and recitations"): the picture of a Quran, and no biography to open.
    val group = AppGraph.catalog.isGroup(name)
    var open by remember { mutableStateOf(false) }
    // A tap opens his biography, unless the screen gives the tap another use (choosing him).
    Row(Modifier.clickable(enabled = onClick != null || !group) { if (onClick != null) onClick() else open = true }, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(width, width * 1.25f).border(1.5.dp, Accent, ArchShape).padding(2.dp).clip(ArchShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF3A2E10), Color(0xFF1A1405)))),
            contentAlignment = Alignment.Center
        ) {
            if (group) {
                androidx.compose.material3.Icon(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_quran), null,
                    tint = Accent, modifier = Modifier.padding(top = 4.dp).size(width * 0.55f))
                return@Box
            }
            val photo = scholar?.photo ?: remember(name) {
                AppGraph.catalog.channelsOf(name).firstOrNull { it.official && it.dedicatedTo == name }?.avatar
            }
            if (photo != null) AsyncImage(model = photo, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize())
            // The frame has a fixed size: so has the name in it, whatever the size of the text on the phone (it was cut in two).
            else Text(shortArabic(scholar?.nameAr ?: name), color = Accent, fontWeight = FontWeight.Bold,
                fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { 11.dp.toSp() },
                maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 6.dp))
        }
        if (showName) {
            Spacer(Modifier.width(8.dp))
            Text(com.durus.app.ui.components.scholarLabel(name),
                color = if (nameColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else nameColor,
                fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
    if (open) ModalBottomSheet(onDismissRequest = { open = false }) { ScholarBio(name, nav) { open = false } }
}

/** "محمد بن صالح العثيمين" -> "العثيمين": the family name is what people recognise. */
private fun shortArabic(name: String): String = name.split(' ').lastOrNull { it.length > 2 } ?: name

@Composable
internal fun ScholarBio(name: String, nav: Navigator, close: () -> Unit) {
    val s = remember(name) { AppGraph.scholars.get(name) }
    Column(Modifier.padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
        Text(name.substringBefore(" ("), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        s?.nameAr?.let { Text(it, fontSize = 18.sp, color = Accent) }
        val life = listOfNotNull(s?.birth, s?.death).joinToString(" – ")
        if (life.isNotEmpty()) Text(life, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        s?.bio?.let { Spacer(Modifier.height(10.dp)); Text(it, fontSize = 14.sp, lineHeight = 20.sp) }
        BioList(stringResource(R.string.bio_studied), s?.studied.orEmpty())
        BioList(stringResource(R.string.bio_teachers), s?.teachers.orEmpty())
        BioList(stringResource(R.string.bio_ijazat), s?.ijazat.orEmpty())
        BioList(stringResource(R.string.bio_teaches), s?.teaches.orEmpty())
        if (s?.bio == null && s?.teachers.isNullOrEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.bio_soon), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.his_channels), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        AppGraph.catalog.channelsOf(name).take(10).forEach { ch ->
            Row(
                Modifier.fillMaxWidth().clickable { close(); nav.open(Screen.ChannelPage(ch)) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(ch.avatar, 34.dp)
                Spacer(Modifier.width(12.dp))
                Text(ch.name, fontSize = 14.sp, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                if (ch.official) OfficialBadge()
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun BioList(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Accent)
    items.forEach { Text("• $it", fontSize = 14.sp, lineHeight = 20.sp) }
}
