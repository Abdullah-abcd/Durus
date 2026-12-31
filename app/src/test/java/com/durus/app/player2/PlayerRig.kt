@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player2

import android.content.Context
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.test.utils.FakeRenderer
import com.durus.app.net.HttpClients
import com.durus.app.net.NewPipeDownloader
import com.durus.core.catalog.Authorized
import com.durus.core.catalog.AuthorizedVideo
import com.durus.core.catalog.Catalog
import com.durus.core.catalog.CatalogSource
import com.durus.core.catalog.Channel
import com.durus.core.catalog.Compilation
import com.durus.core.catalog.Segment
import com.durus.core.catalog.Video
import com.durus.core.gate.GateRequest
import com.durus.core.gate.GateStore
import com.durus.core.gate.YoutubeGate
import com.durus.core.player.Effect
import com.durus.core.player.NetState
import com.durus.core.player.PlayerView
import com.durus.core.player.ProgressPort
import com.durus.core.player.QueueKind
import com.durus.core.player.Sample
import com.durus.core.player.ResolveMode
import com.durus.core.player.SavedPosition
import com.durus.core.player.StreamEngine
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.testing.FakeYoutube
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows.shadowOf
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

/** The real player (machine, ExoPlayer, NewPipe, gate, cache) on a fake YouTube, in a time that the test moves. */
class PlayerRig(private val context: Context, private val local: Map<String, LocalFile> = emptyMap()) : AutoCloseable {
    val clock = Clock { START + SystemClock.elapsedRealtime() }
    val youtube = FakeYoutube(clock::now)
    val gate = YoutubeGate(clock, GateStore.InMemory())
    val clients = HttpClients(gate, youtube.url)
    val app = CopyOnWriteArrayList<Effect.App>()
    val errors = CopyOnWriteArrayList<Failure>()
    val saved = LinkedHashMap<String, Sample>()
    val samples = ArrayList<Sample>()
    var askedForService = 0
    /** What the notification calls a lesson. */
    var name: (String) -> String = { it }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bytes = ReceivedBytes()
    private val cache = MediaSources.diskCache(context)
    val engine: NewPipeEngine
    val controller: PlayerController
    var exo: ExoPlayer? = null
        private set

    init {
        NewPipe.init(NewPipeDownloader { clients }, Localization("en", "GB"), ContentCountry("GB"))
        engine = NewPipeEngine(clock)
        val progress = object : ProgressPort {
            override fun save(sample: Sample) { saved[sample.videoId] = sample; samples += sample }
            override suspend fun load(videoId: String) = saved[videoId]?.let { SavedPosition(it.posMs, it.durMs > 0 && it.posMs >= it.durMs * 0.95) }
        }
        controller = PlayerController(
            scope, clock, seen(ExtractEngine(LocalFirstEngine({ local[it] }, engine))), gate, progress,
            MediaSources(context, cache, bytes)::create, { MediaMetadata.Builder().setTitle(name(it)).build() }, bytes::count,
            object : Media3Adapter.Hooks { override fun playerNeeded() { askedForService++ } },
            { app += it }, { errors += it },
        )
        controller.network(NetState(validated = true, metered = false))
    }

    /** Every failure of the engine, for the story of a failed test. */
    private val failures = CopyOnWriteArrayList<Failure>()
    private fun seen(engine: StreamEngine) = object : StreamEngine {
        override suspend fun resolve(videoId: String, mode: ResolveMode, skipLocal: Boolean, gate: GateRequest) =
            engine.resolve(videoId, mode, skipLocal, gate).also { if (it is Outcome.Fail) failures += it.cause }
    }

    /** What the service does when Android starts it. */
    fun startService() {
        val renderers = RenderersFactory { _, _, _, _, _ -> arrayOf<Renderer>(FakeRenderer(C.TRACK_TYPE_VIDEO), FakeRenderer(C.TRACK_TYPE_AUDIO)) }
        exo = ExoPlayer.Builder(context, renderers).setLooper(Looper.getMainLooper())
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build().also { controller.attach(it) }
    }

    /** What Android does when it wants the memory back. */
    fun killService() { controller.detach(); exo?.release(); exo = null }

    /** Moves time by [ms], and lets the loading threads work. */
    fun pass(ms: Long, step: Long = 100) {
        repeat((ms / step).toInt().coerceAtLeast(1)) {
            // While something loads for real, the test's time must not run too far ahead. The first time, the classes load too.
            val loading = exo?.isLoading == true || status == PlayerView.Status.Resolving || status == PlayerView.Status.Buffering
            Thread.sleep(if (!loading) REST else if (warm) 15 else 100)
            if (status == PlayerView.Status.Playing) warm = true
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(step))
        }
    }

    /** Lets time pass until [done], or fails after [atMostMs] of the test's time. Returns how long it took. */
    fun until(what: String, atMostMs: Long = 30_000, done: () -> Boolean): Long {
        val from = SystemClock.elapsedRealtime()
        while (!done()) {
            if (SystemClock.elapsedRealtime() - from > atMostMs) throw AssertionError("not after $atMostMs ms: $what\n${story()}")
            pass(100)
        }
        return SystemClock.elapsedRealtime() - from
    }

    fun untilPlaying(id: String, atMostMs: Long = 30_000) =
        until("$id plays", atMostMs) { status == PlayerView.Status.Playing && view.video?.videoId == id && exo?.isPlaying == true }

    val view get() = controller.state.value
    val status get() = view.status
    val position get() = exo?.currentPosition ?: 0

    fun story() = "view: $view\nposition: ${controller.position.value} exo: ${exo?.playbackState} ${exo?.currentPosition} ${exo?.playerError}\n" +
        "asked: ${youtube.asked}\nfiles: ${youtube.files.takeLast(8)}\nerrors: ${(errors + failures).map { it.error?.stackTraceToString()?.take(300) ?: it.message }}\napp: $app"

    // ---- A catalogue with one channel ----

    private val catalog = Catalog(object : CatalogSource {
        override suspend fun channel(id: String) = Channel(FakeYoutube.CHANNEL, "Test channel").takeIf { it.id == id }
        override suspend fun video(id: String) = Video(id, FakeYoutube.CHANNEL, "Lesson $id", duration = 60)
        override suspend fun compilation(id: String): Compilation? = extracts.takeIf { it.id == id }
        override suspend fun extraVideo(id: String): Video? = null
    })

    /** Two extracts of one lesson, then one of another. */
    val extracts = Compilation("trial", subject = "prayer", segments = listOf(Segment(A, 10, 16), Segment(A, 30, 35), Segment(B, 5, 12)))
    fun extract(index: Int): Authorized = runBlocking { (catalog.authorize("trial", index) as Outcome.Ok).value }

    fun lesson(id: String): AuthorizedVideo = runBlocking { (catalog.authorize(id) as Outcome.Ok).value }

    fun play(id: String, vararg next: String, kind: QueueKind = QueueKind.Plain, startAtMs: Long? = null) =
        controller.play(lesson(id), (listOf(id) + next).map(::lesson), startAtMs, kind)

    override fun close() {
        killService()
        scope.cancel()
        youtube.close()
        if (cache.isInitialized()) cache.value.release()
    }

    companion object {
        private const val START = 1_790_000_000_000L
        private const val REST = 4L
        private var warm = false
        const val A = "aaaaaaaaaaa"
        const val B = "bbbbbbbbbbb"
        const val C_ = "ccccccccccc"
    }
}
