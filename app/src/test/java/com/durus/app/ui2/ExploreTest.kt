package com.durus.app.ui2

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.durus.app.ui2.data.KnownSubjects
import com.durus.app.ui2.nav.Route
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** EXPERIENCE-2 §2 and §3. */
class ExploreTest : StudyTest() {
    private fun marks() = runBlocking { world.marks.load() }
    private fun drawn() = marks().draws.maxByOrNull { it.number }!!.videos.map { it.id }

    /** The rule « étage fixe »: the bar is on the screen, and all the subjects are one touch away. */
    private fun subjectsAreThere() {
        compose.onNodeWithText("Tout").assertIsDisplayed()
        compose.onNodeWithContentDescription("Toutes les matières").assertIsDisplayed().performClick()
        compose.waitForIdle()
        for (s in KnownSubjects.all) assertTrue(s.fr, compose.onAllNodesWithText(s.label("fr")).fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithContentDescription("Fermer").performClick(); compose.waitForIdle()
    }
    private fun type(text: String) { compose.onNode(hasSetTextAction()).performTextInput(text); compose.waitForIdle() }
    private fun filter(chip: String) { compose.onNodeWithContentDescription("Affiner", substring = true).performClick(); compose.waitForIdle(); compose.onAllNodesWithText(chip).onLast().performClick(); compose.waitForIdle() }

    @Test fun `the subjects are there in every state`() {
        open(); waitFor("À découvrir"); subjectsAreThere()
        compose.onNodeWithText("Croyance").performClick(); waitFor("Tout voir"); subjectsAreThere()
        filter("On voit le savant"); waitFor("Voir", substring = true); compose.onNodeWithContentDescription("Fermer").performClick(); subjectsAreThere()
        type("zzzz"); waitFor("Rien pour « zzzz »."); subjectsAreThere()
        compose.onNodeWithText("Tout effacer").performClick(); waitFor("À découvrir")
        online = false; waitFor("Le tirage a besoin d’Internet."); subjectsAreThere()
    }

    @Test fun `the subjects are there before the catalogue, empty, and when it fails`() {
        world.source.value = null; open(); subjectsAreThere(); shoot("explore-loading")
        world.broken = true; world.source.value = world.lessons; waitFor("Ça n’a pas marché."); subjectsAreThere(); shoot("explore-error")
        world.broken = false; compose.onNodeWithText("Réessayer").performClick(); waitFor("À découvrir")
    }

    @Test fun `no lesson in the phone yet, with and without internet`() {
        newWorld(empty = true); open(); waitFor("Les leçons arrivent."); subjectsAreThere(); look("explore-first")
        online = false; waitFor("Pas d’Internet."); subjectsAreThere(); look("explore-first-offline")
    }

    @Test fun `six lessons, the same after leaving, others on demand`() {
        open(); waitFor("À découvrir"); compose.onNodeWithText("6 leçons").assertIsDisplayed()
        val first = drawn(); assertEquals(6, first.size)
        look("explore", 4)
        world.study.keep(com.durus.app.ui2.component.VideoUi(first[0], "", "", 1), true)
        killAndReturn(); waitUntil { runCatching { scrollTo("À découvrir") }.isSuccess }; assertEquals("the same", first, drawn())
        scrollTo("Nouveau tirage"); compose.onNodeWithText("Nouveau tirage").performClick()
        waitUntil { marks().draws.size == 2 }
        assertTrue("none again", drawn().none { it in first }); assertEquals(2, marks().draws.last().number)
        scrollTo("Nouveau tirage"); compose.onNodeWithText("Nouveau tirage").performClick(); waitUntil { marks().draws.size == 3 }
        waitUntil { compose.onAllNodesWithText("À découvrir").fetchSemanticsNodes().isNotEmpty() }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Encore un tirage").fetchSemanticsNodes().isNotEmpty() || runCatching { scrollTo("Encore un tirage") }.isSuccess }
        shoot("explore-third")
        compose.onNodeWithText("Revenir à mon plan").performClick(); compose.waitForIdle(); assertEquals(Route.Today, shell.current)
    }

    @Test fun `not for me - away at once, and back with undo`() {
        open(); waitFor("À découvrir"); val id = drawn()[0]
        compose.onAllNodesWithContentDescription("Pas pour moi").onFirst().performClick(); waitFor("Compris."); waitFor("5 leçons"); shoot("explore-dismissed")
        assertEquals(listOf(id), marks().dismissed.map { it.id }); assertTrue(id in world.person.value.hidden)
        compose.onNodeWithText("Annuler").performClick(); waitFor("6 leçons"); assertTrue(marks().dismissed.isEmpty()); assertTrue(world.person.value.hidden.isEmpty())
    }

    @Test fun `kept, and undone`() {
        open(); waitFor("À découvrir"); val id = drawn()[0]
        compose.onAllNodesWithContentDescription("Garder").onFirst().performClick(); waitFor("Gardé."); assertEquals(setOf(id), world.person.value.planned)
        waitUntil { compose.onAllNodesWithContentDescription("Ne plus garder").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Annuler").performClick(); waitUntil { world.person.value.planned.isEmpty() }
    }

    @Test fun `a lesson of the draw, watched - what goes on from it`() {
        open(); waitFor("À découvrir"); val id = drawn()[0]
        compose.onNodeWithText(written(world.lessons.let { l -> runBlocking { l.titles(listOf(id)) }.values.single().french!! })).performClick()
        waitUntil { world.played.isNotEmpty() }; assertEquals(id, world.played.single().first.current!!.videoId); assertTrue(shell.playerOpen)
        world.watch(id, 0.6f); back(); waitUntil { runCatching { scrollTo("À partir de cette leçon") }.isSuccess }
        look("explore-after")
        assertEquals("the draw did not change", 1, marks().draws.size)
    }

    @Test fun `back to the draw - on the card that was touched, in its subject`() {
        open(); waitFor("À découvrir"); compose.onNodeWithText("Croyance").performClick(); waitFor("Tout voir"); waitUntil { marks().draws.any { it.subject == "aqida" } }
        val id = marks().draws.single { it.subject == "aqida" }.videos.last().id
        val title = runBlocking { world.lessons.titles(listOf(id)) }.values.single().french!!.let(::written)
        scrollTo(title); compose.onAllNodesWithText(title).onFirst().performClick(); waitUntil { world.places.isNotEmpty() }
        val place = com.durus.app.ui2.data.DrawPlace(id, "aqida")
        assertEquals(com.durus.core.rec.OpenedFrom.ELSEWHERE to place, world.places.single())
        back(); scrollTo("Tout"); compose.onAllNodesWithText("Tout").onFirst().performClick(); waitUntil { compose.onAllNodesWithText("Tout voir").fetchSemanticsNodes().isEmpty() }
        world.study.backToDraw.value = place
        waitUntil { world.study.backToDraw.value == null && compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }; shoot("explore-back-to-draw")
        compose.onAllNodesWithText(title).onFirst().assertIsDisplayed()
    }

    @Test fun `a subject - its draw, its dot goes out, tout voir`() {
        open(); waitFor("À découvrir"); shoot("explore-dots")
        compose.onNodeWithText("Croyance").performClick(); waitFor("Tout voir")
        waitUntil { marks().draws.any { it.subject == "aqida" } && marks().visits.any { it.subject == "aqida" } }
        assertTrue(marks().draws.single { it.subject == "aqida" }.videos.all { "aqida" in world.lessons.ranked.getValue(it.id).subjects })
        look("explore-subject")
        compose.onNodeWithText("Tout voir").performClick(); compose.waitForIdle(); assertEquals(Route.Subject("aqida"), shell.current)
        back(); compose.onAllNodesWithText("Croyance").onFirst().assertIsDisplayed(); waitFor("Tout voir")
    }

    @Test fun `filters - counted, written, taken off one by one`() {
        open(); waitFor("À découvrir")
        compose.onNodeWithContentDescription("Affiner").performClick(); compose.waitForIdle(); look("explore-filters")
        compose.onAllNodesWithText("On voit le savant").onLast().performClick(); waitFor("Voir", substring = true)
        compose.onNodeWithText("5 à 15 min").performClick(); waitFor("Voir 4 leçons"); look("explore-filters-on"); compose.onNodeWithText("Voir 4 leçons").performClick()
        waitFor("4 leçons"); look("explore-results")
        compose.onNodeWithText("5 à 15 min").performClick(); waitUntil { compose.onAllNodesWithText("4 leçons").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Tout effacer").performClick(); waitFor("À découvrir")
    }

    @Test fun `search - lessons and names, then nothing`() {
        open(); waitFor("À découvrir"); type("tawhid"); waitFor("Tout effacer"); compose.onAllNodesWithText("Kitâb at-Tawhîd").onFirst().assertIsDisplayed(); look("explore-search", 2)
        compose.onNodeWithText("Kitâb at-Tawhîd").let { scrollTo("Kitâb at-Tawhîd"); it.performClick() }; compose.waitForIdle(); assertEquals(Route.Book("tawhid"), shell.current)
        back(); waitFor("Tout effacer")
        scrollTo("Tout effacer"); compose.onNodeWithText("Tout effacer").performClick(); waitFor("À découvrir"); type("qqqq"); waitFor("Rien pour « qqqq »."); look("explore-nothing")
    }

    @Test fun `nothing in the subject - the others, and it is said`() {
        open(); waitFor("À découvrir"); compose.onNodeWithText("Croyance").performClick(); waitFor("Tout voir"); type("pluie"); waitFor("Rien dans « Croyance ». Voici le reste."); look("explore-elsewhere")
    }

    @Test fun `the tab again, or half an hour later - all clean`() {
        open(); waitFor("À découvrir"); type("hajj"); waitFor("Tout effacer")
        compose.onAllNodesWithText("Explorer").onLast().performClick(); waitFor("À découvrir")
        type("hajj"); waitFor("Tout effacer")
        compose.onNodeWithText("Mots").performClick(); compose.waitForIdle(); compose.onAllNodesWithText("Explorer").onLast().performClick(); waitFor("Tout effacer")
        compose.onNodeWithText("Mots").performClick(); compose.waitForIdle(); world.now += 31 * 60_000; compose.onAllNodesWithText("Explorer").onLast().performClick(); waitFor("À découvrir")
    }

    @Test fun `closed by Android - the search comes back`() { open(); waitFor("À découvrir"); type("hajj"); waitFor("Tout effacer"); killAndReturn(); waitFor("Tout effacer"); compose.onNodeWithText("hajj").assertIsDisplayed() }

    @Test fun `offline - only what is in the phone, and the real draw comes back`() {
        world.person.value = world.person.value.copy(downloaded = setOf("v6", "v9", "v7"))
        online = false; open(); waitFor("À découvrir"); waitFor("Dans le téléphone"); compose.onNodeWithText("3 leçons").assertIsDisplayed(); assertTrue(marks().draws.isEmpty()); look("explore-offline")
        type("hajj"); waitFor("1 leçon"); compose.onNodeWithText("Le Hajj complet", substring = true).performClick(); waitFor("Demande Internet"); assertTrue(world.played.isEmpty())
        compose.onNodeWithText("Tout effacer").performClick(); online = true; waitFor("6 leçons")
    }

    @Test fun `everything seen in a subject`() {
        for (v in world.lessons.ranked.values) if ("hereafter" in v.subjects) world.watch(v.id, 1f)
        open(); waitFor("À découvrir"); compose.onNodeWithContentDescription("Toutes les matières").performClick(); waitFor("Mort et au-delà"); shoot("explore-subjects"); compose.onAllNodesWithText("Mort et au-delà").onLast().performClick()
        waitFor("Tu as tout vu ici pour l’instant."); look("explore-all-seen"); compose.onNodeWithText("Voir toutes les matières").performClick(); waitFor("À découvrir")
    }

    @Test fun `small phone`() { open(w = 320, h = 640); waitFor("À découvrir"); look("explore-small", 3) }
    @Test fun `dark`() { open(dark = true); waitFor("À découvrir"); look("explore-dark", 3) }
    @Test fun `200 percent, small phone`() { open(w = 320, h = 640, font = 2f); waitFor("À découvrir"); look("explore-200", 4) }
    @Test fun `200 percent, filters`() { open(font = 2f); waitFor("À découvrir"); compose.onNodeWithContentDescription("Affiner").performClick(); compose.waitForIdle(); look("explore-200-filters") }
    @Test fun `Arabic`() { open(language = "ar"); waitFor("للاكتشاف"); look("explore-ar", 4) }
    @Test fun `English`() { open(language = "en"); waitFor("To discover"); look("explore-en", 1) }
    @Test fun `on its side`() { open(w = 740, h = 360); waitFor("À découvrir"); look("explore-side", 2) }
}
