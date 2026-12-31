@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui2.cards

import android.app.Application
import android.media.AudioManager
import android.net.Uri
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.test.utils.FakeRenderer
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.durus.app.player2.MediaSources
import com.durus.app.player2.PlayerRig
import com.durus.app.player2.ReceivedBytes
import com.durus.core.cards.Card
import com.durus.core.cards.CardState
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.testing.FakeYoutube
import java.io.File
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The small sounds of the cards: real files, the real cache, engine and gate, on the fake YouTube. Nothing leaves this computer. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class KeptSoundsTest {
    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private val rig = PlayerRig(ApplicationProvider.getApplicationContext())
    private val lazyCache = MediaSources.diskCache(ApplicationProvider.getApplicationContext())
    private val cache get() = lazyCache.value
    private var now = 1_790_000_000_000L
    private val dir by lazy { File(context.noBackupFilesDir, "card_sounds") }
    private val lesson = FakeYoutube::class.java.getResourceAsStream("/media/a.m4a")!!.use { it.readBytes() }
    private var saved: File? = null
    private var most = KeptSounds.MOST_BYTES
    private var free = Long.MAX_VALUE
    private fun keeper() = KeptSounds(
        dir, { id -> listOfNotNull(saved?.let { SourceBytes(DefaultDataSource.Factory(context), Uri.fromFile(it)) }) + cachedSounds(cache, id) },
        YoutubeSounds(rig.engine, rig.gate, { item, _ -> Outcome.Ok(rig.lesson(item.videoId)) }, rig.engine::forget), Clock { now }, most = most, free = { free },
    )
    private val sounds by lazy { keeper() }
    @After fun close() { if (lazyCache.isInitialized()) cache.release(); rig.close() }

    private fun card(n: Int, from: Long, to: Long = from + 4_000, id: String = PlayerRig.A, state: CardState = CardState.NEW): Card = CardRig.word("w$n", "w$n", "w$n").copy(videoId = id, startMs = from, endMs = to, state = state)
    private fun keep(vararg cards: Card, ask: Boolean = true) = runBlocking { sounds.keep(cards.toList(), ask) }
    private fun found(c: Card, online: Boolean = false) = runBlocking { sounds.find(c, online) }
    private fun file(c: Card) = File(dir, "${c.videoId}_${c.startMs}_${c.endMs}.m4a")
    /** The player heard this part of the lesson. */
    private fun heard(id: String, range: IntRange = lesson.indices, key: String = "$id/140@1700000000000000", bytes: ByteArray = lesson) {
        val hole = cache.startReadWrite(key, range.first.toLong(), C.LENGTH_UNSET.toLong())!!
        val f = cache.startFile(key, range.first.toLong(), (range.last - range.first + 1).toLong())
        f.writeBytes(bytes.copyOfRange(range.first, range.last + 1)); cache.commitFile(f, f.length()); cache.releaseHoleSpan(hole)
    }
    private val parts get() = rig.youtube.files.toList()

    @Test fun `from the cache of the player - no request at all, and an exact length`() {
        heard(PlayerRig.A)
        val a = card(1, 20_300); val b = card(2, 1_000, 3_500)
        assertEquals(KeptSounds.End.DONE, keep(a, b))
        assertTrue(rig.youtube.asked.isEmpty()); assertTrue(parts.isEmpty())
        val clip = found(a)!!
        assertEquals(listOf(0L, 4_000L, true), listOf(clip.startMs, clip.endMs, clip.inPhone))
        for ((c, ms) in listOf(a to 4_000L, b to 2_500L)) assertEquals("only the sentence", ms.toDouble(), length(file(c)).toDouble(), 100.0)
        assertTrue("small: ${file(a).length()}", file(a).length() in 5_000..30_000)
        assertEquals(SoundsUi(2, 0, file(a).length() + file(b).length()), sounds.state.value)
        assertTrue("nowhere near a backup", dir.path.startsWith(context.noBackupFilesDir.path)); assertNull(a.audioPath)
    }

    /** Cut again, the sound that was kept: how long it is. */
    private fun length(f: File): Long = SoundCutter(SourceBytes(DefaultDataSource.Factory(context), Uri.fromFile(f))).use { it.cut(0, 60_000, File(context.cacheDir, "again.m4a")) }
    private inline fun <T> SoundCutter.use(block: (SoundCutter) -> T) = block(this)

    @Test fun `the same bytes wherever they come from`() {
        val c = card(1, 20_300)
        heard(PlayerRig.A); keep(c); val fromCache = file(c).readBytes(); file(c).delete()
        cache.keys.toList().forEach(cache::removeResource)
        saved = File(context.cacheDir, "lesson.m4a").also { it.writeBytes(lesson) }; keep(c); assertTrue(parts.isEmpty()); val fromLesson = file(c).readBytes(); file(c).delete(); saved = null
        keep(c); assertTrue(parts.isNotEmpty()); val fromInternet = file(c).readBytes()
        // The muxer writes the date in the file: only the sound is compared.
        fun sound(b: ByteArray) = String(b, Charsets.ISO_8859_1).let { it.substring(it.indexOf("mdat")).take(8_000) }.toByteArray(Charsets.ISO_8859_1)
        assertArrayEquals(sound(fromCache), sound(fromLesson)); assertArrayEquals(sound(fromCache), sound(fromInternet))
    }

    @Test fun `from the internet - one part for each sentence, never the lesson, never twice`() {
        val a = card(1, 5_000); val b = card(2, 41_000)
        assertEquals(KeptSounds.End.DONE, keep(a, b))
        assertNotNull(found(a)); assertNotNull(found(b))
        assertEquals("its links once", 1, rig.youtube.asked.count { it == "player ${PlayerRig.A}" })
        assertEquals("the table once, then one part each: $parts", 3, parts.size)
        assertTrue("the sound alone", parts.all { it.startsWith("${PlayerRig.A} 140 ") })
        val received = parts.sumOf { p -> p.substringAfterLast(' ').split('-').let { it[1].toLong() - it[0].toLong() + 1 } }
        assertTrue("$received of ${lesson.size}", received < lesson.size * 0.6)
        val asked = rig.youtube.asked.size
        repeat(3) { keep(a, b) }; keeper().let { again -> runBlocking { again.keep(listOf(a, b), true) } }
        assertEquals(3, parts.size); assertEquals(asked, rig.youtube.asked.size)
        val near = card(3, 5_500, 8_000); keep(a, b, near); assertEquals("the table and one part", 5, parts.size); assertNotNull(found(near))
    }

    @Test fun `half in the cache, half on the internet`() {
        heard(PlayerRig.A, 0 until lesson.size / 2)
        val a = card(1, 5_000); val b = card(2, 50_000)
        keep(a, b, ask = false)
        assertNotNull(found(a)); assertNull("a hole is never kept", found(b)); assertEquals(1, sounds.state.value.waiting); assertTrue(parts.isEmpty())
        keep(a, b); assertNotNull(found(b)); assertEquals(2, parts.size)
        heard(PlayerRig.B, key = "${PlayerRig.B}/140-en-dubbed@1")
        keep(card(3, 5_000, id = PlayerRig.B), ask = false); assertNull("a translated voice is not the lesson", found(card(3, 5_000, id = PlayerRig.B)))
    }

    @Test fun `YouTube refuses - everything stops, and the wait grows`() {
        rig.youtube.mode = FakeYoutube.Mode.Bot
        val a = card(1, 5_000); val b = card(2, 5_000, id = PlayerRig.B); val c = card(3, 5_000, id = PlayerRig.C_)
        val waits = ArrayList<Long>()
        repeat(6) {
            val before = rig.youtube.asked.count { it.startsWith("player") }
            assertEquals(KeptSounds.End.LATER, keep(a, b, c))
            assertEquals("one lesson asked, not the two others", 1, rig.youtube.asked.count { it.startsWith("player") } - before)
            val until = sounds.state.value.pausedUntil!!; waits += (until - now) / 3_600_000
            now = until - 1; val quiet = rig.youtube.asked.size
            assertEquals(KeptSounds.End.LATER, runBlocking { keeper().keep(listOf(a, b, c), true) }); assertEquals("nothing during the pause, even after a restart", quiet, rig.youtube.asked.size)
            now = until + 1
            // The door of the app has its own pause (it counts the real time of the rig).
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofHours(2))
        }
        assertEquals(listOf(1L, 6L, 24L, 72L, 168L, 168L), waits)
        rig.youtube.mode = FakeYoutube.Mode.Ok
        assertEquals(KeptSounds.End.DONE, keep(a, b, c)); assertNotNull(found(a)); assertNull(sounds.state.value.pausedUntil)
        rig.youtube.mode = FakeYoutube.Mode.Bot; keep(a, b, c, card(4, 9_000, id = "ddddddddddd")); assertEquals("counted again from the start", 1L, (sounds.state.value.pausedUntil!! - now) / 3_600_000)
        assertNotNull("what is kept plays all the same", found(a))
    }

    @Test fun `the links are refused - no second try at once, and what the phone holds is still made`() {
        keep(card(1, 5_000)); rig.youtube.expireLinks(); val before = parts.size
        heard(PlayerRig.B)
        assertEquals(KeptSounds.End.LATER, keep(card(2, 30_000), card(3, 5_000, id = PlayerRig.C_)))
        assertTrue(parts.size - before <= 1 + 2); assertNull("one lesson says nothing against us", sounds.state.value.pausedUntil)
        val here = card(4, 5_000, id = PlayerRig.B); val n = parts.size
        keep(here, card(2, 30_000)); assertNotNull(found(here)); assertEquals(n, parts.size)
    }

    @Test fun `without internet - later, and it is not a failure`() {
        rig.youtube.mode = FakeYoutube.Mode.Cut
        val a = card(1, 5_000)
        repeat(5) { assertEquals(KeptSounds.End.LATER, keep(a)) }
        assertNull(sounds.state.value.pausedUntil)
        rig.youtube.mode = FakeYoutube.Mode.Ok; assertEquals(KeptSounds.End.DONE, keep(a)); assertNotNull(found(a))
    }

    @Test fun `a lesson that is gone - three tries in all, days apart`() {
        rig.youtube.mode = FakeYoutube.Mode.Gone
        val a = card(1, 5_000); val good = card(2, 5_000, id = PlayerRig.B); rig.youtube.modes[PlayerRig.B] = FakeYoutube.Mode.Ok
        fun tries() = rig.youtube.asked.count { it == "player ${PlayerRig.A}" }
        keep(good, a); assertNotNull("the others are made", found(good)); val one = tries(); assertTrue(one >= 1)
        keep(good, a); assertEquals(one, tries())
        repeat(8) { now += 4 * 86_400_000L; keep(good, a) }
        assertEquals("then never again", one * KeptSounds.TRIES, tries()); assertEquals(1, sounds.state.value.waiting)
    }

    @Test fun `it leaves with its card, and the known ones make room`() {
        heard(PlayerRig.A)
        val a = card(1, 5_000); val b = card(2, 20_000); keep(a, b)
        runBlocking { sounds.clean(listOf(b)) }; assertFalse(file(a).exists()); assertTrue(file(b).exists()); assertEquals(1, sounds.state.value.kept)
        most = file(b).length() + 10
        val small = keeper(); val known = b.copy(state = CardState.KNOWN)
        runBlocking { small.keep(listOf(b, a), false) }; assertTrue("over by one at most", file(a).exists() && file(b).exists())
        val c = card(3, 40_000)
        runBlocking { small.keep(listOf(b, a, c), false) }; assertFalse("full: the new one waits", file(c).exists()); assertTrue("a word still learned keeps its sound", file(a).exists() && file(b).exists()); assertTrue(small.state.value.full)
        runBlocking { small.keep(listOf(known, a, c), false) }; assertFalse(file(b).exists())
        free = 1; val full = card(4, 50_000); keep(a, c, full); assertFalse(file(full).exists()); assertTrue(sounds.state.value.full)
    }

    @Test fun `the other kinds of files - opus, and a table at the start or at the end`() {
        for (name in listOf("opus.webm", "front.m4a", "end.m4a")) {
            val bytes = KeptSoundsTest::class.java.getResourceAsStream("/sounds/$name")!!.use { it.readBytes() }
            heard(PlayerRig.C_, bytes.indices, "${PlayerRig.C_}/$name", bytes)
            val c = card(1, 20_300, id = PlayerRig.C_)
            // The name is an itag in the app; here it says the file.
            File(dir, "x").parentFile!!.mkdirs()
            val out = File(context.cacheDir, "cut-$name")
            val src = SourceBytes(DefaultDataSource.Factory(context), Uri.fromFile(File(context.cacheDir, name).also { it.writeBytes(bytes) }))
            val ms = src.use { SoundCutter(it).cut(c.startMs, c.endMs, out) }
            assertEquals(name, 4_000.0, ms.toDouble(), 100.0); assertEquals(name, 4_000.0, length(out).toDouble(), 100.0)
            fun settings(f: File) = SourceBytes(DefaultDataSource.Factory(context), Uri.fromFile(f)).use { b -> SoundCutter(b).format!!.let { x -> listOf(x.sampleMimeType, x.sampleRate, x.channelCount) + x.initializationData.map { it.toList().filterIndexed { i, _ -> i != 8 } } } }
            // The library writes the opus settings in a way that only itself reads well: this says when a new version changes that. (Byte 8: a version number.)
            assertEquals("$name: the player reads the same settings", settings(File(context.cacheDir, name)), settings(out))
            System.getenv("KEEP_CUTS")?.let { d -> out.copyTo(File(d, "$name.cut.m4a"), overwrite = true) }
        }
        System.getenv("KEEP_CUTS")?.let { d -> heard(PlayerRig.A); val c = card(1, 20_300); keep(c); file(c).copyTo(File(d, "aac.cut.m4a"), overwrite = true) }
    }

    @Test fun `damaged bytes, strange cards and cut files harm nothing`() {
        heard(PlayerRig.A, bytes = ByteArray(lesson.size) { 7 }); rig.youtube.mode = FakeYoutube.Mode.Cut
        val a = card(1, 5_000)
        assertEquals(KeptSounds.End.LATER, keep(a, card(2, 5_000, id = "../../etc/x"), card(3, 5_000, 5_000), card(4, 0, 3_600_000)))
        assertNull(found(a)); assertEquals(emptyList<String>(), dir.list()!!.filter { it.endsWith(".m4a") || it.endsWith(".part") })
        File(dir, "notes.json").writeText("damaged"); File(dir, "old.part").writeText("x"); rig.youtube.mode = FakeYoutube.Mode.Ok
        assertEquals(KeptSounds.End.DONE, runBlocking { keeper().keep(listOf(a), true) }); assertNotNull(found(a)); assertFalse(File(dir, "old.part").exists())
    }

    // ---- hearing it, with the real small players ----

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private fun until(what: String, done: () -> Boolean): Long {
        val from = SystemClock.elapsedRealtime()
        while (!done()) { if (SystemClock.elapsedRealtime() - from > 60_000) throw AssertionError("never: $what"); Thread.sleep(8); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)) }
        return SystemClock.elapsedRealtime() - from
    }
    private fun voice() = LessonVoice(
        context, rig.engine, rig.gate, MediaSources(context, lazyCache, ReceivedBytes(), keep = false), { item, _ -> Outcome.Ok(rig.lesson(item.videoId)) },
        renderers = { RenderersFactory { _, _, _, _, _ -> arrayOf<Renderer>(FakeRenderer(C.TRACK_TYPE_VIDEO), FakeRenderer(C.TRACK_TYPE_AUDIO)) } },
    )

    @Test fun `on a plane - at once, slow, in a loop, the next one ready`() {
        heard(PlayerRig.A); val a = card(1, 20_000, 23_000); val b = card(2, 40_000, 42_000); keep(a, b); cache.keys.toList().forEach(cache::removeResource)
        rig.youtube.mode = FakeYoutube.Mode.Cut
        val voice = voice(); val s = CardSound(scope, listOf(sounds, LessonOnline), voice, CardRig.FakePhone())
        s.show(a, b, online = false, start = false); until("found") { s.state.value.clip != null }; until("settled") { true }
        s.replay(); assertTrue("at once", until("sound") { s.state.value.step == SoundStep.PLAYING } <= 500)
        val lasted = until("end") { s.state.value.step == SoundStep.IDLE }; assertTrue("$lasted ms", lasted in 2_400..3_800)
        s.slow(); s.replay(); until("sound") { s.state.value.step == SoundStep.PLAYING }; val slow = until("end") { s.state.value.step == SoundStep.IDLE }; assertTrue("$slow ms", slow in 3_400..5_000)
        s.loop(); until("twice") { s.state.value.round == 2 && s.state.value.step == SoundStep.PLAYING }; s.stop()
        s.show(b, null, online = false, start = true); until("the next") { s.state.value.step == SoundStep.PLAYING }
        s.release(); scope.cancel(); assertTrue(rig.youtube.asked.isEmpty()); assertTrue(parts.isEmpty())
    }

    @Test fun `a damaged sound - forgotten, and the lesson is heard in its place`() {
        val a = card(1, 20_000, 23_000); dir.mkdirs(); file(a).writeText("damaged")
        val s = CardSound(scope, listOf(sounds, LessonOnline), voice(), CardRig.FakePhone())
        s.show(a, null, online = true, start = true)
        until("the lesson") { s.state.value.step == SoundStep.PLAYING }; assertFalse(s.state.value.clip!!.inPhone); assertFalse(file(a).exists())
        s.release(); scope.cancel()
    }

    // ---- following the cards ----

    @Test fun `follows the cards - from the cache at once, the internet through Android, erased a moment after`() {
        heard(PlayerRig.A, 0 until lesson.size / 2)
        val cards = MutableStateFlow(listOf(card(1, 5_000))); val by = MutableStateFlow(SoundsBy.WIFI)
        val asked = java.util.concurrent.CopyOnWriteArrayList<Pair<SoundsBy, Boolean>>(); val told = java.util.concurrent.CopyOnWriteArrayList<SoundsBy>()
        val job = SoundFollower(sounds, cards, by, { told += it }, { b, new -> asked += b to new }, settleMs = 20, cleanMs = 400).start(com.durus.app.core.BackgroundErrors.scope(Dispatchers.IO))
        fun wait(what: String, ok: () -> Boolean) { val end = System.nanoTime() + 10_000_000_000; while (!ok()) { assertTrue("never: $what", System.nanoTime() < end); Thread.sleep(10) } }
        wait("made") { file(card(1, 5_000)).exists() }; assertTrue(asked.isEmpty())
        cards.value += card(2, 50_000); wait("asked") { asked.size == 1 }; assertEquals(SoundsBy.WIFI to true, asked[0]); assertTrue("nothing by itself", parts.isEmpty())
        by.value = SoundsBy.ANY; wait("another network") { asked.size == 2 }; assertEquals(SoundsBy.ANY to true, asked[1])
        by.value = SoundsBy.NEVER; Thread.sleep(200); assertEquals(2, asked.size); assertEquals(listOf(SoundsBy.WIFI, SoundsBy.ANY, SoundsBy.NEVER), told.toList())
        val before = cards.value; cards.value = emptyList(); Thread.sleep(150); assertTrue("« Annuler » is still possible", file(card(1, 5_000)).exists())
        cards.value = before; Thread.sleep(600); assertTrue(file(card(1, 5_000)).exists())
        cards.value = emptyList(); wait("erased") { !file(card(1, 5_000)).exists() }
        job.cancel()
    }

    // ---- the choice, the clock, the refusals ----

    private val wanted = java.util.concurrent.CopyOnWriteArrayList<String>()
    private fun id(n: Int) = "lesson%05d".format(n)
    /** An internet that takes [ms] for each lesson. */
    private fun slow(ms: Long, answer: LessonSounds.Answer = LessonSounds.Answer.Failed) = LessonSounds { v -> wanted += v; delay(ms); answer }
    private fun keeper(online: LessonSounds) = KeptSounds(dir, { emptyList() }, online, Clock { now }, free = { Long.MAX_VALUE })
    private fun notes() = File(dir, "notes.json").let { if (it.exists()) it.readText() else "" }

    @Test fun `another choice stops the work at once, and it is read again before each request`() {
        val all = (1..15).map { card(it, 5_000, id = id(it)) }
        for ((to, end) in listOf(SoundsBy.WIFI to KeptSounds.End.LATER, SoundsBy.NEVER to KeptSounds.End.DONE)) {
            wanted.clear(); val by = MutableStateFlow(SoundsBy.ANY)
            runBlocking(Dispatchers.IO) {
                // On 4G: « Wi-Fi » does not fit.
                val work = async { keeper(slow(300, LessonSounds.Answer.NotListed)).keepAs(by, { it == SoundsBy.ANY }) { all } }
                while (wanted.size < 3) delay(5)
                val from = System.nanoTime(); by.value = to
                assertEquals(end, work.await()); assertTrue("in the middle of a request", System.nanoTime() - from < 250_000_000)
                assertEquals("$to", 3, wanted.size)
                assertEquals(end, keeper(slow(0)).keepAs(by, { it == SoundsBy.ANY }) { all }); assertEquals(3, wanted.size)
            }
        }
        var left = 3
        assertEquals(KeptSounds.End.LATER, runBlocking { sounds.keep(listOf(card(1, 5_000), card(2, 30_000)), true) { left-- > 0 } })
        assertEquals("links, table, one part: the second was not allowed any more", 2, parts.size)
    }

    @Test fun `each network has its own work, and Android never loses one`() {
        assertEquals(3, SoundsBy.entries.map(SoundWorker::name).toSet().size)
        val run = WorkInfo.State.RUNNING; val wait = WorkInfo.State.ENQUEUED; val next = WorkInfo.State.BLOCKED; val over = WorkInfo.State.SUCCEEDED
        for (new in listOf(true, false)) {
            assertEquals("a card added while the work ends", ExistingWorkPolicy.APPEND_OR_REPLACE, SoundWorker.policy(listOf(run), new))
            assertEquals("one after is enough", ExistingWorkPolicy.KEEP, SoundWorker.policy(listOf(over, run, next), new))
            assertEquals(ExistingWorkPolicy.KEEP, SoundWorker.policy(listOf(over), new)); assertEquals(ExistingWorkPolicy.KEEP, SoundWorker.policy(emptyList(), new))
        }
        assertEquals("a new sound does not wait for an old failure", ExistingWorkPolicy.REPLACE, SoundWorker.policy(listOf(wait), true))
        assertEquals(ExistingWorkPolicy.KEEP, SoundWorker.policy(listOf(wait), false))
    }

    @Test fun `with the real WorkManager - one request, and none after Never`() {
        WorkManager.initialize(context, Configuration.Builder().build()); val wm = WorkManager.getInstance(context)
        fun open(by: SoundsBy) = runBlocking { wm.getWorkInfosForUniqueWorkFlow(SoundWorker.name(by)).first().count { !it.state.isFinished } }
        fun settle(what: String, ok: () -> Boolean) { val end = System.nanoTime() + 10_000_000_000; while (!ok()) { assertTrue("never: $what", System.nanoTime() < end); Thread.sleep(10); shadowOf(Looper.getMainLooper()).idle() } }
        runBlocking { SoundWorker.start(context, SoundsBy.ANY, true); SoundWorker.start(context, SoundsBy.ANY, true) }; settle("asked") { open(SoundsBy.ANY) == 1 }
        SoundWorker.only(context, SoundsBy.WIFI); runBlocking { SoundWorker.start(context, SoundsBy.WIFI, true) }; settle("replaced") { open(SoundsBy.ANY) == 0 && open(SoundsBy.WIFI) == 1 }
        SoundWorker.only(context, SoundsBy.WIFI); settle("the same choice changes nothing") { open(SoundsBy.WIFI) == 1 }
        SoundWorker.only(context, SoundsBy.NEVER); settle("nothing left") { open(SoundsBy.WIFI) == 0 }
    }

    @Test fun `a sound that cannot be read, or a new card, does not wait for the work behind`() {
        heard(PlayerRig.A); val k = KeptSounds(dir, { cachedSounds(cache, it) }, slow(1_000), Clock { now }, free = { Long.MAX_VALUE }); val bad = card(99, 5_000, id = PlayerRig.B); dir.mkdirs(); file(bad).writeText("damaged")
        runBlocking(Dispatchers.IO) {
            val work = launch { k.keep((1..6).map { card(it, 5_000, id = id(it)) }, true) }; while (wanted.isEmpty()) delay(5)
            val clip = k.find(bad, true)!!; var from = System.nanoTime()
            assertTrue(k.broken(bad, clip)); assertTrue((System.nanoTime() - from) / 1_000_000 < 500); assertFalse(file(bad).exists())
            assertTrue("already gone: not counted twice", k.broken(bad, clip)); assertTrue(notes(), notes().contains("\"times\":1") && !notes().contains("\"times\":2"))
            from = System.nanoTime(); k.keep(listOf(card(7, 5_000)), false); assertTrue(file(card(7, 5_000)).exists()); assertTrue("one lesson at most", (System.nanoTime() - from) / 1_000_000 < 2_500)
            work.cancel()
        }
    }

    @Test fun `a wrong clock - never a pause of years, never a longer one`() {
        val right = now; val a = listOf(card(1, 5_000)); val hour = 3_600_000L
        fun ask(answer: LessonSounds.Answer = LessonSounds.Answer.Refused): Pair<Int, Long> { val before = wanted.size; val k = keeper(slow(0, answer)); runBlocking { k.keep(a, true) }; return wanted.size - before to (k.state.value.pausedUntil ?: now) - now }
        now = right + 9 * 365 * 24 * hour; assertEquals(1 to hour, ask())
        now = right; assertEquals("what was left, no more", 0 to hour, ask())
        now += hour / 2; assertEquals(0 to hour / 2, ask())
        now -= 48 * hour; assertEquals("put back again", 0 to hour / 2, ask())
        now += hour / 2 + 1; assertEquals(1 to 6 * hour, ask())
        File(dir, "notes.json").writeText("""{"step":5,"until":${now + 9 * 365 * 24 * hour}}"""); assertEquals("a week at most", 0 to 168 * hour, ask())
        File(dir, "notes.json").delete(); now = right + 9 * 365 * 24 * hour; ask(LessonSounds.Answer.Failed); now = right; ask(); now += 25 * hour; assertEquals("the tries of a lesson too", 1, ask().first)
    }

    @Test fun `not allowed is not a failure`() {
        val no = Outcome.Fail(Failure(com.durus.core.catalog.Catalog.NOT_ALLOWED, "not in the list")); var read = false
        fun keep() = runBlocking { keeper(YoutubeSounds(rig.engine, rig.gate, { item, _ -> if (item.videoId == PlayerRig.B) Outcome.Ok(rig.lesson(item.videoId)) else no }, listed = { read })).keep(listOf(card(2, 5_000, id = PlayerRig.B), card(1, 5_000)), true) }
        repeat(4) { assertEquals("the catalogue is not read yet: later", KeptSounds.End.LATER, keep()) }
        assertTrue("never asked for", rig.youtube.asked.none { PlayerRig.A in it }); assertFalse(notes().contains("times"))
        read = true; assertEquals("this one is left alone, the others are made", KeptSounds.End.DONE, keep())
        assertNotNull(found(card(2, 5_000, id = PlayerRig.B))); assertFalse(notes().contains("times"))
    }

    @Test fun `a first failure asks for another moment, the last one does not`() {
        val a = listOf(card(1, 5_000)); val ends = (1..3).map { runBlocking { keeper(slow(0)).keep(a, true) }.also { now += 80 * 3_600_000L } }
        assertEquals(listOf(KeptSounds.End.LATER, KeptSounds.End.LATER, KeptSounds.End.DONE), ends); assertEquals(3, wanted.size)
        assertFalse(runBlocking { keeper(slow(0)).hasNew(a) }); assertTrue(runBlocking { keeper(slow(0)).hasNew(a + card(2, 9_000)) })
    }

    @Test fun `refused anywhere in the app - the next sentence is not asked for`() {
        var asks = 0
        // The table, then the first sentence; then the player is refused.
        val end = runBlocking { sounds.keep(listOf(card(1, 5_000), card(2, 30_000)), true) { if (++asks == 4) rig.gate.refused(); true } }
        assertEquals(KeptSounds.End.LATER, end); assertEquals(2, parts.size); assertEquals(1, sounds.state.value.kept); assertFalse("not the fault of the lesson", notes().contains("times"))
        assertEquals(KeptSounds.End.LATER, keep(card(3, 5_000, id = PlayerRig.B))); assertEquals(2, parts.size)
    }

    /** Android tells whoever has the sound that it is taken. */
    private fun take(loss: Int) = shadowOf(context.getSystemService(AudioManager::class.java)).lastAudioFocusRequest.let { r ->
        r.listener ?: r.audioFocusRequest.let { q -> q.javaClass.methods.first { it.name == "getOnAudioFocusChangeListener" }.invoke(q) as AudioManager.OnAudioFocusChangeListener }
    }.onAudioFocusChange(loss)

    @Test fun `loop - a call, a message or the earphones end it, in the sentence and in the silence`() {
        heard(PlayerRig.A); val a = card(1, 20_000, 23_000); keep(a)
        val s = CardSound(scope, listOf(sounds, LessonOnline), voice(), CardRig.FakePhone())
        val events = mapOf<String, () -> Unit>(
            "another app" to { take(AudioManager.AUDIOFOCUS_LOSS) }, "a call" to { take(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) },
            "the earphones" to { context.sendBroadcast(android.content.Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY)) },
        )
        for ((name, event) in events) for (moment in listOf(SoundStep.PLAYING, SoundStep.SILENCE)) {
            s.show(a, null, online = false, start = false); until("found") { s.state.value.clip != null }
            s.loop(); until("$name $moment") { s.state.value.round == 2 && s.state.value.step == moment }
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300)); event(); until("$name $moment: over") { !s.state.value.loop }
            take(AudioManager.AUDIOFOCUS_GAIN)
            repeat(100) { Thread.sleep(4); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)); assertEquals("$name $moment", SoundStep.IDLE, s.state.value.step) }
        }
        s.release(); scope.cancel()
    }

    @Test fun `a call, or the earphones taken off - the good sound stays`() {
        heard(PlayerRig.A); val a = card(1, 20_000, 23_000); keep(a)
        val s = CardSound(scope, listOf(sounds, LessonOnline), voice(), CardRig.FakePhone())
        for (loss in listOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS)) {
            s.show(a, null, online = false, start = true); until("sound") { s.state.value.step == SoundStep.PLAYING }
            take(loss)
            until("left") { s.state.value.step != SoundStep.PLAYING && s.state.value.step != SoundStep.WAITING }
            assertEquals("not said as a failure", SoundStep.IDLE, s.state.value.step); assertTrue(file(a).exists()); assertFalse(notes().contains("times"))
        }
        s.release(); scope.cancel()
    }

    // ---- one bad lesson, one bad sound, one « later » ----

    /** An internet that gives the bytes, but for what [why] says. */
    private fun net(why: (String) -> LessonSounds.Answer?) = object : LessonSounds {
        override suspend fun find(videoId: String): LessonSounds.Answer {
            wanted += videoId
            return why(videoId) ?: LessonSounds.Answer.Here(object : OnlineSound {
                override val head: LongRange? = 0L..(lesson.size - 1L)
                override suspend fun fetch(first: Long, last: Long?) = lesson.copyOfRange(first.toInt(), (last ?: (lesson.size - 1L)).toInt() + 1)
            })
        }
    }

    @Test fun `one lesson that never works does not stand in front of the others`() {
        val all = (1..9).map { card(it, 5_000, id = id(it)) }; val bad = id(9)
        for (answer in listOf(LessonSounds.Answer.Refused, LessonSounds.Answer.Denied, LessonSounds.Answer.NotNow, LessonSounds.Answer.Failed)) {
            dir.deleteRecursively(); wanted.clear(); val k = { keeper(net { if (it == bad) answer else null }) }
            runBlocking { k().keep(all, true) }; now += 2 * 3_600_000L
            runBlocking { k().keep(all, true) }; assertEquals("$answer: the second time, after a restart", 8, all.count { file(it).exists() })
            repeat(30 * 4) { now += 6 * 3_600_000L; runBlocking { k().keep(all, true) } }
            if (answer != LessonSounds.Answer.NotNow) assertTrue("$answer: nobody insists: ${wanted.count { it == bad }}", wanted.count { it == bad } <= KeptSounds.TRIES + 1)
            assertEquals("the others once", 8, wanted.count { it != bad })
            val new = card(10, 5_000, id = id(10)); now += 169 * 3_600_000L; runBlocking { k().keep(all + new, true) }; assertTrue("$answer: a new card", file(new).exists())
        }
    }

    @Test fun `403 - one lesson is left, a second one stops everything, a sound received between them does not`() {
        val all = (1..6).map { card(it, 5_000, id = id(it)) }
        fun run(vararg denied: Int): KeptSounds { dir.deleteRecursively(); wanted.clear(); return keeper(net { v -> LessonSounds.Answer.Denied.takeIf { denied.any { id(it) == v } } }).also { runBlocking { it.keep(all, true) } } }
        run(6).let { assertNull(it.state.value.pausedUntil); assertEquals(5, it.state.value.kept) }
        run(6, 4).let { assertNull(it.state.value.pausedUntil); assertEquals(4, it.state.value.kept) }
        run(6, 5).let { assertNotNull(it.state.value.pausedUntil); assertEquals(0, it.state.value.kept); assertEquals("nothing more is asked", listOf(id(6), id(5)), wanted.toList()) }
        now += 2 * 3_600_000L; runBlocking { keeper(net { null }).keep(all, true) }; assertEquals("the others after the pause", 4, all.count { file(it).exists() })
    }

    @Test fun `403 with the real requests - its other sentences are not asked for`() {
        keep(card(1, 5_000)); rig.youtube.expireLinks(); val before = parts.size
        assertEquals("another try, another day", KeptSounds.End.LATER, keep(card(2, 30_000), card(3, 41_000), card(4, 50_000)))
        assertEquals("one answer is enough", 1, parts.size - before); assertNull(sounds.state.value.pausedUntil)
        keep(card(2, 30_000), card(3, 41_000), card(4, 50_000)); assertEquals(1, parts.size - before)
        now += 25 * 3_600_000L; assertEquals(KeptSounds.End.DONE, keep(card(2, 30_000), card(3, 41_000), card(4, 50_000))); assertNotNull(found(card(4, 50_000)))
        // A robot, said with a 403: a real refusal.
        val y = YoutubeSounds(rig.engine, rig.gate, { item, _ -> Outcome.Ok(rig.lesson(item.videoId)) })
        fun http(code: Int, text: String = "") = androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException(code, text, java.io.IOException(text), emptyMap(), androidx.media3.datasource.DataSpec(Uri.EMPTY), ByteArray(0))
        assertEquals(LessonSounds.Answer.Denied, y.why(http(403))); assertEquals(LessonSounds.Answer.Refused, y.why(http(403, "Sign in to confirm you're not a bot"))); assertEquals(LessonSounds.Answer.Refused, y.why(http(429)))
    }

    @Test fun `a sound that this phone cannot play - three tries, then never, from the internet and from the cache`() {
        val a = card(1, 5_000)
        for (here in listOf(false, true)) {
            dir.deleteRecursively(); wanted.clear(); if (here) heard(PlayerRig.A); var made = 0
            fun k() = KeptSounds(dir, { if (here) cachedSounds(cache, it) else emptyList() }, net { if (here) LessonSounds.Answer.NotNow else null }, Clock { now }, free = { Long.MAX_VALUE })
            fun once() = runBlocking { val k = k(); k.keep(listOf(a), !here); k.find(a, true)?.let { made++; k.broken(a, it) } }
            repeat(10) { once() }; assertEquals("not again the same day (here: $here)", 1, made)
            repeat(20) { now += 80 * 3_600_000L; once() }; assertEquals("here: $here", KeptSounds.TRIES, made); assertEquals(if (here) 0 else KeptSounds.TRIES, wanted.size)
        }
    }

    @Test fun `heard to its end, a sound has all its tries again`() {
        val a = card(1, 5_000); val k = keeper(net { null })
        runBlocking {
            k.keep(listOf(a), true); k.broken(a, k.find(a, true)!!); now += 25 * 3_600_000L
            k.keep(listOf(a), true); assertTrue("received is not heard", notes().contains("\"times\":1"))
            k.heard(a, Clip(a.videoId, a.startMs, a.endMs)); assertTrue("heard from the lesson, not from here", notes().contains("times"))
            k.heard(a, k.find(a, true)!!); assertFalse(notes().contains("times"))
        }
        // Gone from the internet, then in the phone: not the same thing as a sound that cannot be played.
        val b = card(2, 5_000, id = PlayerRig.B); runBlocking { keeper(slow(0)).keep(listOf(b), true) }; assertTrue(notes().contains("times"))
        heard(PlayerRig.B); keep(b, ask = false); assertNotNull(found(b))
    }

    @Test fun `after a later answer, a reviewed card does not start the work again, a really new one does`() {
        val all = (1..9).map { card(it, 5_000, id = id(it)) }; val k = keeper(slow(0, LessonSounds.Answer.NotNow))
        runBlocking {
            assertTrue("never asked for", k.hasNew(all)); assertEquals(KeptSounds.End.LATER, k.keep(all, true))
            for (i in all.indices) { val reviewed = all.toMutableList().also { it[i] = it[i].copy(state = CardState.REVIEW) }; k.keep(reviewed, false); assertFalse(k.hasNew(reviewed)) }
            assertFalse("after a restart too", keeper(slow(0)).hasNew(all)); assertEquals(1, wanted.size)
            assertEquals(ExistingWorkPolicy.KEEP, SoundWorker.policy(listOf(WorkInfo.State.ENQUEUED), k.hasNew(all)))
            assertTrue(k.hasNew(all + card(10, 5_000, id = id(10))))
        }
    }
}
