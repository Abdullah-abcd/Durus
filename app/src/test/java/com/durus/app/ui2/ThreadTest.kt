package com.durus.app.ui2

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.durus.app.data.model.Download
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.Person
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.screen.Phase
import com.durus.app.ui2.screen.PlanActions
import com.durus.app.ui2.screen.Saved
import com.durus.app.ui2.screen.ThreadActions
import com.durus.app.ui2.screen.ThreadContent
import com.durus.app.ui2.screen.ThreadUi
import com.durus.app.ui2.screen.threadUi
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mon fil: what is planned, what is in the phone, what was done. */
class ThreadTest : ScreenTest() {
    private val downloads = listOf(World.saved("v6"), World.saved("v10").copy(audioUri = null, status = Download.Status.DOWNLOADING, bytesDone = 42, bytesTotal = 100), World.saved("v11").copy(audioUri = null, status = Download.Status.FAILED))
    private fun ui(l: Learning = World.learning(downloads = downloads)) = threadUi(l)
    private fun open(state: ThreadUi, actions: ThreadActions = ThreadActions()) = show { InShell { ThreadContent(state, actions) } }

    @Test fun `each day with its lessons, then later`() {
        val s = ui()
        assertEquals(listOf(World.today.plusDays(1), null), s.coming.map { it.day }); assertEquals(listOf("v6", "v7"), s.coming.flatMap { it.videos }.map { it.id })
        assertEquals("tawhid", s.books.single().id); assertEquals(1, s.books.single().done); assertEquals(12, s.books.single().total); assertEquals("Ibn ’Outheymine", s.books.single().scholar)
        assertEquals(listOf(Saved.YES, Saved.RUNNING, Saved.FAILED), s.saved.map { it.state }); assertEquals(42, s.saved[1].percent)
    }

    @Test fun `a lesson that was late is under today, without a word about it`() =
        assertEquals(World.today, ui(World.learning(Person(plan = listOf(World.plan("v6", World.today.minusDays(4)))))).coming.single().day)

    @Test fun `what was done, only days with something`() {
        val d = ui().done
        assertEquals(3, d.week); assertEquals(1, d.lessons); assertEquals(7_290L, d.listenedSec); assertEquals(listOf("t2"), d.begun.map { it.id })
        assertEquals(listOf(1L, 2L, 3L), d.days.map { World.today.toEpochDay() - it.day.toEpochDay() })
        assertFalse(d.days[0].lessons.single().finished); assertTrue(d.days[1].lessons.single().finished); assertEquals("Croyance", d.subjects.single().name)
    }

    @Test fun `after a long absence, no number of missed days`() {
        val d = ui(World.learning(today = LocalDate.of(2027, 2, 1))).done
        assertTrue(d.comesBack); assertEquals(0, d.week); assertEquals(1, d.lessons)
        open(ui(World.learning(today = LocalDate.of(2027, 2, 1)))); compose.onNodeWithText("Déjà fait").performClick(); compose.onNodeWithText("On reprend ici.").assertIsDisplayed()
    }

    @Test fun `play, move, take out`() {
        var played = ""; var day: LocalDate? = null; var removed = ""
        open(ui(), ThreadActions(play = { id, planned -> played = "$id $planned" }, plan = PlanActions(day = { _, d -> day = d }, remove = { removed = it })))
        compose.onNodeWithText("La prière pour demander la pluie", substring = true).performClick(); assertEquals("v6 true", played)
        compose.onAllNodesWithContentDescription("Prévoir").onFirst().performClick(); compose.waitForIdle(); shoot("thread-when")
        compose.onNodeWithText("Retirer de mon fil").performClick(); compose.waitForIdle(); assertEquals("v6", removed)
    }

    @Test fun `the downloads - stop, again, delete after a question`() {
        val erased = ArrayList<String>(); var again = ""
        show { InShell { ThreadContent(ui(), ThreadActions(erase = { erased += it }, download = { again = it }), showSaved = true) } }
        compose.onNodeWithText("42 %").assertIsDisplayed(); look("thread-saved", 1)
        compose.onNodeWithContentDescription("Arrêter le téléchargement").performClick(); assertEquals(listOf("v10"), erased)
        compose.onNodeWithContentDescription("Réessayer").performClick(); assertEquals("v11", again)
        compose.onNodeWithContentDescription("Effacer du téléphone").performClick(); compose.waitForIdle(); assertEquals(1, erased.size); shoot("thread-erase"); checkNoCutText()
        compose.onNodeWithText("Effacer du téléphone").performClick(); compose.waitForIdle(); assertEquals(listOf("v10", "v6"), erased)
    }

    @Test fun `asked by the player once, then the person chooses`() {
        var asked by mutableStateOf(true)
        show { InShell { ThreadContent(ui(), showSaved = asked) { asked = false } } }
        compose.onNodeWithText("Tout").performClick(); compose.waitForIdle(); compose.onNodeWithText("Demain").assertIsDisplayed()
    }

    @Test fun `closed by Android, the same part comes back`() {
        open(ui()); compose.onNodeWithText("Déjà fait").performClick(); compose.waitForIdle(); killAndReturn()
        compose.onNodeWithText("3 jours cette semaine").assertIsDisplayed()
    }

    @Test fun `a book opens its page, a past lesson plays again`() {
        var played = ""
        open(ui(), ThreadActions(play = { id, _ -> played = id }))
        compose.onNodeWithText("Déjà fait").performClick(); compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Leçon 1 · Explication", substring = true)); swipe()
        compose.onAllNodesWithText("Leçon 1 · Explication", substring = true).onFirst().performClick(); assertEquals("t1", played)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Kitâb at-Tawhîd")); compose.onNodeWithText("Kitâb at-Tawhîd").performClick(); compose.waitForIdle()
        assertEquals(Route.Book("tawhid"), shell.current)
    }

    @Test fun `a long history stays light`() {
        val many = (1L..200).flatMap { listOf(World.journal(it, "listen", "t1", 600), World.journal(it, "lesson_done", "v6")) }
        open(ui(World.learning(Person(journal = many)))); compose.onNodeWithText("Déjà fait").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Voir plus loin")); compose.onNodeWithText("Voir plus loin").assertIsDisplayed()
    }

    private fun picture(name: String, state: ThreadUi, done: String? = null, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false, online: Boolean = true, pages: Int = 1) {
        show(language, w, h, font, dark) { InShell(online = online) { ThreadContent(state) } }
        if (done != null) { compose.onNodeWithText(done).performClick(); compose.waitForIdle() }
        look("thread-$name", pages)
    }
    private val rich get() = World.learning(World.person.let { p -> Person(p.progress, p.journal + World.journal(0, "lesson_done", "v6") + (1..5).map { World.journal(0, "card_review", "c$it") } + World.journal(2, "word_known", "صبر"), p.plan, p.refs, p.saved) }, downloads = downloads)

    @Test fun `picture, coming`() = picture("coming", ui())
    @Test fun `picture, small`() = picture("small", ui(), w = 320, h = 640, pages = 2)
    @Test fun `picture, done`() = picture("done", ui(rich), "Déjà fait", pages = 3)
    @Test fun `picture, done, dark, small`() = picture("done-dark", ui(rich), "Déjà fait", dark = true, w = 320, h = 640, pages = 2)
    @Test fun `picture, 200 percent`() = picture("200", ui(), font = 2f, w = 320, h = 640, pages = 3)
    @Test fun `picture, done, 200 percent`() = picture("done-200", ui(rich), "Déjà fait", font = 2f, w = 320, h = 640, pages = 5)
    @Test fun `picture, Arabic`() = picture("ar", ui(World.learning(language = "ar")), language = "ar")
    @Test fun `picture, Arabic, done`() = picture("ar-done", ui(World.learning(language = "ar")), "ما تمّ", language = "ar", pages = 2)
    @Test fun `picture, offline`() = picture("offline", ui(World.learning(online = false, downloads = downloads)), online = false)
    @Test fun `picture, turned`() = picture("turned", ui(), w = 740, h = 360)
    @Test fun `picture, nothing`() { picture("none", ui(World.learning(Person()))); compose.onNodeWithText("Déjà fait").performClick(); compose.waitForIdle(); look("thread-none-done", 1)
        compose.onNodeWithText("À venir").performClick(); compose.onNodeWithText("Livres suivis").performClick(); compose.waitForIdle(); look("thread-none-books", 1) }
    @Test fun `loading, broken`() { var again = 0
        open(ThreadUi(Phase.BROKEN, World.today), ThreadActions(retry = { again++ })); compose.onNodeWithText("Réessayer").performClick(); assertEquals(1, again) }
}
