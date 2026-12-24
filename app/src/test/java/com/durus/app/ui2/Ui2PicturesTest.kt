package com.durus.app.ui2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.durus.app.ui2.component.DayPath
import com.durus.app.ui2.component.ErrorState
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.InkSheet
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.Message
import com.durus.app.ui2.component.Messages
import com.durus.app.ui2.component.MiniUi
import com.durus.app.ui2.component.OfflineState
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.SecondaryButton
import com.durus.app.ui2.component.StepState
import com.durus.app.ui2.component.StepUi
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.Shell
import com.durus.app.ui2.nav.ShellState
import com.durus.app.ui2.nav.Tab
import com.durus.app.ui2.nav.rememberShellState
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The shared parts, laid out like the mockup, drawn in app/build/outputs/roborazzi; and what must hold in every one of them. */
@OptIn(ExperimentalRoborazziApi::class)
class Ui2PicturesTest : Ui2Test() {
    @Test fun `family - the old interface, whatever is written, and the settings of the rebuild are not even read`() {
        val written = kotlinx.coroutines.flow.MutableStateFlow(com.durus.app.data.settings.Shell.OLD)
        var trial by androidx.compose.runtime.mutableStateOf(false); var reads = 0
        show { ChooseInterface(trial, { Text("ancienne") }, { Text("nouvelle") }) { reads++; written } }
        written.value = com.durus.app.data.settings.Shell.NEW; compose.onNodeWithText("ancienne").assertIsDisplayed(); assertEquals(0, reads)
        trial = true; compose.onNodeWithText("nouvelle").assertIsDisplayed()
        written.value = com.durus.app.data.settings.Shell.OLD; compose.onNodeWithText("ancienne").assertIsDisplayed()
        written.value = com.durus.app.data.settings.Shell.NEW; compose.onNodeWithText("nouvelle").assertIsDisplayed()
        trial = false; compose.onNodeWithText("ancienne").assertIsDisplayed()
    }

    private fun shoot(name: String) { compose.waitForIdle(); captureScreenRoboImage("build/outputs/roborazzi/$name.png") }

    @Composable private fun InShell(tab: Tab = Tab.TODAY, online: Boolean = true, mini: MiniUi? = null, message: Message? = null, screen: @Composable (Route) -> Unit) {
        val state: ShellState = rememberShellState(); val messages = androidx.compose.runtime.remember { Messages() }
        LaunchedEffect(Unit) { if (tab != Tab.TODAY) state.select(tab); message?.let { messages.show(it.text, it.action) } }
        Shell(state, online, mini, messages = messages, player = {}, screen = screen)
    }
    private fun today(name: String, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false) {
        show(language, w, h, font, dark) { InShell { Demo.Today(picture) } }
        shoot("today-$name"); checkTouchTargets(); checkNoCutText()
        repeat(4) { i ->
            compose.onNode(hasScrollToNodeAction()).performTouchInput { swipeUp(bottom * 0.9f, bottom * 0.2f, 1_000) }
            compose.waitForIdle(); if (i % 2 == 0) shoot("today-$name-${i / 2 + 2}"); checkNoCutText()
        }
    }

    @Test fun `today, clear`() = today("clear")
    @Test fun `today, small phone`() = today("small", w = 320, h = 640)
    @Test fun `today, dark`() = today("dark", dark = true)
    @Test fun `today, 130 percent`() = today("130", font = 1.3f)
    @Test fun `today, 200 percent`() = today("200", font = 2f)
    @Test fun `today, 200 percent, small phone`() = today("200-small", w = 320, h = 640, font = 2f)
    @Test fun `today, in Arabic`() = today("ar", language = "ar")
    @Test fun `today, Arabic, 200 percent, dark`() = today("ar-200", language = "ar", font = 2f, dark = true)

    private fun explore(name: String, w: Int = 360, font: Float = 1f, selected: String? = null, empty: Boolean = false, language: String = "fr", dark: Boolean = false) {
        show(language, w, if (w == 320) 640 else 740, font, dark) { InShell(Tab.EXPLORE) { r -> if (r == Route.Explore) Demo.Explore(picture, selected, empty) else Demo.Scholar() } }
        shoot("explore-$name"); checkTouchTargets(); checkNoCutText()
    }
    @Test fun `explore`() { explore("clear"); swipe(); shoot("explore-clear-2"); compose.onNodeWithText("Tout").assertIsDisplayed() }
    @Test fun `explore, small phone`() = explore("small", 320)
    @Test fun `explore, a subject far in the bar is brought on the screen`() { explore("chosen", selected = "sira", empty = true); compose.onNodeWithText("Sira et biographies").assertIsDisplayed() }
    @Test fun `explore, 200 percent, the chosen subject is among the first`() { explore("200", font = 2f, selected = "jahiliyya"); compose.onNodeWithText("Quitter la Jahiliyya").assertIsDisplayed(); compose.onNodeWithText("Toutes les matières").assertIsDisplayed() }
    @Test fun `explore, Arabic`() = explore("ar", language = "ar", dark = true)
    private fun swipe() = compose.onNode(hasScrollToNodeAction() and androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).performTouchInput { swipeUp(bottom * 0.9f, bottom * 0.2f, 1_000) }

    @Test fun `the filters touch one by one`() {
        var chosen: String? = "x"
        show { InShell { Demo.Explore(picture) { chosen = it } } }
        compose.onNodeWithText("Croyance").performClick(); assertEquals("aqida", chosen); compose.onNodeWithText("Tout").performClick(); assertEquals(null, chosen)
    }

    @Test fun `phone on its side - the picture fits, the button is reached`() {
        show(width = 740, height = 360) { InShell { Demo.Today(picture) } }; shoot("side"); checkTouchTargets()
        compose.onNode(hasScrollToNodeAction()).performTouchInput { swipeUp(bottom * 0.9f, bottom * 0.1f, 1_000) }; shoot("side-2"); checkNoCutText()
    }

    @Test fun `scholar`() { show(width = 320, height = 640) { InShell { Demo.Scholar() } }; shoot("scholar"); checkTouchTargets() }

    private fun low(name: String, dark: Boolean, font: Float = 1f) {
        show(dark = dark, fontScale = font) { InShell(online = false, mini = MiniUi(Demo.other(picture), true), message = Message("Gardé pour plus tard.", "Choisir un jour")) { Demo.Today(picture) } }
        shoot("low-$name"); checkTouchTargets(); checkNoCutText()
    }
    @Test fun `mini-player, message, offline`() = low("clear", false)
    @Test fun `mini-player, message, offline, dark`() = low("dark", true)
    @Test fun `mini-player, message, offline, 200 percent`() = low("200", false, 2f)

    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    private fun sheet(name: String, font: Float = 1f, dark: Boolean = false) {
        show(fontScale = font, dark = dark) { InShell(Tab.EXPLORE) { r ->
            Demo.Explore(picture)
            if (r == Route.Explore) InkSheet("Affiner", {}, footer = { PrimaryButton("Voir 17 leçons", it) }) {
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Moins de 5 min", "5 à 15 min", "15 à 30 min", "Plus d’une heure").forEachIndexed { i, t -> InkChip(t, i == 1, {}) }
                }
            }
        } }
        compose.onNodeWithText("Affiner").assertIsDisplayed(); shoot("sheet-$name"); checkTouchTargets()
    }
    @Test fun `sheet`() = sheet("clear")
    @Test fun `sheet, 200 percent, dark`() = sheet("200", 2f, true)

    @Test fun `states`() {
        show { Column(Modifier.padding(16.dp), Arrangement.spacedBy(4.dp)) {
            LoadingState(); OfflineState(); ErrorState({})
            SecondaryButton("Autre choix", {})
            DayPath(listOf(StepUi("Regarder", StepState.DONE, {}), StepUi("C’est fait", StepState.DONE)))
        } }
        shoot("states"); checkTouchTargets(); checkNoCutText()
    }

    @Test fun `without picture - the name of the scholar, and the same place`() {
        show { Column { com.durus.app.ui2.component.VideoThumb(Demo.other(null), big = true); com.durus.app.ui2.component.VideoThumb(Demo.other(picture), big = true) } }
        compose.onNodeWithText("عبد الله المطلق").assertIsDisplayed(); shoot("no-picture")
    }

    @Test fun `Arabic text stays on the right in French`() {
        show { com.durus.app.ui2.component.ArabicText("شرح كتاب التوحيد", Modifier) }
        val out = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("شرح كتاب التوحيد").fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(out)
        val t = out.single(); assertEquals(androidx.compose.ui.text.style.ResolvedTextDirection.Rtl, t.getParagraphDirection(0)); assertTrue(t.getLineRight(0) > t.size.width - 2)
    }
}
