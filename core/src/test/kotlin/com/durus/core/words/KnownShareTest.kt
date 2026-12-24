package com.durus.core.words

import com.durus.core.rank.Library
import com.durus.core.rank.NOON
import com.durus.core.rank.PARIS
import com.durus.core.rank.Taste
import com.durus.core.rank.ids
import com.durus.core.rank.rank
import com.durus.core.rank.video
import com.durus.core.rec.afterVideo
import com.durus.core.rec.todayQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KnownShareTest {
    private val finder = WordFinder(MemoryLexicon(listOf(
        Lemma("كتاب", 1), Lemma("درس", 2), Lemma("دفتر", 3), Lemma("خالد", 4, cls = "prop"),
    )))
    private val many = (1..KnownShare.MIN_KNOWN).mapTo(HashSet()) { "w$it" } + "كتاب"
    private fun text(vararg said: Pair<String, Int>) = LessonWords(said.toMap())
    private fun share(known: Int, unknown: Int, lost: Int = 0, mine: Set<String> = many) =
        KnownShare.of(text("كتاب" to known, "درس" to unknown, "زززز" to lost), finder, mine)

    @Test fun `repetitions count and vowels do not`() {
        val t = LessonWords.of(listOf("كِتابٌ كتاب، درس", "[موسيقى] كتاب hello 12"))
        assertEquals(mapOf("كتاب" to 3, "درس" to 1), t.counts)
    }

    @Test fun `kept on the phone, and read again with another list`() {
        val read = ReadWords.of(text("كتاب" to 100, "خالد" to 5, "زززز" to 60), "list1", finder)
        val back = ReadWords.decode(read.encode())!!
        assertEquals("list1", back.stamp)
        assertEquals(KnownShare.of(read, many), KnownShare.of(back, many))
        assertNull("60 of 160 unknown", KnownShare.of(back, many).badge)
        val better = back.again("list2", WordFinder(MemoryLexicon(listOf(Lemma("كتاب"), Lemma("زززز"), Lemma("خالد", cls = "prop")))))
        assertEquals(62, KnownShare.of(better, many).badge!!.percent)
        assertNull(ReadWords.decode("words 2 x\nكتاب\t3")); assertNull(ReadWords.decode("words 1 x\nكتاب\t3"))
        val old = ReadWords.decode("words 1 list1\nكتاب\t200\tكتاب")!!
        assertEquals("written when a doubt counted as known", 0, KnownShare.of(old, many).recognised)
        assertEquals("list1", old.again("list1", finder).stamp); assertEquals(200, KnownShare.of(old.again("list1", finder), many).recognised)
        assertNull(ReadWords.decode(""))
    }

    /** « ذهب » is « gold » or « he went », « كتابها » is only guessed: 100 % « easy » would be a claim about nothing. */
    @Test fun `a word in doubt is never known and hides the number`() {
        val doubt = WordFinder(MemoryLexicon(listOf(Lemma("go", 1), Lemma("gold", 900), Lemma("كتاب", 5), Lemma("درس", 6)), mapOf("ذهب" to listOf("go", "gold"))))
        val mine = many + setOf("go", "gold", "درس")
        fun of(vararg said: Pair<String, Int>) = KnownShare.of(text(*said), doubt, mine)
        assertEquals("two senses, both known", KnownShare(200, 0, 0, mine.size), of("ذهب" to 200))
        assertEquals("guessed", KnownShare(200, 0, 0, mine.size), of("كتابها" to 200))
        assertNull(of("ذهب" to 100, "كتابها" to 100).badge); assertNull(of("ذهب" to 100, "كتابها" to 100).place)
        assertNull("one word in five in doubt", of("كتاب" to 800, "ذهب" to 100, "كتابها" to 100).badge)
        assertEquals(KnownShare.Badge(100, Ease.EASY, 1000, 10), of("كتاب" to 900, "ذهب" to 100).badge)
        assertEquals("with its article it is the word", 100, of("الكتاب" to 200).badge!!.percent)
    }

    @Test fun `thresholds are exact and never rounded up`() {
        assertEquals(KnownShare.Badge(90, Ease.EASY, 200, 0), share(180, 20).badge)
        assertEquals(KnownShare.Badge(89, Ease.SUBTITLES, 1000, 0), share(899, 101).badge)
        assertEquals(Ease.SUBTITLES, share(150, 50).badge!!.ease)
        assertEquals(KnownShare.Badge(74, Ease.TRANSLATION, 1000, 0), share(749, 251).badge)
        assertEquals(100, share(200, 0).badge!!.percent)
    }

    @Test fun `the number hides when it would be a guess`() {
        assertNull(share(149, 0).badge)
        assertEquals(100, share(150, 0).badge!!.percent)
        assertNull("84.9 % recognised", share(849, 0, 151).badge)
        val just = share(850, 0, 150).badge!!
        assertEquals(15, just.unrecognisedPercent)
        assertEquals("only what is recognised counts", 100, just.percent)
        assertNull(KnownShare.of(LessonWords(emptyMap()), finder, many).badge)
        assertNull(share(849, 0, 151).place)
    }

    @Test fun `a beginner sees no number but the easiest still comes first`() {
        val few = setOf("كتاب")
        val easy = share(100, 100, mine = few)
        val hard = share(20, 180, mine = few)
        assertNull(easy.badge)
        assertTrue(easy.place!! < hard.place!!)
        assertTrue("nobody is sent behind the unknown", hard.place!! < KnownShare.UNKNOWN_PLACE)
        val at299 = (1..298).mapTo(HashSet()) { "w$it" } + "كتاب"
        assertNull(share(200, 0, mine = at299).badge)
        assertEquals(100, share(200, 0, mine = at299 + "x").badge!!.percent)
    }

    @Test fun `names count nowhere`() {
        val with = KnownShare.of(text("كتاب" to 180, "درس" to 20, "خالد" to 500, "عثيمين" to 500), finder, many, names = setOf("عثيمين"))
        assertEquals(share(180, 20), with)
    }

    @Test fun `green then orange then unknown then red`() {
        val places = listOf(share(95, 5 + 100), share(190, 10), share(160, 40)).map { it.place!! }
        val (red, green, orange) = places
        assertTrue(green < orange && orange < KnownShare.UNKNOWN_PLACE && KnownShare.UNKNOWN_PLACE < red)

        val taste = Taste(likedSubjects = setOf("s"), easePlaces = mapOf("red" to red, "green" to green, "orange" to orange))
        val same = listOf("red", "none", "orange", "green").map { video(it, subjects = listOf("s"), min = 10) }
        val other = video("else", subjects = listOf("t"), min = 10)
        val library = Library(same + other)
        val queue = todayQueue(library, taste.copy(easePlaces = taste.easePlaces + ("else" to green)), emptyList(), emptyList(), 900, NOON, PARIS)
        assertEquals("the subject wins over ease", listOf("green", "orange", "none", "red", "else"), queue.cards.map { it.video.id })

        val now = video("now", subjects = listOf("s"), min = 5)
        assertEquals(listOf("green", "orange"), ids(afterVideo(now, library, taste, emptyMap(), NOON, PARIS).further))
    }

    @Test fun `in a list ease only separates equals and hides nothing`() {
        val better = video("better", visual = "V")
        val easy = video("easy", visual = "T")
        val twin = video("twin", visual = "T")
        val found = rank(Library(listOf(twin, easy, better)), Taste(easePlaces = mapOf("easy" to 0, "better" to 21)), NOON, PARIS)
        assertEquals(listOf("better", "easy", "twin"), ids(found))
        assertFalse(found.isEmpty())
    }
}
