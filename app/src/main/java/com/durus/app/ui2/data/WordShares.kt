package com.durus.app.ui2.data

import com.durus.app.core.orReport
import com.durus.core.util.Clock
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import com.durus.core.words.Ease
import com.durus.core.words.KnownShare
import com.durus.core.words.LessonWords
import com.durus.core.words.ReadWords
import com.durus.core.words.WordFinder
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The list of words of the phone. [stamp] changes with it. Null [finder]: the phone has none yet. */
class WordList(val stamp: String, val finder: WordFinder?)

/** What is known of the lessons whose text was read on this phone. */
data class Shares(val byLesson: Map<String, KnownShare> = emptyMap(), val withoutText: Set<String> = emptySet()) {
    /** The badge, or null: no reliable number, so nothing is shown. */
    fun badge(videoId: String): KnownShare.Badge? = byLesson[videoId]?.badge
    /** « Facile pour moi » */
    fun easy(videoId: String): Boolean = badge(videoId)?.ease == Ease.EASY
    /** Null: the phone does not know. */
    fun hasText(videoId: String): Boolean? = if (videoId in byLesson) true else if (videoId in withoutText) false else null
    /** For [com.durus.core.rank.Taste.easePlaces]. */
    val places: Map<String, Int> by lazy { byLesson.mapNotNull { (id, s) -> s.place?.let { id to it } }.toMap() }
}

/**
 * « 87 % »: how much of a lesson the person knows (EXPERIENCE-3 §5.1). Fed with the texts that were read anyway: it asks nothing from
 * the network. The words of each lesson are kept in [dir], which is in no backup; the numbers are worked out away from the main
 * thread, kept, and worked out again when a word becomes known or when the list changes.
 */
@OptIn(FlowPreview::class)
class WordShares(
    private val dir: File,
    private val list: Flow<WordList>,
    private val known: Flow<Set<String>>,
    /** Bare forms of names that the list may lack. */
    private val names: suspend () -> Set<String> = { emptySet() },
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.System,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val settleMs: Long = 1_500,
) {
    private val _shares = MutableStateFlow(Shares())
    val shares: StateFlow<Shares> = _shares
    private class Now(val list: WordList, val known: Set<String>, val names: Set<String>)
    private var now: Now? = null
    private val one = Mutex()

    init {
        // The numbers of the last time at once, then the right ones.
        scope.launch(io) {
            one.withLock { if (now == null) _shares.value = kept() }
            combine(list.distinctUntilChanged { a, b -> a.stamp == b.stamp && (a.finder == null) == (b.finder == null) }, known.distinctUntilChanged(), ::Pair).debounce(settleMs)
                .collect { (l, k) -> one.withLock { outcome("word_shares") { now = Now(l, k, names()); all() }.orReport() } }
        }
    }

    /** The Arabic lines of a lesson, whoever read them. Already known: nothing is done. */
    suspend fun learn(videoId: String, lines: List<String>) = withContext(io) {
        if (!ID.matches(videoId) || File(dir, "$videoId$WORDS").exists()) return@withContext
        val text = LessonWords.of(lines)
        if (text.said == 0) return@withContext
        one.withLock {
            outcome("word_text") {
                val finder = now?.list?.finder
                val read = ReadWords.of(text, if (finder == null) "" else now!!.list.stamp, finder ?: NOTHING)
                write(File(dir, "$videoId$WORDS"), read.encode())
                File(dir, "$videoId$NONE").delete()
                val share = if (finder == null) null else KnownShare.of(read, now!!.known, now!!.names)
                _shares.update { Shares(it.byLesson + (videoId to (share ?: KnownShare(0, 0, 0, 0))), it.withoutText - videoId) }
                prune()
                keep()
            }.orReport()
        }
    }

    /** No Arabic text was found. Forgotten after some days: YouTube may add one, and does not say « none » from « not now ». */
    suspend fun without(videoId: String) = withContext(io) {
        if (!ID.matches(videoId) || File(dir, "$videoId$WORDS").exists()) return@withContext
        one.withLock {
            outcome("word_text") { write(File(dir, "$videoId$NONE"), "").also { File(dir, "$videoId$NONE").setLastModified(clock.now()) } }.orReport()
            _shares.update { it.copy(withoutText = it.withoutText + videoId) }
        }
    }

    private fun files(end: String) = dir.listFiles { f -> f.name.endsWith(end) }.orEmpty().toList()

    private fun textless(): Set<String> = files(NONE).filter { f -> (clock.now() - f.lastModified() < NONE_DAYS * 86_400_000L).also { if (!it) f.delete() } }.mapTo(HashSet()) { it.name.removeSuffix(NONE) }

    /** One lesson in memory at a time. */
    private fun all() {
        val n = now ?: return
        val out = HashMap<String, KnownShare>()
        for (f in files(WORDS)) {
            var read = outcome("word_file") { ReadWords.decode(f.readText()) }.orNull()
            if (read == null) { f.delete(); continue }
            val finder = n.list.finder
            if (read.stamp != n.list.stamp && finder != null) { read = read.again(n.list.stamp, finder); write(f, read.encode()) }
            out[f.name.removeSuffix(WORDS)] = KnownShare.of(read, n.known, n.names)
        }
        _shares.value = Shares(out, textless())
        keep()
    }

    private fun keep() = write(File(dir, KEPT), KEPT_HEAD + "\n" + _shares.value.byLesson.entries.joinToString("\n") { (id, s) -> "$id ${s.words} ${s.recognised} ${s.known} ${s.knownInAll}" })

    private fun kept(): Shares = outcome("word_kept") {
        val lines = File(dir, KEPT).takeIf { it.exists() }?.readLines().orEmpty().filter { it.isNotEmpty() }
            // Numbers worked out in another way are not shown, even for a moment.
            .let { if (it.firstOrNull() == KEPT_HEAD) it.drop(1) else emptyList() }
        Shares(lines.associate { l -> l.split(' ').let { it[0] to KnownShare(it[1].toInt(), it[2].toInt(), it[3].toInt(), it[4].toInt()) } }, textless())
    }.orNull() ?: Shares()

    private fun prune() = files(WORDS).takeIf { it.size > MOST }?.sortedBy { it.lastModified() }?.dropLast(MOST)?.forEach { f ->
        f.delete()
        _shares.update { it.copy(byLesson = it.byLesson - f.name.removeSuffix(WORDS)) }
    }

    private fun write(file: File, text: String) {
        dir.mkdirs()
        val part = File(dir, file.name + ".part")
        part.writeText(text)
        check(part.renameTo(file)) { "cannot write ${file.name}" }
    }

    private companion object {
        const val WORDS = ".words"; const val NONE = ".none"; const val KEPT = "shares.txt"; const val KEPT_HEAD = "shares 2"
        /** About 25 KB each. */
        const val MOST = 300
        const val NONE_DAYS = 7
        val ID = Regex("[A-Za-z0-9_-]{1,32}")
        val NOTHING = WordFinder { emptyList() }
    }
}
