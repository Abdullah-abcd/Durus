package com.durus.app.ui.books

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.durus.app.data.islamic.Book
import com.durus.app.data.model.PlaylistRef
import com.durus.app.ui.components.CenteredMessage
import com.durus.app.ui.components.Thumbnail
import com.durus.app.ui.components.TopBar
import com.durus.app.ui.navigation.Navigator
import com.durus.app.ui.navigation.Screen
import com.durus.app.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A book: the explanations (playlists) given by the scholars of the list, kept a week on the phone. */
@Composable
fun BookScreen(book: Book, nav: Navigator) {
    var result by remember { mutableStateOf<List<Pair<PlaylistRef, String>>?>(null) }
    LaunchedEffect(book) { result = withContext(Dispatchers.IO) { load(book) } }
    Column(Modifier.fillMaxSize()) {
        TopBar(book.latin, nav::back)
        book.after?.let { prev ->
            Text(stringResource(R.string.book_after, prev.latin), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp))
        }
        val uri = androidx.compose.ui.platform.LocalUriHandler.current
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(book.arabic, color = Accent, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            // Buy the book: a search on Amazon (the shop of the phone's country).
            var buying by remember { mutableStateOf(false) }
            androidx.compose.material3.OutlinedButton(onClick = { buying = true }) { Text(stringResource(R.string.buy_book)) }
            if (buying) BuyDialog(book, { buying = false }) { url -> buying = false; uri.openUri(url) }
        }
        val list = result
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            list.isEmpty() -> CenteredMessage(stringResource(R.string.book_none))
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.first.url }) { (p, channel) ->
                    // Who explains it, in your language, before anything else (titles are often cut).
                    val scholar = androidx.compose.runtime.remember(channel) {
                        AppGraph.catalog.channels.value.firstOrNull { it.name == channel }?.dedicatedTo
                    }
                    val who = scholar?.let { com.durus.app.ui.components.scholarLabel(it) } ?: channel
                    com.durus.app.ui.components.PlaylistListRow(p,
                        who + if (p.count > 0) " · " + stringResource(R.string.lessons_count, p.count.toInt()) else "") {
                        nav.open(Screen.PlaylistPage(p, channel))
                    }
                }
            }
        }
    }
}

private fun load(book: Book): List<Pair<PlaylistRef, String>> {
    val kv = AppGraph.kv
    val key = "book:${book.name}"
    kv.get(key)?.let { cached ->
        val o = JSONObject(cached)
        if (System.currentTimeMillis() - o.getLong("at") < 7 * 86_400_000L) return parse(o.getJSONArray("items"))
    }
    val allowed = AppGraph.catalog.channels.value.mapNotNull { it.id }.toSet()
    val found = runCatching { AppGraph.newPipe.searchPlaylists(book.query, allowed) }.getOrNull() ?: return emptyList()
    val arr = JSONArray()
    found.forEach { (p, ch) ->
        arr.put(JSONObject().put("url", p.url).put("name", p.name).put("thumb", p.thumbnail ?: "").put("count", p.count).put("ch", ch))
    }
    kv.put(key, JSONObject().put("at", System.currentTimeMillis()).put("items", arr).toString())
    return found
}

private fun parse(arr: JSONArray) = (0 until arr.length()).map { arr.getJSONObject(it) }.map {
    PlaylistRef(it.getString("url"), it.getString("name"), it.optString("thumb").ifEmpty { null }, it.optLong("count")) to it.optString("ch")
}

/**
 * Where to buy the book: Amazon of the phone's country (its app opens if installed, else the website),
 * the Arabic text, a translation, or an explanation (sharh). No shop is pushed: the user chooses.
 */
@Composable
private fun BuyDialog(book: Book, onClose: () -> Unit, open: (String) -> Unit) {
    val country = java.util.Locale.getDefault().country.uppercase()
    val domain = when (country) {
        "FR", "BE", "LU", "MC" -> "amazon.fr"; "GB", "IE" -> "amazon.co.uk"; "DE", "AT", "CH" -> "amazon.de"
        "ES" -> "amazon.es"; "IT" -> "amazon.it"; "NL" -> "amazon.nl"; "CA" -> "amazon.ca"; "SA" -> "amazon.sa"
        "AE" -> "amazon.ae"; "EG" -> "amazon.eg"; "TR" -> "amazon.com.tr"; "IN" -> "amazon.in"; "AU" -> "amazon.com.au"
        else -> "amazon.com"
    }
    val lang = java.util.Locale.getDefault().language
    val translation = if (lang == "fr") "français" else "english"
    fun search(q: String) = "https://www.$domain/s?k=" + android.net.Uri.encode(q)
    val options = listOf(
        stringResource(R.string.buy_arabic) to search(book.arabic),
        stringResource(R.string.buy_translation) to search(book.latin + " " + translation),
        stringResource(R.string.buy_sharh) to search("شرح " + book.arabic),
    )
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.buy_book)) },
        text = {
            Column {
                Text(domain, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                options.forEach { (label, url) ->
                    androidx.compose.material3.TextButton(onClick = { open(url) }) { Text(label) }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
    )
}
