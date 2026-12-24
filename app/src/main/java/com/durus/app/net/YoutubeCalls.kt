package com.durus.app.net

import com.durus.core.gate.GateDecision
import com.durus.core.gate.GateDeniedException
import com.durus.core.gate.GatePriority
import com.durus.core.gate.GateRequest
import com.durus.core.gate.DenyReason
import com.durus.core.gate.YoutubeGate
import java.io.IOException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.Response

/** Why YouTube is being asked. Follows the work on its thread, because NewPipe gives no other way to pass it. */
class YoutubeLabel(
    val request: GateRequest,
    /** Only what is needed to play: NewPipe's requests for likes, comments and suggestions are answered here (G1). */
    val streamsOnly: Boolean = false,
    /** Lists of the old catalogue (RSS, channel pages), until B8 replaces them: stopped while the gate is closed, not counted. */
    val oldCatalogue: Boolean = false,
) {
    private val calls = mutableSetOf<Call>()
    private var cancelled = false

    /** [YoutubeParsingHelper][org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper] was given a made-up version. */
    @Volatile internal var madeUpVersion = false

    fun track(call: Call) = synchronized(calls) { if (cancelled) call.cancel() else calls += call }
    fun done(call: Call) { synchronized(calls) { calls -= call } }

    /** The person wants something else: close the connections now. */
    fun cancel() = synchronized(calls) { cancelled = true; calls.toList() }.forEach { it.cancel() }
}

object YoutubeCalls {
    private val label = ThreadLocal<YoutubeLabel?>()
    val current: YoutubeLabel? get() = label.get()

    /** Everything [block] asks YouTube on this thread carries this label. The outer label wins. */
    fun <T> labelled(new: YoutubeLabel, block: () -> T): T {
        if (label.get() != null) return block()
        label.set(new)
        try { return block() } finally { label.remove() }
    }

    fun <T> aux(block: () -> T): T = labelled(YoutubeLabel(GateRequest(GatePriority.Aux)), block)

    fun <T> oldCatalogue(block: () -> T): T =
        labelled(YoutubeLabel(GateRequest(GatePriority.Background), oldCatalogue = true), block)

    /** Blocking work off the main thread, whose connections close as soon as the coroutine is cancelled. */
    suspend fun <T> cancellable(new: YoutubeLabel, block: () -> T): T = coroutineScope {
        val watcher = launch(start = CoroutineStart.UNDISPATCHED) { try { awaitCancellation() } finally { new.cancel() } }
        val result = withContext(Dispatchers.IO) { labelled(new, block) }
        watcher.cancel()
        result
    }
}

/** Invariant I4: no request to YouTube without a label, none that the gate did not admit. */
class GateInterceptor(private val gate: YoutubeGate) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!YoutubeHosts.asks(request.url.host)) return chain.proceed(request)
        val label = request.tag(YoutubeLabel::class.java) ?: YoutubeCalls.current
            ?: throw IOException("Request to YouTube without a label: ${request.url.encodedPath}")
        if (label.oldCatalogue) gate.closedUntil?.let { throw GateDeniedException(GateDecision.Denied(DenyReason.Closed, it)) }
        else gate.check(label.request)
        val response = chain.proceed(request)
        // For the video asked for, the player itself declares the refusal, with the attempt it belongs to.
        if (response.code == 429 && label.request.priority != GatePriority.Play) gate.refused()
        return response
    }
}
