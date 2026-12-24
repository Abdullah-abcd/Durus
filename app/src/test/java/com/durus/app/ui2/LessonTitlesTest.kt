package com.durus.app.ui2

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.durus.app.data.model.QueueItem
import com.durus.app.player.Playback
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.RawTitle
import com.durus.app.ui2.data.ShownTitle
import com.durus.app.ui2.data.TitleBook
import com.durus.app.ui2.data.Titles
import com.durus.app.ui2.data.translated
import com.durus.app.ui2.screen.PlayerControls
import com.durus.app.ui2.screen.PlayerUi
import com.durus.app.ui2.screen.playerFlow
import com.durus.app.ui2.screen.threadUi
import com.durus.core.rec.OpenedFrom
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** One lesson has one title, wherever it is shown. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LessonTitlesTest {
    private val arabic = "صلاة الاستسقاء"
    private val french = "La prière pour demander la pluie : définition, statut et lieu"

    // ---- the rule ----

    @Test fun `French - the catalogue, else the translation, else the original until it comes`() {
        val asked = ArrayList<String>()
        assertEquals(ShownTitle(french, arabic), TitleBook("fr", mapOf(arabic to "autre"), asked::add).of(RawTitle(arabic, french)))
        assertTrue("the catalogue has it: nothing is asked", asked.isEmpty())
        assertEquals(ShownTitle("La pluie", arabic), TitleBook("fr", mapOf(arabic to "La pluie"), asked::add).of(RawTitle(arabic, " ")))
        assertTrue(asked.isEmpty())
        assertEquals(ShownTitle(arabic), TitleBook("fr", emptyMap(), asked::add).of(RawTitle(arabic)))
        assertEquals(listOf(arabic), asked)
    }

    @Test fun `quotes stay with their words, and no underscore for a space`() {
        assertEquals("Explication de «\u00A0Kitâb at-Tawhîd\u00A0» · leçon 2", TitleBook("fr").of(RawTitle(arabic, "Explication de « Kitâb at-Tawhîd » · leçon 2")).title)
        val written = "الموعظة_الشيخ ابن عثيمين"
        assertEquals(ShownTitle("الموعظة الشيخ ابن عثيمين"), TitleBook(null).of(RawTitle(written)))
        assertEquals("Le rappel Cheikh Ibn 'Outheymine", TitleBook("fr", mapOf(written to "Le rappel _Cheikh Ibn 'Outheymine")).of(RawTitle(written)).title)
    }

    @Test fun `English - never the French of the catalogue`() {
        val asked = ArrayList<String>()
        assertEquals(ShownTitle("The prayer for rain", arabic), TitleBook("en", mapOf(arabic to "The prayer for rain")).of(RawTitle(arabic, french)))
        assertEquals(ShownTitle(arabic), TitleBook("en", emptyMap(), asked::add).of(RawTitle(arabic, french)))
        assertEquals(listOf(arabic), asked)
    }

    @Test fun `Arabic, or original titles - as the channel wrote them, nothing is asked`() {
        for (language in listOf("ar", null)) {
            val asked = ArrayList<String>()
            assertEquals(ShownTitle(arabic), TitleBook(language, mapOf(arabic to "x"), asked::add).of(RawTitle(arabic, french)))
            assertTrue(asked.isEmpty())
        }
    }

    @Test fun `the number in front stays, a Latin original is not written twice, an empty title is left alone`() {
        val asked = ArrayList<String>()
        assertEquals("12. La pluie", TitleBook("fr", mapOf(arabic to "La pluie")).of(RawTitle("12. $arabic")).title)
        TitleBook("fr", emptyMap(), asked::add).of(RawTitle("12. $arabic")); assertEquals(listOf(arabic), asked)
        assertEquals(ShownTitle("La pluie"), TitleBook("fr", mapOf("The rain" to "La pluie")).of(RawTitle("The rain")))
        asked.clear(); assertEquals(ShownTitle(""), TitleBook("fr", emptyMap(), asked::add).of(RawTitle(""))); assertTrue(asked.isEmpty())
    }

    @Test fun `a card made before the translation follows it, and goes back with the language`() {
        val card = VideoUi("v6", arabic, "", 0, names = RawTitle(arabic))
        val here = card.translated(TitleBook("fr", mapOf(arabic to "La pluie")))
        assertEquals("La pluie", here.title); assertEquals(arabic, here.titleAr)
        assertEquals("Rain", here.translated(TitleBook("en", mapOf(arabic to "Rain"))).title)
        assertEquals(card, here.translated(TitleBook("ar")))
    }

    // ---- everywhere the same ----

    /** The title of [id] in Explorer, Aujourd'hui, Mon fil, the player and the countdown to the next lesson. */
    private fun everywhere(w: Whole, id: String, ready: (Learning) -> Boolean): Map<String, String> {
        val l = w.day { it.plannedDay(id) != null && ready(it) }
        val world = w.explore { true }
        val language = w.titles.now.language ?: "ar"
        val item = l.item(id)!!
        w.playback.value = Playback.UiState()
        w.learner.play(id, OpenedFrom.ELSEWHERE)
        val end = System.nanoTime() + 10_000_000_000; while (w.playback.value.context == null && System.nanoTime() < end) Thread.sleep(20)
        assertEquals("the player still receives the original title", World.videos.first { it.id == id }.title, w.playback.value.context!!.current!!.title)
        // The player, once what is under the lesson is there, then a lesson that nobody knows (a link opened from outside).
        val player: PlayerUi = w.io { withTimeout(15_000) { playerFlow(w.learner, w.study, w.film, flowOf(PlayerControls())).first { it.video?.id == id && it.below.any } } }
        val unknown = QueueItem("zz", item.title, "")
        w.playback.value = Playback.UiState(com.durus.app.data.model.QueueContext.single(unknown), com.durus.app.data.model.QueueContext.single(unknown), isPlaying = true)
        val link = w.io { withTimeout(15_000) { playerFlow(w.learner, w.study, w.film, flowOf(PlayerControls())).first { it.video?.id == "zz" } } }
        val book = w.titles.now
        return linkedMapOf(
            "Explorer" to w.io { w.study.cards(world, listOf(world.library.find(id)!!), true, language) }.single().title,
            "Aujourd'hui" to l.ui(id)!!.title, "history" to l.title(id),
            "Mon fil" to threadUi(l).coming.flatMap { it.videos }.first { it.id == id }.title,
            "player" to player.video!!.title,
        ) + if (book.language == "fr") emptyMap() else mapOf("link" to link.video!!.title)
    }

    private fun check(titles: Titles, id: String, expected: String, before: (Whole) -> Unit = {}) {
        val w = Whole(ApplicationProvider.getApplicationContext(), titles)
        try {
            w.explore { true }; w.day { true }; w.learner.keep(id)
            before(w)
            val seen = everywhere(w, id) { it.title(id) == expected }
            assertEquals(seen.keys.associateWith { expected }, seen)
            assertTrue(w.errors.isEmpty())
        } finally { w.close() }
    }

    @Test fun `in French, the same title everywhere`() = check(Titles(MutableStateFlow("fr"), MutableStateFlow(mapOf(arabic to "autre"))), "v6", french)

    @Test fun `in English, the same translation everywhere, also when it comes later`() {
        val asked = CopyOnWriteArrayList<String>()
        val translations = MutableStateFlow(emptyMap<String, String>())
        check(Titles(MutableStateFlow("en"), translations, { asked += it }), "v6", "The prayer for rain") { w ->
            assertEquals(arabic, w.day { it.plannedDay("v6") != null }.ui("v6")!!.title)
            assertTrue("Aujourd'hui asks for it too", arabic in asked)
            translations.value = mapOf(arabic to "The prayer for rain")
        }
    }

    @Test fun `in Arabic, the original everywhere`() = check(Titles(MutableStateFlow(null)), "v6", arabic)

    @Test fun `the words of an extract are ours - never translated, nothing is asked`() {
        val asked = ArrayList<String>(); val id = com.durus.core.catalog.ExtractId("priere-1", 0, "aaaaaaaaaaa", 5, 65).toString(); val words = "Extract 1"
        val list = com.durus.app.data.model.QueueContext.single(QueueItem(id, words, "Ibn Baz"))
        val l = World.learning().named(TitleBook("fr", mapOf(words to "autre"), asked::add)); asked.clear()
        assertEquals(words, com.durus.app.ui2.screen.playerUi(l, Playback.UiState(list, list, isPlaying = true), com.durus.core.player.PlayerView(), false, null, 1f, false).video!!.title)
        assertTrue(asked.isEmpty())
    }

    @Test fun `another title works nothing out again`() {
        val l = World.learning(); val named = l.named(TitleBook("en", mapOf(arabic to "The prayer for rain"))).named(TitleBook("en", mapOf(arabic to "Rain")))
        assertSame(l.library, named.library); assertSame(l.queue, named.queue); assertSame(l.path, named.path); assertSame(l.followed, named.followed)
        assertEquals("Rain", named.title("v6")); assertEquals(french, l.title("v6"))
    }

    @Test fun `the catalogue of today wins over the picture kept beside the plan`() {
        val old = com.durus.app.data.userdb.schema.VideoRefRow("v6", arabic, "ancien titre", snapAt = 1)
        val person = com.durus.app.ui2.data.Person(refs = listOf(old))
        val without = World.shelf().let { s -> com.durus.app.ui2.data.Shelf(true, s.videos.map { if (it.id == "v6") it.copy(titleFr = null) else it }) }
        assertEquals("as in Explorer", arabic, World.learning(person, without).title("v6"))
        assertEquals("the lesson left the catalogue", "ancien titre", World.learning(person, com.durus.app.ui2.data.Shelf(true)).title("v6"))
    }
}
