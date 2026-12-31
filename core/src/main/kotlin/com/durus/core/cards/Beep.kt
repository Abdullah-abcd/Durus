package com.durus.core.cards

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** The three short sounds of « Sans regarder »: pure sines, each note soft at both ends. [volume]: next to a voice at 1. */
enum class Beep(val volume: Float, private vararg val notes: Note) {
    /** It goes up. */
    GOOD(0.5f, Note(660, 70), Note(880, 90)),
    /** One low, flat note. */
    MISSED(0.35f, Note(330, 200)),
    /** « Reculer »: twice the same. */
    BACK(0.35f, Note(440, 40), Note(0, 40), Note(440, 40));

    private class Note(val hz: Int, val ms: Int)

    val ms: Int get() = notes.sumOf { it.ms }

    /** One channel, 16 bits, [RATE] numbers a second. */
    fun pcm(): ShortArray = notes.flatMap { n ->
        val size = n.ms * RATE / 1000
        val soft = SOFT_MS * RATE / 1000.0
        List(size) { i -> (sin(2 * PI * n.hz * i / RATE) * min(1.0, min(i, size - 1 - i) / soft) * Short.MAX_VALUE * 0.9).roundToInt().toShort() }
    }.toShortArray()

    /** The same as a small WAV file. */
    fun wav(): ByteArray {
        val sound = pcm()
        val out = java.nio.ByteBuffer.allocate(44 + sound.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray()).putInt(36 + sound.size * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            .putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(sound.size * 2)
        sound.forEach(out::putShort)
        return out.array()
    }

    companion object {
        const val RATE = 44_100
        private const val SOFT_MS = 8
    }
}
