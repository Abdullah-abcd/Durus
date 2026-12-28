package com.durus.app.player2

import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.test.core.app.ApplicationProvider
import com.durus.core.media.AudioTrack
import com.durus.core.media.ByteRange
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Media3 keeps one second ahead for what it takes for a file of the phone: a lesson of YouTube must not look like one. */
@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ManifestAddressTest {
    @Test fun `a lesson from YouTube is loaded ahead like any stream`() {
        val sound = AudioTrack(
            140, "https://a/videoplayback?itag=140", "mp4a.40.2", "audio/mp4", 128_000, 44_100, 2, null, null, null, false,
            ByteRange(0, 700), ByteRange(701, 900),
        )
        val sources = MediaSources(ApplicationProvider.getApplicationContext(), lazy { error("not opened") }, ReceivedBytes())
        val source = sources.create(AdaptiveMedia("v", emptyList(), listOf(sound), 60_000, null), MediaItem.Builder().setMediaId("1:v").build(), null)
        val scheme = source.mediaItem.localConfiguration!!.uri.scheme.orEmpty()
        assertFalse("taken for a file of the phone", scheme.isEmpty() || scheme in DefaultLoadControl.LOCAL_PLAYBACK_SCHEMES)
    }
}
