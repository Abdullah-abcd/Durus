package com.durus.core.catalog

/**
 * The name of one extract for the player and its lists, where a lesson has the id of its video: several extracts of a compilation can
 * come from the same lesson, and an extract must never be taken for its lesson (its place, its « déjà vu »). It gives no permission.
 */
data class ExtractId(val compilation: String, /** From 0. */ val index: Int, val video: String, val startSec: Int, val endSec: Int) {
    val seconds: Int get() = endSec - startSec
    override fun toString() = "x:$compilation:$index:$video:$startSec:$endSec"

    companion object {
        private val SHAPE = Regex("x:([^:]+):(\\d{1,4}):([A-Za-z0-9_-]{11}):(\\d{1,6}):(\\d{1,6})")

        /** Null: the id of a video. */
        fun of(id: String): ExtractId? = if (!id.startsWith("x:")) null else SHAPE.matchEntire(id)?.destructured
            ?.let { (c, i, v, s, e) -> ExtractId(c, i.toInt(), v, s.toInt(), e.toInt()) }?.takeIf { it.startSec < it.endSec }

        fun of(compilation: Compilation, index: Int): ExtractId = compilation.segments[index].let { ExtractId(compilation.id, index, it.v, it.s, it.e) }

        /** The video on YouTube behind [id], a lesson or an extract. */
        fun videoOf(id: String): String = of(id)?.video ?: id
    }
}
