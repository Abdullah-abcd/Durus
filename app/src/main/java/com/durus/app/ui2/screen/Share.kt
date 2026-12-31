package com.durus.app.ui2.screen

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.data.hub.Signals
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.Messages
import com.durus.app.ui2.component.SecondaryButton
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.design.DurusIcons
import com.durus.core.catalog.ExtractId
import com.durus.core.util.outcome
import com.durus.app.core.orReport

/**
 * What is sent: a title, who speaks, and the address of the video on YouTube, at the right moment. Whoever receives it needs neither
 * Durus nor an account. Nothing of the person who sends it: no place in the lesson, no progress.
 */
object ShareText {
    fun link(video: String, atSec: Int = 0) = "https://youtu.be/$video" + if (atSec > 0) "?t=$atSec" else ""

    /** [moment]: « À partir de 12:30 », in the language of the interface; null from the beginning. */
    fun lesson(title: String, scholar: String, video: String, atSec: Int = 0, moment: String? = null) =
        listOfNotNull(title.trim().ifEmpty { null }, scholar.trim().ifEmpty { null }, moment, link(video, atSec)).joinToString("\n")

    /** YouTube starts at the right moment but does not stop: [moment] says until where. */
    fun extract(title: String, scholar: String, id: ExtractId, moment: String) = lesson(title, scholar, id.video, id.startSec, moment)

    fun list(title: String, lines: List<Triple<String, String, ExtractId>>) = title + "\n" + lines.mapIndexed { i, (words, scholar, id) ->
        "\n${i + 1}. ${listOf(words, scholar).filter { it.isNotBlank() }.joinToString(" · ")}\n${link(id.video, id.startSec)}"
    }.joinToString("\n")
}

/** Opens the sheet of Android. */
@Stable
class Sharing(private val context: Context, private val messages: Messages) {
    private fun words(id: Int, vararg with: Any) = context.getString(id, *with)
    private fun clock(seconds: Int) = clockText(seconds * 1000L)

    /** [atSec] 0: from the beginning. */
    fun lesson(video: VideoUi, atSec: Int = 0) {
        // Shared: it was liked. It counts for what is proposed, as in the old interface; written in this phone only.
        outcome("share_signal") { Signals.record("share", QueueItem(video.id, video.names?.original ?: video.title, video.scholar, video.durationSec)) }.orReport()
        send(ShareText.lesson(video.title, video.scholar, video.id, atSec, if (atSec > 0) words(R.string.ui2_share_at, clock(atSec)) else null))
    }

    fun extract(title: String, scholar: String, id: ExtractId) = send(ShareText.extract(title, scholar, id, words(R.string.ui2_share_piece, clock(id.startSec), clock(id.endSec))))
    fun compilation(title: String, lines: List<ExtractUi>) = send(ShareText.list(title, lines.map { Triple(it.words(context), it.scholar, it.id) }))
    fun link(title: String, url: String) = send("$title\n$url")

    private fun send(text: String) {
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        try { context.startActivity(Intent.createChooser(intent, null)) } catch (_: ActivityNotFoundException) { messages.show(words(R.string.ui2_share_none)) }
    }
}

@Composable
fun rememberSharing(): Sharing {
    val context = LocalContext.current; val messages = LocalMessages.current
    return remember(context, messages) { Sharing(context, messages) }
}

/** In the middle of a lesson: from the beginning, or from here. */
@Composable
fun ShareSheet(video: VideoUi, atSec: Int, sharing: Sharing, onClosed: () -> Unit) = InkSheet(stringResource(R.string.ui2_share), onClosed) { close ->
    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(com.durus.app.ui2.design.Space.s)) {
        SecondaryButton(stringResource(R.string.ui2_share_start), { sharing.lesson(video); close() }, icon = DurusIcons.Play)
        SecondaryButton(stringResource(R.string.ui2_share_at, clockText(atSec * 1000L)), { sharing.lesson(video, atSec); close() }, icon = DurusIcons.Clock)
    }
}
