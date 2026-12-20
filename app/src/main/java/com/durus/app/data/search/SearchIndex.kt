package com.durus.app.data.search

import com.durus.app.data.model.Topic
import com.durus.app.data.model.Video

/**
 * In-memory search over lesson titles. Every word of the query must be found, in any order:
 * exactly, with a small typo, without the Arabic article, or through a topic
 * ("mariage" also finds "الزواج"). Best matches first, then newest.
 */
class SearchIndex(videos: List<Video>) {
    private class Entry(val video: Video, val text: String, val tokens: List<String>)

    private val entries = videos.map { v ->
        val norm = TextNorm.normalize(v.title + " " + v.channelName)
        Entry(v, norm, norm.split(' ').map(TextNorm::stem))
    }

    /** Topic keywords as alternatives for a query word. */
    private val topicWords: List<Pair<Set<String>, List<String>>> = Topic.entries.map { t ->
        val kw = t.keywords.map(TextNorm::normalize)
        kw.flatMap { it.split(' ') }.map(TextNorm::stem).toSet() to kw
    }

    fun search(query: String, limit: Int = 200): List<Video> {
        val words = TextNorm.tokens(query).map(TextNorm::stem).filter { it.length >= 2 }
        if (words.isEmpty()) return emptyList()
        val alternatives = words.map { w ->
            listOf(w) + topicWords.filter { (set, _) -> set.any { TextNorm.closeEnough(it, w) } }.flatMap { it.second }
        }
        return entries.mapNotNull { e ->
            var score = 0
            for (alts in alternatives) {
                val s = alts.maxOf { alt ->
                    when {
                        e.text.contains(alt) -> 2
                        e.tokens.any { TextNorm.closeEnough(it, alt) } -> 1
                        else -> 0
                    }
                }
                if (s == 0) return@mapNotNull null
                score += s
            }
            score to e.video
        }.sortedWith(compareByDescending<Pair<Int, Video>> { it.first }.thenByDescending { it.second.publishedAt })
            .take(limit).map { it.second }
    }
}
