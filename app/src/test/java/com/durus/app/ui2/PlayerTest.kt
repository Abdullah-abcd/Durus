package com.durus.app.ui2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.durus.app.data.model.QueueContext
import com.durus.app.player.Playback
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.Person
import com.durus.app.ui2.screen.Place
import com.durus.app.ui2.screen.PictureActions
import com.durus.app.ui2.screen.PlayerActions
import com.durus.app.ui2.screen.PlayerContent
import com.durus.app.ui2.screen.PlayerUi
import com.durus.app.ui2.screen.Stage
import com.durus.app.ui2.screen.below
import com.durus.app.ui2.screen.clockText
import com.durus.app.ui2.screen.playerUi
import com.durus.app.ui2.screen.speedText
import com.durus.core.hijri.HijriEvent
import com.durus.core.player.BlockReason
import com.durus.core.player.Exit
import com.durus.core.player.PlayerView
import com.durus.app.data.InTheApp
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.data.COMPILATION_KEY
import com.durus.core.catalog.ExtractId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The player: what each state shows, what a finger does, pictures. The film itself and YouTube: only on a phone. */
class PlayerTest : ScreenTest() {
    private val blocked = PlayerView(PlayerView.Status.Blocked, reason = BlockReason.BotCheck, exits = listOf(Exit.Embed, Exit.PlanTomorrow))
    private fun list(l: Learning, id: String) = l.item(id)!!.let { item ->
        if (id.startsWith("t")) QueueContext("book:c1:tawhid", "Livre", (1..12).map { l.item("t$it")!! }, id.drop(1).toInt() - 1) else QueueContext("v:$id", item.title, listOf(item))
    }
    @Test fun `a recitation that goes on says which surah it is`() {
        val item = com.durus.app.data.model.QueueItem("q18", "سورة الكهف", "قناة", 1_800, "c1")
        fun surah(ctx: com.durus.app.data.model.QueueContext) = playerUi(null, Playback.UiState(context = ctx), PlayerView(), false, null, 1f, false).surah
        assertEquals(18, surah(com.durus.app.data.repo.SurahChain.list("Bandar Balîla", 18, item))); assertNull(surah(com.durus.app.data.model.QueueContext.single(item)))
    }

    private fun ui(
        id: String = "v6", l: Learning = World.learning(), view: PlayerView = PlayerView(), event: HijriEvent? = null, state: (QueueContext) -> Playback.UiState = { Playback.UiState(it, it, isPlaying = true) },
    ): PlayerUi = playerUi(l, state(list(l, id)), view, false, below(l, id, event), 1f, false, event)
    private val ended: (QueueContext) -> Playback.UiState = { Playback.UiState(it, it, ended = true) }
    private val refused: (QueueContext) -> Playback.UiState = { Playback.UiState(it, null, error = Playback.NETWORK_REFUSED) }

    // ---- what it shows ----

    @Test fun `each state of the player has its own page`() {
        assertEquals(Stage.PLAYING, ui().stage)
        assertEquals(Stage.PAUSED, ui { Playback.UiState(it, it) }.stage)
        assertEquals(Stage.LOADING, ui { Playback.UiState(it, null, loading = true) }.stage)
        assertEquals(Stage.ENDED, ui(state = ended).stage)
        assertEquals(Stage.NO_NETWORK, ui { Playback.UiState(it, null, error = "network") }.stage)
        ui(view = blocked, state = refused).let { assertEquals(Stage.BLOCKED, it.stage); assertTrue(it.official); assertFalse(it.gone) }
        ui(view = PlayerView(PlayerView.Status.Blocked, reason = BlockReason.Gone)) { Playback.UiState(it, null, error = "Gone") }.let { assertTrue(it.gone); assertFalse(it.official) }
        assertEquals("cut at once: no need to wait for two tries", Stage.NO_NETWORK, ui(l = World.learning(online = false)) { Playback.UiState(it, null, loading = true) }.stage)
        assertEquals("a lesson in the phone does not need it", Stage.LOADING, ui(l = World.learning(online = false, downloads = listOf(World.saved("v6")))) { Playback.UiState(it, null, loading = true) }.stage)
        assertEquals(Stage.NOTHING, playerUi(World.learning(), Playback.UiState(), PlayerView(), false, null, 1f, false).stage)
    }

    @Test fun `in a book - its name, its lesson, the next one`() {
        val s = ui("t3")
        assertEquals("Kitâb at-Tawhîd", s.book!!.title); assertEquals(3, s.book!!.lesson); assertTrue(s.hasNext); assertEquals("t4", s.below.next!!.id)
        assertNull(ui().book); assertFalse(ui().hasNext)
    }

    @Test fun `five lines at most, never one that was seen`() {
        val b = ui("t3").below
        val all = b.eventLessons + listOfNotNull(b.next) + b.further + b.complement
        assertTrue(all.size <= 5); assertTrue(all.none { it.id == "t1" }); assertEquals(all.size, all.distinctBy { it.id }.size)
    }

    @Test fun `after three recommended lessons in a row, the plan comes first`() {
        assertFalse(ui().below.planFirst)
        val b = ui(l = World.learning(choices = Choices(chain = 3))).below
        assertTrue(b.planFirst); assertEquals("t2", b.plan!!.id)
    }

    @Test fun `opened from the event, the event comes first`() {
        val l = World.learning(shelf = World.shelf(event = listOf("v8", "v9")))
        assertEquals(listOf("v8"), ui("v9", l, event = HijriEvent.WHITE_DAYS).below.eventLessons.map { it.id }); assertTrue(ui("v9", l).below.eventLessons.isEmpty())
    }

    @Test fun `the cards come at the end only, and later is heard`() {
        val p = Person(World.person.progress, World.person.journal, World.person.plan, cards = listOf(World.card(1, "v6"), World.card(2, "v6"), World.card(3, "t1")))
        assertEquals(0, ui(l = World.learning(p)).cards)
        ui(l = World.learning(p), state = ended).let { assertEquals(2, it.cards); assertTrue(it.lessonCards) }
        ui("v7", World.learning(p), state = ended).let { assertEquals(3, it.cards); assertFalse(it.lessonCards) }
        assertEquals(0, ui(l = World.learning(p, choices = Choices(wordsLater = World.today.toEpochDay())), state = ended).cards)
    }

    @Test fun `who has no card is offered the first one at the end, not after the Qur'an`() {
        val none = Person(World.person.progress, World.person.journal, World.person.plan)
        assertFalse(ui(l = World.learning(none)).firstCard); assertTrue(ui(l = World.learning(none), state = ended).firstCard)
        assertFalse(ui(l = World.learning(none, choices = Choices(wordsLater = World.today.toEpochDay())), state = ended).firstCard)
        val some = Person(World.person.progress, World.person.journal, World.person.plan, cards = listOf(World.card(1, "v6")))
        assertFalse(ui(l = World.learning(some), state = ended).firstCard)
        val surah: (QueueContext) -> Playback.UiState = { Playback.UiState(it.copy(key = "quran:18:x"), it.copy(key = "quran:18:x"), ended = true) }
        ui(l = World.learning(some), state = surah).let { assertEquals(0, it.cards); assertFalse(it.firstCard) }
        assertFalse(ui(l = World.learning(none), state = surah).firstCard)
    }

    @Test fun `while cards are offered, the next lesson waits`() {
        val l = World.learning(Person(World.person.progress, World.person.journal, World.person.plan))
        var stopped = 0
        show { Page(ui("t3", l) { ended(it).copy(upNext = next(l, it)) }, PlayerActions(PictureActions(stopNext = { stopped++ }))) }
        compose.waitUntil(5_000) { stopped > 0 }
    }

    @Test fun `times and speeds`() {
        assertEquals("0:00", clockText(0)); assertEquals("9:12", clockText(552_000)); assertEquals("1:33:00", clockText(5_580_000))
        assertEquals("1×", speedText(1f, "fr")); assertEquals("1,25×", speedText(1.25f, "fr")); assertEquals("1.25×", speedText(1.25f, "ar"))
    }

    // ---- what a finger does ----

    @Composable private fun Page(state: PlayerUi, actions: PlayerActions = PlayerActions(), full: Boolean = false, bare: Boolean = false) {
        InShell(online = state.online, player = { PlayerContent(state, MutableStateFlow(Place(63_000, 552_000)), actions, full, bare) }) { }
        LaunchedEffect(Unit) { shell.openPlayer() }
    }

    @Test fun `gestures - one touch, two touches, held, pulled down`() {
        val said = ArrayList<String>()
        show { Page(ui(), PlayerActions(PictureActions(small = { said += "small" }, jump = { said += "$it" }, hold = { said += "hold $it" }))) }
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
        compose.onNodeWithTag("picture").performTouchInput { doubleClick(center.copy(x = width * 0.9f, y = height * 0.35f)) }; compose.waitForIdle()
        compose.onNodeWithTag("picture").performTouchInput { doubleClick(center.copy(x = width * 0.1f, y = height * 0.35f)) }; compose.waitForIdle()
        compose.onNodeWithTag("picture").performTouchInput { longClick(center.copy(x = width * 0.8f, y = height * 0.35f)) }; compose.waitForIdle()
        compose.onNodeWithTag("picture").performTouchInput { swipeDown(height * 0.3f, height * 0.95f) }; compose.waitForIdle()
        assertEquals(listOf("10", "-10", "hold true", "hold false", "small"), said)
        compose.mainClock.advanceTimeBy(4_000); compose.waitForIdle(); compose.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().let { assertTrue("the buttons go away", it.isEmpty()) }
    }

    @Test fun `paused from the headset or the notification - the buttons and the way out come back`() {
        var state by mutableStateOf(ui())
        show { Page(state) }
        compose.mainClock.advanceTimeBy(4_000); compose.waitForIdle(); compose.onNodeWithContentDescription("Réduire la leçon").assertDoesNotExist()
        compose.runOnUiThread { state = ui { Playback.UiState(it, it) } }; compose.waitForIdle()
        compose.mainClock.advanceTimeBy(10_000); compose.onNodeWithContentDescription("Réduire la leçon").assertIsDisplayed(); compose.onNodeWithContentDescription("Lecture").assertIsDisplayed()
        // Still a touch hides them, to see the picture.
        compose.onNodeWithTag("picture").performTouchInput { click(center.copy(x = width * 0.8f, y = height * 0.35f)) }; compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithContentDescription("Réduire la leçon").assertDoesNotExist()
    }

    @Test fun `the speed is chosen in a sheet`() {
        var speed = 0f
        show { Page(ui(), PlayerActions(setSpeed = { speed = it })) }
        compose.onNodeWithContentDescription("Vitesse").performClick(); compose.waitForIdle(); shoot("player-speed"); checkTouchTargets()
        compose.onNodeWithText("1,5×").performClick(); assertEquals(1.5f, speed)
    }

    @Test fun `YouTube refuses - retry, the other video, tomorrow`() {
        val said = ArrayList<String>()
        show { Page(ui(view = blocked, state = refused), PlayerActions(PictureActions(retry = { said += "retry" }, official = { said += "official" }, tomorrow = { said += "tomorrow" }))) }
        look("player-refused", 1)
        for (b in listOf("Réessayer", "Ouvrir la vidéo de secours", "Prévoir pour demain")) compose.onNodeWithText(b).performClick()
        assertEquals(listOf("retry", "official", "tomorrow"), said)
    }

    @Test fun `keep, plan, open another lesson`() {
        val said = ArrayList<String>()
        show { Page(ui("t3"), PlayerActions(keep = { said += "keep ${it.id}" }, open = { said += "open $it" }, toPlan = { said += "plan" })) }
        compose.onNodeWithText("Garder").performClick()
        compose.onNodeWithText("Prévoir").performClick(); compose.waitForIdle(); compose.onNodeWithText("Quand ?").assertIsDisplayed(); compose.onNodeWithContentDescription("Fermer").performClick(); compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Leçon 4", substring = true)); compose.onAllNodesWithText("Leçon 4", substring = true)[0].performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Revenir à mon plan")); compose.onNodeWithText("Revenir à mon plan").performClick()
        assertEquals(listOf("keep t3", "open t4", "plan"), said)
    }

    @Test fun `a passage can be kept as soon as the lesson plays, without looking for it above`() {
        val stage = androidx.compose.runtime.mutableStateOf(ui().copy(stage = Stage.LOADING))
        show(fontScale = 2f) { InShell(player = { PlayerContent(stage.value, MutableStateFlow(Place(0, 552_000))) }) { }; LaunchedEffect(Unit) { shell.openPlayer() } }
        compose.onNodeWithText("Garder ce passage").assertDoesNotExist()
        stage.value = stage.value.copy(stage = Stage.PLAYING); compose.waitForIdle()
        compose.onNodeWithText("Garder ce passage").assertIsDisplayed()
    }

    @Test fun `a passage is kept - the lesson waits, then goes on`() {
        val stage = androidx.compose.runtime.mutableStateOf(ui().copy(subtitles = true)); val asked = ArrayList<Pair<Long, String?>>(); var closed: () -> Unit = {}; var toggles = 0
        show {
            InShell(player = {
                PlayerContent(
                    stage.value, MutableStateFlow(Place(63_000, 552_000)),
                    PlayerActions(PictureActions(toggle = { toggles++; stage.value = if (stage.value.stage == Stage.PLAYING) stage.value.copy(stage = Stage.PAUSED) else stage.value.copy(stage = Stage.PLAYING) })),
                    subtitles = { m, onWord -> com.durus.app.ui2.screen.SubtitleLine(com.durus.app.ui2.cards.CardRig.SAID, m, onWord) },
                    passage = { at, word, onClosed -> closed = onClosed; LaunchedEffect(at, word) { asked += at to word } },
                )
            }) { }
            LaunchedEffect(Unit) { shell.openPlayer() }
        }
        shoot("player-subtitles")
        compose.onNodeWithText("Garder ce passage").performClick(); compose.waitForIdle()
        assertEquals(Stage.PAUSED, stage.value.stage); assertEquals(listOf(63_000L to null), asked)
        compose.runOnUiThread { closed() }; compose.waitForIdle(); assertEquals(Stage.PLAYING, stage.value.stage)
        // Already stopped by the person: it stays stopped.
        stage.value = stage.value.copy(stage = Stage.PAUSED); compose.waitForIdle(); toggles = 0
        compose.onNodeWithText("Garder ce passage").performClick(); compose.waitForIdle(); compose.runOnUiThread { closed() }; compose.waitForIdle(); assertEquals(0, toggles)
        // A word of the subtitles, touched over the film.
        compose.onNodeWithText(com.durus.app.ui2.cards.CardRig.SAID).performTouchInput { down(androidx.compose.ui.geometry.Offset(width - 12f, height / 2f)); up() }; compose.waitForIdle()
        assertEquals("اليوم", asked.last().second)
    }

    @Test fun `two lines of subtitles do not cover pause`() {
        val line = "${com.durus.app.ui2.cards.CardRig.SAID} ${com.durus.app.ui2.cards.CardRig.NEXT} ${com.durus.app.ui2.cards.CardRig.SAID}"
        show(width = 320, height = 640) {
            InShell(player = { PlayerContent(ui().copy(subtitles = true), MutableStateFlow(Place(63_000, 552_000)), subtitles = { m, w -> com.durus.app.ui2.screen.SubtitleLine(line, m, w) }) }) { }
            LaunchedEffect(Unit) { shell.openPlayer() }
        }
        shoot("player-subtitles-2")
        val pause = compose.onNodeWithContentDescription("Pause").fetchSemanticsNode().boundsInRoot; val words = compose.onNodeWithText(line).fetchSemanticsNode().boundsInRoot
        assertTrue("$pause $words", pause.bottom <= words.top + 1)
    }

    @Test fun `the word under the finger`() {
        val line = "اليوم، نَقْرَأُ (book) بابا"
        fun at(part: String) = com.durus.app.ui2.screen.wordAt(line, line.indexOf(part) + 1)
        assertEquals("اليوم", at("اليوم")); assertEquals("نَقْرَأُ", at("نَقْرَأُ")); assertNull(at("book")); assertEquals("بابا", com.durus.app.ui2.screen.wordAt(line, line.length)); assertNull(com.durus.app.ui2.screen.wordAt("", 0))
    }

    @Test fun `opened from the draw - the way back, also when the lesson plays`() {
        val said = ArrayList<String>()
        show { Page(ui().copy(fromDraw = true), PlayerActions(toDraw = { said += "draw" }, toPlan = { said += "plan" })) }
        for (b in listOf("Revenir au tirage", "Revenir à mon plan")) { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(b)); compose.onNodeWithText(b).performClick() }
        assertEquals(listOf("draw", "plan"), said)
    }

    @Test fun `back closes the player first`() {
        show { Page(ui()) }; assertTrue(shell.playerOpen); back(); assertFalse(shell.playerOpen)
    }

    // ---- an extract of a compilation ----

    private fun extract(l: Learning = World.learning(), index: Int = 1, whole: Boolean = true, state: (QueueContext) -> Playback.UiState = { Playback.UiState(it, it, isPlaying = true) }): PlayerUi {
        val c = runBlocking { InTheApp { java.io.File("src/main/assets/compilations.json").readText() }.all().first { it.id == "arabe-2" } }
        val ctx = QueueContext(COMPILATION_KEY + c.id, c.titleFr!!, c.segments.mapIndexed { i, s -> QueueItem(ExtractId.of(c, i).toString(), s.labelFr!!.replaceFirstChar(Char::uppercase), s.scholar!!, (s.e - s.s).toLong()) }, index)
        val own = if (whole) QueueItem(c.segments[index].v, c.segments[index].labelFr!!, "Chaîne", 5_000, c.segments[index].channel!!) else null
        return playerUi(l, state(ctx), PlayerView(), false, null, 1f, false, whole = own)
    }

    @Test fun `an extract - its neighbours, its lesson, nothing to keep nor to plan`() {
        val s = extract(); assertEquals("Apprendre l’arabe : pratiquer", s.piece!!.title); assertTrue(s.hasNext && s.hasPrevious); assertNull(s.book); assertFalse(s.official)
        val said = ArrayList<String>()
        show { Page(s, PlayerActions(jump = { said += "jump $it" }, whole = { said += "whole" })) }
        assertEquals(0, compose.onAllNodesWithText("Garder").fetchSemanticsNodes().size + compose.onAllNodesWithText("Prévoir").fetchSemanticsNodes().size)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Leçon entière")); compose.onNodeWithText("Leçon entière").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(s.piece!!.items[0].title)); compose.onAllNodesWithText(s.piece!!.items[0].title)[0].performClick()
        assertEquals(listOf("whole", "jump 0"), said)
    }
    @Test fun `an extract whose lesson is not in the list - it is not offered`() {
        show { Page(extract(whole = false)) }; assertEquals(0, compose.onAllNodesWithText("Leçon entière").fetchSemanticsNodes().size); assertEquals(0, compose.onAllNodesWithText("Garder ce passage").fetchSemanticsNodes().size)
    }
    @Test fun `picture, extract`() = picture("extract", extract())
    @Test fun `picture, extract, 200 percent`() = picture("extract-200", extract(whole = false), w = 320, h = 640, font = 2f, pages = 4)
    @Test fun `picture, extract, Arabic, dark`() = picture("extract-ar", extract(World.learning(language = "ar")), language = "ar", dark = true)
    @Test fun `picture, compilation ended`() = picture("extract-ended", extract(index = 0, state = ended).let { it.copy(hasNext = false) })

    // ---- pictures ----

    private fun picture(name: String, state: PlayerUi, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false, full: Boolean = false, pages: Int = 2) {
        show(language, w, h, font, dark) { Page(state, PlayerActions(PictureActions(window = {})), full) }; look("player-$name", pages)
    }
    private fun next(l: Learning, ctx: QueueContext) = Playback.UpNext(ctx.copy(index = ctx.index + 1), Playback.UpNextKind.WATCH_LATER, 8, null)

    @Test fun `picture, clear`() = picture("clear", ui())
    @Test fun `picture, book, dark`() = picture("dark", ui("t3"), dark = true)
    @Test fun `picture, small phone`() = picture("small", ui("t3"), w = 320, h = 640)
    @Test fun `picture, full screen`() = picture("full", ui("t3"), w = 740, h = 360, full = true, pages = 1)
    @Test fun `picture, 200 percent`() = picture("200", ui("t3"), w = 320, h = 640, font = 2f, pages = 5)
    @Test fun `picture, refused, 200 percent`() = picture("refused-200", ui(view = blocked, state = refused), w = 320, h = 640, font = 2f, pages = 3)
    @Test fun `picture, Arabic`() = picture("ar", ui("t3", World.learning(language = "ar")), language = "ar")
    @Test fun `picture, no network`() = picture("offline", ui(l = World.learning(online = false)) { Playback.UiState(it, null, error = "network") })
    @Test fun `picture, loading`() = picture("loading", ui { Playback.UiState(it, null, loading = true) }, pages = 1)
    @Test fun `picture, ended, with cards`() {
        val p = Person(World.person.progress, World.person.journal, World.person.plan, cards = (1..5).map { World.card(it, "v6") })
        picture("ended", ui(l = World.learning(p, choices = Choices(chain = 3)), state = ended))
    }
    @Test fun `picture, ended, from the draw`() = picture("ended-draw", ui(state = ended).copy(fromDraw = true))
    @Test fun `picture, ended, from the draw, 200 percent`() = picture("ended-draw-200", ui(state = ended).copy(fromDraw = true), w = 320, h = 640, font = 2f, pages = 4)
    @Test fun `picture, ended, from the draw, Arabic, dark`() = picture("ended-draw-ar", ui(l = World.learning(language = "ar"), state = ended).copy(fromDraw = true), language = "ar", dark = true)
    @Test fun `picture, next lesson of the book`() { val l = World.learning(); picture("countdown", ui("t3", l) { ended(it).copy(upNext = next(l, it)) }, pages = 1) }
    @Test fun `picture, next lesson, 200 percent, Arabic`() { val l = World.learning(language = "ar"); picture("countdown-200", ui("t3", l) { ended(it).copy(upNext = next(l, it)) }, "ar", 320, 640, 2f, pages = 2) }
    @Test fun `picture, small window`() { show(width = 240, height = 135) { Page(ui(), bare = true, full = true) }; shoot("player-window"); checkNoCutText() }
}
