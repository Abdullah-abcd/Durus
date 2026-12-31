@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui2.cards

import android.app.Application
import android.net.Uri
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.test.utils.FakeRenderer
import androidx.test.core.app.ApplicationProvider
import com.durus.app.player2.LocalFile
import com.durus.app.player2.MediaSources
import com.durus.app.player2.PlayerRig
import com.durus.app.player2.ReceivedBytes
import com.durus.core.util.Outcome
import com.durus.testing.FakeYoutube
import java.io.File
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The real small players of the cards, with the real engine and gate, on the fake YouTube and on a file of the phone. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LessonVoiceTest {
    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private val cacheOfClips = MediaSources.diskCache(ApplicationProvider.getApplicationContext())
    private val rig = PlayerRig(ApplicationProvider.getApplicationContext())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var silenced = 0
    private val forgotten = ArrayList<String>()
    private val voice = voice()
    private fun voice(kept: Int = 2) = LessonVoice(
        context, rig.engine, rig.gate, MediaSources(context, cacheOfClips, ReceivedBytes(), keep = false), { item, _ -> Outcome.Ok(rig.lesson(item.videoId)) }, { forgotten += it; rig.engine.forget(it) }, { silenced++ },
        renderers = { RenderersFactory { _, _, _, _, _ -> arrayOf<Renderer>(FakeRenderer(C.TRACK_TYPE_VIDEO), FakeRenderer(C.TRACK_TYPE_AUDIO)) } }, kept = kept,
    )
    @After fun close() { voice.release(); scope.cancel(); if (cacheOfClips.isInitialized()) cacheOfClips.value.release(); rig.close() }

    private fun pass(ms: Long) = repeat((ms / 50).toInt()) { Thread.sleep(8); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)) }
    private fun until(what: String, most: Long = 30_000, done: () -> Boolean): Long {
        val from = SystemClock.elapsedRealtime()
        while (!done()) { if (SystemClock.elapsedRealtime() - from > most) throw AssertionError("never: $what ${rig.story()}"); pass(50) }
        return SystemClock.elapsedRealtime() - from
    }
    private var sounds = 0
    private fun hear(clip: Clip, speed: Float = 1f): Deferred<Boolean> = scope.async { voice.play(clip, speed, true) { sounds++ } == Heard.YES }

    @Test fun `from the video - ready before it is asked, only its few seconds, again without a request`() {
        val clip = Clip(PlayerRig.A, 20_000, 24_000)
        voice.prepare(clip); pass(3_000); assertEquals("no sound by itself", 0, sounds)
        val requests = rig.youtube.asked.size; assertTrue(requests > 0)
        val first = hear(clip); val wait = until("sound") { sounds == 1 }; assertTrue("at once: $wait ms", wait <= 500)
        val lasted = until("the end") { first.isCompleted }; assertTrue("$lasted ms", first.getCompleted() && lasted in 3_000..5_000)
        val slow = hear(clip, 0.75f); until("again") { sounds == 2 }; val slowly = until("the end") { slow.isCompleted }; assertTrue("$slowly ms", slowly in 4_500..6_500)
        assertEquals("nothing asked again", requests, rig.youtube.asked.size); assertEquals(2, silenced); assertTrue("no place kept in the lesson", rig.samples.isEmpty()); assertEquals("nothing kept on the disk", 0L, cacheOfClips.value.cacheSpace)
    }

    @Test fun `ready - it waits until the sound can start at once, without a sound`() {
        val clip = Clip(PlayerRig.A, 20_000, 24_000)
        val there = scope.async { voice.ready(clip) }; until("ready") { there.isCompleted }; assertTrue(there.getCompleted()); assertEquals(0, sounds)
        val first = hear(clip); val wait = until("sound") { sounds == 1 }; assertTrue("at once: $wait ms", wait <= 300); until("the end") { first.isCompleted }; assertTrue(first.getCompleted())
        val again = scope.async { voice.ready(clip) }; until("again") { again.isCompleted }; assertTrue(again.getCompleted())
        val gone = scope.async { voice.ready(clip.copy(file = LocalFile("file:///nowhere.webm", 60_000))) }; until("an answer in any case") { gone.isCompleted }
    }

    @Test fun `one card after the other - the sound of this card is never thrown away for the next, even when the internet goes`() {
        val c = (0..3).map { Clip(if (it % 2 == 0) PlayerRig.A else PlayerRig.B, 5_000L + it * 7_000, 8_000L + it * 7_000) }
        for (i in 0..1) {
            val there = scope.async { voice.ready(c[i]) }; until("ready") { there.isCompleted }; assertTrue(there.getCompleted()); voice.prepare(c[i + 1]); pass(3_000)
            if (i == 1) rig.youtube.mode = FakeYoutube.Mode.Cut
            val n = sounds; val h = hear(c[i]); val wait = until("sound $i") { sounds > n }; assertTrue("card $i at once: $wait ms", wait <= 300); until("the end") { h.isCompleted }; assertTrue(h.getCompleted())
        }
    }

    @Test fun `without looking - the card before, this one and the next stay ready without the internet`() {
        val v = voice(3); val c = (0..3).map { Clip(if (it % 2 == 0) PlayerRig.A else PlayerRig.B, 5_000L + it * 7_000, 8_000L + it * 7_000) }
        try {
            for (i in 0..2) { if (i > 0) v.prepare(c[i - 1]); val there = scope.async { v.ready(c[i]) }; until("ready") { there.isCompleted }; assertTrue(there.getCompleted()); v.prepare(c[i + 1]); pass(3_000) }
            rig.youtube.mode = FakeYoutube.Mode.Cut
            for (i in listOf(1, 2, 3)) { val n = sounds; val h = scope.async { v.play(c[i], 1f, false) { sounds++ } }; val wait = until("sound $i") { sounds > n }; assertTrue("card $i at once: $wait ms", wait <= 300); until("the end") { h.isCompleted }; assertEquals(Heard.YES, h.getCompleted()) }
        } finally { v.release() }
    }

    @Test fun `stopped, it is silent at once and starts again from its beginning`() {
        val clip = Clip(PlayerRig.A, 20_000, 24_000)
        val first = hear(clip); until("sound") { sounds == 1 }; pass(2_000); first.cancel(); pass(200)
        val again = hear(clip); until("again") { sounds == 2 }; val lasted = until("the end") { again.isCompleted }; assertTrue("whole: $lasted ms", lasted in 3_000..5_000)
    }

    @Test fun `YouTube refused in the app - the next card asks for nothing`() {
        rig.gate.refused(); voice.prepare(Clip(PlayerRig.A, 20_000, 24_000)); pass(1_000)
        assertTrue(rig.youtube.asked.isEmpty()); assertTrue(rig.youtube.files.isEmpty())
    }

    @Test fun `no answer - said once, and the next touch works`() {
        rig.youtube.mode = FakeYoutube.Mode.Cut
        val clip = Clip(PlayerRig.B, 5_000, 8_000)
        val lost = hear(clip); until("given up", 60_000) { lost.isCompleted }; assertFalse(lost.getCompleted()); assertEquals(0, sounds)
        rig.youtube.mode = FakeYoutube.Mode.Ok
        val good = hear(clip); until("heard", 60_000) { good.isCompleted }; assertTrue(good.getCompleted())
    }

    @Test fun `the links are too old - new ones, without a word`() {
        rig.youtube.mode = FakeYoutube.Mode.Ok
        val first = hear(Clip(PlayerRig.A, 5_000, 8_000)); until("heard") { first.isCompleted }; assertTrue(first.getCompleted())
        rig.youtube.expireLinks()
        val other = hear(Clip(PlayerRig.A, 40_000, 43_000)); until("heard too", 60_000) { other.isCompleted }; assertTrue(other.getCompleted()); assertEquals(listOf(PlayerRig.A), forgotten)
    }

    @Test fun `from the lesson in the phone - no request`() {
        rig.youtube.mode = FakeYoutube.Mode.Cut
        val file = File(context.cacheDir, "a.m4a")
        FakeYoutube::class.java.getResourceAsStream("/media/a.m4a")!!.use { from -> file.outputStream().use { from.copyTo(it) } }
        val heard = hear(Clip(PlayerRig.A, 20_000, 23_000, LocalFile(Uri.fromFile(file).toString(), 60_000))); until("heard") { heard.isCompleted }
        assertTrue(heard.getCompleted()); assertEquals(1, sounds); assertTrue(rig.youtube.asked.isEmpty())
    }

    @Test fun `a file that is not there any more - a failure, not a crash`() {
        val gone = hear(Clip(PlayerRig.C_, 0, 2_000, LocalFile(Uri.fromFile(File(context.cacheDir, "gone.wav")).toString(), 60_000)))
        until("failed", 60_000) { gone.isCompleted }; assertFalse(gone.getCompleted()); assertTrue("YouTube is not asked in its place", rig.youtube.asked.isEmpty())
    }
}
