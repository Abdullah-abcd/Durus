package com.durus.app.ui2.data

import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.userdb.schema.ProgressRow
import org.json.JSONObject

/*
 * « Sentiers »: a path is one playlist of an official channel of the white list, in the order of the book. It is prepared: the person adds
 * nothing to it. `assets/paths.json` is a picture of those playlists (ids, the titles the channel wrote, lengths); nothing else is in it.
 */

data class PathLesson(val id: String, val title: String, val seconds: Int)

data class LearningPath(
    val id: String, val subject: String, val titleAr: String, val titleFr: String?, val scholar: String, val scholarAr: String,
    val channelId: String, val channelName: String, val playlistId: String, val lessons: List<PathLesson>,
)

fun parsePaths(json: String): List<LearningPath> {
    val all = JSONObject(json).getJSONArray("paths")
    return (0 until all.length()).map { i ->
        val p = all.getJSONObject(i); val l = p.getJSONArray("lessons")
        LearningPath(
            p.getString("id"), p.getString("subject"), p.getString("title_ar"), p.optString("title_fr").ifEmpty { null }, p.getString("scholar"), p.getString("scholar_ar"),
            p.getString("channel_id"), p.getString("channel_name"), p.getString("playlist_id"),
            (0 until l.length()).map { j -> l.getJSONObject(j).let { PathLesson(it.getString("id"), it.getString("title"), it.getInt("seconds")) } },
        )
    }
}

/** Heard to its end once: playing it again (which starts its progress over) does not take that back. */
private val ProgressRow.everDone get() = done || doneAt != null

/** False: [index] is a lesson of a path that is still locked. Any other list: always true. */
fun pathOpens(list: QueueContext, index: Int, progress: Collection<ProgressRow>): Boolean {
    if (!list.key.startsWith(PATH_KEY)) return true
    val id = list.items.getOrNull(index)?.videoId ?: return true
    val heard = progress.filter { it.everDone }.mapTo(HashSet()) { it.videoId }
    val here = list.items.indexOfFirst { it.videoId !in heard }
    return here < 0 || index <= here || id in heard
}

private const val PATH_KEY = "${Learner.BOOK}path:"

/** [LOCKED]: after the lesson of « Tu es ici », and not heard yet. */
enum class PathStepState { DONE, HERE, LOCKED }

/** The path of the person: among those begun and not finished, the one used last. Null: none. */
fun List<PathProgress>.current(): PathProgress? = filter { it.begun && !it.finished }.maxByOrNull { it.lastUsed!! }

/** A path crossed with what the person watched: the progress of each video, as everywhere else in the app. */
class PathProgress(val path: LearningPath, progress: Map<String, ProgressRow>) {
    private val heard = path.lessons.map { progress[it.id]?.everDone == true }
    /** The first lesson not heard to its end; -1: all of them are. */
    val here: Int = heard.indexOf(false)
    val states: List<PathStepState> = heard.mapIndexed { i, done -> if (done) PathStepState.DONE else if (i == here) PathStepState.HERE else PathStepState.LOCKED }
    val done: Int = heard.count { it }
    val total: Int get() = path.lessons.size
    val fraction: Float get() = done.toFloat() / total.coerceAtLeast(1)
    val finished: Boolean get() = here < 0
    /** When a lesson of the path was last watched; null: never. */
    val lastUsed: Long? = path.lessons.mapNotNull { progress[it.id]?.updatedAt }.maxOrNull()
    val begun: Boolean get() = lastUsed != null

    /**
     * What the player receives: the whole path, at [index]. A list that is a book ([Learner.BOOK]), so the next lesson follows after
     * its countdown.
     */
    fun queue(index: Int): QueueContext = QueueContext(
        "$PATH_KEY${path.id}", path.titleAr, path.lessons.map { QueueItem(it.id, it.title, path.channelName, it.seconds.toLong(), path.channelId, 0) }, index,
    )
}
