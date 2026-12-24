package com.durus.app.ui2.cards

import android.content.Context
import androidx.room.Room
import com.durus.app.core.BackgroundErrors
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.schema.WordKnownRow
import com.durus.app.data.userdb.toCard
import com.durus.app.data.userdb.toRow
import com.durus.core.cards.Card
import com.durus.core.cards.CardState
import com.durus.core.cards.Memory
import com.durus.core.util.Clock
import com.durus.core.words.Cue
import com.durus.core.words.Lemma
import com.durus.core.words.MemoryLexicon
import com.durus.core.words.SenseState
import com.durus.core.words.WordFinder
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** The real cards, on a real database in memory; only the sound, the subtitles and the network are false. */
class CardRig(context: Context, given: UserDb? = null) : AutoCloseable {
    val zone: ZoneId = ZoneId.of("Europe/Paris")
    var now = at("2026-12-24T21:30")
    val clock = Clock { now }
    fun at(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()

    val db = given ?: Room.inMemoryDatabaseBuilder(context, UserDb::class.java).build()
    val desk = CardDesk(db.user(), { null }, clock, { zone })
    val settings = java.util.concurrent.ConcurrentHashMap<String, String>()
    val online = MutableStateFlow(true)
    val opened = MutableStateFlow<CardDesk?>(desk)
    val voice = FakeVoice()
    val phone = FakePhone()
    val text = FakeText()
    var lexicon = WordFinder(MemoryLexicon(WORDS))
    val lessons = ArrayList<Card>()
    var savedLessons = emptySet<String>()

    val kit = CardKit(
        opened, CardOptions({ settings[it] }, { k, v -> if (v == null) settings.remove(k) else settings[k] = v }), text, { lexicon }, online,
        newSound = { CardSound(it, listOf(SavedLesson { id -> if (id in savedLessons) com.durus.app.player2.LocalFile("file:///$id", 60_000) else null }, LessonOnline), voice, phone) },
        writes = BackgroundErrors.scope(Dispatchers.IO), scholarAr = { "محمد بن صالح" }, openLesson = { lessons += it }, clock = clock, newEyesFree = { FakeEyes { online.value }.also { eyes = it; whenEyes(it) } },
    )

    var eyes: FakeEyes? = null
    var whenEyes: (FakeEyes) -> Unit = {}

    fun <T> io(block: suspend () -> T): T = runBlocking(Dispatchers.IO) { block() }
    fun put(vararg cards: Card) = io { cards.forEach { db.user().insertCard(it.toRow()) } }
    fun card(lemma: String): Card? = io { db.user().card(Card.guidOf(lemma), lemma)?.toCard() }
    fun all(): List<Card> = io { db.user().cards().first().map { it.toCard() } }
    fun reviews() = io { db.user().reviews().first() }
    fun journal() = io { db.user().journal().first().map { it.type to it.ref } }
    fun know(lemma: String) = io { db.user().putWord(WordKnownRow(lemma, "known", now)) }
    override fun close() = db.close()

    /** The sound of the lessons, held by the test. */
    class FakeVoice : ClipVoice {
        class Asked(val clip: Clip, val speed: Float, val tapped: Boolean, val onSound: () -> Unit) { val end = CompletableDeferred<Boolean>(); var stopped = false; /** [end] false: because it cannot be read. */ var unreadable = false; var left = false }
        val asked = ArrayList<Asked>()
        val prepared = ArrayList<Clip>()
        var released = false
        val last get() = asked.last()
        override fun prepare(clip: Clip) { prepared += clip }
        override suspend fun play(clip: Clip, speed: Float, tapped: Boolean, onSound: () -> Unit): Heard {
            val a = Asked(clip, speed, tapped, onSound).also { asked += it }
            try { return if (a.end.await()) Heard.YES else if (a.left) Heard.LEFT else if (a.unreadable) Heard.UNREADABLE else Heard.NO } finally { if (!a.end.isCompleted) a.stopped = true }
        }
        /** Another app takes the sound during the silence. */
        var takenInSilence = false
        override suspend fun quiet(ms: Long): Boolean { delay(ms); return !takenInSilence }
        override fun release() { released = true }
    }

    class FakePhone : SpeakVoice {
        var here = false
        val said = ArrayList<String>()
        var end = CompletableDeferred<Boolean>()
        override suspend fun exists() = here
        override suspend fun speak(text: String, speed: Float, onSound: () -> Unit): Boolean { said += text; onSound(); return end.await() }
        override fun release() = Unit
    }

    /** All that « Sans regarder » makes heard, written down. Each thing lasts one second. */
    class FakeEyes(private val reach: () -> Boolean = { true }) : EyesFreeSounds {
        val voices = mutableSetOf("fr", "en", "ar")
        var clips = true
        var given = true
        var cuts: EyesFreeSounds.Cuts? = null
        var released = false
        var now = 0
        val log = ArrayList<String>()
        /** Slow to say what it has; to begin. */
        var slow = 0L; var lag = 0L
        /** By language, « sound » for a sentence: it answers no; it never answers; it begins and never ends. */
        var fails: (String) -> Boolean = { false }; var hangs: (String) -> Boolean = { false }; var stalls = false
        var tries = 0; var renewed = 0
        var loud = true
        var readyAfter = 0L
        val prepared = ArrayList<Clip>()
        private suspend fun last(what: String, onSound: () -> Unit): Boolean {
            tries++; val voice = what.substringBefore(':')
            delay(lag); if (hangs(voice)) kotlinx.coroutines.awaitCancellation(); if (fails(voice)) return false
            onSound()
            log += what; check(++now == 1) { "two sounds together: $log" }
            try { if (stalls) kotlinx.coroutines.awaitCancellation(); delay(1_000) } finally { now-- }
            return true
        }
        override suspend fun speaks(lang: String): Boolean { delay(slow); return lang in voices }
        override suspend fun find(card: Card, online: Boolean) = if (clips && online && card.face == com.durus.core.cards.CardFace.SENTENCE) Clip(card.videoId, card.startMs, card.endMs) else null
        /** As [LessonVoice]: a sound goes on coming once asked for, whoever waits; three are kept, and nothing new comes without the internet. */
        var loadMs = 0L
        private val loads = LinkedHashMap<Clip, Long>()
        private fun load(c: Clip): Long? {
            val at = loads.remove(c) ?: if (reach()) android.os.SystemClock.uptimeMillis() + loadMs else return null
            while (loads.size >= 3) loads.remove(loads.keys.first())
            loads[c] = at; return at
        }
        override suspend fun ready(clip: Clip): Boolean { delay(readyAfter); val at = load(clip) ?: return false; delay(at - android.os.SystemClock.uptimeMillis()); return true }
        override fun prepare(clip: Clip) { prepared += clip; load(clip) }
        override suspend fun play(card: Card, clip: Clip, onSound: () -> Unit) = last("sound", onSound)
        override suspend fun say(text: String, lang: String, onSound: () -> Unit) = last("$lang: $text", onSound)
        override fun renew(lang: String) { renewed++ }
        override fun loud() = loud
        override fun beep(beep: com.durus.core.cards.Beep) { log += beep.name }
        override fun hushBeeps() = Unit
        override fun take(cuts: EyesFreeSounds.Cuts): Boolean { this.cuts = cuts; return given }
        override fun release() { released = true }
    }

    class FakeText : LessonText {
        var answer: LessonText.Answer = LessonText.Answer.Found(CUES)
        var translations = mapOf(SAID to "Aujourd’hui, nous lisons un nouveau chapitre", NEXT to "Puis nous écrivons dans le cahier")
        var byPerson = false
        override suspend fun arabic(videoId: String) = answer
        override suspend fun translate(videoId: String, text: String, startMs: Long, endMs: Long, lang: String) = translations[text]?.let { LessonText.Translation(it, byPerson) }
    }

    companion object {
        // The everyday sentence of the mockup: nothing religious is made up for a test.
        const val SAID = "اليوم نقرأ بابا جديدا"
        const val NEXT = "ثم نكتب في الدفتر"
        const val VOWELS = "اَلْيَوْمَ نَقْرَأُ بَابًا جَدِيدًا"
        val CUES = listOf(Cue(10_000, 13_000, SAID), Cue(16_000, 19_000, NEXT))
        val WORDS = listOf(
            Lemma("يَوْم", 40, senseEn = "day", senseFr = "jour"), Lemma("جَدِيد", 90, senseEn = "new", senseFr = "nouveau"), Lemma("دَفْتَر", 900, senseEn = "notebook", senseFr = "cahier"),
        )

        fun word(lemma: String, surface: String, fr: String, i: Int = 0, picture: String? = null, state: CardState = CardState.NEW, sentence: String = VOWELS, video: String = "aaaaaaaaaaa", due: Long = 0) = Card(
            guid = Card.guidOf(lemma), lemma = lemma, surface = surface, senseFr = fr, senseEn = "$fr (en)", senseState = SenseState.OK, sentenceAr = sentence, sentenceTr = "Aujourd’hui, nous lisons un nouveau chapitre.",
            videoId = video, startMs = 9_700, endMs = 13_300, imagePath = picture, state = state, memory = if (state == CardState.REVIEW) Memory(3.0, 5.0) else null, dueAt = due, lastReviewAt = if (state == CardState.REVIEW) due - 3 * 86_400_000 else null,
            createdAt = 1_000L + i,
        )

        fun ten(picture: String?) = listOf(
            Triple("يَوْم", "اَلْيَوْمَ", "aujourd’hui"), Triple("قَرَأَ", "نَقْرَأُ", "nous lisons"), Triple("بَاب", "بَابًا", "chapitre"), Triple("جَدِيد", "جَدِيدًا", "nouveau"), Triple("مُهِمّ", "مُهِمٌّ", "important"),
            Triple("كَتَبَ", "نَكْتُبُ", "nous écrivons"), Triple("دَفْتَر", "الدَّفْتَرِ", "le cahier"), Triple("مُعَلِّم", "اَلْمُعَلِّمُ", "le maître, l’enseignant"), Triple("بَيْت", "الْبَيْتِ", "la maison"), Triple("كَبِير", "كَبِيرٌ", "grand"),
        ).mapIndexed { i, (l, s, fr) -> word(l, s, fr, i, picture, CardState.REVIEW) }
    }
}
