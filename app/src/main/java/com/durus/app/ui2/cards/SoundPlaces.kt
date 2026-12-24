@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui2.cards

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.PlaceholderDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import com.durus.app.data.model.QueueItem
import com.durus.app.net.YoutubeHttpDataSource
import com.durus.app.player2.AdaptiveMedia
import com.durus.core.catalog.AuthorizedVideo
import com.durus.core.catalog.Catalog
import com.durus.core.gate.DenyReason
import com.durus.core.gate.GateDecision
import com.durus.core.gate.GateDeniedException
import com.durus.core.gate.GatePriority
import com.durus.core.gate.GateRequest
import com.durus.core.gate.GateResult
import com.durus.core.gate.YoutubeGate
import com.durus.core.media.AudioTrack
import com.durus.core.media.TrackPicker
import com.durus.core.player.ErrorSignal
import com.durus.core.player.FailureClass
import com.durus.core.player.ResolveMode
import com.durus.core.player.StreamEngine
import com.durus.core.player.classify
import com.durus.core.util.Outcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** What the lesson left on the disk while it was played. Nothing is asked from the network, nothing is added to the cache. */
fun cachedSounds(cache: Cache, videoId: String): List<SoundBytes> {
    // "videoId/itag-language-voice@made": the voice of the lesson only, never a translation.
    val keys = cache.keys.filter { key -> key.startsWith("$videoId/") && key.substringAfter('/').substringBefore('@').split('-').drop(1).all { it == "ar" || it == "evened" } }
    val only = CacheDataSource.Factory().setCache(cache).setCacheWriteDataSinkFactory(null).setUpstreamDataSourceFactory { PlaceholderDataSource.INSTANCE }
    return keys.sortedByDescending { it.substringAfter('@', "") }.map { key -> SourceBytes(only, Uri.parse("cache:$key"), key) }
}

/** The same permissions, the same door and the same requests as the player and the downloads. */
class YoutubeSounds(
    private val engine: StreamEngine, private val gate: YoutubeGate,
    private val authorize: suspend (QueueItem, tapped: Boolean) -> Outcome<AuthorizedVideo>,
    private val forget: (videoId: String) -> Unit = {},
    /** The list of the lessons is read: what it does not hold is really not allowed. */
    private val listed: suspend () -> Boolean = { false },
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val source: DataSource.Factory = YoutubeHttpDataSource.Factory().setConnectTimeoutMs(8_000).setReadTimeoutMs(15_000).setRangeParameterEnabled(true).setRnParameterEnabled(true),
) : LessonSounds {
    private val request = GateRequest(GatePriority.Background)

    override suspend fun find(videoId: String): LessonSounds.Answer {
        gate.closedUntil?.let { return LessonSounds.Answer.NotNow }
        val allowed = authorize(QueueItem(videoId, "", ""), false)
        if (allowed is Outcome.Fail && allowed.cause.kind == Catalog.NOT_ALLOWED) return if (listed()) LessonSounds.Answer.NotListed else LessonSounds.Answer.NotNow
        if (allowed is Outcome.Fail) return meaning(ErrorSignal(allowed.cause.error, allowed.cause.message))
        val answer = gate.run(request.priority) { engine.resolve(videoId, ResolveMode.Normal, true, request) }
        return when (val media = (answer as? GateResult.Done)?.value) {
            null -> LessonSounds.Answer.NotNow
            is Outcome.Fail -> meaning(ErrorSignal(media.cause.error, media.cause.message))
            is Outcome.Ok -> (media.value as? AdaptiveMedia)?.let { TrackPicker.pickAudio(it.audio, "ar") }?.let { LessonSounds.Answer.Here(Online(videoId, it)) } ?: LessonSounds.Answer.Failed
        }
    }

    private inner class Online(private val videoId: String, private val track: AudioTrack) : OnlineSound {
        override val head: LongRange? = track.index?.let { 0L..it.last }
        override suspend fun fetch(first: Long, last: Long?): ByteArray = try {
            // The bytes of a sound do not pass by the gate: a refusal seen anywhere in the app stops them too.
            gate.closedUntil?.let { throw GateDeniedException(GateDecision.Denied(DenyReason.Closed, it)) }
            runInterruptible(io) { SoundCutter.fetch(source.createDataSource(), Uri.parse(track.url), first, last) }
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            forget(videoId) // these links are of no use to anybody
            throw e
        }
    }

    override fun why(error: Throwable): LessonSounds.Answer {
        val status = generateSequence(error) { it.cause }.take(8).filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
        val signal = ErrorSignal(error, error.message.orEmpty(), status)
        // For a lesson that somebody listens to, the player asks for a new link. Here nobody waits: this lesson is left.
        if (status == 403 && classify(signal).cls != FailureClass.Refused) return LessonSounds.Answer.Denied
        return meaning(signal)
    }

    private fun meaning(signal: ErrorSignal): LessonSounds.Answer {
        val why = classify(signal)
        return when {
            why.fromGate || why.cls == FailureClass.Network -> LessonSounds.Answer.NotNow
            why.cls == FailureClass.Refused -> { gate.refused(); LessonSounds.Answer.Refused }
            else -> LessonSounds.Answer.Failed
        }
    }
}
