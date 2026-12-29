package com.durus.app.ui2

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.durus.app.data.repo.SettingsRepository.ThemeMode
import com.durus.app.ui.theme.DurusTheme
import com.durus.app.ui2.data.UpdateUi
import com.durus.app.update.UpdateWindow
import com.durus.app.update.UpdatedWindow
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Test

/** The big window of an update: its two buttons, and that nothing is cut with large text. */
class UpdateWindowTest : Ui2Test() {
    private val news = listOf("Le Coran : choisis une sourate, elle se lance", "Plus simple à utiliser")
    private fun shoot(name: String) { compose.waitForIdle(); captureScreenRoboImage("build/outputs/roborazzi/update-$name.png") }

    @Test fun `ready - one big button, and later`() {
        var updates = 0; var later = 0
        show { DurusTheme(ThemeMode.LIGHT) { UpdateWindow(news, true, UpdateUi("1.0.999"), true, { updates++ }, { later++ }) } }
        shoot("ready")
        compose.onNodeWithText("Mettre à jour").performClick(); compose.onNodeWithText("Plus tard").performClick()
        assertEquals(1 to 1, updates to later)
    }

    @Test fun `large text on a small screen - everything can be reached`() {
        show(width = 320, height = 640, fontScale = 2f) { DurusTheme(ThemeMode.DARK) { UpdateWindow(news, true, UpdateUi("1.0.999"), true, {}, {}) } }
        checkNoCutText(); shoot("large")
    }

    @Test fun `while it installs, then up to date`() {
        show { DurusTheme(ThemeMode.LIGHT) { UpdateWindow(news, true, UpdateUi("1.0.999", 0.6f), true, {}, {}) } }
        compose.onNodeWithText("Mettre à jour").assertDoesNotExist(); shoot("downloading")
    }

    @Test fun `up to date`() {
        var closed = 0
        show { DurusTheme(ThemeMode.LIGHT) { UpdatedWindow(news) { closed++ } } }
        shoot("done"); compose.onNodeWithText("Continuer").performClick(); assertEquals(1, closed)
    }

    @Test fun `arabic`() {
        show(language = "ar") { DurusTheme(ThemeMode.LIGHT) { UpdateWindow(emptyList(), true, UpdateUi("1.0.999"), true, {}, {}) } }
        shoot("ar")
    }
}
