package com.durus.app.ui2

import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.durus.app.data.Compilations
import com.durus.app.data.CompilationSource
import com.durus.app.data.InTheApp
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ShelfKind
import com.durus.app.ui2.screen.ShareText
import com.durus.core.catalog.ExtractId
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** The compilations that come with the app, on the real screen. */
class CompilationTest : StudyTest() {
    private val real = InTheApp { File("src/main/assets/compilations.json").readText() }
    /** The first video of [ARABIC] comes from a channel that this little world knows. */
    private val source = object : CompilationSource {
        override val catalog get() = real.catalog
        override suspend fun all() = real.all().map { c -> if (c.id != ARABIC) c else c.copy(segments = c.segments.map { if (it.v == c.segments[0].v) it.copy(channel = "UCS107") else it }) }
    }
    private val words = "Beaucoup écouter et beaucoup parler"

    @Before fun fill() = newWorld(compilations = Compilations({ null }, source))
    private fun count(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().size
    private fun tap(text: String) { compose.onAllNodesWithText(text)[0].performClick(); compose.waitForIdle() }
    private fun sent(): String {
        val i = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, i.action); val inside = i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("text/plain", inside.type); return inside.getStringExtra(Intent.EXTRA_TEXT)!!
    }

    @Test fun `from the shelf to the extracts, all or one`() {
        open(Route.Shelf(ShelfKind.COMPILATIONS)); waitFor("Apprendre l’arabe : pratiquer"); look("comp-shelf", 4)
        scrollTo("Apprendre l’arabe : pratiquer"); tap("Apprendre l’arabe : pratiquer"); waitFor(words); look("comp", 2)
        tapTop("Tout écouter"); waitUntil { world.played.size == 1 }
        world.played[0].let { (list, i) -> assertEquals(0, i); assertEquals("comp:$ARABIC", list.key); assertEquals(words, list.items[0].title); assertTrue(list.items.all { ExtractId.of(it.videoId) != null && it.channelName.isNotBlank() }) }
        assertTrue(shell.playerOpen); shell.closePlayer(); compose.waitForIdle()
        scrollTo("Lire à voix haute et se faire corriger"); tap("Lire à voix haute et se faire corriger"); waitUntil { world.played.size == 2 }; assertEquals(1, world.played[1].second)
    }
    private fun tapTop(text: String) { scrollTo(text); tap(text) }

    @Test fun `the whole lesson only where it is allowed, from its moment`() {
        open(Route.Compilation(ARABIC)); waitFor(words); scrollTo("Leçon entière"); tap("Leçon entière")
        waitUntil { world.playedFrom.isNotEmpty() }; assertEquals("hXv5FIl7Mhk" to 4_790_000L, world.playedFrom.single())
        shell.closePlayer(); shell.open(Route.Compilation("priere-1")); waitFor("Comment rattraper des prières manquées ?"); assertEquals(0, count("Leçon entière"))
    }

    @Test fun `the one that plays is shown, and the button goes on`() {
        open(Route.Compilation(ARABIC)); waitFor(words)
        val c = kotlinx.coroutines.runBlocking { source.all().first { it.id == ARABIC } }
        world.playing.value = ExtractId.of(c, 1).toString(); waitFor("Continuer"); shoot("comp-now")
        world.playing.value = ExtractId.of(c, 1).copy(compilation = "arabe-1").toString(); waitFor("Tout écouter")
    }

    @Test fun `sharing - links that open at the right moment`() {
        open(Route.Compilation(ARABIC)); waitFor(words); compose.onNodeWithContentDescription("Partager").performClick(); compose.waitForIdle()
        val text = sent(); assertTrue(text, text.startsWith("Apprendre l’arabe : pratiquer\n\n1. $words · Cheikh ʿAbd al-Salām al-Shuwayʿir\nhttps://youtu.be/hXv5FIl7Mhk?t=4790\n\n2. ")); assertFalse(text, text.contains("x:"))
    }

    @Test fun `what is sent`() {
        assertEquals("T\nS\nhttps://youtu.be/aaaaaaaaaaa", ShareText.lesson("T", "S", "aaaaaaaaaaa"))
        assertEquals("T\nÀ partir de 1:00\nhttps://youtu.be/aaaaaaaaaaa?t=60", ShareText.lesson(" T ", "", "aaaaaaaaaaa", 60, "À partir de 1:00"))
    }

    @Test fun `offline - the list, what is on the phone still plays`() {
        online = false; open(Route.Compilation(ARABIC)); waitFor(words); compose.onNodeWithText("Tout écouter").assertIsNotEnabled(); tap(words)
        waitFor("Les extraits ont besoin d’internet."); shoot("comp-offline"); assertTrue(world.played.isEmpty())
    }
    @Test fun `unknown, then broken`() { open(Route.Compilation("nothing")); waitFor("Cette page n’est pas dans le catalogue.") }
    @Test fun `rotation and return after the app was closed`() { open(Route.Compilation(ARABIC)); waitFor(words); killAndReturn(); waitFor(words); assertEquals(Route.Compilation(ARABIC), shell.current); back(); assertEquals(Route.Explore, shell.current) }
    @Test fun `found by its subject`() { open(Route.Subject("prayer")); waitFor("Prière"); waitFor("Pas encore vu"); scrollTo("Comment rattraper des prières manquées ?"); look("comp-subject") }

    @Test fun `every compilation of the app - its page, and nothing about how it was checked`() {
        open(Route.Shelf(ShelfKind.COMPILATIONS))
        for (c in kotlinx.coroutines.runBlocking { real.all() }) {
            compose.runOnUiThread { shell.open(Route.Compilation(c.id)) }; waitFor(c.segments[0].labelFr!!.replaceFirstChar(Char::uppercase))
            for (word in listOf("écouté", "ecoute", "vérifié")) assertEquals("${c.id}: $word", 0, compose.onAllNodesWithText(word, substring = true, ignoreCase = true).fetchSemanticsNodes().size)
            back()
        }
    }
    @Test fun `picture - long names, small`() { open(Route.Compilation("femmes-1"), w = 320, h = 640); waitFor("Après l’accouchement, quand reprendre la prière et le jeûne ?"); look("comp-long", 2) }
    @Test fun `picture - 200 percent, small`() { open(Route.Compilation(ARABIC), w = 320, h = 640, font = 2f); waitFor(words); look("comp-200", 4) }
    @Test fun `picture - Arabic, dark`() { open(Route.Compilation(ARABIC), language = "ar", dark = true); waitFor("تعلم العربية"); compose.onAllNodesWithText("تعلم العربية")[0].assertIsDisplayed(); look("comp-ar", 2) }
    @Test fun `picture - English`() { open(Route.Compilation(ARABIC), language = "en", w = 320, h = 640); waitFor("Learning Arabic: practice"); look("comp-en") }

    private companion object { const val ARABIC = "arabe-2" }
}
