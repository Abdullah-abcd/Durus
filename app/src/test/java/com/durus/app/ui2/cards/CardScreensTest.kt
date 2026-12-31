package com.durus.app.ui2.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.durus.app.ui2.Ui2Test
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.Shell
import com.durus.app.ui2.nav.ShellState
import com.durus.app.ui2.nav.rememberShellState
import com.durus.app.ui2.screen.AddCardSheet
import com.durus.app.ui2.screen.CardsScreen
import com.durus.app.ui2.screen.WordsScreen
import com.durus.core.cards.CardState
import com.durus.core.words.WordFinder
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The screens Mots and Cartes and the sheet « Garder », touched and drawn, on the real database. */
@OptIn(ExperimentalRoborazziApi::class)
class CardScreensTest : Ui2Test() {
    private val rig by lazy { CardRig(ApplicationProvider.getApplicationContext()) }
    @After fun closeRig() = rig.close()
    private var shell: ShellState? = null

    private fun shoot(name: String) { compose.waitForIdle(); captureScreenRoboImage("build/outputs/roborazzi/$name.png") }
    private fun until(what: String, done: () -> Boolean) {
        repeat(300) { compose.waitForIdle(); if (done()) return; Thread.sleep(10) }
        throw AssertionError("never: $what")
    }
    private fun shows(text: String) = compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("text = $text") { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text.filterNot { c -> c in "\u2066\u2067\u2068\u2069" } == text } }).fetchSemanticsNodes().isNotEmpty()
    private fun wait(text: String) = until(text) { shows(text) }
    private fun touch(text: String) = compose.onNodeWithText(text).performClick()

    @Composable private fun App(start: Route, sheet: Pair<Long, String?>? = null) {
        val online by rig.online.collectAsState()
        val state = rememberShellState(); shell = state
        LaunchedEffect(Unit) { if (state.current == Route.Today && start != Route.Today) { state.open(Route.Words); if (start != Route.Words) state.open(start) } }
        CompositionLocalProvider(LocalCardKit provides rig.kit) {
            Shell(state, online, null, player = { androidx.compose.material3.Text("Lecteur") }) { r ->
                when (r) { Route.Words -> WordsScreen(); is Route.Cards -> CardsScreen(r.videoId); else -> androidx.compose.material3.Text("Autre") }
                if (sheet != null && r == Route.Words) AddCardSheet("aaaaaaaaaaa", sheet.first, {}, sheet.second)
            }
        }
    }

    private fun cards(language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false) = show(language, w, h, font, dark) { App(Route.Cards()) }

    /** Front, back, end: drawn and checked in one look. */
    private fun look(name: String, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false) {
        rig.put(*CardRig.ten(picture).toTypedArray())
        cards(language, w, h, font, dark)
        val see = mapOf("fr" to "Voir le sens", "en" to "See the meaning", "ar" to "أظهر المعنى").getValue(language)
        val know = mapOf("fr" to "Je sais", "en" to "I know", "ar" to "أعرف").getValue(language)
        wait(see); until("sound") { rig.voice.asked.isNotEmpty() }
        shoot("cards-$name-front"); checkTouchTargets(); checkNoCutText()
        touch(see); wait(know); compose.mainClock.advanceTimeBy(500)
        shoot("cards-$name-back"); checkTouchTargets(); checkNoCutText()
        repeat(10) { if (!shows(know)) touch(see); wait(know); touch(know); compose.waitForIdle() }
        val finish = mapOf("fr" to "Terminer", "en" to "Finish", "ar" to "إنهاء").getValue(language)
        wait(finish); compose.mainClock.advanceTimeBy(2_000)
        shoot("cards-$name-end"); checkTouchTargets(); checkNoCutText()
    }

    @Test fun `cards, clear`() = look("clear")
    @Test fun `cards, dark`() = look("dark", dark = true)
    @Test fun `cards, small phone`() = look("small", w = 320, h = 640)
    @Test fun `cards, 200 percent, small phone`() = look("200", w = 320, h = 640, font = 2f)
    @Test fun `cards, Arabic`() = look("ar", "ar", dark = true)
    @Test fun `cards, English, phone on its side`() = look("side", "en", 740, 360)

    /** Front and back of « Serré »: nothing moves when the answer comes. */
    private fun serre(name: String, card: com.durus.core.cards.Card, dark: Boolean = true) {
        rig.put(card); cards(w = 360, h = 720, dark = dark); wait("Voir le sens"); compose.mainClock.advanceTimeBy(1_000)
        val sentence = { compose.onNode(androidx.compose.ui.test.SemanticsMatcher("sentence") { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == CardRig.VOWELS } }).fetchSemanticsNode().boundsInRoot }
        val picture = { compose.onNodeWithTag("card_picture").fetchSemanticsNode().boundsInRoot }
        val before = sentence() to picture()
        shoot("serre-$name-front"); checkTouchTargets(); checkNoCutText()
        touch("Voir le sens"); wait("Je sais"); compose.mainClock.advanceTimeBy(1_000)
        assertEquals(before, sentence() to picture())
        shoot("serre-$name-back"); checkTouchTargets(); checkNoCutText()
    }
    private val chapter get() = CardRig.word("بَاب", "بَابًا", "un chapitre", picture = picture, state = CardState.REVIEW)
    @Test fun `serre card - a word`() = serre("word", chapter)
    @Test fun `serre card - a new word`() = serre("new", chapter.copy(state = CardState.NEW, memory = null, lastReviewAt = null))
    @Test fun `serre card - light`() = serre("light", chapter, dark = false)
    @Test fun `serre card - a kept sentence`() = serre("phrase", com.durus.core.cards.Card.ofSentence(com.durus.core.words.Sentence(CardRig.VOWELS, 0, 9_000, 0, 9_300), "aaaaaaaaaaa", 5, "Aujourd’hui, nous lisons un nouveau chapitre.", true)!!.copy(imagePath = picture))

    @Test fun `the meaning is green in the translation only where it is written`() {
        val green = androidx.compose.ui.graphics.Color.Green
        val found = { t: String, sense: String -> marked(t, sense, green).spanStyles.map { t.substring(it.start, it.end) } }
        assertEquals(listOf("chapitre"), found("Nous lisons un nouveau chapitre.", "un chapitre"))
        assertEquals(listOf("Book"), found("Book one", "notebook / book"))
        assertEquals(emptyList<String>(), found("Nous lisons.", "lire"))
        assertEquals(emptyList<String>(), found("Les chapitres", "chapitre"))
    }

    @Test fun `new words - the end shows them, and offers 5 more`() {
        rig.put(*CardRig.ten(picture).mapIndexed { i, c -> c.copy(state = CardState.NEW, memory = null, lastReviewAt = null, dueAt = 0, createdAt = 1_000L + i) }.toTypedArray())
        cards(); wait("1 sur 5"); repeat(5) { touch("Voir le sens"); wait("Je sais"); touch("Je sais"); compose.waitForIdle() }
        wait("Encore 5"); assertTrue(shows("5 cartes · 5 mots nouveaux")); compose.mainClock.advanceTimeBy(2_000); shoot("cards-new-end"); checkTouchTargets(); checkNoCutText()
        touch("Encore 5"); wait("1 sur 5")
    }

    @Test fun `the three sounds`() {
        rig.savedLessons = setOf("aaaaaaaaaaa")
        rig.put(*CardRig.ten(picture).toTypedArray()); cards(); wait("Réécouter"); until("starts") { rig.voice.asked.size == 1 }
        assertFalse("in the phone: nothing to say", shows("depuis la vidéo"))
        rig.voice.last.onSound(); shoot("cards-sound-phone")
    }
    @Test fun `the sound from the video, the wait, the loop with its help, once`() {
        rig.put(*CardRig.ten(picture).toTypedArray()); cards(); wait("Le passage arrive…"); assertTrue(shows("depuis la vidéo"))
        shoot("cards-sound-video")
        rig.voice.last.onSound(); rig.voice.last.end.complete(true); compose.waitForIdle()
        touch("En boucle"); wait("Écoute, puis répète pendant le silence."); shoot("cards-loop")
        touch("En boucle"); compose.waitForIdle(); touch("En boucle"); compose.waitForIdle(); assertFalse("said once", shows("Écoute, puis répète pendant le silence."))
        touch("Voir le sens"); compose.waitForIdle(); assertTrue("turned over: the loop stops", rig.voice.last.stopped)
    }
    @Test fun `no internet - the card is whole, one short line, and the voice of the phone by its name`() {
        rig.online.value = false; rig.phone.here = true
        rig.put(*CardRig.ten(null).toTypedArray()); cards(w = 320, h = 640); wait("Pas de son sans Internet."); wait("Voix du téléphone")
        assertFalse(shows("Réécouter")); shoot("cards-offline"); checkTouchTargets()
        touch("Voix du téléphone"); compose.waitForIdle(); assertEquals(1, rig.phone.said.size); rig.phone.end.complete(true); compose.waitForIdle()
        touch("Voir le sens"); wait("Voir dans la leçon"); compose.onNodeWithText("Voir dans la leçon").assertIsNotEnabled()
        rig.online.value = true; wait("Réécouter"); compose.onNodeWithText("Voir dans la leçon").assertIsEnabled()
        touch("Voir dans la leçon"); compose.waitForIdle(); assertEquals(1, rig.lessons.size); assertTrue(shell!!.playerOpen)
    }
    @Test fun `the sound does not answer`() {
        rig.phone.here = true; rig.put(*CardRig.ten(picture).toTypedArray()); cards(); until("asked") { rig.voice.asked.isNotEmpty() }
        until("offered") { rig.voice.prepared.isNotEmpty() }; rig.voice.last.end.complete(false); wait("Le son ne répond pas."); wait("Voix du téléphone"); shoot("cards-sound-failed"); checkTouchTargets()
    }

    @Test fun `what the card shows`() {
        rig.put(*CardRig.ten(picture).toTypedArray()); cards(); wait("Voir le sens")
        compose.onNodeWithContentDescription("Ce que montre la carte").performClick(); wait("Phrase écrite"); shoot("cards-options"); checkTouchTargets()
        touch("Phrase écrite"); compose.waitForIdle(); touch("Son"); wait("Il faut le son ou la phrase.")
        touch("Son"); compose.waitForIdle(); touch("Phrase écrite"); compose.waitForIdle(); touch("Fermer"); compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle()
        assertFalse("pure listening", shows(CardRig.VOWELS)); shoot("cards-listen")
        touch("Voir le sens"); wait("Je sais"); assertTrue("the sentence comes with the answer", shows(CardRig.VOWELS))
    }

    @Test fun `the sentence is wrong`() {
        rig.put(*CardRig.ten(picture).toTypedArray()); cards(); wait("Voir le sens"); touch("Voir le sens"); wait("La phrase est fausse"); touch("La phrase est fausse")
        wait("Le son est coupé"); shoot("cards-wrong"); checkTouchTargets(); touch("Le son est coupé"); wait("Merci. Cette phrase est mise de côté.")
        compose.mainClock.advanceTimeBy(600); compose.waitForIdle()
        assertFalse(shows(CardRig.VOWELS)); assertTrue(shows("Je sais")); shoot("cards-word-alone")
        touch("Annuler"); wait(CardRig.VOWELS)
    }

    @Test fun `up turns the card, sideways answers it`() {
        rig.put(*CardRig.ten(picture).toTypedArray()); cards(); wait("1 sur 10")
        compose.onNodeWithText(CardRig.VOWELS).performTouchInput { swipeUp(centerY, centerY - 500f, 300) }; wait("Je sais")
        compose.onNodeWithText(CardRig.VOWELS).performTouchInput { swipeRight(centerX, centerX + 260f, 300) }; wait("2 sur 10")
        until("known") { rig.reviews().singleOrNull()?.rating == 3 }
        touch("Voir le sens"); wait("Je sais")
        compose.onNodeWithText(CardRig.VOWELS).performTouchInput { swipeLeft(centerX, centerX - 260f, 300) }; wait("3 sur 10")
        until("again") { rig.reviews().size == 2 && rig.reviews().last().rating == 1 }
        compose.onNodeWithText(CardRig.VOWELS).performTouchInput { swipeRight(centerX, centerX + 260f, 300) }; compose.waitForIdle(); assertTrue("not turned over: nothing", shows("3 sur 10"))
    }

    @Test fun `closed by Android, turned, left - nothing is lost`() {
        rig.put(*CardRig.ten(picture).toTypedArray()); cards(); wait("Voir le sens"); touch("Voir le sens"); wait("Je sais"); touch("Je sais"); wait("2 sur 10"); touch("Voir le sens"); wait("Je sais")
        until("saved") { rig.reviews().size == 1 }
        killAndReturn(); wait("2 sur 10"); assertTrue(shows("Je sais"))
        val before = rig.voice.asked.size
        onActivity { it.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }; wait("2 sur 10"); assertEquals("nothing starts by itself", before, rig.voice.asked.size)
        back(); wait("À apprendre"); until("silent") { rig.voice.asked.all { it.stopped || it.end.isCompleted } }
    }

    @Test fun `a long sentence, a kept sentence without a picture`() {
        val long = List(5) { CardRig.VOWELS }.joinToString(" ")
        val phrase = com.durus.core.cards.Card.ofSentence(com.durus.core.words.Sentence(long, 0, 9_000, 0, 9_300), "aaaaaaaaaaa", 5, "Aujourd’hui, nous lisons un nouveau chapitre. ".repeat(5).trim(), true)!!
        rig.put(phrase); cards(w = 320, h = 640); wait("Voir le sens"); shoot("cards-phrase-front"); checkNoCutText()
        touch("Voir le sens"); wait("Je sais"); compose.mainClock.advanceTimeBy(500); shoot("cards-phrase-back"); checkNoCutText(); checkTouchTargets()
        compose.onNodeWithText("Traduction automatique").performScrollTo().assertIsDisplayed()
    }

    @Test fun `nothing kept - what to do, and where`() {
        cards(); wait("Touche un mot dans une leçon pour le garder."); touch("Voir une leçon"); compose.waitForIdle(); assertEquals(Route.Today, shell!!.current)
    }
    @Test fun `the database is not open - waiting, then a way out`() {
        rig.opened.value = null; cards(); compose.onNodeWithContentDescription("Chargement").assertIsDisplayed()
        org.robolectric.shadows.ShadowLooper.idleMainLooper(11, java.util.concurrent.TimeUnit.SECONDS); wait("Ça n’a pas marché.")
        rig.put(*CardRig.ten(picture).toTypedArray()); rig.opened.value = rig.desk; touch("Réessayer"); wait("Voir le sens")
    }

    // ---- Mots ----

    private fun words(name: String, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false) {
        rig.put(*CardRig.ten(null).toTypedArray()); rig.put(CardRig.word("known", "الْكِتَابَ", "le livre", 40, state = CardState.KNOWN)); rig.know("known")
        rig.put(com.durus.core.cards.Card.ofSentence(com.durus.core.words.Sentence(CardRig.NEXT, 0, 1, 0, 2), "v", 9_000, "Puis nous écrivons dans le cahier", true)!!)
        show(language, w, h, font, dark) { App(Route.Words) }
        until("the evening") { compose.onAllNodesWithText("10", substring = true).fetchSemanticsNodes().isNotEmpty() }
        shoot("words-$name"); checkTouchTargets(); checkNoCutText()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("الْكِتَابَ")); shoot("words-$name-2"); checkTouchTargets()
    }
    @Test fun `words, clear`() = words("clear")
    @Test fun `words, dark, small phone`() = words("small", w = 320, h = 640, dark = true)
    @Test fun `words, 200 percent`() = words("200", w = 320, h = 640, font = 2f)
    @Test fun `words, Arabic`() = words("ar", "ar")

    @Test fun `a word opens, is known, comes back`() {
        words("detail"); compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("nouveau")); touch("nouveau"); wait("Je le connais"); shoot("words-sheet"); checkTouchTargets()
        touch("Je le connais"); wait("Bien, tu le connais."); until("known") { rig.card("جَدِيد")!!.state == CardState.KNOWN }
        touch("Annuler"); until("back") { rig.card("جَدِيد")!!.state == CardState.REVIEW }
    }
    @Test fun `pulled to the end of its line, a word is known`() {
        words("swipe"); compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("nouveau"))
        compose.onNodeWithText("nouveau").performTouchInput { swipeRight(0f, 600f, 300) }; until("known") { rig.card("جَدِيد")!!.state == CardState.KNOWN }; wait("Bien, tu le connais.")
    }
    @Test fun `from the evening to the end, and back to Mots`() {
        rig.put(CardRig.word("a", "بَابًا", "chapitre")); show { App(Route.Words) }; wait("1 carte · environ 1 min"); touch("Réviser"); wait("Voir le sens"); touch("Voir le sens"); wait("Je sais"); touch("Je sais")
        wait("Terminer"); assertTrue(shows("Tout est vu. À demain.")); assertFalse(shows("Encore 5")); touch("Terminer"); wait("À apprendre"); wait("Tout est vu. À demain."); shoot("words-done")
    }
    @Test fun `no word yet`() { show { App(Route.Words) }; wait("Voir une leçon"); shoot("words-empty"); checkTouchTargets() }

    // ---- Garder ----

    private fun sheet(name: String, at: Long = 11_000, word: String? = null, font: Float = 1f, language: String = "fr", w: Int = 360, h: Int = 740, dark: Boolean = false, ready: String) {
        show(language, w, h, font, dark) { App(Route.Words, at to word) }; wait(ready); compose.mainClock.advanceTimeBy(1_000); shoot("add-$name"); checkTouchTargets()
    }
    @Test fun `keep the sentence`() {
        sheet("sentence", ready = "Garder la phrase"); wait("Aujourd’hui, nous lisons un nouveau chapitre"); shoot("add-sentence")
        compose.onNodeWithContentDescription("Phrase d’après").performClick(); wait("Puis nous écrivons dans le cahier"); touch("Garder la phrase"); until("kept") { rig.all().size == 1 }
    }
    @Test fun `keep a word`() {
        sheet("word", word = "جديدا", ready = "nouveau"); compose.onNodeWithText("Garder").assertIsEnabled().performClick(); wait("Gardé. Tu le reverras ce soir."); assertEquals("nouveau", rig.all().single().senseFr)
    }
    @Test fun `a word without a sense`() { sheet("missing", word = "نقرأ", ready = "Sens non disponible"); assertTrue(shows("Garder la phrase")) }
    @Test fun `keep, 200 percent, small phone`() = sheet("200", word = "جديدا", font = 2f, w = 320, h = 640, ready = "nouveau")
    @Test fun `keep, Arabic, dark`() = sheet("ar", word = "جديدا", language = "ar", dark = true, ready = "new")
    @Test fun `no list of words yet - the sentence is enough`() { rig.lexicon = WordFinder { emptyList() }; sheet("nolist", ready = "Garder la phrase"); assertFalse(shows("Touche un mot pour voir son sens.")) }
    @Test fun `no Arabic text`() { rig.text.answer = LessonText.Answer.None; sheet("none", ready = "Pas de texte arabe pour cette leçon.") }
    @Test fun `no internet for the text`() { rig.text.answer = LessonText.Answer.Unreachable; rig.online.value = false; sheet("offline", ready = "Le texte de la leçon demande Internet."); rig.online.value = true; rig.text.answer = LessonText.Answer.Found(CardRig.CUES); touch("Réessayer"); wait("Garder la phrase") }

    /** It was cut in two on a phone: the letters of Arabic are joined, their spacing must not change. */
    @Test fun `the Arabic title stays on one line`() = arabicTitle(1f)
    @Test fun `the Arabic title stays on one line, very large`() = arabicTitle(2f)
    private fun arabicTitle(scale: Float) {
        show("ar", 320, 640, scale) { App(Route.Words) }
        val title = androidx.compose.ui.test.SemanticsMatcher("title") { n -> n.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Heading) && n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == "الكلمات" } }
        until("title") { compose.onAllNodes(title).fetchSemanticsNodes().isNotEmpty() }
        val out = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNode(title).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out)
        assertEquals(1, out.single().lineCount); shoot("words-ar-title-${scale.toInt()}")
    }
}
