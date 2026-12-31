package com.durus.app.ui2

import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.onAllNodesWithTag
import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.screen.Place
import com.durus.app.ui2.screen.ShortPacks
import com.durus.app.ui2.screen.ShortPlay
import com.durus.app.ui2.screen.ShortsSource
import com.durus.app.ui2.screen.Stage
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** The shorts on the real screen; only the film and YouTube are false. */
class ShortsTest : StudyTest() {
    private inner class Fake : ShortsSource {
        /** In the phone, then what YouTube gives. */
        val here = CopyOnWriteArrayList<QueueItem>(); val more = CopyOnWriteArrayList<QueueItem>()
        val said = CopyOnWriteArrayList<String>(); var broken = false
        override val play = MutableStateFlow(ShortPlay()); override val place = MutableStateFlow(Place())
        override suspend fun known(): List<QueueItem> { if (broken) throw java.io.IOException("no disk"); return here.toList() }
        override suspend fun fetch() { here += more; more.clear() }
        override suspend fun seen(id: String) { said += "seen $id" }
        override suspend fun liked(short: QueueItem) { said += "liked ${short.videoId}" }
        override fun start(pack: List<QueueItem>, index: Int, atMs: Long) {
            said += "start ${pack[index].videoId} of ${pack.size} at $atMs"; place.value = Place(atMs, 60_000); play.value = ShortPlay(pack[index].videoId, Stage.PLAYING)
        }
        var lesson = false
        override fun holdsLesson() = lesson
        override fun resume() { said += "resume"; play.value = play.value.copy(stage = Stage.PLAYING) }
        override fun pause() { if (play.value.stage == Stage.PLAYING) { said += "pause"; play.value = play.value.copy(stage = Stage.PAUSED) } }
        override fun again() { said += "again"; play.value = play.value.copy(stage = Stage.PLAYING) }
        override fun seek(ms: Long) { said += "seek $ms"; place.value = place.value.copy(at = ms) }
        fun end() { place.value = Place(60_000, 60_000); play.value = play.value.copy(stage = Stage.ENDED) }
        fun starts() = said.filter { it.startsWith("start") }.map { it.split(' ')[1] }
    }
    private val fake = Fake()

    /** Real short lessons of the mockup. The [n]th is « v… » or « e… »: with a picture, or without. */
    @Before fun fill() {
        shorts = fake
        fake.here += kotlinx.coroutines.runBlocking {
            val ids = world.lessons.ranked.values.filter { (it.durationSec ?: 9_999) < 700 && it.book == null }.sortedByDescending { it.id.startsWith("v") }.map { it.id }.take(15)
            val t = world.lessons.titles(ids); ids.map { id -> t.getValue(id).let { QueueItem(id, it.french ?: it.title, "قناة", it.durationSec!!.toLong(), it.channel) } }
        }
    }
    private fun id(i: Int) = fake.here[i].videoId
    private fun title(i: Int) = fake.here[i].title
    private fun count(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().size
    private fun tap(text: String) { compose.onAllNodesWithText(text)[0].performClick(); compose.waitForIdle() }
    /** The neighbour is drawn too, just outside the screen: the one that is seen. */
    private fun next() { val all = compose.onAllNodesWithText("Suivant"); val at = all.fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.height > 0 && it.boundsInWindow.top > 0 && it.boundsInWindow.width > 0 }; all[at].performClick(); compose.waitForIdle() }

    @Test fun `six, one after the other by a touch, then the end`() {
        open(Route.Shorts()); waitFor("1 / 6"); waitUntil { fake.starts().size == 1 }; look("shorts-playing")
        assertTrue(fake.said.toString(), "start ${id(0)} of 6 at 0" in fake.said)
        fake.end(); compose.waitForIdle(); compose.mainClock.advanceTimeBy(20_000); compose.waitForIdle()
        assertEquals("it never goes on alone", 1, fake.starts().size); compose.onNodeWithText("1 / 6").assertIsDisplayed(); look("shorts-ended")
        for (i in 1..5) { next(); waitFor("${i + 1} / 6"); waitUntil { fake.starts().size == i + 1 } }
        assertEquals((0..5).map(::id), fake.starts())
        next(); waitFor("C’est tout pour cette fois"); assertEquals("pause", fake.said.last { !it.startsWith("seen") }); look("shorts-end")
        tap("D’autres courts"); waitFor("1 / 6"); waitUntil { fake.starts().size == 7 }; assertEquals(id(6), fake.starts().last())
        for (i in 1..6) { next() }; waitFor("C’est tout pour cette fois"); tap("D’autres courts"); waitFor("1 / 3"); repeat(3) { next() }
        waitFor("C’est tout pour cette fois"); assertEquals("nothing left", 0, count("D’autres courts")); tap("Terminer"); assertEquals(Route.Explore, shell.current)
    }

    @Test fun `over a lesson in the player, nothing starts before a touch`() {
        fake.lesson = true
        open(Route.Shorts()); waitFor("1 / 6"); compose.mainClock.advanceTimeBy(5_000); compose.waitForIdle()
        assertEquals(emptyList<String>(), fake.starts())
        next(); waitFor("2 / 6"); waitUntil { fake.starts() == listOf(id(1)) }
    }

    @Test fun `the title of the catalogue, as everywhere, not the one of the channel`() {
        val french = title(0); val raw = kotlinx.coroutines.runBlocking { world.lessons.titles(fake.here.map { it.videoId }) }
        fake.here.replaceAll { it.copy(title = raw.getValue(it.videoId).title) }; assertTrue(title(0) != french)
        open(Route.Shorts()); waitFor("1 / 6"); waitFor(french)
    }

    @Test fun `a touch on the line, or a finger drawn along it, moves inside the short`() {
        open(Route.Shorts()); waitFor("1 / 6"); waitUntil { fake.starts().size == 1 }
        fun seeks() = fake.said.filter { it.startsWith("seek") }.map { it.substringAfter(' ').toLong() }
        compose.onAllNodesWithTag("short-bar")[0].performTouchInput { down(center); up() }; compose.waitForIdle()
        assertEquals(30_000.0, seeks().single().toDouble(), 1_000.0)
        compose.onAllNodesWithTag("short-bar")[0].performTouchInput { swipeRight(width * 0.1f, width * 0.75f, 300) }; compose.waitForIdle()
        assertEquals(45_000.0, seeks().last().toDouble(), 1_500.0); compose.onNodeWithText("1 / 6").assertIsDisplayed(); assertEquals("nothing else happened", 1, fake.starts().size)
    }

    @Test fun `a swipe goes to the next one, and back where it was left`() {
        open(Route.Shorts()); waitFor("1 / 6"); waitUntil { fake.starts().size == 1 }; fake.place.value = Place(21_000, 60_000); compose.waitForIdle()
        compose.onNodeWithTag("shorts").performTouchInput { swipeUp(bottom * 0.7f, bottom * 0.2f, 200) }; waitFor("2 / 6"); waitUntil { fake.starts().size == 2 }
        compose.onNodeWithTag("shorts").performTouchInput { swipeDown(bottom * 0.2f, bottom * 0.7f, 200) }; waitFor("1 / 6")
        waitUntil { "start ${id(0)} of 6 at 21000" in fake.said }
    }

    @Test fun `keep, plan, share, who speaks, pause`() {
        open(Route.Shorts()); waitFor("1 / 6"); waitUntil { fake.starts().size == 1 }
        compose.onAllNodesWithContentDescription("Garder")[0].performClick(); waitFor("Gardé."); assertTrue(world.person.value.isSaved(id(0))); compose.onAllNodesWithContentDescription("Enlever de la liste").fetchSemanticsNodes()
        compose.onAllNodesWithContentDescription("Prévoir")[0].performClick(); waitFor("Quand ?"); assertEquals("pause", fake.said.last()); shoot("shorts-plan"); tap("Demain"); waitUntil { world.planned.isNotEmpty() }; assertEquals(id(0), world.planned.single().first)
        compose.onAllNodesWithContentDescription("Partager")[0].performClick(); compose.waitForIdle()
        val sent = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!.getStringExtra(Intent.EXTRA_TEXT)!!
        assertTrue(sent, sent.startsWith(title(0)) && sent.endsWith("https://youtu.be/${id(0)}"))
        compose.onAllNodesWithContentDescription("Lecture")[0].performClick(); compose.waitForIdle(); assertEquals("resume", fake.said.last())
        val who = kotlinx.coroutines.runBlocking { world.study.world.value.let { it as com.durus.app.ui2.data.Load.Ready }.world.shelf.channels.getValue(fake.here[0].channelId).scholar!! }
        tap((world.study.world.value as com.durus.app.ui2.data.Load.Ready).world.shelf.scholars.getValue(who).fr!!); assertEquals(Route.Scholar(who), shell.current); assertEquals("pause", fake.said.last())
        val before = fake.starts().size; back(); waitFor("1 / 6"); assertEquals("it waits for a touch", before, fake.starts().size)
    }

    @Test fun `watched to 70 percent - liked, once`() {
        open(Route.Shorts()); waitFor("1 / 6"); waitUntil { fake.starts().size == 1 }
        fake.place.value = Place(30_000, 60_000); compose.waitForIdle(); assertEquals(0, fake.said.count { it.startsWith("liked") })
        fake.place.value = Place(43_000, 60_000); waitUntil { "liked ${id(0)}" in fake.said }; fake.end(); compose.waitForIdle(); assertEquals(1, fake.said.count { it.startsWith("liked") })
    }

    @Test fun `the one that was touched comes first`() { open(Route.Shorts(id(9))); waitFor("1 / 6"); waitUntil { fake.starts() == listOf(id(9)) } }

    @Test fun `Android closed the app - the same one, and it waits`() {
        open(Route.Shorts()); waitFor("1 / 6"); waitUntil { fake.starts().size == 1 }; next(); waitFor("2 / 6"); waitUntil { fake.starts().size == 2 }
        fake.play.value = ShortPlay(); fake.here.reverse(); killAndReturn(); waitFor("2 / 6"); assertEquals(2, fake.starts().size); shoot("shorts-returned")
        compose.onAllNodesWithContentDescription("Lecture")[0].performClick(); waitUntil { fake.starts().size == 3 }; assertEquals(fake.starts()[1], fake.starts()[2])
    }

    @Test fun `none in the phone - they come from YouTube, or it is said`() {
        fake.more += fake.here; fake.here.clear(); open(Route.Shorts()); waitFor("1 / 6")
    }
    @Test fun `none at all, then offline`() {
        fake.here.clear(); open(Route.Shorts()); waitFor("Pas encore de courts"); look("shorts-none"); online = false; waitFor("Pas de réseau."); look("shorts-none-offline")
        compose.onNodeWithContentDescription("Retour").performClick(); compose.waitForIdle(); assertEquals(Route.Explore, shell.current)
    }
    @Test fun `broken, then again`() { fake.broken = true; open(Route.Shorts()); waitFor("Réessayer"); look("shorts-broken"); fake.broken = false; tap("Réessayer"); waitFor("1 / 6"); world.errors.clear() }

    @Test fun `offline - what is in the phone plays, the others say it`() {
        online = false; world.person.value = world.person.value.copy(downloaded = setOf(id(1))); open(Route.Shorts()); waitFor("1 / 6")
        fake.play.value = ShortPlay(id(0), Stage.LOADING); waitFor("Ce court n’est pas téléchargé."); look("shorts-offline"); next(); waitFor("2 / 6")
    }
    @Test fun `YouTube refuses, or took it away`() {
        open(Route.Shorts()); waitFor("1 / 6"); waitUntil { fake.starts().size == 1 }
        fake.play.value = ShortPlay(id(0), Stage.BLOCKED); waitFor("Réessayer"); look("shorts-refused"); tap("Réessayer"); assertEquals("again", fake.said.last())
        fake.play.value = ShortPlay(id(0), Stage.BLOCKED, gone = true); waitFor("Ce court n’est plus sur YouTube."); assertEquals(0, count("Réessayer"))
    }

    @Test fun `packs`() {
        val l = (1..8).map { QueueItem("$it", "", "") }
        assertEquals(listOf("7", "1", "2", "3", "4", "5"), ShortPacks.next(l, emptySet(), "7").map { it.videoId }); assertEquals(listOf("7", "8"), ShortPacks.next(l + l, (1..6).map { "$it" }.toSet()).map { it.videoId })
        assertTrue(ShortPacks.next(l, l.map { it.videoId }.toSet()).isEmpty())
    }

    private fun picture(name: String, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, stage: Stage = Stage.PLAYING) {
        open(Route.Shorts(), language, w, h, font); waitFor("1 / 6"); waitUntil { fake.starts().size == 1 }; fake.place.value = Place(21_000, 60_000); fake.play.value = ShortPlay(id(0), stage); look("shorts-$name")
    }
    @Test fun `picture - 200 percent, small`() = picture("200", w = 320, h = 640, font = 2f, stage = Stage.PAUSED)
    @Test fun `picture - small`() = picture("small", w = 320, h = 640, stage = Stage.LOADING)
    @Test fun `picture - Arabic`() = picture("ar", language = "ar", stage = Stage.PAUSED)
    @Test fun `picture - refused, 200 percent, small`() = picture("refused-200", w = 320, h = 640, font = 2f, stage = Stage.BLOCKED)
    @Test fun `picture - on its side`() = picture("side", w = 740, h = 360, stage = Stage.PAUSED)
}
