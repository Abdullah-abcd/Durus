package com.durus.core.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

class MediaTest {
    private fun video(itag: Int, height: Int, codec: String = "avc1.4d401f", width: Int = height * 16 / 9, fps: Int? = 30, bitrate: Int = height * 1000, ranges: Boolean = true) = VideoTrack(
        itag, "https://r1.googlevideo.com/videoplayback?itag=$itag&expire=1&x=a", codec, if (codec.startsWith("avc")) "video/mp4" else "video/webm", bitrate,
        width, height, fps, ByteRange(0, 739).takeIf { ranges }, ByteRange(740, 2000).takeIf { ranges },
    )

    private fun audio(itag: Int, codec: String = "mp4a.40.2", bitrate: Int = 128_000, language: String? = null, voice: Voice? = null, name: String? = null, evened: Boolean = false) = AudioTrack(
        itag, "https://a/$itag?a=1&b=2", codec, if (codec == "opus") "audio/webm" else "audio/mp4", bitrate, 44100, 2, language, voice, name, evened, ByteRange(0, 700), ByteRange(701, 1500),
    )

    private val h264 = listOf(160 to 144, 133 to 240, 134 to 360, 135 to 480, 136 to 720, 137 to 1080).map { (i, h) -> video(i, h) }
    private val vp9 = listOf(278 to 144, 242 to 240, 243 to 360, 244 to 480, 247 to 720).map { (i, h) -> video(i, h, "vp9") }

    @Test fun h264FirstUpToTheLimit() {
        assertEquals(listOf(160, 133, 134, 135, 136), TrackPicker.pickVideo((vp9 + h264).shuffled(), 720).map { it.itag })
        assertEquals(listOf(160, 133, 134, 135), TrackPicker.pickVideo(vp9 + h264, 480).map { it.itag })
        assertEquals("five at most, the best ones", listOf(133, 134, 135, 136, 137), TrackPicker.pickVideo(h264, 1080).map { it.itag })
    }

    @Test fun neverTwoCodecsTogether() {
        assertEquals(listOf(134), TrackPicker.pickVideo(vp9 + video(134, 360), 720).map { it.itag })
        assertEquals(vp9.map { it.itag }, TrackPicker.pickVideo(vp9 + video(398, 720, "av01.0.05M.08"), 720).map { it.itag })
        assertTrue(TrackPicker.pickVideo(vp9, 720, h264Only = true).isEmpty())
    }

    @Test fun anUprightVideoCountsByItsShortSide() {
        val short = video(136, 1280, width = 720)
        assertEquals(720, short.quality)
        assertEquals(listOf(136), TrackPicker.pickVideo(listOf(short), 720).map { it.itag })
    }

    @Test fun unusableAndRareCases() {
        assertTrue(TrackPicker.pickVideo(listOf(video(134, 360, ranges = false)), 720).isEmpty())
        assertTrue(TrackPicker.pickVideo(emptyList(), 720).isEmpty())
        assertEquals("better a big image than none", listOf(136), TrackPicker.pickVideo(h264.takeLast(2), 360).map { it.itag })
        assertEquals("30 images per second", listOf(136), TrackPicker.pickVideo(listOf(video(298, 720, fps = 60, bitrate = 9_000_000), video(136, 720)), 720).map { it.itag })
    }

    @Test fun theOriginalVoiceNotTheDubbing() {
        val dubbed = audio(140, language = "en", voice = Voice.DUBBED, bitrate = 200_000)
        val original = audio(139, language = "ar", voice = Voice.ORIGINAL, bitrate = 48_000)
        val opus = audio(251, "opus", 160_000, "ar", Voice.ORIGINAL)
        assertEquals(original, TrackPicker.pickAudio(listOf(dubbed, opus, original)))
        assertEquals(opus, TrackPicker.pickAudio(listOf(dubbed, opus)))
        assertEquals(dubbed, TrackPicker.pickAudio(listOf(dubbed, original), "en"))
        assertEquals("no French: the original, not English", original, TrackPicker.pickAudio(listOf(dubbed, original), "fr"))
        assertEquals("the label alone", 1, TrackPicker.pickAudio(listOf(audio(2, language = "en"), audio(1, language = "ar", name = "Arabic original", bitrate = 1000)))?.itag)
        assertEquals("nothing else: better than silence", dubbed, TrackPicker.pickAudio(listOf(dubbed)))
        assertNull(TrackPicker.pickAudio(emptyList()))
    }

    @Test fun plainSoundAndNoDescription() {
        assertEquals(140, TrackPicker.pickAudio(listOf(audio(141, bitrate = 130_000, evened = true), audio(140)))?.itag)
        assertEquals(140, TrackPicker.pickAudio(listOf(audio(9, language = "ar", voice = Voice.DESCRIPTIVE), audio(140, language = "en", voice = Voice.DUBBED)), "ar")?.itag)
    }

    @Test fun menuOfVoices() {
        val list = listOf(audio(1, language = "en-US", voice = Voice.DUBBED), audio(2, language = "ar", voice = Voice.ORIGINAL), audio(3, "opus", language = "ar", voice = Voice.ORIGINAL), audio(4, language = "ar", voice = Voice.DESCRIPTIVE))
        assertEquals(listOf("ar", "en-US"), TrackPicker.voices(list).map { it.language })
        assertTrue(TrackPicker.voices(listOf(audio(140))).isEmpty())
    }

    private fun parse(xml: String): Element = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(xml.byteInputStream()).documentElement
    private fun Element.all(name: String) = getElementsByTagName(name).let { l -> (0 until l.length).map { l.item(it) as Element } }

    @Test fun oneManifestWithAllTheQualities() {
        val picked = TrackPicker.pickVideo(vp9 + h264, 720)
        val mpd = parse(DashManifestBuilder.build(picked, audio(140, language = "ar"), 3_725_040))
        assertEquals("PT3725.040S", mpd.getAttribute("mediaPresentationDuration"))
        val (v, a) = mpd.all("AdaptationSet")
        assertEquals(listOf("160", "133", "134", "135", "136"), v.all("Representation").map { it.getAttribute("id") })
        val r = v.all("Representation")[2]
        assertEquals(listOf("avc1.4d401f", "640", "360", "360000", "30"), listOf("codecs", "width", "height", "bandwidth", "frameRate").map(r::getAttribute))
        assertEquals("the & of the link survives", h264[2].url, r.all("BaseURL").single().textContent)
        assertEquals("740-2000", r.all("SegmentBase").single().getAttribute("indexRange"))
        assertEquals("0-739", r.all("Initialization").single().getAttribute("range"))
        assertEquals("ar", a.getAttribute("lang"))
        assertEquals("44100", a.all("Representation").single().getAttribute("audioSamplingRate"))
    }

    @Test fun twoVoicesNeverShareACacheKey() {
        val list = listOf(audio(140), audio(140, language = "ar", voice = Voice.ORIGINAL, evened = true), audio(140, language = "en", voice = Voice.DUBBED),
            audio(140, language = "fr-FR", voice = Voice.DUBBED), audio(140, language = "ar", voice = Voice.DESCRIPTIVE), audio(140, language = "en"))
        assertEquals(listOf("140", "140-evened", "140-en-dubbed", "140-fr-fr-dubbed", "140-ar-descriptive", "140-en"), list.map { it.key })
        assertEquals("the original keeps the itag alone", "140", audio(140, language = "ar", voice = Voice.ORIGINAL).key)
        assertEquals("140-en-dubbed", parse(DashManifestBuilder.build(emptyList(), list[2], 1000)).all("Representation").single().getAttribute("id"))
    }

    /** The reference that the Android side also reads with Media3's DashManifestParser. */
    @Test fun referenceManifest() = assertEquals(
        javaClass.getResource("/reference.mpd")!!.readText(), DashManifestBuilder.build(TrackPicker.pickVideo(vp9 + h264, 720), audio(140, language = "ar", voice = Voice.ORIGINAL), 3_725_040),
    )

    @Test fun soundAlone() = assertEquals(1, parse(DashManifestBuilder.build(emptyList(), audio(140), 1000)).all("AdaptationSet").size)

    @Test fun numbersDoNotFollowTheLanguageOfThePhone() {
        val before = Locale.getDefault()
        try {
            val expected = DashManifestBuilder.build(h264, audio(140), 61_500)
            listOf("ar-EG-u-nu-arab", "fr-FR", "tr-TR").forEach { Locale.setDefault(Locale.forLanguageTag(it)); assertEquals(expected, DashManifestBuilder.build(h264, audio(140), 61_500)) }
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test fun impossibleManifestsAreRefused() {
        fun refused(block: () -> String) = assertTrue(runCatching(block).exceptionOrNull() is IllegalArgumentException)
        refused { DashManifestBuilder.build(emptyList(), null, 1000) }
        refused { DashManifestBuilder.build(h264, null, 0) }
        refused { DashManifestBuilder.build(h264 + vp9, null, 1000) }
        refused { DashManifestBuilder.build(listOf(video(134, 360, ranges = false)), null, 1000) }
        refused { DashManifestBuilder.build(listOf(h264[0], h264[0]), null, 1000) }
    }
}
