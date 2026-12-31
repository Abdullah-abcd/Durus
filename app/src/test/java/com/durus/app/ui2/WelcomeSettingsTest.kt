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
import com.durus.app.ui2.data.UpdateUi
import com.durus.app.ui2.screen.WelcomeUi
import com.durus.app.ui2.screen.settingsUi
import com.durus.app.ui2.screen.welcomeUi
import com.durus.app.work.Reminder
import com.durus.core.hijri.HijriCalendar
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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

    @Test fun `new words per day, 5, 10 or 15`() {
        val said = ArrayList<Int>()
        settings(set(), SettingsActions(newPerDay = { said += it })); to("Mots nouveaux par jour"); compose.onNodeWithText("10").assertIsSelected(); shoot("settings-new-words")
        for (n in listOf("5", "15")) compose.onNodeWithText(n).performScrollTo().performClick()
        assertEquals(listOf(5, 15), said)
    }

    @Test fun `an update - one touch, and how far it is`() {
        var touched = 0
        val state = androidx.compose.runtime.mutableStateOf<SettingsUi?>(set().copy(update = UpdateUi("0.57")))
        show { InShell(Route.Settings) { if (it == Route.Settings) SettingsContent(state.value, SettingsActions(install = { touched++ })) } }
        look("settings-update", 1); compose.onNodeWithText("Installer").performClick(); assertEquals(1, touched)
        for ((i, u) in listOf(UpdateUi("0.57", -1f), UpdateUi("0.57", 0.4f), UpdateUi("0.57", 1f), UpdateUi("0.57", null, UpdateUi.Problem.FAILED), UpdateUi("0.57", null, UpdateUi.Problem.NOT_ALLOWED)).withIndex()) {
            state.value = set().copy(update = u); compose.waitForIdle(); look("settings-update-$i", 1)
        }
    }
    @Test fun `an update, 200 percent`() { settings(set().copy(update = UpdateUi("0.57", null, UpdateUi.Problem.NOT_ALLOWED)), w = 320, h = 640, font = 2f); look("settings-update-200", 2) }
    @Test fun `an update, Arabic, dark`() { settings(set().copy(update = UpdateUi("0.57", 0.4f)), language = "ar", dark = true); look("settings-update-ar", 1) }

    @Test fun `one copy at a time`() { settings(set(working = true)); to("Enregistrer une copie"); compose.onNodeWithText("Enregistrer une copie").assertIsNotEnabled() }

    @Test fun `the day moved by hand is shown`() { val s = set(Choices(hijri = HijriCalendar.shift(World.today, 1))); assertEquals(1, s.shift); assertEquals(16, s.hijri!!.day) }

    @Test fun `settings, pictures`() { settings(set(Choices(reminder = true))); look("settings", 3) }
    @Test fun `settings, small, dark`() { settings(set(), w = 320, h = 640, dark = true); look("settings-small", 3) }
    @Test fun `settings, 200 percent`() { settings(set(Choices(reminder = true)), w = 320, h = 640, font = 2f); look("settings-200", 6) }
    @Test fun `settings, Arabic`() { settings(set(Choices(reminder = true)), language = "ar"); look("settings-ar", 3) }
    @Test fun `settings, reading`() { settings(null); compose.onNodeWithText("Réglages").assertIsDisplayed() }

    // ---- the same, on a real settings file ----
    private val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private val scope = com.durus.app.core.BackgroundErrors.scope(kotlinx.coroutines.Dispatchers.IO)
    private val file by lazy { com.durus.app.data.settings.SettingsStore.open(app, scope) { throw AssertionError(it.message) } }
    private val store by lazy { com.durus.app.ui2.data.ChoiceStore(file) }
    private val learner by lazy {
        Learner(scope, flowOf(null), flowOf(null), { emptyList() }, store, flowOf(emptyList()), flowOf(true), object : com.durus.app.ui2.data.Outside {
            override fun play(list: com.durus.app.data.model.QueueContext) = Unit
            override fun download(item: com.durus.app.data.model.QueueItem) = Unit
            override suspend fun fetchCatalogue() = Unit
        }, com.durus.core.util.Clock { World.at(World.today) }, { World.zone })
    }
    @org.junit.After fun stop() = scope.cancel()
    private val written by lazy { store.choices.stateIn(scope, SharingStarted.Eagerly, null).also { runBlocking { withTimeout(10_000) { it.first { c -> c != null } } } } }
    private fun until(ok: (Choices) -> Boolean) = runBlocking { withTimeout(10_000) { written.filterNotNull().first(ok) } }

    @Test fun `the greeting writes what was touched, and going back ends it too`() {
        show { androidx.compose.runtime.CompositionLocalProvider(com.durus.app.ui2.data.LocalLearner provides learner) { InShell(Route.Welcome) { if (it == Route.Welcome) com.durus.app.ui2.screen.WelcomeScreen() } } }
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("Je débute")).fetchSemanticsNodes().isNotEmpty() }
        until { it.level == null }
        compose.onNodeWithText("Je débute").performClick(); until { it.level == 1 }
        killAndReturn(); compose.waitUntil(10_000) { compose.onAllNodes(hasText("Je débute")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Je débute").assertIsSelected()
        back(); val c = until { it.welcomed }; assertEquals(1, c.level); assertFalse(c.subjectsAsked); assertEquals(Route.Today, shell.current)
    }

    @Test fun `settings are written, and a copy that fails is said`() {
        val model = com.durus.app.ui2.screen.SettingsModel(learner, com.durus.app.ui2.data.Copies(app, flowOf(null), file), flowOf(ThemeMode.DARK))
        until { !it.reminder }
        model.reminder(true)
        until { it.reminder }
        model.moment(Moment.MORNING)
        until { it.moment == Moment.MORNING }
        model.shift(1)
        until { it.hijri?.offset == 1 }
        val seen = scope.async { model.state.first { it?.shift == 1 && it.reminder } } // the main thread, here, has to stay free for it
        val end = System.nanoTime() + 10_000_000_000
        while (!seen.isCompleted && System.nanoTime() < end) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(10) }
        assertTrue(seen.isCompleted); assertEquals(ThemeMode.DARK, runBlocking { seen.await() }!!.theme)
        model.save(android.net.Uri.fromFile(java.io.File(app.cacheDir, "x.zip")))
        runBlocking { withTimeout(10_000) { model.result.first { it == com.durus.app.ui2.screen.CopyResult.FAILED } } }
    }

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
