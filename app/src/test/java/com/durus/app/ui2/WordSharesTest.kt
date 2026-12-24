package com.durus.app.ui2

import com.durus.app.data.DataTest
import com.durus.app.ui2.cards.LessonText
import com.durus.app.ui2.cards.SubtitledLesson
import com.durus.app.ui2.data.Shares
import com.durus.app.ui2.data.WordList
import com.durus.app.ui2.data.WordShares
import com.durus.core.util.Clock
import com.durus.core.words.Cue
import com.durus.core.words.Ease
import com.durus.core.words.Lemma
import com.durus.core.words.Lexicon
import com.durus.core.words.WordFinder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** « 87 % », on real files. */
class WordSharesTest : DataTest() {
    private val asked = AtomicInteger()
    private fun list(stamp: String, vararg words: String) = WordList(stamp, WordFinder(Lexicon { form -> asked.incrementAndGet(); if (form in words) listOf(Lemma(form)) else emptyList() }))
    private val words = MutableStateFlow(list("1", "كتاب", "باب"))
    private val many = (1..299).mapTo(HashSet()) { "w$it" }
    private val known = MutableStateFlow<Set<String>>(many + "كتاب")
    private var at = 1_800_000_000_000L
    private val dir by lazy { File(context.noBackupFilesDir, "lesson_words") }
    private fun shares() = WordShares(dir, words, known, scope = scope, clock = Clock { at }, io = Dispatchers.IO, settleMs = 20)
    private fun WordShares.wait(ok: (Shares) -> Boolean) = io { withTimeout(10_000) { shares.first(ok) } }
    private fun said(vararg w: Pair<String, Int>) = w.flatMap { (word, n) -> List(n) { word } }

    @Test fun `a lesson that was read has its number, which follows the known words`() {
        val s = shares()
        assertNull(s.shares.value.hasText("a"))
        io { s.learn("a", said("كتاب" to 180, "باب" to 20)) }
        val a = s.wait { it.badge("a") != null }
        assertEquals(90, a.badge("a")!!.percent); assertEquals(Ease.EASY, a.badge("a")!!.ease); assertTrue(a.easy("a")); assertEquals(true, a.hasText("a")); assertEquals(mapOf("a" to 0), a.places)
        val before = asked.get()
        known.value = many + "كتاب" + "باب"
        assertEquals(100, s.wait { it.badge("a")?.percent == 100 }.badge("a")!!.percent)
        assertEquals("a new known word asks nothing from the list", before, asked.get())
        known.value = many
        s.wait { it.badge("a") == null }
        assertTrue("less than 300 known words: no number", s.shares.value.byLesson.getValue("a").place != null)
    }

    @Test fun `the next start shows it at once, and a damaged file is forgotten`() {
        shares().also { s -> io { s.learn("a", said("كتاب" to 200)); s.learn("b", said("كتاب" to 200)) }; s.wait { it.easy("a") && it.easy("b") } }
        io { withTimeout(5_000) { while (!File(dir, "shares.txt").readText().contains("b 200 200 200 300")) kotlinx.coroutines.delay(10) } }
        val silent = WordShares(dir, MutableStateFlow(words.value), known, scope = scope, settleMs = 60_000)
        assertTrue(silent.wait { it.byLesson.size == 2 }.easy("a"))
        File(dir, "b.words").writeText("damaged")
        val s = shares()
        s.wait { it.byLesson.keys == setOf("a") }
        assertFalse(File(dir, "b.words").exists())
        File(dir, "shares.txt").writeText("damaged")
        assertTrue(shares().wait { it.easy("a") }.easy("a"))
    }

    /** Today's catalogue has no list of words: nothing is shown, and what was read serves when one comes. */
    @Test fun `without a list of words nothing is shown, then the list comes`() {
        val with = words.value; words.value = WordList("", null)
        val s = shares()
        io { s.learn("a", said("كتاب" to 200)) }
        assertEquals(true, s.shares.value.hasText("a")); assertNull(s.shares.value.badge("a")); assertTrue(s.shares.value.places.isEmpty())
        words.value = with
        assertTrue(s.wait { it.easy("a") }.easy("a"))
        words.value = list("2", "باب")
        s.wait { it.badge("a") == null }
        assertEquals("nothing recognised: hidden", 100, s.shares.value.byLesson.getValue("a").unrecognisedPercent)
    }

    /** Before 24/12/2026 the words in doubt were counted as known: neither those numbers nor those files are believed. */
    @Test fun `what an older version wrote is worked out again`() {
        dir.mkdirs()
        File(dir, "a.words").writeText("words 1 1\nكتاب\t150\tكتاب\nذهب\t850\tكتاب")
        File(dir, "shares.txt").writeText("a 1000 1000 1000 300")
        val silent = WordShares(dir, MutableStateFlow(words.value), known, scope = scope, settleMs = 60_000)
        Thread.sleep(200); assertNull(silent.shares.value.badge("a"))
        val s = shares()
        assertEquals(150, s.wait { it.byLesson["a"]?.words == 1000 }.byLesson.getValue("a").recognised)
        assertNull(s.shares.value.badge("a")); assertTrue(File(dir, "a.words").readText().startsWith("words 2 1\n"))
    }

    @Test fun `no text is remembered some days, and a strange id is refused`() {
        val s = shares()
        io { s.without("a"); s.learn("../x", listOf("كتاب")); s.learn("empty", listOf("...")) }
        assertEquals(false, s.shares.value.hasText("a")); assertNull(s.shares.value.hasText("empty"))
        at += 6 * 86_400_000L; assertEquals(false, shares().wait { it.withoutText.isNotEmpty() }.hasText("a"))
        at += 2 * 86_400_000L; known.value = many + "x" + "كتاب"; shares().wait { it.withoutText.isEmpty() }; s.wait { it.withoutText.isEmpty() }
        io { s.without("a"); s.learn("a", said("كتاب" to 200)) }
        assertEquals("a text came", true, s.wait { it.easy("a") }.hasText("a"))
        assertFalse(File(dir.parentFile, "x.words").exists())
    }

    @Test fun `fed by the texts that are read anyway`() {
        val s = shares()
        val from = object : SubtitledLesson.Source {
            override fun saved(videoId: String): List<Cue>? = if (videoId == "a") said("كتاب" to 200).mapIndexed { i, w -> Cue(i * 1000L, i * 1000L + 900, w) } else null
            override fun tracks(videoId: String): List<SubtitledLesson.Source.Track> = if (videoId == "b") emptyList() else throw java.io.IOException("offline")
            override fun translate(text: String, lang: String): String? = null
        }
        val text = SubtitledLesson(from) { id, cues -> if (cues == null) s.without(id) else s.learn(id, cues.map { it.text }) }
        io { text.arabic("a"); text.arabic("b"); assertEquals(LessonText.Answer.Unreachable, text.arabic("c")) }
        val now = s.wait { it.easy("a") }
        assertEquals(listOf(true, false, null), listOf("a", "b", "c").map(now::hasText))
    }
}
