package com.durus.app.ui2.cards

import android.app.Application
import android.app.KeyguardManager
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.durus.app.ui2.Ui2Test
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.Shell
import com.durus.app.ui2.nav.ShellState
import com.durus.app.ui2.nav.rememberShellState
import com.durus.app.ui2.screen.CardsScreen
import com.durus.core.cards.EyesFreeState.Phase
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** « Sans regarder », touched and drawn. */
@OptIn(ExperimentalRoborazziApi::class)
class EyesFreeScreenTest : Ui2Test() {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val rig by lazy { CardRig(app) }
    @After fun closeRig() = rig.close()
    private lateinit var shell: ShellState

    private val eyes get() = rig.eyes!!
    private fun texts(text: String) = compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    private fun until(what: String, done: () -> Boolean) { repeat(1_500) { compose.waitForIdle(); if (done()) return; Thread.sleep(2); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10)) }; throw AssertionError("never: $what ${rig.eyes?.log}") }
    private fun shoot(name: String) { compose.mainClock.advanceTimeBy(400); compose.waitForIdle(); captureScreenRoboImage("build/outputs/roborazzi/eyes-$name.png") }
    private fun touchAt(y: Float, x: Float = 0.5f, far: Float = 0f, ms: Long = 60, fingers: Int = 1) = compose.onNodeWithTag("eyes_free").performTouchInput {
        val at = Offset(width * x, height * y)
        down(0, at); if (fingers > 1) down(1, at + Offset(90f, 0f))
        advanceEventTime(ms); if (far > 0) moveTo(0, at + Offset(0f, far.dp.toPx()))
        if (fingers > 1) up(1); up(0)
    }

    private fun enter(language: String = "fr", w: Int = 360, h: Int = 720, font: Float = 1f, known: Boolean = true, link: String = "Sans regarder", dark: Boolean = false, go: Boolean = true, set: (CardRig.FakeEyes) -> Unit = {}) {
        if (known) rig.settings[CardOptions.EYES_FREE_KNOWN] = "1"
        rig.whenEyes = set
        if (rig.all().isEmpty()) rig.put(*CardRig.ten(picture).toTypedArray())
        show(language, w, h, font, dark) {
            val state = rememberShellState().also { shell = it }
            LaunchedEffect(Unit) { if (state.current == Route.Today) { state.open(Route.Words); state.open(Route.Cards()) } }
            CompositionLocalProvider(LocalCardKit provides rig.kit) {
                Shell(state, true, null, player = { androidx.compose.material3.Text("Lecteur") }) { r -> if (r is Route.Cards) CardsScreen(null) else androidx.compose.material3.Text("Autre") }
            }
        }
        until("the link") { texts(link) }
        if (w < h) shoot("$language-${if (font > 1) "200-" else ""}link${if (dark) "-dark" else ""}")
        checkTouchTargets(); checkNoCutText()
        if (go) compose.onNodeWithText(link).performClick()
    }
    private fun idle(ms: Long) = repeat((ms / 50).toInt()) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)); Thread.sleep(1) }
    private fun said(what: String) = until("heard $what") { eyes.log.lastOrNull()?.contains(what) == true && eyes.now > 0 }
    private fun quiet() = until("silence") { eyes.now == 0 }
    private var asked = 0
    private fun lock(on: Boolean) = shadowOf(app.getSystemService(KeyguardManager::class.java)).setKeyguardLocked(on)
    private fun overLock(): Boolean { var is_ = false; onActivity { is_ = shadowOf(it).showWhenLocked }; return is_ }

    /** Each icon of the circle, in one look. */
    private fun look(name: String, language: String, link: String, w: Int = 360, h: Int = 720, font: Float = 1f) {
        enter(language, w, h, font, link = link)
        said("sound"); shoot("$name-1-ear"); checkTouchTargets(); checkNoCutText()
        quiet(); touchAt(0.5f); until("sense") { eyes.log.last().let { it.startsWith("fr:") || it.startsWith("en:") } }; shoot("$name-2-answer"); checkNoCutText()
        // The clock of the drawing is held: else the test would jump to the end of the arc.
        compose.mainClock.autoAdvance = false
        repeat(300) { if (eyes.now > 0) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10)); Thread.sleep(1) } }
        assertEquals(0, eyes.now); repeat(45) { compose.mainClock.advanceTimeByFrame() }
        captureScreenRoboImage("build/outputs/roborazzi/eyes-$name-3-wait.png")
        val drawn = android.graphics.BitmapFactory.decodeFile("build/outputs/roborazzi/eyes-$name-3-wait.png")
        val arc = (0 until drawn.width * drawn.height).count { i -> i / drawn.width > drawn.height / 5 && drawn.getPixel(i % drawn.width, i / drawn.width) == 0xFFF0B04A.toInt() }
        assertTrue("the time left, in amber: $arc", arc > 200)
        compose.mainClock.autoAdvance = true
        touchAt(0.5f); until("good") { eyes.log.last() == "GOOD" }; compose.waitForIdle(); captureScreenRoboImage("build/outputs/roborazzi/eyes-$name-4-good.png")
        until("next") { eyes.now > 0 }; shoot("$name-5-undo")
        compose.onNodeWithContentDescription(mapOf("fr" to "Pause", "en" to "Pause", "ar" to "إيقاف مؤقت").getValue(language)).performClick(); compose.waitForIdle(); shoot("$name-6-pause"); checkTouchTargets(); checkNoCutText()
        assertEquals(1, rig.reviews().size)
    }
    @Test fun `drawn, French`() = look("fr", "fr", "Sans regarder")
    @Test fun `drawn, English`() = look("en", "en", "Without looking")
    @Test fun `drawn, Arabic`() = look("ar", "ar", "دون نظر")
    @Test fun `drawn, 200 percent`() = look("200", "fr", "Sans regarder", font = 2f)
    @Test fun `drawn, small phone, 200 percent`() = look("small200", "ar", "دون نظر", w = 320, h = 568, font = 2f)
    @Test fun `drawn, on its side`() = look("side", "fr", "Sans regarder", w = 720, h = 360)
    @Test fun `the link, dark`() { enter(dark = true); said("ar:") }

    @Test fun `the bottom takes back, and nothing else than a click does something`() {
        enter(); said("sound"); quiet()
        // A slide, a long one, two fingers, the dead band, the space beside the cross.
        touchAt(0.5f, far = 40f); touchAt(0.5f, ms = 700); touchAt(0.5f, fingers = 2); touchAt(0.807f); touchAt(0.02f)
        compose.waitForIdle(); assertEquals("still thinking", "sound", eyes.log.last())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(450))
        touchAt(0.15f, x = 0.05f); until("the sense") { eyes.log.last().startsWith("fr:") }; quiet(); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(450))
        touchAt(0.72f, x = 0.95f); until("written") { rig.reviews().size == 1 }
        said("sound"); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(450)); touchAt(0.93f, x = 0.1f); until("taken back") { rig.reviews().isEmpty() }; assertTrue("BACK" in eyes.log)
        back(); until("the front of the card") { texts("Voir le sens") && texts("1 sur 10") }; assertTrue(eyes.released); assertEquals(0, rig.reviews().size)
    }

    @Test fun `over the lock only during the mode, and nothing of the app behind it`() {
        enter(); said("sound"); assertTrue(overLock())
        onActivity { assertTrue("the screen stays on", it.window.decorView.let(::anyKeepsOn)) }
        lock(true); compose.onNodeWithContentDescription("Quitter").performClick(); compose.waitForIdle()
        assertFalse(overLock()); assertFalse("nothing before it is unlocked", texts("Voir le sens")); onActivity { assertFalse(anyKeepsOn(it.window.decorView)) }
        lock(false); compose.mainClock.advanceTimeBy(300); until("unlocked") { texts("Voir le sens") }
    }
    private fun anyKeepsOn(v: android.view.View): Boolean = v.keepScreenOn || (v as? android.view.ViewGroup)?.let { g -> (0 until g.childCount).any { anyKeepsOn(g.getChildAt(it)) } } == true

    @Test fun `the player over it - a pause, and no more over the lock`() {
        enter(); said("sound"); compose.runOnUiThread { shell.openPlayer() }; compose.waitForIdle()
        assertFalse(overLock()); quiet(); val before = eyes.log.size
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500)) }; assertEquals("silent", before, eyes.log.size)
        back(); until("back in the mode, stopped") { !shell.playerOpen && compose.onAllNodes(SemanticsMatcher("resume") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Reprendre") == true }).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(0, rig.reviews().size)
    }

    @Test fun `TalkBack - four buttons, in the order of the drawing`() {
        shadowOf(app.getSystemService(android.view.accessibility.AccessibilityManager::class.java)).apply { setEnabled(true); setTouchExplorationEnabled(true) }
        enter(); said("sound"); quiet()
        val nodes = compose.onAllNodes(SemanticsMatcher("anything said") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription) != null || n.config.getOrNull(SemanticsProperties.Text) != null }).fetchSemanticsNodes()
        assertEquals(listOf("J’ai compris", "Carte d’avant", "Pause", "Quitter"), nodes.sortedBy { it.config.getOrNull(SemanticsProperties.TraversalIndex) ?: 9f }.map { it.config[SemanticsProperties.ContentDescription].joinToString() })
        assertTrue("the focus is in the middle", nodes.first { it.config[SemanticsProperties.ContentDescription].first() == "J’ai compris" }.config.getOrNull(SemanticsProperties.Focused) == true)
        compose.onNodeWithContentDescription("J’ai compris").performSemanticsAction(SemanticsActions.OnClick); until("the sense") { eyes.log.last().startsWith("fr:") }
        quiet(); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(450))
        compose.onNodeWithContentDescription("J’ai compris").performSemanticsAction(SemanticsActions.OnClick); until("written") { rig.reviews().size == 1 }
    }

    @Test fun `no voice - the sheet opens the voices of Android`() {
        enter { it.voices -= "fr" }; until("the sheet") { texts("Il manque la voix française sur ce téléphone.") }; compose.mainClock.advanceTimeBy(800); shoot("fr-novoice"); checkTouchTargets(); checkNoCutText()
        compose.onNodeWithText("Installer la voix").performClick(); compose.waitForIdle()
        val asked = generateSequence { shadowOf(app).nextStartedActivity }.map { it.action }.toList()
        assertTrue(asked.toString(), android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA in asked)
        until("closed") { !texts("Installer la voix") }; assertTrue(texts("Sans regarder")); assertEquals(emptyList<String>(), eyes.log)
    }
    @Test fun `no voice, Arabic`() { enter("ar", link = "دون نظر") { it.voices -= "en" }; until("the sheet") { texts("تثبيت الصوت") }; compose.mainClock.advanceTimeBy(800); shoot("ar-novoice"); checkNoCutText() }
    @Test fun `nothing to hear`() { enter { it.voices -= "ar"; it.clips = false }; until("the sheet") { texts("Ces cartes n’ont pas encore de son.") }; compose.mainClock.advanceTimeBy(800); shoot("fr-nosound") }

    /** Written for the eyes only: TalkBack does not read it, the voice says it. */
    private fun written() = compose.onAllNodesWithTag("eyes_taught", useUnmergedTree = true).fetchSemanticsNodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.joinToString { it.text }
    private fun lesson(language: String, link: String, hear: String, right: String, back: String, name: String = language, w: Int = 360, h: Int = 720, font: Float = 1f) {
        enter(language, w, h, font, known = false, link = link); said(hear); assertEquals(hear, written()); shoot("$name-lesson1"); checkNoCutText(); quiet(); idle(500); touchAt(0.5f)
        said(right); assertEquals(right, written()); shoot("$name-lesson2"); checkNoCutText(); quiet(); idle(500); assertFalse("GOOD" in eyes.log); touchAt(0.5f); until("good") { "GOOD" in eyes.log }
        said(back); compose.waitForIdle(); assertEquals(back, written()); captureScreenRoboImage("build/outputs/roborazzi/eyes-$name-lesson4.png")
        until("the first card") { rig.settings[CardOptions.EYES_FREE_KNOWN] != null }; assertEquals(0, rig.reviews().size); until("a card") { eyes.log.last() == "sound" }; assertEquals("the lesson only", "", written())
    }
    @Test fun `the first time, small phone, 200 percent`() = lesson("fr", "Sans regarder", "Touche le milieu pour entendre la réponse.", "Tu avais juste ? Touche encore.", "En bas : la carte d’avant.", "small200", 320, 568, 2f)
    @Test fun `the first time, on its side`() = lesson("fr", "Sans regarder", "Touche le milieu pour entendre la réponse.", "Tu avais juste ? Touche encore.", "En bas : la carte d’avant.", "side", 720, 360)
    @Test fun `the first time, French`() = lesson("fr", "Sans regarder", "Touche le milieu pour entendre la réponse.", "Tu avais juste ? Touche encore.", "En bas : la carte d’avant.")
    @Test fun `the first time, English`() = lesson("en", "Without looking", "Tap the middle to hear the answer.", "Were you right? Tap again.", "At the bottom: the card before.")
    @Test fun `the first time, Arabic`() = lesson("ar", "دون نظر", "المس الوسط لتسمع الجواب.", "هل أصبت؟ المس مرة أخرى.", "في الأسفل: البطاقة السابقة.")

    @Test fun `made ready - the link turns, and the power button at that moment stops it all`() {
        enter { it.slow = 20_000 }; compose.onNodeWithTag("eyes_entering", useUnmergedTree = true).assertExists(); compose.mainClock.autoAdvance = false; compose.mainClock.advanceTimeBy(300); captureScreenRoboImage("build/outputs/roborazzi/eyes-fr-entering.png"); compose.mainClock.autoAdvance = true
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.CREATED); idle(60_000); assertEquals(emptyList<String>(), eyes.log); assertTrue(eyes.released); assertEquals(0, rig.reviews().size); assertFalse(overLock())
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED); idle(3_000); assertEquals("not by itself", emptyList<String>(), eyes.log); until("the link") { texts("Sans regarder") }; compose.onNodeWithTag("eyes_entering", useUnmergedTree = true).assertDoesNotExist()
        rig.whenEyes = { }; compose.onNodeWithText("Sans regarder").performClick(); said("sound"); scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.STARTED); quiet(); val n = eyes.log.size; idle(30_000); assertEquals("left during the mode", n, eyes.log.size); assertEquals(0, rig.reviews().size)
    }

    @Test fun `the finger put down in time and lifted after - it counts`() {
        enter(); said("sound"); quiet(); idle(500); touchAt(0.5f); until("sense") { eyes.log.last().startsWith("fr:") }; quiet(); idle(1_900)
        compose.onNodeWithTag("eyes_free").performTouchInput { down(0, Offset(width * .5f, height * .5f)) }; idle(150); compose.onNodeWithTag("eyes_free").performTouchInput { up(0) }
        until("written") { rig.reviews().size == 1 }; assertEquals("tap", rig.reviews().single().origin); assertTrue("GOOD" in eyes.log)
    }

    private fun quietSheet(language: String, link: String, title: String, resume: String) {
        enter(language, link = link) { it.loud = false }; until("the sheet") { texts(title) }; compose.mainClock.advanceTimeBy(800); shoot("$language-louder"); checkTouchTargets(); checkNoCutText(); assertEquals(emptyList<String>(), eyes.log)
        eyes.loud = true; said("sound"); assertFalse(texts(title)); eyes.loud = false; until("stopped") { compose.onAllNodes(androidx.compose.ui.test.hasContentDescription(resume)).fetchSemanticsNodes().isNotEmpty() }; compose.waitForIdle(); shoot("$language-louder-pause"); checkNoCutText(); assertEquals(0, rig.reviews().size)
    }
    @Test fun `no volume, French`() = quietSheet("fr", "Sans regarder", "Monte le son", "Reprendre")
    @Test fun `no volume, Arabic`() = quietSheet("ar", "دون نظر", "ارفع الصوت", "متابعة")

    @Test fun `the voice stops - the same card, and why, until it is read`() {
        enter { it.fails = { l -> l == "fr" } }; until("the sheet") { texts("La voix ne répond plus.") }; compose.mainClock.advanceTimeBy(800); shoot("fr-broken"); checkTouchTargets(); checkNoCutText()
        compose.onNodeWithText("Fermer").performClick(); until("closed") { !texts("La voix ne répond plus.") }; assertTrue(texts("Voir le sens") && texts("1 sur 10")); assertEquals(0, rig.reviews().size)
    }
}
