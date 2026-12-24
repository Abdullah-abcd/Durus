package com.durus.app.ui2

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.durus.app.data.repo.SettingsRepository.ThemeMode
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.Moment
import com.durus.app.ui2.data.TextChoice
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.screen.SettingsActions
import com.durus.app.ui2.screen.SettingsContent
import com.durus.app.ui2.screen.SettingsUi
import com.durus.app.ui2.screen.WelcomeActions
import com.durus.app.ui2.screen.WelcomeContent
import com.durus.app.ui2.screen.WelcomeUi
import com.durus.app.ui2.screen.settingsUi
import com.durus.app.ui2.screen.welcomeUi
import com.durus.app.work.Reminder
import com.durus.core.hijri.HijriCalendar
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeSettingsTest : ScreenTest() {
    // ---- Bienvenue ----
    private fun hello(c: Choices = Choices(), language: String = "fr") = welcomeUi(World.learning(language = language), c, language)
    private fun welcome(state: WelcomeUi, actions: WelcomeActions = WelcomeActions(), language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false) =
        show(language, w, h, font, dark) { InShell(Route.Welcome) { if (it == Route.Welcome) WelcomeContent(state, actions) } }

    @Test fun `one touch is enough, and nothing is chosen for the person`() {
        var done = 0
        welcome(hello(), WelcomeActions(done = { done++ })); shoot("welcome"); checkTouchTargets(); checkNoCutText()
        compose.onNodeWithText("Commencer").assertIsDisplayed().performClick(); assertEquals(1, done)
    }

    @Test fun `subjects, level, language`() {
        val said = ArrayList<String>()
        welcome(hello(Choices(subjects = setOf("aqida"), level = 2)), WelcomeActions({ said += it }, { said += it }, { said += "$it" }))
        compose.onNodeWithText("Croyance").assertIsSelected(); compose.onNodeWithText("J’ai les bases").assertIsSelected(); shoot("welcome-chosen")
        compose.onNodeWithText("Prière").performClick(); compose.onNodeWithText("Je débute").performScrollTo().performClick(); compose.onNodeWithText("English").performScrollTo().performClick()
        assertEquals(listOf("priere", "1", "en"), said)
    }

    @Test fun `before the catalogue, the subjects are not asked`() {
        welcome(welcomeUi(null, Choices(), "fr")); compose.onNodeWithText("Qu’est-ce qui t’intéresse ?").assertDoesNotExist(); compose.onNodeWithText("Commencer").assertIsDisplayed(); shoot("welcome-empty")
    }

    @Test fun `welcome on a small phone, dark`() { welcome(hello(), w = 320, h = 640, dark = true); shoot("welcome-small"); checkTouchTargets(); checkNoCutText(); compose.onNodeWithText("Commencer").assertIsDisplayed() }
    @Test fun `welcome, 200 percent`() {
        welcome(hello(), w = 320, h = 640, font = 2f); shoot("welcome-200"); checkTouchTargets(); checkNoCutText(); compose.onNodeWithText("Commencer").assertIsDisplayed()
        compose.onNodeWithText("J’approfondis").performScrollTo(); shoot("welcome-200-2"); checkNoCutText()
    }
    @Test fun `welcome, Arabic`() { welcome(hello(language = "ar"), language = "ar"); shoot("welcome-ar"); checkNoCutText() }
    @Test fun `welcome, turned`() { welcome(hello(), w = 740, h = 360); shoot("welcome-turned"); checkNoCutText(); compose.onNodeWithText("Commencer").assertIsDisplayed() }
    @Test fun `again from Settings, without the greeting`() { welcome(hello(Choices(welcomed = true))); shoot("welcome-again"); compose.onNodeWithText("Mes matières et mon niveau").assertIsDisplayed(); compose.onNodeWithText("C’est bon").assertIsDisplayed() }

    // ---- Réglages ----
    private fun set(c: Choices = Choices(), working: Boolean = false) = settingsUi(c, ThemeMode.SYSTEM, World.today, working)
    private fun settings(state: SettingsUi?, actions: SettingsActions = SettingsActions(), language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false) =
        show(language, w, h, font, dark) { InShell(Route.Settings) { if (it == Route.Settings) SettingsContent(state?.copy(language = language), actions) } }
    private fun to(text: String) { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text)); compose.waitForIdle() }

    @Test fun `every choice answers`() {
        val said = ArrayList<Any>()
        settings(set(Choices(reminder = true)), SettingsActions({ said += it }, { said += it }, { said += it }, { said += it }, { said += it }, {}, { said += it }, { said += "save" }, { said += "restore" }, { said += "subjects" }, { said += "leave" }))
        for (t in listOf("العربية", "Sombre", "Très grand", "Rappel", "Matin", "+ 1 jour", "Enregistrer une copie", "Reprendre une copie", "Mes matières et mon niveau", "Revenir à l’ancienne interface")) { to(t); compose.onNodeWithText(t).performScrollTo().performClick() }
        assertEquals(listOf("ar", ThemeMode.DARK, TextChoice.HUGE, false, Moment.MORNING, 1, "save", "restore", "subjects", "leave"), said)
    }

    @Test fun `the reminder is off at first, its moment comes with it`() {
        settings(set()); to("Rappel"); compose.onNodeWithText("Éteint").assertExists(); compose.onNodeWithText("Matin").assertDoesNotExist()
    }

    @Test fun `blocked by Android - said, with the way out`() {
        var open = 0
        settings(set(Choices(reminder = true)).copy(blocked = true), SettingsActions(unblock = { open++ })); to("Android bloque Durus."); shoot("settings-blocked")
        compose.onNodeWithText("Android bloque Durus.").performScrollTo().performClick(); assertEquals(1, open)
    }

    @Test fun `one copy at a time`() { settings(set(working = true)); to("Enregistrer une copie"); compose.onNodeWithText("Enregistrer une copie").assertIsNotEnabled() }

    @Test fun `the day moved by hand is shown`() { val s = set(Choices(hijri = HijriCalendar.shift(World.today, 1))); assertEquals(1, s.shift); assertEquals(16, s.hijri!!.day) }

    @Test fun `settings, pictures`() { settings(set(Choices(reminder = true))); look("settings", 3) }
    @Test fun `settings, small, dark`() { settings(set(), w = 320, h = 640, dark = true); look("settings-small", 3) }
    @Test fun `settings, 200 percent`() { settings(set(Choices(reminder = true)), w = 320, h = 640, font = 2f); look("settings-200", 6) }
    @Test fun `settings, Arabic`() { settings(set(Choices(reminder = true)), language = "ar"); look("settings-ar", 3) }
    @Test fun `settings, reading`() { settings(null); compose.onNodeWithText("Réglages").assertIsDisplayed() }

    // ---- the reminder ----
    private val paris = ZoneId.of("Europe/Paris")
    @Test fun `the next reminder, by the clock on the wall`() {
        fun at(m: Int, d: Int, h: Int, min: Int = 0) = ZonedDateTime.of(2027, m, d, h, min, 0, 0, paris)
        assertEquals(at(1, 5, 20, 30), Reminder.next(at(1, 5, 9), Moment.EVENING)); assertEquals(at(1, 6, 20, 30), Reminder.next(at(1, 5, 20, 30), Moment.EVENING))
        // The night when the hour changes (28 March 2027): still 7 o'clock.
        assertEquals(at(3, 28, 7), Reminder.next(at(3, 27, 22), Moment.MORNING)); assertEquals(8, java.time.Duration.between(at(3, 27, 22), at(3, 28, 7)).toHours())
    }
    @Test fun `too late is not the moment any more`() { assertTrue(Reminder.rightMoment(0, 3_600_000)); assertFalse(Reminder.rightMoment(0, 4 * 3_600_000L)) }
}
