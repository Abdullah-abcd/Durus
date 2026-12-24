package com.durus.app.ui2

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.durus.app.ui2.data.KnownSubjects
import com.durus.app.ui2.data.NoProofs
import com.durus.app.ui2.data.Proofs
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ShelfKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The pages behind Explorer: a subject, a book, a scholar, his sources, a channel, the shelves. */
class PagesTest : StudyTest() {
    private fun count(text: String, substring: Boolean = false) = compose.onAllNodesWithText(text, substring).fetchSemanticsNodes().size
    private fun tap(text: String) { compose.onAllNodesWithText(text).onFirst().performClick(); compose.waitForIdle() }

    // ---- subject ----

    @Test fun `subject - new, not seen, seen at the end`() {
        world.watch("v18", 1f); world.watch("v19", 0.4f)
        open(Route.Subject("aqida")); waitFor("Pas encore vu"); compose.onNodeWithText("Nouveau").assertIsDisplayed(); look("subject", 5)
        scrollTo("Déjà vu"); shoot("subject-seen")
        // « Nouveau » stays while the page is there, although the visit is written.
        waitUntil { runBlocking { world.marks.load() }.visits.any { it.subject == "aqida" } }
        scrollTo("Nouveau")
    }

    @Test fun `subject - another one from the bar, and back to Explorer`() {
        open(Route.Subject("aqida")); waitFor("Pas encore vu"); compose.onNodeWithContentDescription("Toutes les matières").performClick(); compose.waitForIdle()
        for (s in KnownSubjects.all) assertTrue(s.fr, count(s.label("fr")) > 0)
        compose.onAllNodesWithText("Prière").onLast().performClick(); waitFor("La prière pour demander la pluie", substring = true); compose.onNodeWithText("Les bienfaits de la prière").let { scrollTo("Les bienfaits de la prière"); it.assertIsDisplayed() }
        shoot("subject-prayer"); killAndReturn(); waitFor("La prière pour demander la pluie", substring = true)
        back(); assertEquals(Route.Explore, shell.current)
    }

    @Test fun `subject - nothing yet, unknown`() {
        open(Route.Subject("money")); waitFor("Aucune leçon ici pour l’instant."); look("subject-empty")
        shell.open(Route.Subject("nobody")); waitFor("Cette page n’est pas dans le catalogue.")
    }
    @Test fun `subject - broken, and again`() {
        world.broken = true; open(Route.Subject("aqida")); waitFor("Ça n’a pas marché."); compose.onNodeWithText("Tout").assertIsDisplayed()
        world.broken = false; tap("Réessayer"); waitFor("Pas encore vu")
    }
    @Test fun `subject - offline, nothing goes empty`() { online = false; open(Route.Subject("aqida")); waitFor("Pas encore vu"); look("subject-offline"); assertTrue(count("Ça n’a pas marché.") == 0) }
    @Test fun `subject - small and 200 percent`() { open(Route.Subject("aqida"), w = 320, h = 640, font = 2f); waitFor("Nouveau"); look("subject-200", 4) }

    // ---- book ----

    @Test fun `book - where I am, the next lesson, the whole list plays`() {
        world.watch("t1", 1f); world.watch("t2", 1f); world.watch("t3", 0.4f)
        open(Route.Book("tawhid")); waitFor("Reprendre · leçon 3"); compose.onNodeWithText("2 sur 14 leçons").assertIsDisplayed(); look("book", 3)
        scrollTo("Leçon 7 introuvable"); scrollTo("Leçons 13 à 14 introuvables"); scrollTo("Reprendre · leçon 3")
        tap("Reprendre · leçon 3"); waitUntil { world.played.isNotEmpty() }
        val (list, at) = world.played.single(); assertEquals("t3", list.items[at].videoId); assertEquals(11, list.items.size); assertTrue(shell.playerOpen)
        back(); world.watch("t3", 1f); waitFor("Leçon suivante · 4"); compose.onNodeWithText("3 sur 14 leçons").assertIsDisplayed()
    }

    @Test fun `book - followed, had, found`() {
        open(Route.Book("tawhid")); waitFor("Commencer · leçon 1"); compose.onNode(isToggleable()).assertIsOff().performClick(); waitFor("Tu suis.")
        waitUntil { world.person.value.follows("book", "UCS034:tawhid") }; compose.onNode(isToggleable()).assertIsOn()
        tap("Trouver le livre"); shoot("book-links"); tap("Librairie"); assertEquals(listOf("https://example.org/livre"), opened)
        compose.onNodeWithContentDescription("Fermer").performClick(); compose.waitForIdle()
        tap("J’ai le livre"); waitUntil { count("Trouver le livre") == 0 }; assertTrue(world.person.value.saved.getValue("book:tawhid").hasBook)
    }

    @Test fun `book - no link in the catalogue, no button`() { open(Route.Book("rawd")); waitFor("Commencer", substring = true); assertEquals(0, count("Trouver le livre")); scrollTo("Leçons 1 à 16 introuvables"); shoot("book-no-link") }

    @Test fun `book - another explanation, kept after Android closed the app`() {
        open(Route.Book("tawhid")); waitFor("Autres explications"); tap("Autres explications"); look("book-explainers"); compose.onAllNodesWithText("Ibn ’Outheymine").onLast().performClick(); compose.waitForIdle(); compose.onNodeWithText("0 sur 14 leçons").assertIsDisplayed()
        killAndReturn(); waitFor("0 sur 14 leçons")
    }

    @Test fun `book - all done`() { for (i in 1..4) world.watch("x$i", 1f); open(Route.Book("tawhid", "UCS034")); waitFor("Tu es à jour."); look("book-done") }

    @Test fun `book - offline, only what is in the phone can be started`() {
        online = false; open(Route.Book("tawhid")); waitFor("Commencer · leçon 1"); compose.onNodeWithText("Commencer · leçon 1").assertIsNotEnabled(); look("book-offline", 2)
        world.person.value = world.person.value.copy(downloaded = setOf("x1")); waitUntil { runCatching { scrollTo("Commencer · leçon 1") }; count("Commencer · leçon 1") == 1 && runCatching { compose.onNodeWithText("Commencer · leçon 1").assertIsEnabled() }.isSuccess }
    }
    @Test fun `book - 200 percent, small`() { open(Route.Book("tawhid"), w = 320, h = 640, font = 2f); waitFor("0 sur 4 leçons"); look("book-200", 4) }
    @Test fun `book - Arabic, dark`() { world.watch("t1", 1f); open(Route.Book("tawhid"), language = "ar", dark = true); waitFor("كتاب التوحيد"); look("book-ar", 2) }
    @Test fun `book - missing`() { open(Route.Book("zzz")); waitFor("Cette page n’est pas dans le catalogue."); look("book-missing") }

    // ---- scholar ----

    /** THE SWITCH: until the owner agrees, nothing of the « Savants » project is on screen, whatever the version. */
    @Test fun `the proofs are off in the app`() = assertSame(NoProofs, Proofs.source)

    @Test fun `scholar - without proofs the page works, and says nothing of them`() {
        newWorld(proofs = false); open(Route.Scholar("S107")); waitFor("Commencer par une leçon"); look("scholar-no-proofs", 2)
        for (t in listOf("Vérifié par le projet Savants", "Preuves en cours de vérification.", "Biographie", "Pourquoi lui faire confiance")) assertEquals(t, 0, count(t))
        compose.onNodeWithText("Suivre").let { scrollTo("Suivre"); it.performClick() }; waitFor("Tu suis."); assertTrue(world.person.value.follows("scholar", "S107"))
        tap("Annuler"); waitUntil { !world.person.value.follows("scholar", "S107") }
    }

    @Test fun `scholar - short proofs, a point opens its source, all the sources`() {
        open(Route.Scholar("S005")); waitFor("Vérifié par le projet Savants"); look("scholar-proofs", 3)
        scrollTo("Al-'Abbâd : grand savant et rénovateur de son siècle"); compose.onNodeWithText("Al-'Abbâd : grand savant et rénovateur de son siècle").performClick(); compose.waitForIdle()
        assertEquals(Route.Sources("S005", 3), shell.current); waitFor("Les sources"); look("sources-point", 2); back()
        scrollTo("Toutes les sources · 8"); tap("Toutes les sources · 8"); waitFor("Toutes les sources"); look("sources", 4)
        scrollTo("Voir la source"); tap("Voir la source"); assertEquals(1, opened.size); assertTrue(opened.single(), opened.single().startsWith("https://shamela.ws/book/"))
    }

    @Test fun `scholar - biography and where it comes from`() {
        open(Route.Scholar("S034")); waitFor("Lire la biographie"); tap("Lire la biographie"); waitFor("est né en 1354 H", true); assertEquals(Route.Biography("S034"), shell.current); look("biography", 3)
        killAndReturn(); waitUntil { runCatching { scrollTo("est né en 1354 H", true) }.isSuccess }; assertEquals(Route.Biography("S034"), shell.current)
    }

    @Test fun `scholar - nothing received for him`() { open(Route.Scholar("S107")); waitFor("Preuves en cours de vérification."); look("scholar-waiting"); assertEquals(0, count("Biographie")); assertEquals(0, count("Toutes les sources", true)) }

    @Test fun `sources - offline, all is read, the links wait`() {
        online = false; open(Route.Sources("S005")); waitFor("Le lien demande Internet."); compose.onAllNodesWithText("Voir la source").onFirst().assertIsNotEnabled(); look("sources-offline")
        shell.open(Route.Biography("S005")); waitFor("Biographie"); scrollTo("D’où vient ce texte"); shoot("biography-offline"); assertTrue(opened.isEmpty())
    }
    @Test fun `scholar - unknown`() { open(Route.Scholar("S999")); waitFor("Cette page n’est pas dans le catalogue."); shell.open(Route.Sources("S999")); waitFor("Cette page n’est pas dans le catalogue.") }
    @Test fun `scholar - 200 percent, small`() { open(Route.Scholar("S005"), w = 320, h = 640, font = 2f); waitFor("Vérifié par le projet Savants"); look("scholar-200", 5) }
    @Test fun `scholar - Arabic`() { open(Route.Scholar("S005"), language = "ar"); waitFor("8", substring = true); look("scholar-ar", 2) }
    @Test fun `sources - 200 percent, small, dark`() { open(Route.Sources("S005"), w = 320, h = 640, font = 2f, dark = true); waitFor("Voir la source"); look("sources-200", 3) }

    // ---- channel, shelves ----

    @Test fun `channel - its lessons, followed`() {
        open(Route.Channel("UCS107")); waitFor("Les plus récentes"); compose.onNodeWithText("Chaîne officielle").assertIsDisplayed(); look("channel", 2)
        scrollTo("Suivre"); tap("Suivre"); waitFor("Tu suis."); assertTrue(world.person.value.follows("channel", "UCS107"))
        shell.open(Route.Channel("UCnobody")); waitFor("Cette page n’est pas dans le catalogue.")
    }
    @Test fun `channel - offline, Arabic, 200 percent`() { online = false; open(Route.Channel("UCS107"), language = "ar", w = 320, h = 640, font = 2f); waitFor("قناة ابن عثيمين"); look("channel-ar-200", 3) }

    @Test fun `shelves`() {
        open(Route.Shelf(ShelfKind.BOOKS)); waitFor("Kitâb at-Tawhîd"); look("shelf-books"); tap("Kitâb at-Tawhîd"); waitFor("Commencer · leçon 1"); back()
        shell.open(Route.Shelf(ShelfKind.SCHOLARS)); waitFor("Ibn ’Outheymine"); look("shelf-scholars", 2); scrollTo("Sâlih al-Fawzân"); assertEquals("no lesson, not in the list", 0, count("Sâlih al-Louhaydân"))
        shell.open(Route.Shelf(ShelfKind.COMPILATIONS)); waitFor("Les bienfaits de la prière"); look("shelf-compilations"); tap("Les bienfaits de la prière"); assertEquals(Route.Compilation("prayer-1"), shell.current)
    }
}
