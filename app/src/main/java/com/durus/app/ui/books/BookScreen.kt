package com.durus.app.ui.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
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
        TopBar(book.title.get(), nav::back)
        book.after?.let { prev ->
            Text(stringResource(R.string.book_after, prev.title.get()), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp))
        }
        val uri = androidx.compose.ui.platform.LocalUriHandler.current
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(book.arabic, color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(book.latin + " · " + book.level.title.get(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Buy the book: Amazon of the phone's country, or Google.
            var buying by remember { mutableStateOf(false) }
            androidx.compose.material3.OutlinedButton(onClick = { buying = true }) { Text(stringResource(R.string.buy_book)) }
            if (buying) BuyDialog(book, result.orEmpty().mapNotNull { (_, ch) ->
                AppGraph.catalog.channels.value.firstOrNull { it.name == ch }?.dedicatedTo
            }.distinct().take(4), { buying = false }) { url -> buying = false; uri.openUri(url) }
        }
        val list = result
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            list.isEmpty() -> CenteredMessage(stringResource(R.string.book_none))
            else -> LazyColumn(Modifier.fillMaxSize()) {
                item { Text(stringResource(R.string.book_pin_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
                // One explanation per scholar (the fullest), the user's scholars and the great scholars first.
                val one = com.durus.app.data.hub.ScholarRank.sort(list.groupBy { it.second }.map { (_, v) -> v.maxBy { it.first.count } }) { it.second }
                items(one, key = { it.first.url }) { (p, channel) ->
                    com.durus.app.ui.components.CourseRow(p, channel, nav, subject = "book:${book.name}") {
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
/** The country of the phone line (SIM, then network), then of the language settings. */
private fun phoneCountry(context: android.content.Context): String {
    val tm = context.getSystemService(android.content.Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager
    return listOfNotNull(tm?.simCountryIso, tm?.networkCountryIso, java.util.Locale.getDefault().country)
        .firstOrNull { it.isNotBlank() }?.uppercase() ?: ""
}

/** Buy the book: in Arabic, translated, or with a scholar's explanation — on the Amazon of the phone's country. */
@Composable
private fun BuyDialog(book: Book, scholars: List<String>, onClose: () -> Unit, open: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val domain = remember {
        when (phoneCountry(context)) {
            "FR", "BE", "LU", "MC", "MA", "DZ", "TN", "SN", "CI" -> "amazon.fr"; "GB", "IE" -> "amazon.co.uk"; "DE", "AT", "CH" -> "amazon.de"
            "ES" -> "amazon.es"; "IT" -> "amazon.it"; "NL" -> "amazon.nl"; "CA" -> "amazon.ca"; "SA" -> "amazon.sa"
            "AE" -> "amazon.ae"; "EG" -> "amazon.eg"; "TR" -> "amazon.com.tr"; "IN" -> "amazon.in"; "AU" -> "amazon.com.au"
            "SE" -> "amazon.se"; "PL" -> "amazon.pl"; "BR" -> "amazon.com.br"; "MX" -> "amazon.com.mx"; "JP" -> "amazon.co.jp"
            "SG" -> "amazon.sg"
            else -> "amazon.com"
        }
    }
    // Amazon of the country, or Google (it finds more, e.g. explanations sold by Islamic bookshops).
    var google by remember { mutableStateOf(false) }
    // On Google, a "buy" word in the right language brings the shop offers first.
    fun search(q: String, buy: String = "شراء كتاب") = if (google) "https://www.google.com/search?q=" + android.net.Uri.encode("$buy $q")
        else "https://www.$domain/s?k=" + android.net.Uri.encode(q)
    @Composable fun option(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, sub: String?, url: String) {
        Row(Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .clickable { open(url) }.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center) { androidx.compose.material3.Icon(icon, null, tint = Accent, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (sub != null) Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.OpenInNew, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        androidx.compose.material3.Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.ShoppingCart, null, tint = Accent)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.buy_book), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(book.arabic + " · " + (if (google) "google.com" else domain), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(selected = !google, onClick = { google = false },
                        label = { Text("Amazon") }, leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.ShoppingCart, null, Modifier.size(16.dp)) })
                    androidx.compose.material3.FilterChip(selected = google, onClick = { google = true },
                        label = { Text("Google") }, leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Search, null, Modifier.size(16.dp)) })
                }
                Spacer(Modifier.height(6.dp))
                val book1 = androidx.compose.material.icons.Icons.AutoMirrored.Filled.MenuBook
                option(book1, stringResource(R.string.buy_arabic), book.arabic, search(book.arabic))
                option(androidx.compose.material.icons.Icons.Filled.Translate, "Version française", book.latin, search(book.latin + " français", "acheter livre"))
                option(androidx.compose.material.icons.Icons.Filled.Translate, "English version", book.latin, search(book.latin + " english", "buy book"))
                if (scholars.isNotEmpty()) {
                    androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    scholars.forEach { name ->
                        // The explanation of one scholar: the book's name + his best-known name (last two words).
                        val short = name.split(" ").filter { it.isNotBlank() }.takeLast(2).joinToString(" ")
                        option(androidx.compose.material.icons.Icons.Filled.School,
                            stringResource(R.string.buy_with_sharh, com.durus.app.ui.components.scholarLabel(name)), null,
                            search("شرح " + book.arabic + " " + short, "شراء"))
                    }
                }
                androidx.compose.material3.TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}
