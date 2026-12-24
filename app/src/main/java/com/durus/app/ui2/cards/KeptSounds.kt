package com.durus.app.ui2.cards

import android.net.Uri
import com.durus.app.core.orReport
import com.durus.app.player2.LocalFile
import com.durus.core.cards.Card
import com.durus.core.cards.CardFace
import com.durus.core.cards.CardState
import com.durus.core.util.Clock
import com.durus.core.util.Outcome
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The sound of one lesson, asked for on the internet, a part at a time. */
interface OnlineSound {
    /** The first bytes of the file: what it is and where each moment is. Null: not told, so the lesson cannot be cut. */
    val head: LongRange?
    suspend fun fetch(first: Long, last: Long?): ByteArray
}

/** Finds the sound of a lesson on the internet, by the same way as the player and the downloads. */
fun interface LessonSounds {
    sealed interface Answer {
        class Here(val sound: OnlineSound) : Answer
        /** YouTube refused. Everything stops: nobody insists, nobody hides. */
        data object Refused : Answer
        /** YouTube refused the bytes of this lesson (403). It is left; the same answer for another lesson is [Refused]. */
        data object Denied : Answer
        /** No internet, or no more room for today: later. */
        data object NotNow : Answer
        /** The app may not play this lesson: it is left alone, and it is not a failure. */
        data object NotListed : Answer
        /** This lesson cannot be read this way. */
        data object Failed : Answer
    }
    suspend fun find(videoId: String): Answer
    /** What a failure of [OnlineSound.fetch] means. */
    fun why(error: Throwable): Answer = Answer.NotNow
}

/** What Réglages can say. [waiting]: sentences whose sound is still to come; they play in the lesson meanwhile. */
data class SoundsUi(
    val kept: Int = 0, val waiting: Int = 0, val bytes: Long = 0,
    /** YouTube refused: nothing is asked before this moment. */
    val pausedUntil: Long? = null,
    /** The room given to the sounds is taken. */
    val full: Boolean = false,
)

/**
 * The sound of each sentence, kept in the phone (choice of the owner, for the family): only the few seconds of the card, never the
 * lesson. They come first from what the phone already holds, else with one request for each sentence. What is kept is never asked
 * for again. It is in [dir], in no backup and in no copy that is shared, and leaves with the card.
 */
class KeptSounds(
    private val dir: File,
    /** The sound of this lesson that is already in the phone, the best first: no request. */
    private val inPhone: suspend (videoId: String) -> List<SoundBytes>,
    private val online: LessonSounds,
    private val clock: Clock = Clock.System,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val most: Long = MOST_BYTES,
    private val free: () -> Long = { dir.also { it.mkdirs() }.usableSpace },
) : ClipSource {
    private data class Passage(val videoId: String, val startMs: Long, val endMs: Long) { val name = "${videoId}_${startMs}_$endMs" }
    private val Card.passage get() = Passage(videoId, startMs, endMs)
    private val Card.spoken get() = face == CardFace.SENTENCE && ID.matches(videoId) && startMs >= 0 && endMs - startMs in 1..LONGEST_MS
    private val Card.learned get() = state == CardState.KNOWN || state == CardState.SUSPENDED

    /** [bad]: a sound was made, and the player could not read it. */
    @Serializable private data class Try(val times: Int, val next: Long, val bad: Boolean = false)
    /**
     * [step]: how many refusals one after the other. [seen]: the last time that the clock of the phone gave. [late]: the lessons that
     * failed or stopped the work, the oldest first: they come after all the others. [denied]: the last lesson that got a 403, while no
     * sound was received since. [asked]: the sounds that a work has already had to make.
     */
    @Serializable private data class Memory(
        val step: Int = 0, val until: Long = 0, val tries: Map<String, Try> = emptyMap(), val seen: Long = 0,
        val late: List<String> = emptyList(), val denied: String? = null, val asked: Set<String> = emptySet(),
    ) {
        /** The clock was put back: what was left to wait is still left, no more. And never more than a week from now. */
        fun at(now: Long): Memory {
            val back = if (seen > now) seen - now else 0
            fun fix(t: Long) = minOf(t - back, now + LONGEST_PAUSE)
            return copy(until = fix(until), tries = if (tries.values.any { it.next != fix(it.next) }) tries.mapValues { (_, t) -> t.copy(next = fix(t.next)) } else tries, seen = now)
        }
    }
    private val notes = File(dir, "notes.json")
    private var memory: Memory? = null
    /** Short, unlike [one]: a sound that cannot be read must not wait for the work that goes on behind. */
    private val notesLock = Any()
    private fun remembered(): Memory = synchronized(notesLock) {
        (memory ?: outcome("sound_notes") { if (notes.exists()) JSON.decodeFromString(Memory.serializer(), notes.readText()) else Memory() }.orNull() ?: Memory()).at(clock.now()).also { memory = it }
    }
    private fun remember(change: (Memory) -> Memory) = synchronized(notesLock) {
        val m = change(remembered()).also { memory = it }
        outcome("sound_notes") { dir.mkdirs(); File(dir, "notes.part").let { it.writeText(JSON.encodeToString(Memory.serializer(), m)); check(it.renameTo(notes)) } }.orReport()
        Unit
    }

    private val _state = MutableStateFlow(SoundsUi())
    val state: StateFlow<SoundsUi> = _state
    /** One lesson at a time. Left between two lessons, so that nobody waits for all of them. */
    private val one = Mutex()
    /** One work of the internet at a time; the sounds of deleted cards leave after it. */
    private val behind = Mutex()

    private fun file(p: Passage) = File(dir, p.name + END)
    private fun files(): List<File> = dir.listFiles { f -> f.name.endsWith(END) }.orEmpty().toList()

    // ---- hearing ----

    override suspend fun find(card: Card, online: Boolean): Clip? = withContext(io) {
        if (!card.spoken) return@withContext null
        val f = file(card.passage)
        if (f.length() > 0) Clip(card.videoId, 0, card.endMs - card.startMs, LocalFile(Uri.fromFile(f).toString(), card.endMs - card.startMs)) else null
    }

    override suspend fun broken(card: Card, clip: Clip): Boolean = withContext(io) {
        val f = file(card.passage)
        if (clip.file?.uri != Uri.fromFile(f).toString()) return@withContext false
        // Counted as a failure: a phone that plays nothing must not ask for ever. Already gone: nobody's fault.
        if (f.delete()) failed(card.passage, bad = true)
        true
    }

    /** Only now is a sound known to be good: received is not enough, a phone may be unable to play it. */
    override suspend fun heard(card: Card, clip: Clip) = withContext(io) {
        val p = card.passage
        if (clip.file?.uri == Uri.fromFile(file(p)).toString() && p.name in remembered().tries) remember { it.copy(tries = it.tries - p.name) }
    }

    // ---- keeping ----

    enum class End { DONE, LATER }

    /**
     * Makes the sounds that are missing. [ask]: also from the internet; false: only from what the phone holds. [allowed] is asked again
     * before each request: the person may have changed « Garder le son » meanwhile. [LATER][End.LATER]: something is left that another
     * try can bring.
     */
    suspend fun keep(cards: List<Card>, ask: Boolean, allowed: suspend () -> Boolean = { true }): End = withContext(io) {
        if (ask) behind.withLock { make(cards, true, allowed) } else make(cards, false, allowed)
    }

    private suspend fun make(cards: List<Card>, ask: Boolean, allowed: suspend () -> Boolean): End {
        one.withLock {
            dir.mkdirs()
            dir.listFiles { f -> f.name.endsWith(PART) }.orEmpty().forEach { it.delete() }
        }
        // The time is written while something waits: a clock put back then changes nothing.
        if (ask) remembered().let {
            val paused = it.until > it.seen
            val names = if (paused) it.asked else missing(cards).mapTo(HashSet()) { p -> p.name }
            if (paused || it.tries.isNotEmpty() || names != it.asked) remember { m -> m.copy(asked = names) }
        }
        var end = End.DONE
        var asking = ask
        // The last cards are those of tonight. A lesson that failed never stands in front of the others.
        val late = remembered().late
        for ((videoId, passages) in missing(cards).groupBy { it.videoId }.toList().sortedBy { late.indexOf(it.first) }) {
            currentCoroutineContext().ensureActive()
            one.withLock {
                val left = passages.filter { file(it).length() == 0L && !fromPhone(videoId, it, cards) }
                if (!asking || left.isEmpty()) return@withLock
                val m = remembered()
                val now = left.filter { m.may(it) }
                if (now.isEmpty()) return@withLock
                if (m.until > m.seen) { asking = false; end = End.LATER; return@withLock }
                if (!room(cards)) { asking = false; return@withLock }
                if (!fromInternet(videoId, now, cards, allowed)) { asking = false; end = End.LATER }
            }
        }
        // A lesson that failed has other tries, on other days.
        if (ask && end == End.DONE) remembered().tries.let { tries -> if (missing(cards).any { p -> tries[p.name].let { it != null && it.times < TRIES } }) end = End.LATER }
        tell(cards)
        return end
    }

    private fun Memory.may(p: Passage) = tries[p.name].let { it == null || (it.times < TRIES && it.next <= seen) }

    /** A sound that no work was asked to make yet, and that may be made now. One that waits for its next try is not new. */
    suspend fun hasNew(cards: List<Card>): Boolean = withContext(io) { remembered().let { m -> m.until <= m.seen && missing(cards).any { it.name !in m.tries && it.name !in m.asked } } }

    /** The sounds of cards that are gone leave too. [cards]: all of them, really read. */
    suspend fun clean(cards: List<Card>) = withContext(io) {
        behind.withLock { one.withLock {
            val used = cards.filter { it.spoken }.mapTo(HashSet()) { it.passage.name }
            files().filter { it.name.removeSuffix(END) !in used }.forEach { it.delete() }
            val lessons = cards.mapTo(HashSet()) { it.videoId }
            if (remembered().let { m -> m.tries.keys.any { it !in used } || m.late.any { it !in lessons } })
                remember { m -> m.copy(tries = m.tries.filterKeys { it in used }, late = m.late.filter { it in lessons }) }
            tell(cards)
        } }
    }

    /** « Effacer les sons » */
    suspend fun erase() = withContext(io) { one.withLock { files().forEach { it.delete() }; _state.value = _state.value.copy(kept = 0, bytes = 0) } }

    private fun missing(cards: List<Card>) = cards.asReversed().filter { it.spoken && !it.learned }.map { it.passage }.distinct().filter { file(it).length() == 0L }

    private fun tell(cards: List<Card>) {
        val all = files()
        val bytes = all.sumOf { it.length() }
        _state.value = SoundsUi(all.size, missing(cards).size, bytes, remembered().let { m -> m.until.takeIf { it > m.seen } }, bytes >= most || free() < FREE_BYTES)
    }

    private suspend fun fromPhone(videoId: String, p: Passage, cards: List<Card>): Boolean {
        // The same bytes would give the same sound that this phone cannot play.
        remembered().let { m -> if (m.tries[p.name]?.bad == true && !m.may(p)) return false }
        for (bytes in outcome("sound_here") { inPhone(videoId) }.orReport().orEmpty()) {
            // Not all of the sentence was heard, or it is not a sound: the next place.
            val done = bytes.use { b -> room(cards) && outcome("sound_here") { write(SoundCutter(b), p) } is Outcome.Ok }
            if (done) return true
        }
        return false
    }

    /** False: stop here for now. */
    private suspend fun fromInternet(videoId: String, passages: List<Passage>, cards: List<Card>, allowed: suspend () -> Boolean): Boolean {
        if (!allowed()) return false
        val sound = when (val answer = online.find(videoId)) {
            is LessonSounds.Answer.Here -> answer.sound
            else -> return ended(answer, passages)
        }
        val head = sound.head ?: return ended(LessonSounds.Answer.Failed, passages)
        val parts = ReceivedParts()
        val cutter = SoundCutter(parts)
        if (!allowed()) return false
        val begun = outcome("sound_head") { parts.add(head.first, sound.fetch(head.first, head.last)) }
        if (begun is Outcome.Fail) return ended(meaning(begun), passages)
        for ((i, p) in passages.withIndex()) {
            currentCoroutineContext().ensureActive()
            if (!room(cards)) return true
            if (!allowed()) return false
            val got = outcome("sound_part") {
                val (first, last) = outcome("sound_table") { cutter.where(p.startMs, p.endMs) }.let { if (it is Outcome.Ok) it.value else throw Unreadable() }
                // Two sentences side by side are often in the same bytes.
                if (last == null || !parts.has(first..last)) parts.add(first, sound.fetch(first, last))
                if (outcome("sound_cut") { write(cutter, p) } is Outcome.Fail) throw Unreadable()
            }
            if (got is Outcome.Fail) {
                val why = meaning(got)
                // Refused: its other sentences are not asked for.
                if (why == LessonSounds.Answer.Denied) return ended(why, passages.drop(i))
                if (!ended(why, listOf(p))) return false
            } else if (remembered().let { it.step > 0 || it.denied != null || videoId in it.late }) remember { it.copy(step = 0, until = 0, denied = null, late = it.late - videoId) }
        }
        return true
    }

    /** The bytes came, but no sentence could be made of them. */
    private class Unreadable : IOException("unreadable sound")

    private fun meaning(fail: Outcome.Fail): LessonSounds.Answer = fail.cause.error.let { if (it is Unreadable || it == null) LessonSounds.Answer.Failed else online.why(it) }

    /** False: everything stops for now. */
    private fun ended(answer: LessonSounds.Answer, passages: List<Passage>): Boolean {
        if (answer == LessonSounds.Answer.NotListed) return true
        val videoId = passages.first().videoId
        val before = remembered()
        remember { it.copy(late = it.late - videoId + videoId) }
        return when (answer) {
            LessonSounds.Answer.Refused -> {
                // Refused again while the others were made since: it is this lesson, and it has three tries like any other.
                if (videoId in before.late && before.step == 0 || passages.any { it.name in before.tries }) passages.forEach { failed(it) }
                pause()
            }
            LessonSounds.Answer.Denied -> {
                passages.forEach { failed(it) }
                remember { it.copy(denied = videoId) }
                // Two lessons one after the other: YouTube refuses us, not them.
                if (before.denied != null && before.denied != videoId) pause() else true
            }
            LessonSounds.Answer.NotNow -> false
            else -> { passages.forEach { failed(it) }; true }
        }
    }

    private fun pause(): Boolean {
        remember { m -> m.copy(step = m.step + 1, until = m.seen + PAUSES_H[m.step.coerceIn(PAUSES_H.indices)] * HOUR) }
        return false
    }

    private fun failed(p: Passage, bad: Boolean = false) = remember { m ->
        val old = m.tries[p.name]
        val times = (old?.times ?: 0) + 1
        m.copy(tries = m.tries + (p.name to Try(times, m.seen + (if (times == 1) 24 else 72) * HOUR, bad || old?.bad == true)))
    }

    private fun write(cutter: SoundCutter, p: Passage) {
        val part = File(dir, p.name + PART)
        try {
            cutter.cut(p.startMs, p.endMs, part)
            // Its name only now: a file with its name is always a whole sentence.
            check(part.renameTo(file(p))) { "cannot keep a sound" }
        } finally {
            part.delete()
        }
    }

    /** When the room is taken, the sounds of the words already known go first. Those still learned are never taken away. */
    private fun room(cards: List<Card>): Boolean {
        fun ok() = files().sumOf { it.length() } < most && free() >= FREE_BYTES
        if (ok()) return true
        val learning = cards.filter { it.spoken && !it.learned }.mapTo(HashSet()) { it.passage.name }
        for (f in files().filter { it.name.removeSuffix(END) !in learning }.sortedBy { it.lastModified() }) { f.delete(); if (ok()) return true }
        return false
    }

    companion object {
        private const val END = ".m4a"
        private const val PART = ".part"
        private const val HOUR = 3_600_000L
        /** About 2,000 sentences. */
        const val MOST_BYTES = 200L * 1024 * 1024
        const val FREE_BYTES = 200L * 1024 * 1024
        const val TRIES = 3
        /** After a refusal, the next one, and so on. */
        val PAUSES_H = listOf(1, 6, 24, 72, 168)
        private const val LONGEST_PAUSE = 168 * HOUR
        /** A sentence, never a lesson. */
        const val LONGEST_MS = 60_000L
        private val ID = Regex("[A-Za-z0-9_-]{11}")
        private val JSON = Json { ignoreUnknownKeys = true }
    }
}
