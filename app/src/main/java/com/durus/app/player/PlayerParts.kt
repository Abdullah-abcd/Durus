@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player

import android.content.Context
import android.content.Intent
import com.durus.app.core.AppGraph
import com.durus.app.core.BackgroundErrors
import com.durus.app.core.Telemetry
import com.durus.app.core.orReport
import com.durus.app.data.activity.Activity
import com.durus.app.player2.ExtractEngine
import com.durus.app.player2.LocalFile
import com.durus.app.player2.LocalFirstEngine
import com.durus.app.player2.Media3Adapter
import com.durus.app.player2.MediaSources
import com.durus.app.player2.NetWatch
import com.durus.app.player2.NewPipeEngine
import com.durus.app.player2.PlaybackService
import com.durus.app.player2.PlayerController
import com.durus.app.player2.ReceivedBytes
import com.durus.app.work.Notifier
import com.durus.app.ui2.data.AppTitles
import com.durus.core.catalog.Catalog
import com.durus.core.catalog.ExtractId
import com.durus.core.gate.GatePriority
import com.durus.core.gate.GateRequest
import com.durus.core.gate.GateResult
import com.durus.core.gate.YoutubeGate
import com.durus.core.player.AppPort
import com.durus.core.player.Effect
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Makes the player of the app and joins it to today's repositories, until the new catalogue and the new database replace them.
 * Made once, by [AppGraph], on the main thread.
 */
class PlayerParts(private val context: Context, gate: YoutubeGate) {
    val scope: CoroutineScope = BackgroundErrors.scope(Dispatchers.Main.immediate)
    val engine = NewPipeEngine()
    val session = SessionFile(File(context.filesDir, "player_session.json"), AppGraph.io)
    private val skipper = SegmentSkipper(AppGraph.sponsorBlock)
    private var metered = false
    private var heard = 0

    val permissions = LegacyCatalog(
        whiteList = {
            // The app has just been opened: the list of channels takes a moment to be read.
            withTimeoutOrNull(WHITE_LIST_MS) { AppGraph.catalog.channels.filter { it.isNotEmpty() }.first() }
                .orEmpty().mapNotNull { c -> c.id?.let { it to c.name } }.toMap()
        },
        known = { id -> withContext(Dispatchers.IO) { AppGraph.catalog.knownChannelId(id) } },
        saved = { id -> AppGraph.downloads.downloads.value.firstOrNull { it.videoId == id }?.channelId },
        ask = { id ->
            val answer = gate.run(GatePriority.Play) { engine.about(id, GateRequest(GatePriority.Play, tapped = true)) }
            (answer as? GateResult.Done)?.value ?: Outcome.Fail(Failure("superseded", "another video was asked for"))
        },
        published = { withContext(Dispatchers.IO) { AppGraph.published.value?.source } },
        extract = { AppGraph.compilations.authorize(it) },
    )

    private val hooks = object : Media3Adapter.Hooks {
        /** Refused by Android when the app is hidden: the player then says it, and the lesson is paused at its place. */
        override fun playerNeeded() {
            outcome("service") { context.startService(Intent(context, PlaybackService::class.java)) }.orReport()
        }
        override fun skipTo(videoId: String, posMs: Long): Long? = skipper.skipTarget(videoId, posMs)
        override fun heard() { if (++heard % 10 == 0) Activity.addFive() } // called twice a second
    }

    /** What the lessons left on the disk. The sounds of the cards read it, and add nothing to it. */
    val cache = MediaSources.diskCache(context)
    /** For the cards: a sentence of a lesson, played again, never kept. */
    val clipSources = MediaSources(context, cache, ReceivedBytes(), keep = false)

    val controller: PlayerController = run {
        val bytes = ReceivedBytes()
        val sources = MediaSources(context, cache, bytes)
        PlayerController(
            scope, Clock.System,
            ExtractEngine(LocalFirstEngine(::savedFile, engine)), gate,
            LibraryProgress(AppGraph.library, Playback::placeInList, Playback::session),
            sources::create, Playback::describe, bytes::count, hooks, AppPort(::onApp),
            onError = { BackgroundErrors.note(it) },
        )
    }

    fun start() {
        val settings = AppGraph.settings
        NetWatch(context, scope) { net ->
            metered = net.metered
            controller.network(net)
            limitQuality()
        }.start()
        scope.launch {
            AppGraph.downloads.downloads.map { all -> all.any { it.audioUri != null } }.distinctUntilChanged().collect(controller::downloads)
        }
        scope.launch { AppTitles.news.collect { controller.media3.renamed() } }
        scope.launch { settings.settings.map { it.audioOnly }.distinctUntilChanged().collect { controller.media3.soundOnly = it } }
        scope.launch { settings.settings.map { it.maxQuality }.distinctUntilChanged().collect { limitQuality() } }
    }

    /** "Automatic" is 720p, and 480p on a network that is paid for (§3.4). */
    private fun limitQuality() {
        val chosen = AppGraph.settings.current.maxQuality
        val wanted = if (chosen > 0) chosen else if (metered) MOBILE_QUALITY else null
        if (controller.playerState.value.maxHeight != wanted) controller.setMaxQuality(wanted)
    }

    fun loadSkips(videoId: String) {
        // The times of an extract are its own.
        if (ExtractId.of(videoId) != null) return
        AppGraph.io.launch { skipper.load(videoId, AppGraph.settings.current.sponsorBlock) }
    }

    private suspend fun savedFile(videoId: String): LocalFile? = withContext(Dispatchers.IO) {
        AppGraph.downloads.local(videoId)?.let { LocalFile(it.audioUri!!, it.durationSec * 1000) }
    }

    private fun onApp(effect: Effect.App) {
        when (effect) {
            is Effect.Notify -> Notifier.lessonStopped(context, Playback.describe(controller.state.value.video?.videoId.orEmpty()).title?.toString().orEmpty())
            is Effect.MarkUnplayable -> Telemetry.daily("play", "playback failed ${effect.videoId} (${effect.reason})")
            is Effect.Report -> Telemetry.daily("play:${effect.metric}", "player ${effect.metric} ${controller.state.value.video?.videoId}", max = 2)
            // No screen offers them yet (lot B9).
            is Effect.OpenDownloads, is Effect.PlanForTomorrow, is Effect.ShowEmbed -> Unit
        }
    }

    companion object {
        private const val WHITE_LIST_MS = 5_000L
        private const val MOBILE_QUALITY = 480

        /** [Playback.UiState.error]: the video is not in the list of Durus. */
        fun isRefusal(failure: Failure) = failure.kind == Catalog.NOT_ALLOWED
    }
}
