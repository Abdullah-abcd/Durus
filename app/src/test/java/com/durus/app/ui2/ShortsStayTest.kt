package com.durus.app.ui2

import android.app.Application
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.durus.app.data.CompilationSource
import com.durus.app.data.Compilations
import com.durus.app.data.InTheApp
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.data.LessonSource
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.screen.Page
import com.durus.app.ui2.screen.Place
import com.durus.app.ui2.screen.ShortPacks
import com.durus.app.ui2.screen.ShortPlay
import com.durus.app.ui2.screen.ShortsActions
import com.durus.app.ui2.screen.ShortsContent
import com.durus.app.ui2.screen.ShortsSource
import com.durus.app.ui2.screen.Stage
import com.durus.core.catalog.Compilation
import com.durus.core.catalog.ExtractId
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** « Rester » on the whole lesson of an extract. Only the film and YouTube are false. */
class ShortsStayTest : StudyTest() {
    private inner class Fake : ShortsSource {
        val here = CopyOnWriteArrayList<QueueItem>(); val said = CopyOnWriteArrayList<String>()
        override val play = MutableStateFlow(ShortPlay()); override val place = MutableStateFlow(Place())
        override suspend fun known(): List<QueueItem> = here.toList()
        override suspend fun liked(short: QueueItem) { said += "liked ${short.videoId}" }
        override fun start(pack: List<QueueItem>, index: Int, atMs: Long) {
            said += "start ${pack[index].videoId}"; place.value = Place(atMs, 60_000); play.value = ShortPlay(pack[index].videoId, Stage.PLAYING)
        }
        override fun pause() { if (play.value.stage == Stage.PLAYING) play.value = play.value.copy(stage = Stage.PAUSED) }
        override fun again() { said += "again" }
        fun starts() = said.filter { it.startsWith("start") }.map { it.removePrefix("start ") }
    }
    private val fake = Fake()

    private val real = InTheApp { File("src/main/assets/compilations.json").readText() }
    /** Two extracts of the app: the first from a long lesson of this little world, the second from a channel that it does not know. */
    private var made: Compilation? = null
    private val source = object : CompilationSource {
        override val catalog get() = real.catalog
        override suspend fun all() = listOfNotNull(made)
    }
    private lateinit var lesson: QueueItem
    private lateinit var allowed: ExtractId
    private lateinit var stranger: ExtractId

    @Before fun fill() {
        newWorld(compilations = Compilations({ null }, source))
        shorts = fake
        kotlinx.coroutines.runBlocking {
            val long = world.lessons.ranked.values.first { it.id.startsWith("v") && (it.durationSec ?: 0) > 900 }
            val t = world.lessons.titles(listOf(long.id)).getValue(long.id)
            lesson = QueueItem(LONG, t.title, "", t.durationSec!!.toLong(), t.channel)
            // An extract names its video in the eleven letters of YouTube: the long lesson of the little world gets such a name.
            val small = world.lessons
            world.source.value = object : LessonSource by small {
                override suspend fun byId(ids: Collection<String>) = small.byId(ids) + if (LONG in ids) small.byId(listOf(long.id)).map { it.copy(id = LONG) } else emptyList()
                override suspend fun titles(ids: Collection<String>) = small.titles(ids) + if (LONG in ids) mapOf(LONG to t.copy(id = LONG)) else emptyMap()
            }
            val c = real.all().first { it.id == "arabe-2" }
            made = c.copy(segments = listOf(c.segments[0].copy(v = LONG, s = 130, e = 190, channel = t.channel), c.segments[1].copy(channel = "UCnobody")))
            val short = world.lessons.ranked.values.first { (it.durationSec ?: 9_999) < 700 && it.book == null }
            fake.here += QueueItem(short.id, "Court d’une chaîne", "قناة", short.durationSec!!.toLong(), short.channel)
        }
        allowed = ExtractId.of(made!!, 0); stranger = ExtractId.of(made!!, 1)
    }
    private companion object { const val LONG = "vLongLesson" }
    private fun count(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().size
    private fun ready(language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f) {
        open(Route.Shorts(), language, w, h, font); waitUntil { fake.starts() == listOf(allowed.toString()) }
    }
    private fun ends(id: ExtractId) { fake.place.value = Place(60_000, 60_000); fake.play.value = ShortPlay(id.toString(), Stage.ENDED) }
    private fun pass(ms: Long) { compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }
    /** The clock of the screen is moved by hand. */
    private fun countdown() { waitFor("Rester sur la leçon"); compose.mainClock.autoAdvance = false; ends(allowed); pass(100) }

    @Test fun `the extract says where it comes from, and Rester goes on at the same moment`() {
        ready(); waitFor("Rester sur la leçon"); waitFor("Extrait à 2:10 d’une leçon de", substring = true); look("stay-playing")
        fake.place.value = Place(21_000, 60_000); compose.waitForIdle()
        compose.onAllNodesWithText("Rester sur la leçon")[0].performClick(); compose.waitForIdle()
        waitUntil { world.playedFrom.isNotEmpty() }; assertEquals(lesson.videoId to 151_000L, world.playedFrom.single()); assertTrue(shell.playerOpen)
    }

    @Test fun `at the end - three seconds, then the next one by itself`() {
        ready(); countdown()
        assertEquals(1, count("Rester ? Suivant dans 3")); shoot("stay-countdown"); checkTouchTargets(); checkNoCutText()
        pass(1_000); assertEquals(1, count("Rester ? Suivant dans 2")); pass(1_000); assertEquals(1, count("Rester ? Suivant dans 1")); assertEquals(1, fake.starts().size)
        pass(1_000); compose.mainClock.autoAdvance = true; waitFor("2 / 3"); waitUntil { fake.starts() == listOf(allowed.toString(), stranger.toString()) }
    }

    @Test fun `Rester during the countdown starts at the end of the extract`() {
        ready(); countdown(); compose.onAllNodesWithText("Rester ? Suivant dans 3")[0].performClick(); pass(5_000); compose.mainClock.autoAdvance = true
        waitUntil { world.playedFrom.isNotEmpty() }; assertEquals(lesson.videoId to 190_000L, world.playedFrom.single()); assertEquals(1, fake.starts().size)
    }

    @Test fun `any touch stops the countdown, and does nothing else`() {
        ready(); countdown()
        compose.onNodeWithTag("shorts").performTouchInput { down(androidx.compose.ui.geometry.Offset(width * 0.25f, height * 0.3f)); up() }; pass(10_000)
        assertEquals(1, fake.starts().size); assertEquals(0, fake.said.count { it == "again" }); assertEquals(0, count("Rester ? Suivant dans 3")); assertTrue(count("Rester sur la leçon") > 0)
    }

    @Test fun `with TalkBack nothing goes on by itself`() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>().getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)
        ready(); countdown(); pass(10_000); assertEquals(1, fake.starts().size); assertTrue(count("Rester sur la leçon") > 0); assertEquals(0, count("Rester ? Suivant dans 3"))
    }

    @Test fun `outside the white list, or a short of a channel - no Rester, no countdown`() {
        ready(); compose.onAllNodesWithText("Suivant")[0].performClick(); compose.waitForIdle(); waitFor("2 / 3"); waitUntil { fake.starts().size == 2 }
        assertEquals("no keeping of a video that is not allowed", 0, compose.onAllNodesWithContentDescription("Garder").fetchSemanticsNodes().count { it.boundsInRoot.width > 0 && it.boundsInRoot.height > 0 })
        compose.mainClock.autoAdvance = false; ends(stranger); pass(10_000); assertEquals(2, fake.starts().size); assertEquals(0, count("Rester ? Suivant dans 3")); shoot("stay-not-allowed")
    }

    @Test fun `first of its tab - no way back is drawn`() {
        show { ShortsContent(Page.Missing, ShortPlay(), { Place() }, ShortsActions(back = null)) }
        assertEquals(0, compose.onAllNodesWithContentDescription("Retour").fetchSemanticsNodes().size)
    }

    /** Ten minutes of lesson; [saved] seconds: where it was left. */
    private fun stayed(saved: Long?, at: Long, done: Boolean = false) = com.durus.app.ui2.data.stayAt(
        saved?.let { com.durus.app.data.userdb.schema.ProgressRow("v", it * 1000, 600_000, done, null, 0, 0) }, at * 1000, 600,
    )?.div(1000)

    @Test fun `Rester never loses the place of a begun lesson, nor finishes one by a jump`() {
        assertEquals(100L, stayed(null, 100))
        assertEquals("near the end of a new one: from its start", null, stayed(null, 540))
        assertEquals("begun before the extract: where it was left", null, stayed(60, 500))
        assertEquals("begun after the extract: the extract, the place does not go back", 100L, stayed(400, 100))
        assertEquals(540L, stayed(600, 540, done = true))
    }

    @Test fun `two extracts then a short`() {
        val e = (1..5).map { QueueItem("e$it", "", "") }; val s = (1..2).map { QueueItem("s$it", "", "") }
        assertEquals(listOf("e1", "e2", "s1", "e3", "e4", "s2", "e5"), ShortPacks.mix(e, s).map { it.videoId })
        assertEquals(listOf("s1", "s2"), ShortPacks.mix(emptyList(), s).map { it.videoId })
    }

    @Test fun `those already passed come after`() {
        val two = listOf(made!!)
        assertEquals(listOf(stranger.toString(), allowed.toString()), ShortPacks.extracts(two, "fr", setOf(allowed.toString())).map { it.videoId })
    }

    private fun picture(name: String, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f) {
        ready(language, w, h, font); fake.place.value = Place(21_000, 60_000); fake.play.value = ShortPlay(allowed.toString(), Stage.PAUSED); look("stay-$name")
    }
    @Test fun `picture - 200 percent, small`() = picture("200", w = 320, h = 640, font = 2f)
    @Test fun `picture - small`() = picture("small", w = 320, h = 640)
    @Test fun `picture - Arabic`() = picture("ar", language = "ar")
    @Test fun `picture - on its side`() = picture("side", w = 740, h = 360)
}
