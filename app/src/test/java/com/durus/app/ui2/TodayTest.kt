package com.durus.app.ui2

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.Person
import com.durus.app.ui2.data.Shelf
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.screen.Kicker
import com.durus.app.ui2.screen.Phase
import com.durus.app.ui2.screen.PlanActions
import com.durus.app.ui2.screen.TodayActions
import com.durus.app.ui2.screen.TodayContent
import com.durus.app.ui2.screen.TodayUi
import com.durus.app.ui2.screen.shownShift
import com.durus.app.ui2.screen.todayUi
import com.durus.core.hijri.EventAnswer
import com.durus.core.hijri.HijriEvent
import com.durus.core.hijri.HijriCalendar
import com.durus.core.progress.PathState
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aujourd'hui: what it decides to show, what a finger does, and pictures. */
class TodayTest : ScreenTest() {
    private fun ui(l: Learning = World.learning(), first: Boolean = false, reopened: Boolean = false) = todayUi(l, first, reopened)
    private val whiteDays get() = World.shelf(event = listOf("v8"))

    // ---- what it shows ----

    @Test fun `the lesson that was begun comes first, with the minutes left`() {
        val s = ui()
        assertEquals("t2", s.hero!!.video.id); assertEquals(Kicker.RESUME, s.hero!!.kicker); assertTrue(s.hero!!.resume); assertEquals(63, s.hero!!.minutes)
        assertEquals("s1", s.hero!!.scholarId); assertEquals("الدرس الثاني ــ شرح كتاب التوحيد", s.hero!!.video.titleAr)
        assertEquals(listOf("v6", "v7"), s.next.map { it.video.id }); assertEquals(World.today.plusDays(1), s.next[0].day)
        assertEquals(listOf(true, true, true, false, false, false, false), s.week.map { it.done })
        assertEquals(15, s.hijri!!.day); assertEquals(PathState.CURRENT, s.path.first().state)
    }

    @Test fun `once a lesson is finished today, the next one is only offered`() {
        val p = Person(
            listOf(World.place("t1", 1f, 0)), listOf(World.journal(0, "listen", "t1", 5_000), World.journal(0, "lesson_done", "t1")), cards = listOf(World.card(1, "t1")),
        )
        val s = ui(World.learning(p))
        assertEquals(Kicker.ONE_MORE, s.hero!!.kicker); assertEquals("t2", s.hero!!.video.id); assertTrue(s.lessonWords)
        assertEquals(PathState.DONE, s.path.first().state)
    }

    @Test fun `the first day, the welcome lesson, and no question about subjects`() {
        val s = ui(World.learning(Person(), choices = Choices()))
        assertEquals("v9", s.hero!!.video.id); assertEquals(Kicker.WELCOME, s.hero!!.kicker); assertTrue(s.subjects.isEmpty())
    }

    @Test fun `after the first lesson, the subjects are asked once`() {
        assertEquals(6, ui(World.learning(choices = Choices())).subjects.size)
        assertTrue(ui(World.learning(choices = Choices(subjectsAsked = true))).subjects.isEmpty())
    }

    @Test fun `without network, a lesson that is in the phone`() {
        val s = ui(World.learning(online = false, downloads = listOf(World.saved("v7"))))
        assertEquals("v7", s.hero!!.video.id); assertFalse(s.hero!!.video.needsNetwork); assertTrue(s.next.first { it.video.id == "v6" }.video.needsNetwork)
    }

    @Test fun `without network and without a download, the card says so`() = assertTrue(ui(World.learning(online = false)).hero!!.video.needsNetwork)

    @Test fun `no catalogue yet`() { val s = ui(World.learning(Person(), Shelf())); assertNull(s.hero); assertFalse(s.catalogue) }

    @Test fun `the event comes at the first opening only, and never twice the same day once answered`() {
        assertEquals(HijriEvent.WHITE_DAYS, ui().event!!.notice.event)
        assertFalse("no lesson about it: the chip alone", ui(first = true).event!!.open)
        val l = World.learning(shelf = whiteDays)
        assertTrue(ui(l, first = true).event!!.open); assertEquals("v8", ui(l, first = true).event!!.lesson!!.id)
        assertFalse(ui(l).event!!.open); assertTrue(ui(l, reopened = true).event!!.open)
        val closed = World.learning(shelf = whiteDays, choices = Choices(answers = listOf(EventAnswer(HijriEvent.WHITE_DAYS, World.today.toEpochDay(), false))))
        assertFalse(ui(closed, first = true).event!!.open)
    }

    @Test fun `the day added by hand moves the date this month, not the next one`() {
        val c = Choices(hijri = HijriCalendar.shift(World.today, 1))
        assertEquals(16, ui(World.learning(choices = c)).hijri!!.day); assertEquals(1, shownShift(World.learning(choices = c)))
        val later = LocalDate.of(2027, 3, 1)
        assertEquals(0, shownShift(World.learning(choices = c, today = later)))
        assertEquals(ui(World.learning(today = later)).hijri, ui(World.learning(choices = c, today = later)).hijri)
    }

    // ---- what a finger does ----

    @Test fun `watch, another idea, plan`() {
        var played = 0; var day: LocalDate? = null; var removed = 0
        show { InShell { r -> if (r == Route.Today) TodayContent(ui(), TodayActions(play = { played++ }, plan = PlanActions(day = { _, d -> day = d }, remove = { removed++ }))) } }
        compose.onNodeWithText("Reprendre · il reste 63 min").performClick(); assertEquals(1, played)
        compose.onNodeWithText("Prévoir").performClick(); compose.waitForIdle(); shoot("when"); checkTouchTargets()
        compose.onNodeWithText("Demain").performClick(); compose.waitForIdle(); assertEquals(World.today.plusDays(1), day)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Autre chose")); swipe(); compose.onNodeWithText("Autre chose").performClick(); compose.waitForIdle(); assertEquals(Route.Explore, shell.current)
    }

    @Test fun `an update waits - a dot on the wheel, heard too`() {
        show { InShell { TodayContent(ui(), TodayActions(), update = true) } }; look("today-update", 1)
        compose.onNodeWithContentDescription("Réglages, mise à jour", substring = true).assertExists()
    }

    @Test fun `the date opens its sheet, one touch changes the day`() {
        var shift: Int? = null
        show { InShell { TodayContent(ui(), TodayActions(shift = { shift = it })) } }
        compose.onNodeWithText("15 Rajab 1448", substring = true).performClick(); compose.waitForIdle(); shoot("hijri"); checkTouchTargets(); checkNoCutText()
        compose.onNodeWithText("+ 1 jour").performClick(); assertEquals(1, shift)
    }

    @Test fun `the event - watch, close`() {
        var watched = 0; var closed = 0
        show { InShell { TodayContent(ui(World.learning(shelf = whiteDays), first = true), TodayActions(playEvent = { watched++ }, closeEvent = { closed++ })) } }
        look("today-event", 1)
        compose.onNodeWithTag("event-card").assertIsDisplayed(); compose.onNodeWithText("Le jeûne des jours blancs").performClick(); assertEquals(1, watched)
        compose.onNodeWithContentDescription("Fermer cette proposition").performClick(); assertEquals(1, closed)
        compose.onNodeWithText("Reprendre · il reste 63 min").assertExists()
    }

    @Test fun `turned, the screen keeps its sheet`() {
        show { InShell { TodayContent(ui()) } }
        compose.onNodeWithText("15 Rajab 1448", substring = true).performClick(); compose.waitForIdle(); killAndReturn()
        compose.onNodeWithText("Calcul").assertIsDisplayed()
    }

    // ---- pictures ----

    private fun picture(name: String, state: TodayUi, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false, online: Boolean = true, pages: Int = 2) {
        show(language, w, h, font, dark) { InShell(online = online) { TodayContent(state) } }
        look("today-$name", pages)
    }

    @Test fun `picture, clear`() = picture("clear", ui())
    @Test fun `picture, small phone`() = picture("small", ui(), w = 320, h = 640)
    @Test fun `picture, dark`() = picture("dark", ui(World.learning(choices = Choices())), dark = true)
    @Test fun `picture, turned`() = picture("turned", ui(), w = 740, h = 360)
    @Test fun `picture, 200 percent`() = picture("200", ui(World.learning(shelf = whiteDays), first = true), w = 320, h = 640, font = 2f, pages = 5)
    @Test fun `picture, Arabic`() = picture("ar", ui(World.learning(shelf = whiteDays, language = "ar"), first = true), language = "ar")
    @Test fun `picture, Arabic, 200 percent, dark`() = picture("ar-200", ui(World.learning(language = "ar")), language = "ar", font = 2f, dark = true, pages = 3)
    @Test fun `picture, English`() = picture("en", ui(World.learning(language = "en")), language = "en")
    @Test fun `picture, offline`() = picture("offline", ui(World.learning(online = false)), online = false)
    @Test fun `picture, first day`() = picture("first", ui(World.learning(Person(), choices = Choices())))
    @Test fun `picture, no catalogue`() = picture("none", ui(World.learning(Person(), Shelf())), pages = 1)
    @Test fun `picture, broken`() { var again = 0
        show { InShell { TodayContent(TodayUi(Phase.BROKEN, World.today), TodayActions(retry = { again++ })) } }; look("today-broken", 1)
        compose.onNodeWithText("Réessayer").performClick(); assertEquals(1, again) }
    @Test fun `picture, loading`() { show { InShell { TodayContent(TodayUi(today = World.today)) } }; shoot("today-loading"); checkNoCutText() }
}
