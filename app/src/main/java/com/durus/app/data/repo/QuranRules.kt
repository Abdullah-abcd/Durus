package com.durus.app.data.repo

import androidx.compose.runtime.Immutable
import com.durus.app.core.AppGraph
import com.durus.app.data.islamic.SurahPick
import com.durus.app.data.islamic.SurahsKnown
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import org.json.JSONObject

/** [key]: his name as the white list writes it; [channels]: the only ones where he is looked for. */
@Immutable data class Reciter(
    val key: String, val name: String, val ar: String?, val channels: Set<String>, /** His face, when the app has one. */ val photo: String? = null,
    /** The surahs found for him when we measured; null: not known. */ val known: Set<Int>? = null,
    /** Whose voice a recitation must be; null: a row of several voices. */ val voice: String? = ar ?: name,
) {
    fun lacks(n: Int) = known != null && n !in known

    fun label(language: String) = if (language == "ar") ar ?: name else name
}

/** The recitation heard last, as the phone kept it. */
data class KeptSurah(val reciter: Reciter, val surah: Int, val item: QueueItem)

/** What both pages of the Qur'an decide the same way. */
object QuranRules {
    /** Reads files: not on the main thread. */
    fun reciter(row: CatalogRepository.Row): Reciter {
        val scholar = AppGraph.scholars.get(row.title)
        val photo = scholar?.photo ?: row.channels.firstOrNull { it.official && it.dedicatedTo == row.title }?.avatar
        val voice = Recitations.voice(row.title)
        // « Ahmad Ibn Tâlib (…) »: what is between brackets is for the search.
        return Reciter(row.title, row.title.substringBefore(" ("), scholar?.nameAr, row.channels.mapNotNullTo(HashSet()) { it.id }, photo, SurahsKnown.of(voice), voice)
    }

    /** Those who have the most surahs first: the whole Qur'an before a part of it. */
    fun ordered(all: List<Reciter>) = all.sortedByDescending { it.known?.size ?: 0 }

    /** The first of [wanted] that is offered, else the one who has the most. */
    fun pick(all: List<Reciter>, vararg wanted: String?): Reciter? =
        wanted.firstNotNullOfOrNull { k -> all.firstOrNull { it.key == k } } ?: ordered(all).firstOrNull()

    /** The surah [n] of [reciter], among the recitations of the phone. */
    fun <T> here(saved: List<T>, reciter: Reciter, n: Int, all: List<Reciter>, item: (T) -> QueueItem): T? =
        SurahPick.longest(saved.filter { item(it).channelId in reciter.channels }, n, reciter.voice, all.mapNotNull { it.ar },
            { item(it).title }, { item(it).channelName }, { item(it).durationSec })

    /** Whom to hear surah [n] from when [reciter] does not have it; null: nobody we know of. */
    fun instead(all: List<Reciter>, reciter: Reciter, n: Int): Reciter? = ordered(all).firstOrNull { it.key != reciter.key && it.known?.contains(n) == true }

    /** [reciter], then [instead] when he has none. [asking]: the second one is being asked. Who answered, and what. */
    suspend fun find(reciter: Reciter, instead: Reciter?, n: Int, search: suspend (Reciter, Int) -> QueueItem?, asking: (Reciter) -> Unit = {}): Pair<Reciter, QueueItem?> {
        search(reciter, n)?.let { return reciter to it }
        if (instead == null) return reciter to null
        asking(instead)
        return instead to search(instead, n)
    }

    /** The imams give sermons on the same channels: only recitations of theirs that are downloaded. */
    fun recitations(downloads: List<Download>, all: List<Reciter>): List<Download> {
        val channels = all.flatMapTo(HashSet()) { it.channels }
        return downloads.filter {
            it.status == Download.Status.DONE && it.channelId in channels && AppGraph.catalog.isRecitation(Video(it.videoId, it.title, it.channelId, "", 0, 0))
        }
    }

    /** [kept]: what [SurahChain.LAST] holds. Null: nothing, or a reciter who is no longer offered. */
    fun recent(kept: String?, all: List<Reciter>): KeptSurah? {
        val (key, item) = kept?.let { outcome("quran_last") { JSONObject(it).let { o -> o.getString("k") to QueueItem.fromJson(o.getJSONObject("i")) } }.orNull() } ?: return null
        val (n, name) = SurahChain.read(key) ?: return null
        val reciter = all.firstOrNull { it.key == name && item.channelId in it.channels } ?: return null
        return KeptSurah(reciter, n, item)
    }
}
