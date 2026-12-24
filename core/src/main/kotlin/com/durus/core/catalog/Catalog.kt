package com.durus.core.catalog

import com.durus.core.player.PlayableVideo
import com.durus.core.util.Failure
import com.durus.core.util.Outcome

/** Permission to play something. The player accepts nothing else, and only [Catalog] can give one (invariant I5). */
sealed interface Authorized : PlayableVideo {
    override val videoId: String
    override val channelId: String
    override val title: String
    /** 0 when not confirmed. */
    override val durationSec: Int
}

/** A video of a channel of the white list. */
sealed interface AuthorizedVideo : Authorized

/**
 * One extract of a compilation, from [startSec] to [endSec]. Its video may be outside the white list: it plays only here.
 * [channelId] is empty while the file of its channel is not on the phone yet.
 */
sealed interface AuthorizedSegment : Authorized {
    val compilationId: String
    /** Place in the compilation, from 0. */
    val index: Int
    val startSec: Int
    val endSec: Int
    val extract: ExtractId get() = ExtractId(compilationId, index, videoId, startSec, endSec)
}

// Private to this file and behind sealed interfaces: no other code, even in this module, can make one.
private data class ListedVideo(
    override val videoId: String, override val channelId: String, override val title: String, override val durationSec: Int,
) : AuthorizedVideo

private data class ListedSegment(
    override val compilationId: String, override val index: Int, override val videoId: String, override val channelId: String,
    override val startSec: Int, override val endSec: Int, override val title: String, override val durationSec: Int,
) : AuthorizedSegment

/** The catalogue in use: `catalog.db` on the phone, [MemoryCatalog] elsewhere. It holds only what the validator accepted. */
interface CatalogSource {
    suspend fun channel(id: String): Channel?
    /** A video of a channel's file or of `common`; never one of `extra_videos`. */
    suspend fun video(id: String): Video?
    suspend fun compilation(id: String): Compilation?
    suspend fun extraVideo(id: String): Video?
}

class Catalog(private val source: CatalogSource) {
    /** The only way to an [AuthorizedVideo]: the video and its channel must both be in the catalogue. */
    suspend fun authorize(videoId: String): Outcome<AuthorizedVideo> {
        val video = source.video(videoId)?.takeIf { it.id == videoId } ?: return refused("$videoId is not in the catalogue")
        val channel = video.channel?.let { source.channel(it) } ?: return refused("the channel of $videoId is not in the white list")
        return Outcome.Ok(ListedVideo(video.id, channel.id, video.title, video.duration ?: 0))
    }

    /** Extract number [index] of a compilation, whose videos were checked when it was published. */
    suspend fun authorize(compilationId: String, index: Int): Outcome<AuthorizedSegment> {
        val compilation = source.compilation(compilationId) ?: return refused("no compilation $compilationId")
        val s = compilation.segments.getOrNull(index) ?: return refused("compilation $compilationId has no extract $index")
        val video = source.video(s.v) ?: source.extraVideo(s.v)
        val title = s.label ?: s.labelFr ?: video?.title ?: compilation.title ?: compilation.titleFr ?: ""
        return Outcome.Ok(ListedSegment(compilation.id, index, s.v, video?.channel.orEmpty(), s.s, s.e, title, video?.duration ?: 0))
    }

    private fun refused(why: String) = Outcome.Fail(Failure(NOT_ALLOWED, why))

    companion object {
        /** [Failure.kind] of a refusal: the screen says that the video is not in the list. */
        const val NOT_ALLOWED = "not_allowed"
    }
}

/** A whole catalogue in memory, for the server and the tests. Give [add] to the validator as `onChannel`. */
class MemoryCatalog : CatalogSource {
    /** Read by the validator, not accepted yet: nobody sees them. */
    private var arriving = HashMap<String, Video>()
    private var videos = HashMap<String, Video>()
    private var accepted: Validation.Accepted? = null

    fun add(@Suppress("UNUSED_PARAMETER") channelId: String, list: List<Video>) { list.associateByTo(arriving) { it.id } }

    /** Call it after a refusal: what was read is forgotten, the catalogue in use does not change. */
    fun undo() { arriving = HashMap() }

    /** Nothing of a version can be played before this. The version before disappears whole. */
    fun open(catalog: Validation.Accepted) {
        videos = arriving
        arriving = HashMap()
        catalog.common.videos.forEach { videos.putIfAbsent(it.id, it) }
        accepted = catalog
    }

    override suspend fun channel(id: String) = accepted?.common?.channels?.firstOrNull { it.id == id }
    override suspend fun video(id: String) = accepted?.let { videos[id] }
    override suspend fun compilation(id: String) = accepted?.compilations?.compilations?.firstOrNull { it.id == id }
    override suspend fun extraVideo(id: String) = accepted?.compilations?.extraVideos?.firstOrNull { it.id == id }
}
