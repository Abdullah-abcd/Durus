package com.durus.app.ui.navigation

import com.durus.app.R
import com.durus.app.core.LinkGate
import com.durus.app.core.orReport
import com.durus.app.data.model.videoIdFromUrl
import com.durus.app.ui2.Ui2Switch
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A YouTube link opened with Durus, or shared with it: it plays, or something says why not. Never silence. It lives as long as the
 * [Navigator]: a screen made again (dark mode, language) while YouTube is asked does not lose the link.
 */
class LinkDesk(private val scope: CoroutineScope, private val nav: Navigator, private val newInterface: suspend () -> Boolean = { Ui2Switch.isOnNow() }) {
    private var asked: Job? = null
    private var last: (() -> Unit)? = null

    /** [check] plays the lesson when it may. [toast]: how the old interface says its answer. Main thread. */
    fun open(text: String, check: suspend (videoId: String) -> LinkGate.Answer, toast: (Int) -> Unit) {
        last = { open(text, check, toast) }
        asked?.cancel() // the last link touched wins
        val mine = ++nav.linkTurn
        val id = videoIdFromUrl(text)
        asked = scope.launch {
            // A channel, a list, any other text. The old interface says nothing of them, as before.
            if (id == null) { nav.linkWords = if (isNew()) R.string.ui2_link_not_video else null; return@launch }
            nav.linkWords = R.string.ui2_link_checking
            val answer = try { outcome("link") { check(id) }.also { it.orReport() } } finally { if (mine == nav.linkTurn) nav.linkWords = null }
            val message = when ((answer as? Outcome.Ok)?.value) {
                LinkGate.Answer.PLAY -> return@launch
                LinkGate.Answer.NOT_IN_DURUS -> R.string.link_not_in_durus
                LinkGate.Answer.UNKNOWN, null -> R.string.link_not_checked
            }
            if (isNew()) nav.linkWords = message else toast(message)
        }
    }

    /** « Réessayer ». */
    fun again() { last?.invoke() }

    /** Also just before its first picture, or between two screens. */
    private suspend fun isNew() = nav.saysLinkWords || newInterface()
}
