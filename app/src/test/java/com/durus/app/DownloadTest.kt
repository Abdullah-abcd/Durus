package com.durus.app

import com.durus.app.player.engine.AudioPick
import com.durus.app.work.DownloadRules
import com.durus.app.work.DownloadRules.Next
import com.durus.app.work.DownloadRules.Queue
import org.junit.Assert.*
import org.junit.Test
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import java.util.Locale

class DownloadTest {
    @Test fun whereToContinue() {
        assertEquals(500, DownloadRules.startAt(500, 1000, 1000))
        assertEquals("another recording", 0, DownloadRules.startAt(500, 1000, 1200))
        assertEquals("too long: damaged", 0, DownloadRules.startAt(1500, 1000, 1000))
        assertEquals(1000, DownloadRules.startAt(1000, 1000, 1000))
        assertEquals(0, DownloadRules.startAt(0, 0, 1000))
        assertEquals("size unknown both times", 700, DownloadRules.startAt(700, -1, -1))
    }

    @Test fun anEmptyPieceIsNotTheEnd() {
        assertEquals(Next.BROKEN, DownloadRules.afterPiece(500, 1000, 0))
        assertEquals(Next.CONTINUE, DownloadRules.afterPiece(500, 1000, 100))
        assertEquals(Next.DONE, DownloadRules.afterPiece(1000, 1000, 100))
        assertEquals(Next.CONTINUE, DownloadRules.afterPiece(500, -1, 100))
        assertEquals(Next.DONE, DownloadRules.afterPiece(500, -1, 0))
        assertEquals(Next.BROKEN, DownloadRules.afterPiece(0, -1, 0))
    }

    @Test fun onlyAWholeFileIsDone() {
        assertTrue(DownloadRules.complete(1000, 1000, 1000)); assertTrue(DownloadRules.complete(null, 1000, 1000))
        assertFalse(DownloadRules.complete(900, 1000, 1000)); assertFalse(DownloadRules.complete(900, 900, 1000))
    }

    @Test fun addingNeverCutsTheRunningOne() {
        assertEquals(Queue.APPEND, DownloadRules.queue(running = true, others = false))
        assertEquals(Queue.KEEP, DownloadRules.queue(running = true, others = true))
        assertEquals(Queue.REPLACE, DownloadRules.queue(running = false, others = true))
    }

    private fun audio(id: String, type: AudioTrackType?, format: MediaFormat, rate: Int, lang: String? = null) =
        AudioStream.Builder().setId(id).setContent("https://x/$id", true).setMediaFormat(format).setAverageBitrate(rate)
            .setAudioTrackType(type).setAudioLocale(lang?.let { Locale(it) }).build()

    @Test fun theScholarsOwnVoice() {
        val dub = audio("dub", AudioTrackType.DUBBED, MediaFormat.M4A, 256, "en")
        val ar = audio("ar", AudioTrackType.ORIGINAL, MediaFormat.M4A, 128, "ar")
        val arBig = audio("arBig", AudioTrackType.ORIGINAL, MediaFormat.WEBMA_OPUS, 160, "ar")
        val all = listOf(dub, arBig, ar)
        assertEquals("ar", AudioPick.forDownload(all)!!.id)
        assertEquals("arBig", AudioPick.forListening(all, null)!!.id)
        assertEquals("dub", AudioPick.forListening(all, "en")!!.id)
        assertEquals("the voice before the format", "arBig", AudioPick.forDownload(listOf(dub, arBig))!!.id)
        assertNull(AudioPick.forDownload(emptyList()))
    }
}
