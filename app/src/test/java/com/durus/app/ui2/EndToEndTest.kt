package com.durus.app.ui2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.durus.app.ui2.cards.CardRig
import com.durus.app.ui2.cards.LocalCardKit
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.screen.AddCardSheet
import com.durus.app.ui2.screen.PictureActions
import com.durus.app.ui2.screen.Place
import com.durus.app.ui2.screen.PlayerContent
import com.durus.app.ui2.screen.PlayerControls
import com.durus.app.ui2.screen.PlayerUi
import com.durus.app.ui2.screen.ScreenOf
import com.durus.app.ui2.screen.playerActions
import com.durus.app.ui2.screen.playerFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The whole evening of a person, screen after screen, on the real data. Only the film, the subtitles and the sound are false. */
class EndToEndTest : ScreenTest() {
    private val w by lazy { Whole(ApplicationProvider.getApplicationContext()) }
    private val cards by lazy { CardRig(ApplicationProvider.getApplicationContext(), w.data.db) }
    @After fun closeAll() { val errors = w.errors.map { "${it.kind}: ${it.message} ${it.error}" }; w.close(); assertTrue("$errors", errors.isEmpty()) }

    @Composable private fun App(start: Route?) = CompositionLocalProvider(LocalLearner provides w.learner, LocalStudy provides w.study, LocalCardKit provides cards.kit) {
        InShell(start, player = { Film() }) { ScreenOf(it) }
    }
    @Composable private fun Film() {
        val state by remember { playerFlow(w.learner, w.study, w.film, flowOf(PlayerControls())) }.collectAsState(PlayerUi())
        val picture = PictureActions(small = shell::closePlayer, toggle = { w.playback.value = w.playback.value.let { it.copy(isPlaying = !it.isPlaying) } })
        PlayerContent(state, remember { MutableStateFlow(Place(11_000, 552_000)) }, playerActions(state, w.learner, w.study, picture, { }), passage = { at, word, closed -> AddCardSheet(state.video!!.id, at, closed, word) })
    }

    private fun there(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun until(what: String, ok: () -> Boolean) {
        val end = System.nanoTime() + 15_000_000_000
        while (true) { compose.waitForIdle(); if (ok()) return; if (System.nanoTime() > end) { shoot("e2e-never"); throw AssertionError("never: $what") }; Thread.sleep(10) }
    }
    private fun wait(text: String) = until(text) { there(text) }
    /** A finger looks for it lower down, too. */
    private fun find(text: String) = until(text) { there(text) || compose.onAllNodes(hasScrollToNodeAction()).let { all -> (0 until all.fetchSemanticsNodes().size).any { i -> try { all[i].performScrollToNode(hasText(text, substring = true)); true } catch (_: AssertionError) { false } } } }
    private fun touch(text: String) { find(text); compose.onAllNodesWithText(text, substring = true).onLast().performClick(); compose.waitForIdle() }

    @Test fun `the first evening - welcome, today, the player, a passage kept, words, cards, the end`() {
        cards.phone.here = true
        show { App(Route.Welcome) }
        wait("Croyance"); shoot("e2e-1-welcome"); touch("Croyance"); w.day { "aqida" in it.choices.subjects }
        touch("Je débute"); w.day { it.choices.level == 1 }
        touch("Commencer"); until("today") { shell.current == Route.Today }; w.day { it.choices.welcomed }
        wait("Regarder"); shoot("e2e-2-today")
        compose.onAllNodesWithText("Regarder", substring = true).onFirst().performClick()
        until("the player") { shell.playerOpen && w.played.isNotEmpty() }
        val id = w.played.single().current!!.videoId
        find("Garder ce passage"); shoot("e2e-3-player")
        compose.onNodeWithText("Garder ce passage").performClick()
        wait("Garder la phrase"); assertFalse("the lesson waits", w.playback.value.isPlaying); shoot("e2e-4-passage")
        compose.onNodeWithText("Garder la phrase").performClick()
        until("the lesson goes on") { w.playback.value.isPlaying }
        val card = cards.all().single(); assertEquals(id, card.videoId)
        // « Mes mots », then the cards.
        wait("Mes mots"); compose.onNodeWithText("Mes mots").performClick(); compose.waitForIdle(); assertEquals(Route.Words, shell.current); assertFalse(shell.playerOpen)
        wait("Réviser"); shoot("e2e-5-words"); compose.onNodeWithText("Réviser").performClick()
        until("cards") { shell.current is Route.Cards }; wait("Voir le sens"); shoot("e2e-6-card"); compose.onNodeWithText("Voir le sens").performClick()
        wait("Je sais"); shoot("e2e-7-back"); compose.onNodeWithText("Je sais").performClick()
        wait("Terminer"); shoot("e2e-8-end"); until("written") { cards.reviews().size == 1 }
        compose.onNodeWithText("Terminer").performClick(); compose.waitForIdle(); assertFalse(shell.current is Route.Cards)
        // Aujourd'hui knows it: the card is seen.
        w.day { it.waitingCards == 0 }
    }

    @Test fun `explorer - a card of the draw, the player, back to the same draw`() {
        show { App(null) }
        wait("Regarder"); compose.onAllNodesWithText("Explorer").onLast().performClick()
        until("explorer") { shell.current == Route.Explore }; wait("À découvrir"); shoot("e2e-draw-1")
        val drawn = w.io { w.marks.load() }.draws.single().videos.map { it.id }
        val id = drawn.last(); val title = written(World.videos.first { it.id == id }.titleFr!!)
        touch(title); until("the player") { shell.playerOpen && w.played.isNotEmpty() }
        assertEquals(id, w.played.single().current!!.videoId)
        assertEquals(id, w.day { it.choices.draw != null }.choices.draw!!.video)
        find("Revenir au tirage"); shoot("e2e-draw-2-playing"); assertTrue(there("Revenir à mon plan"))
        // Heard to its end: the way back is at the top.
        w.watch(id, 9_999, done = true); w.end(); until("the end") { compose.onAllNodes(hasContentDescription("Revoir")).fetchSemanticsNodes().isNotEmpty() || there("Revoir") }
        wait("Revenir au tirage"); shoot("e2e-draw-3-ended")
        touch("Revenir au tirage"); until("explorer again") { !shell.playerOpen && shell.current == Route.Explore }
        until("the card touched is in sight") { there(title) }; shoot("e2e-draw-4-back"); assertNull(w.study.backToDraw.value)
        assertEquals("the draw did not change", drawn, w.io { w.marks.load() }.draws.single().videos.map { it.id })
        assertNotNull(w.day { it.person.progress.any { p -> p.videoId == id } })
    }

    @Test fun `three lessons in a row, then the plan, then from zero`() {
        w.learner.schedule("v10", World.today); w.day { it.plannedDay("v10")?.day != null }
        show { App(null) }
        wait("Regarder"); w.learner.play("v6", com.durus.core.rec.OpenedFrom.RECOMMENDED); compose.waitForIdle(); shell.openPlayer()
        for (id in listOf("v6", "v7", "v11")) {
            if (id != "v6") w.learner.play(id, com.durus.core.rec.OpenedFrom.RECOMMENDED)
            until(id) { w.playback.value.context?.current?.videoId == id }; w.end(); until("ended $id") { there("Revoir") || compose.onAllNodes(hasContentDescription("Revoir")).fetchSemanticsNodes().isNotEmpty() }
        }
        find("Reprendre mon plan"); shoot("e2e-plan-first")
        touch("Revenir à mon plan"); until("today") { !shell.playerOpen && shell.current == Route.Today }; w.day { it.choices.chain == 0 && it.choices.draw == null }
    }
}
