package com.durus.app.ui2.data

import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.core.catalog.Compilation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.withTimeoutOrNull

/* The compilations, as the screens and the player speak of them. */

/** The key of a list that is a compilation: « comp:arabe-1 ». */
const val COMPILATION_KEY = "comp:"
fun QueueContext.compilationId(): String? = key.takeIf { it.startsWith(COMPILATION_KEY) }?.removePrefix(COMPILATION_KEY)

fun Compilation.info() = CompilationInfo(
    id, titleFr ?: title, titleEn, titleAr, subject, keywords, segments.size, segments.sumOf { it.e - it.s }, segments.firstOrNull()?.v,
)

/**
 * The whole lesson of an extract, when the catalogue allows it: known there, or from one of its channels. Null: it plays only in its
 * compilation, and nothing on the screen speaks of it. [words]: its title when the catalogue does not have it.
 */
suspend fun Study.wholeLesson(w: Crossed, video: String, channel: String?, words: String): QueueItem? {
    val lesson = w.lessons.byId(listOf(video)).firstOrNull()
    val title = if (lesson == null) null else w.lessons.titles(listOf(video))[video]
    val home = w.shelf.channels[lesson?.channel ?: channel ?: return null] ?: return null
    return QueueItem(video, title?.title ?: words, home.name, (title?.durationSec ?: 0).toLong(), home.id, (title?.publishedSec ?: 0) * 1000)
}

/** For the player, that can be open while Explorer was never read. */
suspend fun Study.wholeLesson(video: String, channel: String?, words: String): QueueItem? =
    withTimeoutOrNull(20_000) { world.filterIsInstance<Load.Ready>().first() }?.let { wholeLesson(it.world, video, channel, words) }
