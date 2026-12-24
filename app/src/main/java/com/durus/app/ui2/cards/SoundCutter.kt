@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui2.cards

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.Mp4Muxer
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer

/** The bytes of one sound file, wherever they are. */
interface SoundBytes : AutoCloseable {
    /** From [position]: how many were read, or -1 after the end. Throws [IOException] when they are not here. */
    fun read(position: Long, into: ByteArray, offset: Int, length: Int): Int
    override fun close() = Unit
}

/** The cache of the player, or a file of the phone. A hole in the cache is an [IOException]. */
class SourceBytes(private val factory: DataSource.Factory, private val uri: Uri, private val key: String? = null) : SoundBytes {
    private var open: DataSource? = null
    private var at = -1L

    override fun read(position: Long, into: ByteArray, offset: Int, length: Int): Int {
        if (open == null || at != position) {
            close()
            open = factory.createDataSource().also { it.open(DataSpec.Builder().setUri(uri).setKey(key).setPosition(position).build()) }
            at = position
        }
        val n = open!!.read(into, offset, length)
        if (n == C.RESULT_END_OF_INPUT) return -1
        at += n
        return n
    }

    override fun close() { open?.close(); open = null }
}

/** Only the parts that were asked for and received. */
class ReceivedParts : SoundBytes {
    private val parts = ArrayList<Pair<Long, ByteArray>>()
    fun add(from: Long, bytes: ByteArray) { parts += from to bytes }
    fun has(range: LongRange) = parts.any { (from, b) -> range.first >= from && range.last < from + b.size }

    override fun read(position: Long, into: ByteArray, offset: Int, length: Int): Int {
        val (from, bytes) = parts.firstOrNull { (from, b) -> position in from until from + b.size } ?: return -1
        val n = minOf(length.toLong(), from + bytes.size - position).toInt()
        bytes.copyInto(into, offset, (position - from).toInt(), (position - from).toInt() + n)
        return n
    }
}

/**
 * Takes one sentence out of the sound of a lesson, without decoding it: the very sound of the lesson, in a file of its own.
 * Reads and writes with the classes of Media3; the only thing done here is to keep the pieces between two moments.
 */
class SoundCutter(private val bytes: SoundBytes) {
    private class Piece(val timeUs: Long, val data: ByteArray)

    /** Keeps the pieces of the first sound track, forgets the rest. */
    private class Kept : ExtractorOutput, TrackOutput {
        var map: SeekMap? = null
        var format: Format? = null
        val pieces = ArrayList<Piece>()
        private var mine = -1
        private var waiting = ByteArray(0)
        private val nothing = object : TrackOutput {
            private val sink = ByteArray(8 * 1024)
            override fun format(format: Format) = Unit
            override fun sampleData(input: DataReader, length: Int, allowEndOfInput: Boolean, sampleDataPart: Int): Int = input.read(sink, 0, minOf(length, sink.size)).also { if (it == C.RESULT_END_OF_INPUT && !allowEndOfInput) throw EOFException() }
            override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) = data.skipBytes(length)
            override fun sampleMetadata(timeUs: Long, flags: Int, size: Int, offset: Int, cryptoData: TrackOutput.CryptoData?) = Unit
        }

        override fun track(id: Int, type: Int): TrackOutput {
            if (type != C.TRACK_TYPE_AUDIO || (mine >= 0 && mine != id)) return nothing
            mine = id
            return this
        }
        override fun endTracks() = Unit
        override fun seekMap(seekMap: SeekMap) { if (map?.isSeekable != true) map = seekMap }

        override fun format(format: Format) { this.format = format }
        override fun sampleData(input: DataReader, length: Int, allowEndOfInput: Boolean, sampleDataPart: Int): Int {
            val part = ByteArray(minOf(length, 64 * 1024))
            val n = input.read(part, 0, part.size)
            if (n == C.RESULT_END_OF_INPUT) { if (allowEndOfInput) return n; throw EOFException() }
            waiting += part.copyOf(n)
            return n
        }
        override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) { val part = ByteArray(length); data.readBytes(part, 0, length); waiting += part }
        override fun sampleMetadata(timeUs: Long, flags: Int, size: Int, offset: Int, cryptoData: TrackOutput.CryptoData?) {
            val end = waiting.size - offset
            if (end - size < 0) return // begun before the place we jumped to
            pieces += Piece(timeUs, waiting.copyOfRange(end - size, end))
            waiting = waiting.copyOfRange(end, waiting.size)
        }
        fun jump() { pieces.clear(); waiting = ByteArray(0) }
    }

    private val kept = Kept()
    private var extractor: Extractor? = null
    private var at = 0L
    private val reader = DataReader { into, offset, length -> bytes.read(at, into, offset, length).let { n -> if (n < 0) C.RESULT_END_OF_INPUT else n.also { at += it } } }
    private var input = DefaultExtractorInput(reader, 0, C.LENGTH_UNSET.toLong())
    private val place = PositionHolder()

    private fun goTo(position: Long) { at = position; input = DefaultExtractorInput(reader, position, C.LENGTH_UNSET.toLong()) }

    /** False at the end. */
    private fun step(): Boolean = when (extractor!!.read(input, place)) {
        Extractor.RESULT_SEEK -> { goTo(place.position); true }
        Extractor.RESULT_END_OF_INPUT -> false
        else -> true
    }

    /** Reads the beginning of the file: what it is, and where each moment is. */
    private fun begin() {
        if (extractor != null) return
        val it = DefaultExtractorsFactory().createExtractors().firstOrNull { e -> goTo(0); try { e.sniff(input) } catch (_: EOFException) { false } } ?: throw IOException("unknown kind of sound")
        extractor = it
        goTo(0)
        it.init(kept)
        while (kept.map?.isSeekable != true || kept.format == null) if (!step()) break
        if (kept.map?.isSeekable != true) throw IOException("no table of the moments")
    }

    /** What the sound is, as the player will read it. */
    internal val format: Format? get() { begin(); return kept.format }

    /** The bytes that hold this sentence; the last one is null when it is the end of the file. */
    fun where(startMs: Long, endMs: Long): Pair<Long, Long?> {
        begin()
        val from = kept.map!!.getSeekPoints(startMs * 1000).first
        val to = kept.map!!.getSeekPoints(endMs * 1000)
        return from.position to when {
            to.first.timeUs >= endMs * 1000 && to.first.position > from.position -> to.first.position - 1
            to.second.position > to.first.position -> to.second.position - 1
            else -> null
        }
    }

    /** Writes the sentence in [file]. Returns how long it lasts. */
    fun cut(startMs: Long, endMs: Long, file: File): Long {
        begin()
        val from = kept.map!!.getSeekPoints(startMs * 1000).first
        kept.jump()
        extractor!!.seek(from.position, from.timeUs)
        goTo(from.position)
        while (kept.pieces.lastOrNull().let { it == null || it.timeUs < endMs * 1000 }) if (!step()) break
        val format = kept.format ?: throw IOException("no sound")
        val first = kept.pieces.indexOfLast { it.timeUs <= startMs * 1000 }.coerceAtLeast(0)
        val mine = kept.pieces.drop(first).filter { it.timeUs < endMs * 1000 }
        // What is missing at the end is a cut, unless the lesson itself ends there.
        val end = minOf(endMs * 1000, kept.map!!.durationUs.takeIf { it > 0 } ?: Long.MAX_VALUE)
        if (mine.isEmpty() || mine[0].timeUs > startMs * 1000 + NEAR_US || mine.last().timeUs < end - NEAR_US) throw IOException("a part of the sentence is missing")
        // « Streamable » keeps 400 KB of empty room at the start of each file: twenty times the sentence.
        Mp4Muxer.Builder(FileOutputStream(file)).setAttemptStreamableOutputEnabled(false).build().use { muxer ->
            val track = muxer.addTrack(format)
            for (p in mine) muxer.writeSampleData(track, ByteBuffer.wrap(p.data), BufferInfo(p.timeUs - mine[0].timeUs, p.data.size, C.BUFFER_FLAG_KEY_FRAME))
        }
        return (mine.last().timeUs - mine[0].timeUs) / 1000
    }

    companion object {
        private const val NEAR_US = 250_000L

        /** All of [source] between two places; null [last]: to the end, at most [MOST]. */
        fun fetch(source: DataSource, uri: Uri, first: Long, last: Long?): ByteArray {
            val out = ByteArrayOutputStream()
            try {
                source.open(DataSpec.Builder().setUri(uri).setPosition(first).setLength(if (last == null) MOST else last - first + 1).build())
                val part = ByteArray(16 * 1024)
                while (true) {
                    val n = source.read(part, 0, part.size)
                    if (n == C.RESULT_END_OF_INPUT) break
                    out.write(part, 0, n)
                    if (out.size() > MOST) throw IOException("too much sound for a sentence")
                }
            } finally {
                source.close()
            }
            return out.toByteArray()
        }

        private const val MOST = 4L * 1024 * 1024
    }
}
