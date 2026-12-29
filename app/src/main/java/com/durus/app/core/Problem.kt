package com.durus.app.core

/**
 * The detail of a problem report, which goes to a public box: made only of words written here, numbers and class
 * names. Never the message of an exception (Android's network messages name the phone's address).
 */
sealed class Problem(val detail: String) {
    class SearchFailed(e: Throwable) : Problem("search failed: ${e.javaClass.simpleName}")
    class NoSureVideo(videos: Int, channels: Int) : Problem("searches answered, $videos videos of this reciter, none is surely the whole surah; $channels channels")
    data object NoFollowingSurah : Problem("no following surah found")
    /** [reason]: one of the player's short codes; anything else is not copied. */
    class PlaybackBlocked(reason: String?) : Problem(reason.orEmpty().takeIf { CODE.matches(it) } ?: "other")

    private companion object { val CODE = Regex("[A-Za-z_]{1,60}( [A-Za-z_]{1,60})?") }
}
