package com.durus.app

import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.player2.Pip
import com.durus.app.player.Playback.UiState
import org.junit.Assert.*
import org.junit.Test

class PipTest {
    @Test fun ratioStaysInsideAndroidLimits() {
        assertEquals(16 to 9, Pip.ratio(0, 0))
        assertEquals(1280 to 720, Pip.ratio(1280, 720))
        assertEquals(720 to 1280, Pip.ratio(720, 1280))
        assertEquals(239 to 100, Pip.ratio(3000, 1000))
        assertEquals(100 to 239, Pip.ratio(1000, 3000))
    }

    private fun queue(key: String, vararg ids: String) =
        QueueContext(key, key, ids.map { QueueItem(it, it, "") })

    private fun wanted(state: UiState, allowed: Boolean = true, audio: Boolean = false, player: Boolean = false, clips: Boolean = false, going: Boolean = false) =
        Pip.wanted(state, allowed, audio, player, clips, going)

    @Test fun windowOnlyForAMovingPicture() {
        val lesson = queue("lesson", "a", "b")
        val on = UiState(context = lesson, playing = lesson, isPlaying = true)
        assertTrue(wanted(on, player = true))
        assertFalse("paused", wanted(on.copy(isPlaying = false), player = true))
        assertFalse("setting off", wanted(on, allowed = false, player = true))
        assertFalse("sound only", wanted(on, audio = true, player = true))
        assertFalse("another page of the app", wanted(on))
        assertFalse("error", wanted(on.copy(error = "x"), player = true))
        assertFalse("nothing", wanted(UiState(), player = true, clips = true))
        // Another video was opened and is still loading: the old one is not what the screen shows.
        assertFalse(wanted(on.copy(context = queue("other", "z")), player = true))
    }

    @Test fun windowAlsoWhileWaiting() {
        val lesson = queue("lesson", "a", "b")
        val slow = UiState(context = lesson, playing = lesson, buffering = true)
        assertTrue("slow network", wanted(slow, player = true, going = true))
        assertTrue("network cut", wanted(slow.copy(buffering = false, waitingNetwork = true), player = true, going = true))
        assertFalse("paused while it loads", wanted(slow, player = true))
        assertTrue("next lesson loading", wanted(UiState(context = lesson.copy(index = 1), playing = lesson, loading = true), player = true, going = true))
        assertFalse("loading, but on another page", wanted(UiState(context = lesson, loading = true), going = true))
        assertFalse("paused while it loads", wanted(UiState(context = lesson, loading = true), player = true, going = false))
        assertFalse("ended", wanted(UiState(context = lesson, playing = lesson, ended = true), player = true, going = true))
    }

    @Test fun clipOnlyFromTheClipsPage() {
        val clip = queue(LibraryRepository.SHORTS, "c")
        val on = UiState(context = clip, playing = clip, isPlaying = true)
        assertTrue(wanted(on, clips = true))
        assertFalse(wanted(on, player = true))
        assertFalse(wanted(on))
    }
}
