package com.durus.app.ui.navigation

import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.core.LinkGate
import com.durus.app.core.NetworkState
import com.durus.app.core.orReport
import com.durus.app.data.model.videoIdFromUrl
import com.durus.app.player2.PlaybackService
import com.durus.app.ui2.Ui2Switch
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A YouTube link opened with Durus, or shared with it: it plays, or something says why not. Never silence. It lives as long as the
 * [Navigator]: a screen made again (dark mode, language) while YouTube is asked does not lose the link.
 */
class LinkDesk(
    private val scope: CoroutineScope,
    private val nav: Navigator,
    private val newInterface: suspend () -> Boolean = { Ui2Switch.isOnNow() },
    /** No internet now. */
    private val cut: () -> Boolean = NetworkState::cut,
    /** Grows each time internet works again. */
    private val returns: StateFlow<Int> = NetworkState.returns,
    /** The playback, and whether it is meant to sound: what the person does meanwhile. */
    private val playing: () -> Pair<Any?, Boolean> = { AppGraph.player.state.value.let { it.playId to it.wantPlay } },
) {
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
            val answer = try { ask(id, mine, check, toast) } finally { if (mine == nav.linkTurn) nav.linkWords = null }
            val message = when (answer) {
                LinkGate.Answer.PLAY -> return@launch
                LinkGate.Answer.NOT_IN_DURUS -> R.string.link_not_in_durus
                LinkGate.Answer.UNKNOWN, null -> R.string.link_not_checked
            }
            if (isNew()) nav.linkWords = message else toast(message)
        }
    }

    /**
     * Without network nothing can be checked: the link is kept, and asked again when internet is back, so that it starts by
     * itself. Dropped when the person started something else meanwhile.
     */
    private suspend fun ask(id: String, mine: Int, check: suspend (String) -> LinkGate.Answer, toast: (Int) -> Unit): LinkGate.Answer? {
        var before: Pair<Any?, Boolean>? = null
        while (true) {
            val seen = returns.value
            nav.linkWords = R.string.ui2_link_checking
            val answer = (outcome("link") { check(id) }.also { it.orReport() } as? Outcome.Ok)?.value
            if (answer != null && answer != LinkGate.Answer.UNKNOWN) return answer
            // Internet may also have come back while it was asked: then once more.
            if (returns.value == seen && !cut()) return answer
            val then = before ?: playing().also { before = it }
            if (isNew()) nav.linkWords = R.string.waiting_network else toast(R.string.waiting_network)
            withTimeoutOrNull(PlaybackService.MAX_WAIT_MS) { returns.first { it != seen } } ?: return answer
            val now = playing()
            if (now.first != then.first || now.second && !then.second) return answer
        }
    }

    /** « Réessayer ». */
    fun again() { last?.invoke() }

    /** Also just before its first picture, or between two screens. */
    private suspend fun isNew() = nav.saysLinkWords || newInterface()
}
