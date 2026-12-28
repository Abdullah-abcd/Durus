package com.durus.app.ui2

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.Messages
import com.durus.app.ui2.component.MiniUi
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.MiniActions
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.Shell
import com.durus.app.ui2.nav.ShellState
import com.durus.app.ui2.nav.Tab
import com.durus.app.ui2.nav.part
import com.durus.app.ui2.nav.rememberShellState
import com.durus.app.ui2.screen.PlayerScreen
import com.durus.app.ui2.screen.ScreenOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PageModel : ViewModel() { var cleared = false; override fun onCleared() { cleared = true } }

/** The navigation, as a finger and the « retour » of Android do it. */
@OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
class ShellTest : Ui2Test() {
    private lateinit var shell: ShellState
    private val messages = Messages()
    private var online by mutableStateOf(true)
    private var mini by mutableStateOf<MiniUi?>(null)
    private val models = LinkedHashMap<String, PageModel>()

    /** 40 lines, and a ViewModel, per screen. */
    @Composable private fun Lines(route: Route) {
        models["$route"] = viewModel<PageModel>()
        val tab = Tab.entries.firstOrNull { it.root == route }
        val list = rememberLazyListState()
        ScreenFrame("Page $route", Modifier.testTag("list"), tab, list) { for (i in 0..40) part(i, "line") { Text("$route ligne $i") } }
    }

    private fun open(language: String = "fr", fontScale: Float = 1f, reduced: Boolean = false, screen: (@Composable (Route) -> Unit) = { Lines(it) }) = show(language, fontScale = fontScale, reduced = reduced) {
        shell = rememberShellState()
        Shell(shell, online, mini, MiniActions(onClose = { mini = null }), messages, { PlayerScreen(mini) }, screen)
    }
    private fun tab(name: String) { compose.onNode(hasText(name) and androidx.compose.ui.test.SemanticsMatcher.expectValue(SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Tab)).performClick(); compose.waitForIdle() }
    private fun go(action: ShellState.() -> Unit) { compose.runOnUiThread { shell.action() }; compose.waitForIdle() }

    @Test fun `each tab is found again as it was left, scroll and ViewModel`() {
        open()
        compose.onNodeWithTag("list").performScrollToNode(hasText("Today ligne 30"))
        val model = models["Today"]
        tab("Explorer"); compose.onNodeWithText("Page Explore").assertIsDisplayed()
        go { open(Route.Scholar("a")) }
        tab("Mots"); tab("Aujourd’hui")
        compose.onNodeWithText("Today ligne 30").assertIsDisplayed()
        assertSame(model, models["Today"])
        tab("Explorer"); compose.onNodeWithText("Page Scholar(id=a)").assertIsDisplayed()
    }

    @Test fun `the same tab again - its first screen, then its top`() {
        open(); tab("Explorer")
        compose.onNodeWithTag("list").performScrollToNode(hasText("Explore ligne 30"))
        go { open(Route.Scholar("a")) }
        val page = models["Scholar(id=a)"]!!
        tab("Explorer"); compose.onNodeWithText("Explore ligne 30").assertIsDisplayed()
        assertTrue("the ViewModel of a closed page goes away", page.cleared)
        tab("Explorer"); compose.onNodeWithText("Page Explore").assertIsDisplayed()
    }

    @Test fun `the same page in two tabs is two pages`() {
        open(); go { open(Route.Scholar("a")) }; val first = models["Scholar(id=a)"]!!
        tab("Explorer"); go { open(Route.Scholar("a")) }; assertNotSame(first, models["Scholar(id=a)"])
        back(); assertEquals(false, first.cleared); tab("Aujourd’hui"); assertSame(first, models["Scholar(id=a)"])
    }

    @Test fun `back of Android - the player, the page, Aujourd'hui, then out`() {
        open(); tab("Mots"); go { open(Route.Cards("v")); openPlayer() }
        compose.onNodeWithTag("player").assertIsDisplayed()
        back(); compose.onNodeWithTag("player").assertDoesNotExist(); compose.onNodeWithText("Page Cards(videoId=v)").assertIsDisplayed()
        compose.onNodeWithTag("tabs").assertDoesNotExist() // the cards take the whole screen
        back(); compose.onNodeWithText("Page Words").assertIsDisplayed()
        back(); compose.onNodeWithText("Page Today").assertIsDisplayed()
        onActivity { assertEquals("Android closes the app itself", false, it.onBackPressedDispatcher.hasEnabledCallbacks()) }
    }

    @Test fun `the player opened, then small, is one lesson over every tab`() {
        open(screen = { ScreenOf(it) }); mini = MiniUi(Demo.other(null), playing = true)
        compose.onNodeWithTag("mini").assertIsDisplayed()
        compose.onNodeWithText("La prière pour demander la pluie : définition, statut et lieu").performClick()
        compose.onNodeWithTag("player").assertIsDisplayed(); compose.onNodeWithTag("mini").assertDoesNotExist()
        compose.onNodeWithContentDescription("Réduire la leçon").performClick()
        tab("Mots"); compose.onNodeWithTag("mini").assertIsDisplayed()
        checkTouchTargets()
        compose.onNodeWithContentDescription("Arrêter la leçon").performClick(); compose.onNodeWithTag("mini").assertDoesNotExist()
    }

    @Test fun `a lesson in the player keeps its small player over the shorts`() {
        open(); mini = MiniUi(Demo.other(null), playing = false); tab("Shorts")
        compose.onNodeWithTag("mini").assertIsDisplayed()
        val small = compose.onNodeWithTag("mini").fetchSemanticsNode().boundsInRoot
        assertTrue(small.bottom <= compose.onNodeWithTag("tabs").fetchSemanticsNode().boundsInRoot.top)
    }

    @Test fun `closed by Android behind - tab, page, scroll and player come back`() {
        open(); tab("Sentiers"); go { open(Route.Channel("b")) }
        compose.onNodeWithTag("list").performScrollToNode(hasText("Channel(id=b) ligne 30"))
        killAndReturn()
        compose.onNodeWithText("Sentiers").assertIsSelected(); compose.onNodeWithText("Channel(id=b) ligne 30").assertIsDisplayed()
        go { openPlayer() }; killAndReturn(); compose.onNodeWithTag("player").assertIsDisplayed()
    }

    @Test fun `a message never hides a button, and goes away by itself`() {
        open { Column { Text("x", Modifier.weight(1f)); PrimaryButton("Regarder", {}, Modifier.testTag("main")) } }
        var undone = false
        compose.runOnUiThread { messages.show("Gardé pour plus tard.", "Annuler") { undone = true } }; compose.waitForIdle()
        val button = compose.onNodeWithTag("main").fetchSemanticsNode().boundsInRoot
        val message = compose.onNodeWithText("Gardé pour plus tard.").fetchSemanticsNode().boundsInRoot
        val tabs = compose.onNodeWithTag("tabs").fetchSemanticsNode().boundsInRoot
        assertTrue("$button $message $tabs", button.bottom <= message.top && message.bottom <= tabs.top)
        checkTouchTargets()
        compose.onNodeWithText("Annuler").performClick(); assertTrue(undone)
        compose.onNodeWithText("Gardé pour plus tard.").assertDoesNotExist()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { messages.show("Un autre") }; compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000); compose.onNodeWithText("Un autre").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(4_500); compose.onNodeWithText("Un autre").assertDoesNotExist()
    }

    private val links = com.durus.app.ui.navigation.Navigator()
    private fun openLinks(language: String = "fr") = show(language) {
        shell = rememberShellState()
        LinkWords(links, messages) { if (shell.playerOpen) "player" else shell.current }
        Shell(shell, online, mini, MiniActions(), messages, { PlayerScreen(mini) }) { Lines(it) }
    }
    private fun says(words: Int?) { compose.runOnUiThread { links.linkWords = words }; compose.waitForIdle() }
    private val checking = com.durus.app.R.string.ui2_link_checking
    private val notHere = "Cette chaîne n’est pas dans Durus."

    @Test fun `a link - checked at once, then its answer, which stays until it is closed`() {
        links.linkWords = checking // before the first picture
        openLinks(); assertTrue(links.saysLinkWords)
        compose.onNodeWithText("On vérifie ce lien…").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(20_000); compose.onNodeWithText("On vérifie ce lien…").assertIsDisplayed() // YouTube may take long
        says(null); says(com.durus.app.R.string.link_not_in_durus)
        compose.mainClock.advanceTimeBy(120_000); compose.onNodeWithText(notHere).assertIsDisplayed() // the person was looking elsewhere
        checkTouchTargets(); checkNoCutText(); com.github.takahirom.roborazzi.captureScreenRoboImage("build/outputs/roborazzi/shell-link-answer.png")
        compose.onNodeWithText("Fermer").performClick(); compose.onNodeWithText(notHere).assertDoesNotExist(); assertEquals(null, links.linkWords)
        // It plays: nothing more to say.
        says(checking); compose.onNodeWithText("On vérifie ce lien…").assertIsDisplayed()
        says(null); compose.onNodeWithText("On vérifie ce lien…").assertDoesNotExist()
    }

    @Test fun `a link - its answer goes away with another page or another message, not with the welcome`() {
        openLinks(); says(com.durus.app.R.string.link_not_in_durus)
        go { open(Route.Welcome) }; compose.onNodeWithText(notHere).assertIsDisplayed()
        back(); compose.onNodeWithText(notHere).assertIsDisplayed()
        tab("Explorer"); compose.onNodeWithText(notHere).assertDoesNotExist(); assertEquals(null, links.linkWords)
        says(com.durus.app.R.string.ui2_link_not_video); compose.onNodeWithText("Ce lien n’est pas une vidéo YouTube.").assertIsDisplayed()
        compose.runOnUiThread { messages.show("Gardé") }; compose.waitForIdle(); compose.onNodeWithText("Gardé").assertIsDisplayed(); assertEquals(null, links.linkWords)
        // Over an open lesson too.
        go { openPlayer() }; says(com.durus.app.R.string.link_not_in_durus); compose.onNodeWithText(notHere).assertIsDisplayed()
    }

    @Test fun `a link - no answer from YouTube, the button asks again`() {
        openLinks(); val asked = mutableListOf<String>()
        var answer = com.durus.app.core.LinkGate.Answer.UNKNOWN
        compose.runOnUiThread { links.links.open("https://youtu.be/mo7TSY0ySdM?si=x", { asked += it; answer }, { error("the old way") }) }; compose.waitForIdle()
        compose.onNodeWithText("Impossible de vérifier", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Réessayer").performClick(); compose.waitForIdle()
        assertEquals(listOf("mo7TSY0ySdM", "mo7TSY0ySdM"), asked); compose.onNodeWithText("Impossible de vérifier", substring = true).assertIsDisplayed()
        answer = com.durus.app.core.LinkGate.Answer.PLAY
        compose.onNodeWithText("Réessayer").performClick(); compose.waitForIdle(); compose.onNodeWithText("Réessayer").assertDoesNotExist()
        compose.runOnUiThread { links.links.open("https://www.youtube.com/@canal", { error("not a video") }, { error("the old way") }) }; compose.waitForIdle()
        compose.onNodeWithText("Ce lien n’est pas une vidéo YouTube.").assertIsDisplayed()
    }

    @Test fun `a lesson opened from a search - the keyboard goes away`() {
        var asked by mutableStateOf("")
        open { r -> if (r == Route.Explore) com.durus.app.ui2.component.SearchBox(asked, "Chercher", { asked = it }) else Text("Page $r") }
        tab("Explorer"); val box = compose.onNodeWithContentDescription("Chercher")
        box.performTextInput("pluie"); box.assertIsFocused()
        go { openPlayer() }; box.assertIsNotFocused()
        back(); compose.onNodeWithText("pluie").assertExists(); box.assertIsNotFocused()
        box.performClick(); box.assertIsFocused(); box.performImeAction(); box.assertIsNotFocused()
    }

    @Test fun `offline - one line under the title, everything stays`() {
        open(); online = false
        compose.onNodeWithText("Sans Internet. Ce qui est dans le téléphone marche.").assertIsDisplayed(); compose.onNodeWithText("Today ligne 0").assertIsDisplayed()
        tab("Mots"); compose.onNodeWithText("Sans Internet. Ce qui est dans le téléphone marche.").assertIsDisplayed()
        online = true; compose.onNodeWithText("Sans Internet. Ce qui est dans le téléphone marche.").assertDoesNotExist()
    }

    @Test fun `the sheet has Fermer, closes with it and with back, and shows its messages`() {
        var closed = 0; var sheet by mutableStateOf(true)
        open { if (sheet) InkSheet("Affiner", { sheet = false; closed++ }, footer = { close -> PrimaryButton("Voir 17 leçons", close) }) { for (i in 0..40) Text("choix $i") } }
        compose.onNodeWithText("Affiner").assertIsDisplayed(); compose.onNodeWithText("Voir 17 leçons").assertIsDisplayed()
        checkTouchTargets()
        compose.runOnUiThread { messages.show("Noté") }; compose.waitForIdle(); compose.onAllNodesWithText("Noté").assertCountEquals(2)
        compose.onNodeWithContentDescription("Fermer").performClick(); compose.waitForIdle(); assertEquals(1, closed); compose.onNodeWithText("Affiner").assertDoesNotExist()
        sheet = true; compose.onNodeWithText("Affiner").assertIsDisplayed(); compose.onNodeWithText("Voir 17 leçons").performClick(); compose.waitForIdle(); assertEquals(2, closed)
    }

    @Test fun `text typed in a tab is still there after another tab`() {
        open { r -> if (r == Route.Explore) BasicTextField(rememberTextFieldState(), Modifier.testTag("q")) else Text("Page $r") }
        tab("Explorer"); compose.onNodeWithTag("q").performTextInput("wudu"); tab("Mots"); tab("Explorer")
        compose.onNodeWithText("wudu").assertExists()
    }

    @Test fun `animations off - the same way through the app`() {
        open(reduced = true); go { open(Route.Settings); openPlayer() }; compose.onNodeWithTag("player").assertIsDisplayed()
        back(); compose.onNodeWithTag("player").assertDoesNotExist(); back(); compose.onNodeWithText("Page Today").assertIsDisplayed()
    }

    @Test fun `Arabic - the tabs start on the right`() {
        open("ar")
        fun x(name: String) = compose.onNode(hasText(name) and androidx.compose.ui.test.SemanticsMatcher.expectValue(SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Tab)).fetchSemanticsNode().boundsInRoot.left
        assertTrue(x("اليوم") > x("المسارات") && x("المسارات") > x("استكشف"))
    }

    @Test fun `every page opens, with a way back and big enough buttons`() {
        open(screen = { ScreenOf(it) })
        go { open(Route.Welcome) }; checkTouchTargets(); back(); assertEquals(Route.Today, shell.current) // its own button, « Commencer »
        for (r in listOf(Route.Subject("s"), Route.Scholar("s"), Route.Biography("s"), Route.Sources("s"), Route.Book("b"), Route.Channel("c"), Route.Compilation("c"), Route.Thread, Route.Path("s"), Route.Shorts(), Route.Quran, Route.Reciter("r"), Route.Surah(2), Route.Cards(), Route.Settings)) {
            go { open(r) }; checkTouchTargets(); compose.onNodeWithContentDescription(if (r is Route.Cards) "Quitter" else "Retour").performClick(); compose.waitForIdle(); assertEquals(Route.Today, shell.current)
        }
        compose.onNodeWithContentDescription("Réglages").performClick(); compose.waitForIdle()
        compose.onNode(androidx.compose.ui.test.hasScrollToNodeAction()).performScrollToNode(hasText("Revenir à l’ancienne interface")); compose.onNodeWithText("Revenir à l’ancienne interface").assertExists()
    }

    @Test fun `text at 200 percent - the five tabs stay whole`() {
        open(fontScale = 2f, screen = { ScreenOf(it) })
        for (t in listOf("Aujourd’hui", "Sentiers", "Shorts", "Mots", "Explorer")) tab(t)
        checkNoCutText(); checkTouchTargets()
    }
}
