package com.durus.app.ui.series

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.hub.ScholarRank
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.components.rememberCached
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.theme.Accent

/**
 * The scholars the user prefers: proposed first everywhere (lessons, clips, series, explanations of
 * books), others still shown. On top, the ones he listens to most (one tap selects them all); then the
 * others by country. Inside a country the order follows the great scholars first, never said.
 */
@Composable
fun ScholarPrefsScreen(nav: Navigator, onboarding: Boolean = false, onDone: () -> Unit = {}) {
    var chosen by remember { mutableStateOf(ScholarRank.chosen().toSet()) }
    var query by remember { mutableStateOf("") }
    val watched by rememberCached("prefs.watched", emptyList<Pair<String, Int>>(), ttlMs = 60_000L) { ScholarRank.watched() }
    val channels by AppGraph.catalog.channels.collectAsStateWithLifecycle()
    val all = remember(channels) {
        channels.mapNotNull { it.dedicatedTo }.distinct().filter { AppGraph.scholars.get(it) != null }
            .sortedBy { AppGraph.scholars.rank(it) }
    }
    fun save(set: Set<String>) { chosen = set; ScholarRank.setChosen(set.toList()) }
    val q = query.trim()
    fun match(name: String) = q.isEmpty() || name.contains(q, true) || AppGraph.scholars.get(name)?.nameAr?.contains(q) == true
    val frequent = watched.filter { it.second >= 2 }.map { it.first }.filter { it in all && match(it) }
    val countries = listOf("SA", "YE", "KW", "SHAM", "EG", "DZ", "MA", "IQ", "IN", "OTHER")
    val byCountry = all.filter { it !in frequent && match(it) }.groupBy { AppGraph.scholars.country(it) }
    val full = androidx.compose.foundation.lazy.grid.GridItemSpan(3)

    Column(Modifier.fillMaxSize()) {
        if (onboarding) {
            Text(stringResource(R.string.onboard_title), fontSize = 22.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp))
        } else TopBar(stringResource(R.string.scholar_prefs), nav::back)
        Text(stringResource(if (onboarding) R.string.onboard_text else R.string.scholar_prefs_text), fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        OutlinedTextField(query, { query = it }, singleLine = true, leadingIcon = { Icon(Icons.Filled.Search, null) },
            placeholder = { Text(stringResource(R.string.search_scholar)) }, shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
            Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
            if (frequent.isNotEmpty()) {
                item(key = "freq-title", span = { full }) {
                    Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.scholars_you_listen), fontWeight = FontWeight.Bold, color = Accent, modifier = Modifier.weight(1f))
                        TextButton(onClick = { save(chosen + frequent) }) { Text(stringResource(R.string.select_all)) }
                    }
                }
                frequent.forEach { name ->
                    item(key = "f-$name") {
                        androidx.compose.foundation.layout.Box(Modifier.background(Accent.copy(alpha = 0.08f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.TopCenter) {
                            com.durus.app.ui.scholar.ScholarFace(name, nav, size = 62.dp, selected = name in chosen) {
                                save(if (name in chosen) chosen - name else chosen + name)
                            }
                        }
                    }
                }
            }
            countries.forEach { c ->
                val list = byCountry[c].orEmpty()
                if (list.isEmpty()) return@forEach
                item(key = "c-$c", span = { full }) {
                    Text(stringResource(countryName(c)), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.padding(start = 8.dp, top = 14.dp, bottom = 2.dp))
                }
                list.forEach { name ->
                    item(key = "s-$name") {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.TopCenter) {
                            com.durus.app.ui.scholar.ScholarFace(name, nav, size = 62.dp, selected = name in chosen) {
                                save(if (name in chosen) chosen - name else chosen + name)
                            }
                        }
                    }
                }
            }
        }
        if (onboarding) Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDone) { Text(stringResource(R.string.skip)) }
            Spacer(Modifier.weight(1f))
            androidx.compose.material3.Button(onClick = onDone, enabled = chosen.isNotEmpty()) {
                Text(stringResource(R.string.continue_with, chosen.size))
            }
        }
    }
}

@Composable
private fun ScholarRow(name: String, on: Boolean, nav: Navigator, gold: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)
        .background(if (gold) Accent.copy(alpha = 0.09f) else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(14.dp))
        .clickable { onToggle(!on) }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        // His door with his face: a tap on it opens his biography.
        com.durus.app.ui.scholar.ScholarMedallion(name, nav, width = 38.dp, showName = false)
        Spacer(Modifier.width(12.dp))
        Text(com.durus.app.ui.components.scholarLabel(name), fontSize = 15.sp, modifier = Modifier.weight(1f))
        Checkbox(on, onCheckedChange = { onToggle(it) }, colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = androidx.compose.ui.graphics.Color.Black))
    }
}

private fun countryName(c: String) = when (c) {
    "SA" -> R.string.country_sa; "YE" -> R.string.country_ye; "KW" -> R.string.country_kw; "SHAM" -> R.string.country_sham
    "EG" -> R.string.country_eg; "DZ" -> R.string.country_dz; "MA" -> R.string.country_ma; "IQ" -> R.string.country_iq
    "IN" -> R.string.country_in; else -> R.string.country_other
}
