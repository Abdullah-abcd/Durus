package com.durus.app.ui2.cards

import com.durus.app.core.BoundedMap
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import com.durus.core.words.Cue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The Arabic subtitles of a lesson, and what they mean. */
interface LessonText {
    sealed interface Answer {
        data class Found(val cues: List<Cue>) : Answer
        /** This lesson has no Arabic text. */
        data object None : Answer
        /** It may have some: nothing could be read. */
        data object Unreachable : Answer
    }
    /** [byPerson]: from subtitles written by somebody, not by a machine. */
    data class Translation(val text: String, val byPerson: Boolean)

    suspend fun arabic(videoId: String): Answer
    /** [lang]: "fr" or "en". Null: not possible now. */
    suspend fun translate(videoId: String, text: String, startMs: Long, endMs: Long, lang: String): Translation?
}

/** From the lesson saved on the phone, else from YouTube, with the same sources as the subtitles of the player. */
class SubtitledLesson(
    private val from: Source, private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Each text that was read, once; null: YouTube answered, without Arabic text. */
    private val read: suspend (videoId: String, cues: List<Cue>?) -> Unit = { _, _ -> },
) : LessonText {
    /** Blocking functions, called away from the main thread. */
    interface Source {
        class Track(val lang: String, val auto: Boolean, val original: Boolean, val read: () -> List<Cue>)
        /** The subtitles saved with the lesson; null: none. */
        fun saved(videoId: String): List<Cue>?
        /** Throws, or gives an empty list, when YouTube did not answer or when there are none: YouTube does not say which. */
        fun tracks(videoId: String): List<Track>
        fun translate(text: String, lang: String): String?
        suspend fun seen(videoId: String, tracks: List<Track>) {}
        fun online(): Boolean = true
    }

    private val texts = BoundedMap<String, List<Cue>>(4)
    private val people = BoundedMap<String, List<Cue>>(4)

    override suspend fun arabic(videoId: String): LessonText.Answer = withContext(io) {
        texts[videoId]?.let { return@withContext LessonText.Answer.Found(it) }
        val saved = outcome("saved_subs") { from.saved(videoId) }
        val cues = (saved as? Outcome.Ok)?.value?.takeIf(::isArabic) ?: run {
            if (!from.online()) return@withContext if ((saved as? Outcome.Ok)?.value != null) LessonText.Answer.None else LessonText.Answer.Unreachable
            when (val got = outcome("card_subs") { from.tracks(videoId).also { from.seen(videoId, it) }.arabic()?.read() }) {
                is Outcome.Ok -> got.value?.takeIf(::isArabic) ?: run { read(videoId, null); return@withContext LessonText.Answer.None }
                is Outcome.Fail -> return@withContext LessonText.Answer.Unreachable
            }
        }
        texts[videoId] = cues
        read(videoId, cues)
        LessonText.Answer.Found(cues)
    }

    private fun List<Source.Track>.arabic() = filter { it.lang == "ar" }.let { ar -> ar.firstOrNull { !it.auto } ?: ar.firstOrNull() }

    override suspend fun translate(videoId: String, text: String, startMs: Long, endMs: Long, lang: String): LessonText.Translation? = withContext(io) {
        if (!from.online()) return@withContext null
        val written = people["$videoId/$lang"] ?: outcome("card_people") {
            from.tracks(videoId).firstOrNull { !it.auto && it.lang == lang }?.read().orEmpty()
        }.let { if (it is Outcome.Ok) it.value else emptyList() }.also { people["$videoId/$lang"] = it }
        // A line belongs to the sentence when its middle is inside: its neighbours are about something else.
        val lines = written.filter { (it.startMs + it.endMs) / 2 in startMs..endMs }.joinToString(" ") { it.text.replace('\n', ' ').trim() }.trim()
        if (lines.isNotEmpty()) return@withContext LessonText.Translation(lines, byPerson = true)
        when (val got = outcome("card_translate") { from.translate(text, lang) }) {
            is Outcome.Ok -> got.value?.trim()?.takeIf { it.isNotEmpty() && it != text }?.let { LessonText.Translation(it, byPerson = false) }
            is Outcome.Fail -> null
        }
    }

    /** More Arabic letters than others, whatever the label of the track says. */
    private fun isArabic(cues: List<Cue>): Boolean {
        val letters = cues.asSequence().take(60).flatMap { it.text.asSequence() }.filter { it.isLetter() }.toList()
        return letters.isNotEmpty() && letters.count { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.ARABIC } * 2 > letters.size
    }
}
