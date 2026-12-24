package com.durus.core.player

import com.durus.core.gate.GateRequest
import com.durus.core.gate.YoutubeGate
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime

const val T0 = 1_797_800_000_000L

data class V(override val videoId: String, override val durationSec: Int = 3600) : PlayableVideo {
    override val channelId = "UC1"
    override val title = "Lesson $videoId"
}

data class M(
    override val expiresAtMs: Long? = null,
    override val durationMs: Long = 3_600_000,
    override val heights: List<Int> = listOf(144, 360, 720),
    override val audioLangs: List<String> = listOf("ar", "fr"),
) : PlayableMedia

fun failed(cls: FailureClass, fromGate: Boolean = false, retryAt: Long? = null) = Classified(cls, fromGate, retryAt)

/** The SQL of §4.3, line by line. */
class FakeProgress : ProgressPort {
    data class Row(val posMs: Long, val done: Boolean)

    val rows = mutableMapOf<String, Row>()
    val samples = mutableListOf<Sample>()
    var loadDelayMs = 5L
    var broken = false

    override fun save(sample: Sample) {
        samples += sample
        val old = rows[sample.videoId]
        val near = sample.durMs > 0 && sample.posMs >= 0.9 * sample.durMs
        rows[sample.videoId] = if (old == null) Row(sample.posMs, sample.cause != SaveCause.Restart && (near || sample.cause == SaveCause.Done))
        else Row(
            if (sample.cause == SaveCause.Seek || sample.cause == SaveCause.Restart || sample.posMs >= old.posMs - 10_000) sample.posMs else old.posMs,
            if (sample.cause == SaveCause.Restart) false else old.done || near || sample.cause == SaveCause.Done,
        )
    }

    override suspend fun load(videoId: String): SavedPosition? {
        delay(loadDelayMs)
        if (broken) error("database")
        return rows[videoId]?.let { SavedPosition(it.posMs, it.done) }
    }
}

/** YouTube as the engine sees it, behind the real gate. */
class FakeEngine(private val gate: YoutubeGate) : StreamEngine {
    data class Call(val videoId: String, val mode: ResolveMode, val request: GateRequest)

    val calls = mutableListOf<Call>()
    var delayMs = 1_000L
    var requestsPerCall = 1
    val local = mutableSetOf<String>()
    var answer: (Call) -> Outcome<PlayableMedia> = { Outcome.Ok(M()) }

    override suspend fun resolve(videoId: String, mode: ResolveMode, skipLocal: Boolean, gate: GateRequest): Outcome<PlayableMedia> {
        if (videoId in local && !skipLocal) return Outcome.Ok(M())
        repeat(requestsPerCall) { this.gate.check(gate) }
        val call = Call(videoId, mode, gate)
        calls += call
        delay(delayMs)
        return answer(call)
    }
}

val robot = Outcome.Fail(Failure("resolve", "Sign in to confirm that you're not a bot"))
val noNetwork = Outcome.Fail(Failure("resolve", "x", java.net.UnknownHostException("youtubei.googleapis.com")))

/** A small Media3: plays what was read, one tick a second, and answers with the id and epoch of its last order. */
@OptIn(ExperimentalCoroutinesApi::class)
class FakeDevice(private val scope: TestScope, private val send: (Event) -> Unit) : DevicePort {
    private data class Item(val id: PlayId, var epoch: Int, var pos: Long, val dur: Long)

    val log = mutableListOf<Effect.Device>()
    private var item: Item? = null
    private var appended: Item? = null
    private var play = false
    private var ready = false
    private var failedAt = false
    private var buffered = 0L
    private var bytes = 0L

    /** Seconds of video read per second; 0 = the pipe is open but nothing comes. */
    var flow = 5.0
    /** The next read fails like this. */
    var error: FailureClass? = null
    var speed = 1.0
    /** Media3 gives up a dead connection when its buffer is empty. */
    var cut = false

    val position get() = item?.pos
    val sounding get() = item != null && play && ready && !failedAt

    override fun apply(effect: Effect.Device) {
        log += effect
        when (effect) {
            is Effect.Prepare -> {
                item = Item(effect.playId, effect.epoch, effect.startAtMs, effect.media.durationMs)
                appended = null; play = effect.play; ready = false; failedAt = false; buffered = 0
            }
            is Effect.PlayerPlay -> { play = true; item?.let { if (ready) send(Event.PlayerReady(it.id, it.epoch)) } }
            is Effect.PlayerPause -> play = false
            is Effect.PlayerSeek -> item?.let { it.epoch = effect.epoch; it.pos = effect.posMs; buffered = 0; ready = false; send(Event.PlayerBuffering(it.id, it.epoch)) }
            is Effect.PlayerStop -> if (item?.id == effect.playId) { item = null; ready = false }
            is Effect.Append -> appended = Item(effect.playId, 1, effect.startAtMs, effect.media.durationMs)
            is Effect.RemoveAppended -> appended = null
            is Effect.EnableVideoTrack, is Effect.ApplySettings -> Unit
        }
    }

    fun start() = scope.backgroundScope.launch { while (true) { delay(1_000); second() } }

    /** Android destroys the service. */
    fun destroy() { item?.let { val gone = it; item = null; ready = false; send(Event.PlayerLost(gone.id, gone.epoch)) } }

    private fun fail(cls: FailureClass) { failedAt = true; ready = false; item?.let { send(Event.PlayerError(it.id, it.epoch, Classified(cls))) } }

    private fun second() {
        val now = item ?: return
        if (failedAt) return
        error?.let { error = null; return fail(it) }
        if (cut && buffered <= 0) return fail(FailureClass.Network)
        if (!cut && flow > 0 && now.pos + buffered < now.dur) {
            buffered = minOf(buffered + (flow * 1000).toLong(), 50_000, now.dur - now.pos)
            bytes += (flow * 50_000).toLong()
        }
        if (!ready && buffered >= 1_000) { ready = true; send(Event.PlayerReady(now.id, now.epoch, now.dur)) }
        else if (ready && play) {
            val step = minOf((1000 * speed).toLong(), buffered)
            now.pos += step; buffered -= step
            if (now.pos >= now.dur) {
                val next = appended
                send(Event.PositionTick(now.id, now.epoch, now.pos, now.pos, bytes))
                if (next != null) { item = next; appended = null; buffered = 5_000; send(Event.Transitioned(next.id)) }
                else { ready = false; failedAt = true; send(Event.PlayerEnded(now.id, now.epoch)) }
                return
            }
            if (buffered <= 0) { ready = false; send(Event.PlayerBuffering(now.id, now.epoch)) }
        }
        send(Event.PositionTick(now.id, now.epoch, now.pos, now.pos + buffered, bytes))
    }
}

/** The whole player in virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class Rig(val scope: TestScope, initial: PlayerState = PlayerState(), val progress: FakeProgress = FakeProgress()) {
    val clock = Clock { T0 + scope.currentTime }
    val gate = YoutubeGate(clock)
    val engine = FakeEngine(gate)
    val app = mutableListOf<Effect.App>()
    val errors = mutableListOf<Failure>()
    val device = FakeDevice(scope) { loop.send(it) }
    val phases = mutableListOf<Phase>()
    val loop: PlayerLoop = PlayerLoop(
        scope.backgroundScope, clock, engine, gate, progress, device, { app += it }, initial, { errors += it },
    )

    init {
        loop.start()
        device.start()
        scope.backgroundScope.launch { loop.state.collect { phases += it.phase } }
    }

    val state get() = loop.state.value
    val phase get() = state.phase
    val play get() = requireNotNull(phase.play)

    fun send(event: Event) { loop.send(event); scope.testScheduler.runCurrent() }
    fun elapse(ms: Long) { scope.testScheduler.advanceTimeBy(ms); scope.testScheduler.runCurrent() }
    fun waitFor(what: String, limitMs: Long = 60_000, test: () -> Boolean) {
        var left = limitMs
        while (!test()) { check(left > 0) { "never: $what, in $phase" }; elapse(100); left -= 100 }
    }
}
