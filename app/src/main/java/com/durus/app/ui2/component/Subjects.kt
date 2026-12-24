package com.durus.app.ui2.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type

@Immutable
data class SubjectUi(
    val id: String, val label: String, val icon: ImageVector,
    /** Lessons arrived since the last visit. */
    val isNew: Boolean = false,
)

/** The icon of each subject: the names of the catalogue (catalog/durus_catalog/subjects.json), and those of the mockup. */
fun subjectIcon(id: String): ImageVector = with(DurusIcons) {
    when (id) {
        "aqida" -> Star; "priere" -> Prayer; "fiqh" -> Scale; "hadith" -> Book; "tafsir" -> OpenBook; "comportement" -> Heart
        "arabe" -> Arabic; "sira" -> Path; "famille" -> Home; "audela" -> Horizon; "jahiliyya" -> Leave
        "prayer" -> Prayer; "manhaj" -> Up; "reminders" -> Leaf; "arabic" -> Arabic; "tajwid" -> Wave; "hifz" -> Repeat; "biographies" -> Pen
        "history" -> Clock; "fasting" -> Crescent; "family" -> Home; "money" -> Layers; "hajj" -> Retry; "hereafter" -> Horizon; "women" -> Heart; "youth" -> Sun
        "rappels" -> Leaf; "preches" -> Mic; "coran" -> Wave
        else -> Layers
    }
}

/**
 * The fixed bar of the subjects (docs/refonte/EXPERIENCE-2.md §3): put it above the list, never inside what a filter replaces.
 * It goes to the edges of the screen: no side margin around it. [selected] null = « Tout ». With a large text: two columns and
 * two lines, the chosen subject always among them.
 */
@Composable
fun SubjectBar(subjects: List<SubjectUi>, selected: String?, onSelect: (String?) -> Unit, onAll: () -> Unit, modifier: Modifier = Modifier) {
    val c = Durus.colors
    val all = stringResource(R.string.ui2_all_subjects)
    val everything = stringResource(R.string.ui2_everything)
    val fresh = stringResource(R.string.ui2_new)
    if (Durus.textSize.isLarge) {
        // Small phone and very large text: two columns would cut the words, four lines would take half of the screen.
        if (Durus.textSize.isHuge && LocalConfiguration.current.screenWidthDp < 360) {
            Column(modifier.fillMaxWidth().background(c.background).padding(horizontal = Space.screen, vertical = Space.xs), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                val now = subjects.firstOrNull { it.id == selected }
                InkChip(now?.label ?: everything, true, { onSelect(null) }, trailing = if (now != null) DurusIcons.Close else null, maxLines = 2, fill = true)
                InkChip(all, false, onAll, icon = DurusIcons.Grid, maxLines = 2, fill = true)
            }
            return
        }
        val shown = subjects.take(3).let { first -> subjects.firstOrNull { it.id == selected }?.takeIf { it !in first }?.let { first.take(2) + it } ?: first }
        Column(modifier.fillMaxWidth().background(c.background).padding(horizontal = Space.screen, vertical = Space.xs), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            (listOf(null) + shown).chunked(2).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                    for (s in line) InkChip(s?.label ?: everything, s?.id == selected, { onSelect(s?.id) }, Modifier.weight(1f), isNew = s?.isNew == true, newLabel = fresh, maxLines = 3, fill = true)
                    if (line.size == 1) Box(Modifier.weight(1f))
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(Radius.pill).background(c.surface2).clickable(role = Role.Button, onClick = onAll).heightIn(min = Space.touch)
                    .padding(horizontal = Space.l, vertical = Space.xs),
                horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DurusIcons.Grid, null, Modifier.size(24.dp))
                Text(all, Modifier.weight(1f, fill = false), style = Type.chip, textAlign = TextAlign.Center)
            }
        }
        return
    }
    val list = rememberLazyListState()
    LaunchedEffect(selected) {
        // The chosen one is on the screen: coming back from a page, or chosen in « Toutes les matières ».
        val at = subjects.indexOfFirst { it.id == selected } + 1
        if (list.layoutInfo.visibleItemsInfo.none { it.index == at && it.offset >= 0 && it.offset + it.size <= list.layoutInfo.viewportEndOffset }) list.animateScrollToItem(at)
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(modifier.fillMaxWidth().background(c.background).padding(vertical = Space.xs).padding(end = Space.s), verticalAlignment = Alignment.CenterVertically) {
        LazyRow(
            Modifier.weight(1f).drawWithContent {
                drawContent() // the last chip fades: there is more
                val w = 20.dp.toPx(); val from = if (rtl) 0f else size.width - w
                drawRect(Brush.horizontalGradient(if (rtl) listOf(c.background, Color.Transparent) else listOf(Color.Transparent, c.background), from, from + w), Offset(from, 0f), Size(w, size.height))
            },
            state = list, contentPadding = PaddingValues(start = Space.screen, end = Space.xl), horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            item(key = "") { InkChip(everything, selected == null, { onSelect(null) }) }
            items(subjects, key = { it.id }, contentType = { "subject" }) { s ->
                InkChip(s.label, s.id == selected, { onSelect(s.id) }, icon = s.icon, isNew = s.isNew, newLabel = fresh)
            }
        }
        InkIconButton(DurusIcons.Grid, all, onAll, Modifier.background(c.surface2, Radius.pill))
    }
}
