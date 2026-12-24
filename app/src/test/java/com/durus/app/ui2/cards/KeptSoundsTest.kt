@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui2.cards

import android.app.Application
import android.net.Uri
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.test.utils.FakeRenderer
import androidx.test.core.app.ApplicationProvider
import com.durus.app.player2.MediaSources
import com.durus.app.player2.PlayerRig
import com.durus.app.player2.ReceivedBytes
import com.durus.core.cards.Card
import com.durus.core.cards.CardState
import com.durus.core.util.Clock
import com.durus.core.util.Outcome
import com.durus.testing.FakeYoutube
import java.io.File
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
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
        assertTrue(parts.size - before <= 1 + 2); assertNotNull(sounds.state.value.pausedUntil)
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
        val asked = java.util.concurrent.CopyOnWriteArrayList<Pair<SoundsBy, Boolean>>()
        val job = SoundFollower(sounds, cards, by, { b, again -> asked += b to again }, settleMs = 20, cleanMs = 400).start(com.durus.app.core.BackgroundErrors.scope(Dispatchers.IO))
        fun wait(what: String, ok: () -> Boolean) { val end = System.nanoTime() + 10_000_000_000; while (!ok()) { assertTrue("never: $what", System.nanoTime() < end); Thread.sleep(10) } }
        wait("made") { file(card(1, 5_000)).exists() }; assertTrue(asked.isEmpty())
        cards.value += card(2, 50_000); wait("asked") { asked.size == 1 }; assertEquals(SoundsBy.WIFI to false, asked[0]); assertTrue("nothing by itself", parts.isEmpty())
        by.value = SoundsBy.ANY; wait("another network") { asked.size == 2 }; assertEquals(SoundsBy.ANY to true, asked[1])
        by.value = SoundsBy.NEVER; Thread.sleep(200); assertEquals(2, asked.size)
        val before = cards.value; cards.value = emptyList(); Thread.sleep(150); assertTrue("« Annuler » is still possible", file(card(1, 5_000)).exists())
        cards.value = before; Thread.sleep(600); assertTrue(file(card(1, 5_000)).exists())
        cards.value = emptyList(); wait("erased") { !file(card(1, 5_000)).exists() }
        job.cancel()
    }
}
