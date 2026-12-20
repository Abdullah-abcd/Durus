package com.durus.app.ui.report

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.core.Telemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Something the user wants to report: a video, a channel, or a scholar. */
data class ReportTarget(val kind: Kind, val id: String, val name: String) {
    enum class Kind { VIDEO, CHANNEL, SCHOLAR }
}

/** Opened from any "…" menu; one dialog for the whole app (see ReportDialogHost in MainActivity). */
object Reports {
    val open = MutableStateFlow<ReportTarget?>(null)
    fun ask(target: ReportTarget) { open.value = target }
}

private fun reasons(kind: ReportTarget.Kind) = when (kind) {
    ReportTarget.Kind.VIDEO -> listOf(
        R.string.report_not_lesson, R.string.report_music, R.string.report_inappropriate,
        R.string.report_wrong_scholar, R.string.report_broken, R.string.report_other,
    )
    ReportTarget.Kind.CHANNEL -> listOf(
        R.string.report_not_scholar, R.string.report_not_official, R.string.report_inappropriate,
        R.string.report_music, R.string.report_wrong_scholar, R.string.report_other,
    )
    ReportTarget.Kind.SCHOLAR -> listOf(
        R.string.report_not_scholar, R.string.report_wrong_photo, R.string.report_wrong_info, R.string.report_other,
    )
}

@Composable
fun ReportDialogHost() {
    val target by Reports.open.collectAsStateWithLifecycle()
    val t = target ?: return
    val context = LocalContext.current
    var reason by remember(t) { mutableStateOf<Int?>(null) }
    var comment by remember(t) { mutableStateOf("") }
    val close = { Reports.open.value = null }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.report_title), fontSize = 18.sp) },
        text = {
            Column {
                Text(t.name, fontSize = 13.sp, maxLines = 2, modifier = Modifier.padding(bottom = 8.dp))
                reasons(t.kind).forEach { r ->
                    Row(Modifier.fillMaxWidth().clickable { reason = r }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = reason == r, onClick = { reason = r })
                        Text(stringResource(r), fontSize = 14.sp)
                    }
                }
                OutlinedTextField(
                    value = comment, onValueChange = { comment = it.take(300) },
                    placeholder = { Text(stringResource(R.string.report_comment)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp), maxLines = 3,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = reason != null, onClick = {
                val text = "${t.kind} ${t.id}\n${t.name}\n" + context.resources.getResourceEntryName(reason!!) +
                    (if (comment.isNotBlank()) "\n$comment" else "")
                AppGraph.io.launch { Telemetry.send("report", text) }
                Toast.makeText(context, R.string.report_thanks, Toast.LENGTH_SHORT).show()
                close()
            }) { Text(stringResource(R.string.report_send)) }
        },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.close)) } },
    )
}
