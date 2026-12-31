@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player2

import android.app.Application
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.test.core.app.ApplicationProvider
import com.durus.app.player2.PlayerRig.Companion.A
import com.durus.app.player2.PlayerRig.Companion.B
import com.durus.core.player.BlockReason
import com.durus.core.player.Effect
import com.durus.core.player.NetState
import com.durus.core.player.PauseBy
import com.durus.core.player.PlayerView.Status
import com.durus.core.player.QueueKind
import com.durus.core.player.Visibility
import com.durus.testing.FakeYoutube
import com.durus.testing.FakeYoutube.Mode
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Trials P1 to P5 and G1 (docs/refonte/ARCHITECTURE.md §9), as far as they go without a phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PlayerTrialsTest {
    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var rig: PlayerRig

    @Before fun open() { rig = PlayerRig(context) }
    @After fun close() = rig.close()

    private fun another(local: Map<String, LocalFile>): PlayerRig { rig.close(); rig = PlayerRig(context, local); return rig }

    // ---- P1: the end with the screen off ----

    @Test fun `P1 screen off, the next lesson starts at the end without a gap`() = with(rig) {
        startService(); play(A, B, kind = QueueKind.Book)
        untilPlaying(A)
        controller.visibility(Visibility.Background)
        until("B is in the player before the end of A") { exo!!.mediaItemCount == 2 }
        assertEquals("the picture is not downloaded for nobody", true, C.TRACK_TYPE_VIDEO in exo!!.trackSelectionParameters.disabledTrackTypes)
        untilPlaying(B, 70_000)
        assertEquals(Player.STATE_READY, exo!!.playbackState)
        assertEquals(60_000L, saved[A]!!.posMs)
        assertEquals(1, exo!!.mediaItemCount)
        pass(5_000)
        assertTrue("B moves", position > 3_000)
        assertNull(errors.firstOrNull())
    }

    @Test fun `P1 on screen, a countdown that can be cancelled`() = with(rig) {
        startService(); play(A, B, kind = QueueKind.Book, startAtMs = 50_000)
        until("the end") { status == Status.Ended }
        assertTrue(view.countdownEndsAt != null)
        controller.cancelCountdown(); pass(12_000)
        assertEquals(Status.Ended, status)
    }

    // ---- P2: the network goes and comes back ----

    @Test fun `P2 plane during the lesson, it goes on alone`() = with(rig) {
        youtube.mode = Mode.Slow // so that a part of the lesson is still to come
        startService(); play(A)
        untilPlaying(A, 60_000); pass(3_000)
        youtube.mode = Mode.Cut; controller.network(NetState(validated = false))
        until("no more sound", 90_000) { exo?.isPlaying != true }
        val place = controller.position.value!!.posMs
        pass(20_000)
        youtube.mode = Mode.Ok; pass(NetWatch.SETTLE_MS); controller.network(NetState(validated = true))
        val waited = untilPlaying(A)
        assertTrue("$waited ms", waited <= 15_000)
        assertTrue("from $place to $position", position in (place - 3_500)..(place + 8_000))
        assertTrue("nobody had to touch anything", view.wantPlay)
    }

    @Test fun `P2 opened without network, it starts when it is back`() = with(rig) {
        youtube.mode = Mode.Cut; controller.network(NetState(validated = false))
        startService(); play(A)
        until("waits") { status == Status.WaitingNetwork }
        pass(60_000)
        assertEquals(Status.WaitingNetwork, status)
        youtube.mode = Mode.Ok; controller.network(NetState(validated = true))
        untilPlaying(A, 10_000); Unit
    }

    @Test fun `answers with nothing inside are a bad network, not a broken player`() = with(rig) {
        youtube.mode = Mode.Empty
        startService(); play(A)
        pass(3_000)
        assertTrue("$status", status != Status.Blocked)
        youtube.mode = Mode.Ok
        untilPlaying(A, 40_000)
        assertTrue("not in the official player", exo?.isPlaying == true)
    }

    // ---- P3: Android takes the service away ----

    @Test fun `P3 service killed in pause, play goes on 3 s before`() = with(rig) {
        startService(); play(A, startAtMs = 20_000)
        untilPlaying(A); pass(10_000)
        controller.player.value!!.pause()
        until("paused") { status == Status.Paused }
        killService(); pass(1_000)
        val place = controller.position.value!!.posMs
        assertTrue("$place", place in 29_500..31_500); assertTrue("a second at most is lost", place - saved[A]!!.posMs in 0..1_000)
        controller.toggle(); pass(200)
        assertEquals("the service is asked for", 1, askedForService)
        startService()
        untilPlaying(A)
        assertTrue("from $place to $position", position in (place - 3_100)..place)
    }

    @Test fun `P3 the service never comes, paused at the same place and not a spinner without end`() = with(rig) {
        play(A, startAtMs = 20_000)
        until("asked") { askedForService == 1 }
        until("given up", 12_000) { status == Status.Paused }
        startService(); controller.toggle()
        untilPlaying(A)
        assertTrue("$position", position in 17_000..24_000)
    }

    @Test fun `P3 app killed, the list comes back paused and starts nothing alone`() = with(rig) {
        startService(); play(A, B, kind = QueueKind.Book, startAtMs = 30_000)
        untilPlaying(A); controller.toggle(); until("paused") { status == Status.Paused }
        val session = controller.playerState.value.session()!!
        val place = saved[A]!!
        val kept = saved.toMap()

        val again = another(emptyMap())
        with(again) {
            saved.putAll(kept)
            controller.restore(session.queue as List<com.durus.core.catalog.AuthorizedVideo>, session.index, session.kind, session.lastPlayId, session.speed)
            startService(); pass(3_000)
            assertEquals(Status.Paused, status); assertEquals(PauseBy.Restored, view.pausedBy)
            assertEquals("no request before the person wants something", emptyList<String>(), youtube.asked)
            assertEquals(place.posMs, controller.player.value!!.currentPosition)
            controller.player.value!!.play()
            untilPlaying(A)
            assertTrue("$position", position in (place.posMs - 3_100)..place.posMs + 500)
        }
    }

    // ---- P5: lessons on the phone ----

    private fun onPhone(id: String): LocalFile {
        val file = File(context.cacheDir, "$id.m4a")
        FakeYoutube::class.java.getResourceAsStream("/media/a.m4a")!!.use { from -> file.outputStream().use { from.copyTo(it) } }
        return LocalFile(Uri.fromFile(file).toString(), 60_000)
    }

    @Test fun `P5 a downloaded lesson plays without network and asks nothing`() = with(another(mapOf(A to onPhone(A)))) {
        youtube.mode = Mode.Cut; controller.network(NetState(validated = false))
        startService(); play(A)
        untilPlaying(A, 3_000); pass(5_000)
        assertTrue(position > 3_000); assertEquals(emptyList<String>(), youtube.asked)
    }

    @Test fun `P5 its file was deleted, it plays from the network at the same place`() {
        val file = onPhone(A)
        with(another(mapOf(A to file))) {
            File(Uri.parse(file.uri).path!!).delete()
            startService(); play(A, startAtMs = 25_000)
            untilPlaying(A)
            assertTrue("$position", position in 21_000..28_000); assertEquals(listOf("visitor", "player $A"), youtube.asked)
        }
    }

    // ---- the title of the notification ----

    @Test fun `a title translated later changes the notification, the lessons play on`() = with(rig) {
        startService(); play(A, B, kind = QueueKind.Book)
        untilPlaying(A); controller.visibility(Visibility.Background)
        until("B is in the player before the end of A") { exo!!.mediaItemCount == 2 }
        assertEquals(A, exo!!.mediaMetadata.title.toString())
        val asked = youtube.asked.size; val at = position
        name = { "titre $it" }; controller.media3.renamed()
        assertEquals("not even a stop", Player.STATE_READY, exo!!.playbackState)
        pass(500); assertEquals("titre $A", exo!!.mediaMetadata.title.toString())
        assertTrue("$at $position", position in at..at + 2_000 && exo!!.isPlaying); assertEquals(asked, youtube.asked.size)
        untilPlaying(B, 70_000)
        assertEquals("titre $B", exo!!.mediaMetadata.title.toString()); assertEquals(60_000L, saved[A]!!.posMs)
        assertNull(errors.firstOrNull())
    }

    @Test fun `a file of the phone gets its new title without a stop`() = with(another(mapOf(A to onPhone(A)))) {
        startService(); play(A); untilPlaying(A, 3_000); pass(5_000)
        name = { "titre" }; controller.media3.renamed()
        assertEquals(Player.STATE_READY, exo!!.playbackState); pass(1_000)
        assertEquals("titre", exo!!.mediaMetadata.title.toString()); assertTrue("$position", position > 5_000)
    }

    // ---- G1: how many times YouTube is asked ----

    @Test fun `G1 two requests for a lesson, none to play it again`() = with(rig) {
        startService(); play(A)
        untilPlaying(A); pass(5_000)
        assertEquals(listOf("visitor", "player $A"), youtube.asked)
        play(A, startAtMs = 0); pass(500); untilPlaying(A)
        controller.setMaxQuality(144); controller.seekTo(40_000); pass(1_000); untilPlaying(A)
        assertEquals("known links serve again", 2, youtube.asked.size)
    }

    @Test fun `G1 changing one's mind does not ask twice at once`() = with(rig) {
        startService(); play(A); play(B)
        untilPlaying(B); pass(1_000)
        assertTrue(youtube.asked.toString(), youtube.asked.size <= 4 && youtube.asked.last() == "player $B")
    }

    // ---- Failures of YouTube ----

    @Test fun `expired links are replaced without a word`() = with(rig) {
        startService(); play(A); untilPlaying(A); pass(2_000)
        youtube.expireLinks(); play(B); untilPlaying(B)
        assertEquals("a lesson asked for after gets new links", 4, youtube.asked.size)
        youtube.expireLinks(); engine.forget(A); play(A); untilPlaying(A)
        assertTrue(app.isEmpty())
    }

    @Test fun `links that die at the first byte`() = with(rig) {
        startService()
        play(A); until("links known") { "player $A" in youtube.asked }
        youtube.expireLinks()
        untilPlaying(A)
        assertTrue(youtube.asked.toString(), youtube.asked.count { it == "player $A" } in 1..2)
    }

    @Test fun `bot, the official player takes over, then Blocked with ways out`() = with(rig) {
        youtube.mode = Mode.Bot
        startService(); play(A)
        until("official player", 15_000) { controller.official.shown.value?.videoId == A }
        assertEquals(Status.Embed, status)
        assertTrue("the gate is closed", gate.closedUntil != null)
        val asked = youtube.asked.size
        pass(4_000)
        assertFalse("no screen shows it: paused", view.wantPlay)
        controller.official.attach { }
        controller.official.failed(com.durus.core.player.FailureClass.Unknown); pass(500)
        assertEquals(Status.Blocked, status); assertTrue(view.exits.isNotEmpty()); assertNull(controller.official.shown.value)
        assertEquals("nothing more is asked while it is closed", asked, youtube.asked.size)
    }

    @Test fun `bot with the screen off, a notification`() = with(rig) {
        youtube.mode = Mode.Bot; controller.visibility(Visibility.Background)
        startService(); play(A)
        until("blocked", 15_000) { status == Status.Blocked }
        assertEquals(BlockReason.BotCheck, view.reason); assertTrue(app.any { it is Effect.Notify })
    }

    @Test fun `a removed video is said, and the next one plays`() = with(rig) {
        youtube.modes[A] = Mode.Gone
        startService(); play(A, B)
        until("blocked", 15_000) { status == Status.Blocked }
        assertEquals(BlockReason.Gone, view.reason); assertTrue(app.any { it is Effect.MarkUnplayable })
        untilPlaying(B); Unit
    }

    @Test fun `files that stop coming are noticed in time`() = with(rig) {
        youtube.mode = Mode.Stall
        startService(); play(A)
        until("prepared") { status == Status.Buffering }
        val noticed = until("noticed") { app.any { it is Effect.Report && it.metric == "stall" } }
        assertTrue("$noticed ms", noticed <= 15_000)
        youtube.mode = Mode.Ok
        untilPlaying(A, 40_000); Unit
    }

    // ---- The phone around ----

    @Test fun `headphones pulled out, then play`() = with(rig) {
        startService(); play(A); untilPlaying(A)
        context.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        until("paused") { status == Status.Paused }
        assertEquals(PauseBy.Noisy, view.pausedBy); assertFalse(exo!!.playWhenReady)
        controller.player.value!!.play(); untilPlaying(A); Unit
    }

    @Test fun `a phone call, then the lesson goes on`() = with(rig) {
        startService(); play(A); untilPlaying(A)
        val audio = shadowOf(context.getSystemService(AudioManager::class.java))
        val request = audio.lastAudioFocusRequest!!
        val listener = request.listener ?: android.media.AudioFocusRequest::class.java.getDeclaredMethod("getOnAudioFocusChangeListener")
            .invoke(request.audioFocusRequest) as AudioManager.OnAudioFocusChangeListener
        fun focus(change: Int) = listener.onAudioFocusChange(change)
        focus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        until("silent") { status == Status.Paused && !exo!!.isPlaying }
        assertEquals(PauseBy.Focus, view.pausedBy)
        pass(60_000); assertEquals(Status.Paused, status)
        focus(AudioManager.AUDIOFOCUS_GAIN)
        untilPlaying(A, 5_000)
        // The same, but the person pauses during the call.
        focus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT); until("silent") { status == Status.Paused }
        controller.player.value!!.pause(); pass(300)
        focus(AudioManager.AUDIOFOCUS_GAIN); pass(3_000)
        assertEquals(Status.Paused, status); assertFalse(exo!!.isPlaying)
    }

    @Test fun `a new lesson while another plays`() = with(rig) {
        startService(); play(A); untilPlaying(A); pass(6_000)
        youtube.modes[B] = Mode.Gone; controller.visibility(Visibility.Foreground); play(B)
        until("blocked") { status == Status.Blocked }
        assertTrue("the place of A is kept", saved[A]!!.posMs > 4_000)
        youtube.modes.clear(); play(A); untilPlaying(A)
        assertTrue("$position", position > 1_000)
    }

    // ---- Compilations: extracts end to end ----

    @Test fun `extracts play one after the other, each from its own place to its own end`() = with(rig) {
        val ids = extracts.segments.indices.map { com.durus.core.catalog.ExtractId.of(extracts, it).toString() }
        startService(); controller.visibility(Visibility.Foreground)
        controller.play(extract(0), extracts.segments.indices.map(::extract), kind = QueueKind.Extracts)
        untilPlaying(ids[0]); assertEquals(6_000L, exo!!.duration); assertTrue("starts at its own 0, was $position", position < 3_000)
        val first = until("the second one, of the same lesson", 12_000) { view.video?.videoId == ids[1] && exo?.isPlaying == true }
        assertTrue("$first", first < 9_000); assertEquals(5_000L, exo!!.duration); assertTrue(position < 3_000)
        controller.visibility(Visibility.Background) // the screen goes off
        until("the third, of another lesson", 12_000) { view.video?.videoId == ids[2] && exo?.isPlaying == true }; assertEquals(7_000L, exo!!.duration)
        until("the end", 15_000) { status == Status.Ended }
        assertTrue("nothing is asked for twice: ${youtube.asked}", errors.isEmpty())
    }

    @Test fun `inside an extract, forward and back do not leave it`() = with(rig) {
        startService(); val id = com.durus.core.catalog.ExtractId.of(extracts, 1).toString()
        controller.play(extract(1)); untilPlaying(id)
        controller.seekTo(3_000); pass(500); assertTrue("$position", position in 2_900..4_900)
        controller.seekTo(0); pass(500); assertTrue("$position", position < 2_000)
    }

    @Test fun `an extract of a downloaded lesson plays without network`() = with(another(mapOf(A to onPhone(A)))) {
        controller.network(NetState(validated = false, metered = false)); startService()
        controller.play(extract(0)); untilPlaying(com.durus.core.catalog.ExtractId.of(extracts, 0).toString()); assertEquals(6_000L, exo!!.duration); assertTrue(youtube.asked.isEmpty())
    }
}
