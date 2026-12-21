package com.durus.app.ui.components

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.model.PlaylistRef
import kotlinx.coroutines.launch

/**
 * A playlist in a list (channel page, book page): translated title; a long press shows the whole
 * title and offers download (all its lessons, kept in order), share and report.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistListRow(p: PlaylistRef, subtitle: String, onClick: () -> Unit) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val items = listOf(
        MenuAction(Icons.Outlined.Download, stringResource(R.string.download_all)) {
            android.widget.Toast.makeText(context, R.string.download_preparing, android.widget.Toast.LENGTH_SHORT).show()
            AppGraph.io.launch {
                val list = runCatching { AppGraph.newPipe.playlist(p.url).items }.getOrNull().orEmpty()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { downloadAll(context, list, "pl:${p.url}", p.name) }
            }
        },
        MenuAction(Icons.Filled.Share, stringResource(R.string.share)) {
            context.startActivity(Intent.createChooser(
                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${p.name}\n${p.url}"), null))
        },
        MenuAction(Icons.Outlined.Flag, stringResource(R.string.report)) {
            com.durus.app.ui.report.Reports.ask(com.durus.app.ui.report.ReportTarget(
                com.durus.app.ui.report.ReportTarget.Kind.VIDEO, p.url, p.name))
        },
    )
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = { menu = true })
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LongPressMenu(menu, items, header = p.name) { menu = false }
        PlaylistThumbnail(p.thumbnail, p.count, isCourse(p.name, p.count), Modifier.width(150.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            TitleText(p.name, maxLines = 3, fontWeight = FontWeight.Medium)
            if (subtitle.isNotEmpty()) Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
