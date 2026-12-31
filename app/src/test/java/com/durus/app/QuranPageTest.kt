package com.durus.app

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.durus.app.data.model.QueueItem
import com.durus.app.data.repo.SettingsRepository.ThemeMode
import com.durus.app.data.repo.KeptSurah
import com.durus.app.data.repo.Reciter
import com.durus.app.ui.quran.QuranGrid
import com.durus.app.ui.quran.quranSurahs
import com.durus.app.ui.theme.DurusTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The old page of the Qur'an (the one the family has), on a narrow phone: one touch continues or plays a number. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "fr-w320dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuranPageTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun `a searched surah waits for a voice`() {
        assertEquals(listOf(18), quranSurahs("kahf", picking = false))
        assertEquals(emptyList<Int>(), quranSurahs("", picking = true)) // chosen, search emptied: only the voices
        assertEquals(emptyList<Int>(), quranSurahs("soudays", picking = true))
        assertEquals(114, quranSurahs("", picking = false).size)
    }

    @Test fun `one touch`() {
        val reciter = Reciter("Mâhir", "Mâhir", null, setOf("c"))
        val touched = ArrayList<Int>()
        var continued = 0
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app.packageManager).addOrUpdateActivity(android.content.pm.ActivityInfo().apply { name = ComponentActivity::class.java.name; packageName = app.packageName; theme = R.style.Theme_Durus; exported = true })
        val screen = ActivityScenario.launch<ComponentActivity>(android.content.Intent(app, ComponentActivity::class.java))
        screen.onActivity { it.setContent {
            DurusTheme(ThemeMode.DARK) {
                Surface {
                    QuranGrid((1..114).toList(), listOf("a", "b", "c"), reciter, KeptSurah(reciter, 18, QueueItem("v", "t", "c", 1, "c")),
                        dim = { it == 2 }, busy = { false }, onContinue = { continued++ }, onSurah = { touched += it }, none = false,
                        face = { Box(Modifier.size(72.dp)) { Text(it) } }, label = { it })
                }
            }
        } }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/coran-ancien-320.png")
        compose.onNodeWithTag("quran-continue").performClick()
        compose.onNodeWithTag("surah-1").performClick()
        compose.onNodeWithTag("surah-2").performClick() // dimmed, still touchable
        assertEquals(1, continued); assertEquals(listOf(1, 2), touched)
    }
}
