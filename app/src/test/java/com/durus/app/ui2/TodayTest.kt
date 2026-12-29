package com.durus.app.ui2

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.durus.app.data.userdb.schema.CardRow
import com.durus.app.data.userdb.schema.JournalRow
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.CompilationInfo
import com.durus.app.ui2.data.LearningPath
import com.durus.app.ui2.data.PathLesson
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.Person
import com.durus.app.ui2.data.Shelf
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ShelfKind
import com.durus.app.ui2.screen.afterDay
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
        assertEquals("t2", s.hero!!.video.id); assertEquals(Kicker.RESUME, s.hero!!.kicker); assertTrue(s.hero!!.resume); assertTrue(s.hero!!.piece); assertEquals(15, s.hero!!.minutes)
        assertEquals("s1", s.hero!!.scholarId); assertEquals("الدرس الثاني ــ شرح كتاب التوحيد", s.hero!!.video.titleAr)
        assertEquals(listOf("v6", "v7"), s.next.map { it.video.id }); assertEquals(World.today.plusDays(1), s.next[0].day)
        assertEquals(listOf(true, true, true, false, false, false, false), s.week.map { it.done })
        assertEquals(15, s.hijri!!.day); assertEquals(PathState.CURRENT, s.path.first().state)
    }

    @Test fun `once a lesson is finished today, the next one is free`() {
        val p = Person(
            listOf(World.place("t1", 1f, 0)), listOf(World.journal(0, "listen", "t1", 5_000), World.journal(0, "lesson_done", "t1")), cards = listOf(World.card(1, "t1")),
        )
        val s = ui(World.learning(p))
        assertEquals("the card is left: not complete yet", Kicker.FREE, s.hero!!.kicker); assertEquals("t2", s.hero!!.video.id); assertTrue(s.lessonWords)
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

    // ---- the day and the path ----

    private fun path(id: String, vararg lessons: Pair<String, Int>) = LearningPath(
        id, "prayer", "كتاب", null, "Le savant", "الشيخ", "c1", "Chaîne", "PL$id", lessons.map { PathLesson(it.first, "الدرس", it.second) },
    )
    private val salah = path("salah", "p1" to 3_600, "p2" to 480, "p3" to 3_600)
    private val wudu = path("wudu", "w1" to 600, "w2" to 600)
    private val both = listOf(salah, wudu)
    private fun row(id: String, sec: Int, total: Int, done: Boolean = false, at: Long = 1) = ProgressRow(id, sec * 1000L, total * 1000L, done, null, 0, at)
    private fun on(l: Learning) = todayUi(l, false, false, both)
    private fun walking(journal: List<JournalRow> = emptyList(), sec: Int = 900, cards: List<CardRow> = emptyList(), more: List<ProgressRow> = emptyList()) = Person(
        progress = listOf(row("p1", sec, 3_600, at = 5)) + more, journal = listOf(World.journal(1, "listen", "p1", 900)) + journal, plan = World.person.plan, cards = cards,
    )

    @Test fun `the next step of the path is the video of the day, a long lesson by a piece that goes on the next day`() {
        val s = on(World.learning(walking()))
        assertEquals("p1", s.hero!!.video.id); assertEquals(Kicker.RESUME, s.hero!!.kicker); assertTrue(s.hero!!.piece); assertEquals(15, s.hero!!.minutes)
        assertEquals("salah", s.hero!!.list!!.key.substringAfterLast(':')); assertEquals(0, s.hero!!.list!!.index)
        assertEquals("10 min done: 5 left", 5, on(World.learning(walking(listOf(World.journal(0, "listen", "p1", 600))))).hero!!.minutes)
        assertEquals("what is left is short: whole", 19, on(World.learning(walking(sec = 3_600 - 19 * 60))).hero!!.minutes)
    }

    @Test fun `a lesson left at 80 percent is resumed, not skipped, and one merely opened is not counted`() {
        val almost = on(World.learning(Person(progress = listOf(row("p1", 3_600, 3_600, done = true, at = 1), row("p2", 384, 480, at = 2)))))
        assertEquals("p2", almost.hero!!.video.id); assertEquals(Kicker.RESUME, almost.hero!!.kicker)
        val opened = on(World.learning(Person(progress = listOf(row("p1", 3_600, 3_600, done = true, at = 1), row("p2", 2, 480, at = 2)))))
        assertEquals("p2", opened.hero!!.video.id); assertEquals(Kicker.NEXT_LESSON, opened.hero!!.kicker)
    }

    @Test fun `the piece heard and no card - the day is complete, and nothing more is asked`() {
        val s = on(World.learning(walking(listOf(World.journal(0, "listen", "p1", 900)), sec = 1_800)))
        assertEquals(Kicker.COMPLETE, s.hero!!.kicker); assertTrue(s.hero!!.free); assertTrue(s.path.all { it.state == PathState.DONE }); assertEquals(2, s.path.size)
        assertTrue(s.next.isEmpty())
    }

    @Test fun `with cards, the video then the cards`() {
        val heard = listOf(World.journal(0, "listen", "p1", 900))
        val waiting = on(World.learning(walking(heard, cards = listOf(World.card(1, "p1")))))
        assertEquals(Kicker.FREE, waiting.hero!!.kicker); assertEquals(PathState.CURRENT, waiting.path[1].state); assertFalse(waiting.next.isEmpty())
        val done = on(World.learning(walking(heard + World.journal(0, "card_review", "g1"))))
        assertEquals(Kicker.COMPLETE, done.hero!!.kicker)
    }

    @Test fun `another lesson does not replace the path, a lesson kept in the phone does`() {
        val other = listOf(World.journal(0, "listen", "v7", 1_200), World.journal(0, "lesson_done", "v7"))
        assertEquals(PathState.CURRENT, on(World.learning(walking(other))).path.first().state)
        val offline = on(World.learning(walking(other), online = false, downloads = listOf(World.saved("v7"))))
        assertEquals(PathState.DONE, offline.path.first().state)
    }

    @Test fun `without network - the lesson of the path when it is in the phone, else another one that is`() {
        val there = on(World.learning(walking(), online = false, downloads = listOf(World.saved("p1"), World.saved("v7"))))
        assertEquals("p1", there.hero!!.video.id); assertFalse(there.hero!!.video.needsNetwork)
        assertEquals("v7", on(World.learning(walking(), online = false, downloads = listOf(World.saved("v7")))).hero!!.video.id)
        val none = on(World.learning(walking(), online = false))
        assertEquals("p1", none.hero!!.video.id); assertTrue(none.hero!!.video.needsNetwork)
    }

    @Test fun `a lesson of a path merely touched takes no day over`() {
        val touched = Person(progress = listOf(row("p1", 5, 3_600)), journal = listOf(World.journal(14, "listen", "p1", 5), World.journal(0, "listen", "v7", 900)))
        val s = on(World.learning(touched))
        assertNull(s.hero!!.list); assertEquals(PathState.DONE, s.path.first().state)
    }

    @Test fun `a path left for two weeks is offered, and any lesson counts`() {
        val old = Person(progress = listOf(row("p1", 900, 3_600)), journal = listOf(World.journal(15, "listen", "p1", 900), World.journal(0, "listen", "v7", 900)))
        val s = on(World.learning(old))
        assertEquals("p1", s.hero!!.video.id); assertEquals(PathState.DONE, s.path.first().state)
    }

    @Test fun `several paths - the one used last - and a finished one gives its place`() {
        val two = on(World.learning(walking(more = listOf(row("w1", 60, 600, at = 9)))))
        assertEquals("w1", two.hero!!.video.id); assertFalse(two.hero!!.piece); assertEquals(9, two.hero!!.minutes)
        val ended = listOf(row("w1", 600, 600, done = true, at = 9), row("w2", 600, 600, done = true, at = 10))
        assertEquals("p1", on(World.learning(walking(more = ended))).hero!!.video.id)
        val all = Person(progress = ended, journal = listOf(World.journal(1, "lesson_done", "w2")))
        assertNull("no path left: the lesson of the day, as before", on(World.learning(all)).hero!!.list)
    }

    @Test fun `no path begun - the lesson of the day, and any lesson is the video`() {
        assertNull(on(World.learning()).hero!!.list)
        val p = Person(journal = listOf(World.journal(0, "listen", "v7", 900)))
        assertEquals(Kicker.COMPLETE, on(World.learning(p)).hero!!.kicker)
    }

    @Test fun `a path begun today takes nothing back from what was watched before it`() {
        val p = Person(progress = listOf(row("p1", 90, 3_600)), journal = listOf(World.journal(0, "listen", "v7", 900), World.journal(0, "listen", "p1", 90)))
        val s = on(World.learning(p))
        assertEquals("p1", s.hero!!.video.id); assertEquals(Kicker.COMPLETE, s.hero!!.kicker)
    }

    @Test fun `complete - no number, no « one more », and the path asks for no day`() {
        var played = 0
        val s = on(World.learning(walking(listOf(World.journal(0, "listen", "p1", 900)))))
        show { InShell { TodayContent(s, TodayActions(play = { played++ })) } }; look("today-complete", 1)
        compose.onNodeWithText("Ta journée est complète. Le reste est libre.").assertExists()
        compose.onNodeWithTag("watch").assertTextEquals("Regarder").performClick(); assertEquals(1, played)
        compose.onNodeWithText("Prévoir").assertDoesNotExist(); compose.onNodeWithText("Ensuite").assertDoesNotExist()
        compose.onNodeWithText("Une de plus", substring = true).assertDoesNotExist()
    }

    // ---- what a finger does ----

    @Test fun `watch, another idea, plan`() {
        var played = 0; var day: LocalDate? = null; var removed = 0
        show { InShell { r -> if (r == Route.Today) TodayContent(ui(), TodayActions(play = { played++ }, plan = PlanActions(day = { _, d -> day = d }, remove = { removed++ }))) } }
        compose.onNodeWithText("Reprendre · 15 min").performClick(); assertEquals(1, played)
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
        compose.onNodeWithText("Reprendre · 15 min").assertExists()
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
    /** For who cannot read: the Qur'an is seen on opening, its icon above the day, on a small phone with large text. */
    @Test fun `the Quran is in sight without scrolling`() {
        val s = ui(World.learning(shelf = whiteDays), first = true)
        show("fr", 320, 640, 2f) { InShell { TodayContent(s) } }
        compose.onNodeWithTag("to-quran").assertIsDisplayed()
        compose.onNodeWithText("Coran", useUnmergedTree = true).assertIsDisplayed()
        checkTouchTargets(); checkNoCutText(); shoot("today-quran-small")
        compose.onNodeWithTag("to-quran").performClick(); compose.waitForIdle()
        assertEquals(Route.Quran, shell.current)
    }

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
    // ---- after the day: the compilations ----

    private fun comp(id: String, subject: String) = CompilationInfo(id, "Compilation $id", "Compilation $id", "مجموعة $id", subject, emptyList(), 3, 420, "x")
    private val comps = listOf(comp("a1", "arabic"), comp("f1", "fasting"), comp("p1", "prayer"), comp("h1", "hajj"))
    private fun after(subjects: List<String>, day: LocalDate = World.today) = afterDay(comps, subjects, day, "fr").map { it.id }

    @Test fun `two compilations at most, the subject of the path or of the person first`() {
        assertEquals(listOf("p1", "h1"), after(listOf("wudu", "hajj", "arabic")))
        assertEquals("p1", after(listOf("prayer")).first()); assertEquals(2, after(listOf("prayer")).size)
        assertEquals("nothing near: another one each day", 4, (0L..3L).map { after(emptyList(), World.today.plusDays(it)).first() }.toSet().size)
        assertEquals(after(emptyList()), after(emptyList()))
        assertTrue(afterDay(emptyList(), listOf("prayer"), World.today, "fr").isEmpty())
    }

    @Test fun `they change nothing of the day, and are not offered without internet or lessons`() {
        val without = ui(); val with = todayUi(World.learning(), false, false, emptyList(), comps)
        assertEquals(2, with.after.size); assertEquals(without, with.copy(after = emptyList()))
        assertTrue(todayUi(World.learning(online = false), false, false, emptyList(), comps).after.isEmpty())
        assertTrue(todayUi(World.learning(Person(), Shelf()), false, false, emptyList(), comps).after.isEmpty())
    }

    @Test fun `after your day - at the bottom, a touch opens one or all of them`() {
        val s = todayUi(World.learning(), false, false, emptyList(), comps)
        var at: Route? = null
        show { InShell { r -> at = r; if (r == Route.Today) TodayContent(s) } }
        fun tap(text: String) { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text)); compose.onNodeWithText(text).performClick(); compose.waitForIdle() }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Après ta journée")); shoot("today-after")
        tap(s.after[0].title); assertEquals(Route.Compilation(s.after[0].id), at)
        compose.runOnUiThread { shell.back() }; compose.waitForIdle()
        tap("Toutes les compilations"); assertEquals(Route.Shelf(ShelfKind.COMPILATIONS), at)
    }

    @Test fun `picture, after your day in Arabic, 200 percent`() {
        val s = todayUi(World.learning(language = "ar"), false, false, emptyList(), comps)
        show("ar", 320, 640, 2f, true) { InShell { TodayContent(s) } }; look("today-after-ar", 6)
    }

    @Test fun `picture, loading`() { show { InShell { TodayContent(TodayUi(today = World.today)) } }; shoot("today-loading"); checkNoCutText() }
}
