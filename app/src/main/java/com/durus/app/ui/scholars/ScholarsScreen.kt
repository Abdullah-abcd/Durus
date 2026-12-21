package com.durus.app.ui.scholars

import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.ui.components.scrollbar
import com.durus.app.core.AppGraph
import com.durus.app.ui.components.Avatar
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.Screen

/** "Scholars" tab: every scholar, most recently active first. */
@Composable
fun ScholarsScreen(nav: Navigator) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.durus.app.ui.navigation.TabReselect.events.collect { if (it == com.durus.app.ui.navigation.Screen.Scholars) listState.animateScrollToItem(0) }
    }
    val catalog = AppGraph.catalog
    val rows by catalog.rows.collectAsStateWithLifecycle()
    val channels by catalog.channels.collectAsStateWithLifecycle()
    val avatars = channels.associate { it.url to it.avatar }
    var query by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    val shown = androidx.compose.runtime.remember(rows, query) {
        if (query.isBlank()) rows
        else rows.filter { com.durus.app.data.search.NameMatcher.matches(query, AppGraph.scholars.spellings(it.title)) }
    }
    LaunchedEffect(rows.size) { catalog.ensureAvatars(rows.take(40).map { catalog.mainChannel(it) }) }

    Column(Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.scholars), fontSize = 24.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).padding(16.dp))
            // Settings at hand from every tab (top right, like on Home).
            IconButton(onClick = { nav.open(com.durus.app.ui.navigation.Screen.Settings) }) {
                Icon(androidx.compose.material.icons.Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
            }
        }
        androidx.compose.material3.OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            placeholder = { Text(stringResource(R.string.search_scholar)) },
            trailingIcon = {
                if (query.isNotEmpty()) androidx.compose.material3.IconButton(onClick = { query = "" }) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Close, contentDescription = stringResource(R.string.clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            leadingIcon = { Icon(androidx.compose.material.icons.Icons.Filled.Search, contentDescription = null) },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyColumn(Modifier.fillMaxSize().scrollbar(listState), state = listState) {
            items(shown, key = { it.title }) { row ->
                val main = catalog.mainChannel(row)
                Row(
                    Modifier.fillMaxWidth().clickable {
                        if (row.channels.size == 1) nav.open(Screen.ChannelPage(row.channels[0]))
                        else nav.open(Screen.ScholarPage(row.title))
                    }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(avatars[main.url] ?: main.avatar, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(row.title, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.channels_count, row.channels.size), fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    // The golden door with the scholar's face: a tap shows his biography.
                    if (AppGraph.scholars.get(row.title) != null)
                        com.durus.app.ui.scholar.ScholarMedallion(row.title, nav, width = 34.dp, showName = false)
                    else Icon(Icons.Filled.ChevronRight, contentDescription = null)
                }
            }
        }
    }
}
