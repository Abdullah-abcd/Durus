package com.durus.app.ui2

import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.screen.QuranSource
import com.durus.app.ui2.screen.RecitationUi
import com.durus.app.ui2.screen.Reciter
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The Qur'an on the real screens; only the lists and YouTube are false. */
class QuranTest : StudyTest() {
    private val soudays = Reciter("'Abd ar-Rahmân As-Soudays", "'Abd ar-Rahmân As-Soudays", "عبد الرحمن السديس", setOf("c1"))
    private val houdhayfi = Reciter("'Alî Al-Houdhayfî", "'Alî Al-Houdhayfî", "علي الحذيفي", setOf("c2"))
    private val balila = Reciter("Bandar Balîla", "Bandar Balîla", "بندر بليلة", setOf("c3"))
    private fun recitation(id: String, title: String, r: Reciter, sec: Long, progress: Float = 0f, net: Boolean = false) =
        RecitationUi(QueueItem(id, title, r.name, sec, r.channels.first()), VideoUi(id, title, r.name, sec, progress = progress, needsNetwork = net))
    private inner class Fake : QuranSource {
        override val reciters = MutableStateFlow(listOf(soudays, houdhayfi, balila)); override val last = MutableStateFlow<RecitationUi?>(null); override val saved = MutableStateFlow(emptyList<RecitationUi>())
        val asked = CopyOnWriteArrayList<Pair<String, Int>>(); var answer: suspend (Int) -> QueueItem? = { QueueItem("q$it", "سورة", "قناة", 900, "c1") }
        override suspend fun find(reciter: Reciter, n: Int): QueueItem? { asked += reciter.key to n; return answer(n) }
    }
    private val fake = Fake()
    @Before fun fill() { quran = fake }
    private fun type(text: String) { compose.onNode(hasSetTextAction()).apply { performTextClearance(); performTextInput(text) }; compose.waitForIdle() }
    private fun tap(text: String) { compose.onAllNodesWithText(text, true)[0].performClick(); compose.waitForIdle() }
    private fun played() = world.played.map { (l, i) -> l.items[i].videoId }

    @Test fun `a reciter, a surah, and it plays`() {
        fake.last.value = recitation("v1", "سورة الكهف كاملة", houdhayfi, 1_900, 0.4f)
        open(Route.Quran); waitFor("On reprend ici"); look("quran")
        tap(soudays.name); waitFor("Al-Baqara"); look("quran-reciter", 2)
        scrollTo("Ya-Sin"); tap("Ya-Sin"); waitUntil { played().isNotEmpty() }
        assertEquals(listOf(soudays.key to 36), fake.asked.toList()); assertEquals(listOf("q36"), played()); assertTrue(shell.playerOpen)
    }
    @Test fun `a surah, who recites it, and where to read it`() {
        open(Route.Quran); waitFor("Récitateurs"); type("moulk"); look("quran-search")
        tap("Al-Mulk"); waitFor("Choisis un récitateur"); look("quran-surah")
        tap("quran.com"); assertEquals(listOf("https://quran.com/67"), opened.toList())
        tap(balila.name); waitUntil { played().isNotEmpty() }; assertEquals(listOf(balila.key to 67), fake.asked.toList())
    }
    @Test fun `the last one goes on`() {
        fake.last.value = recitation("v1", "سورة الكهف كاملة", houdhayfi, 1_900, 0.4f)
        open(Route.Quran); waitFor("سورة الكهف كاملة"); tap("سورة الكهف كاملة"); waitUntil { played() == listOf("v1") }; assertEquals(emptyList<Any>(), fake.asked.toList())
    }
    @Test fun `offline, what the phone has plays, the rest says why`() {
        online = false; fake.saved.value = listOf(recitation("e5", "سورة يوسف", soudays, 2_400))
        open(Route.Quran); waitFor("Dans le téléphone"); look("quran-offline")
        compose.onAllNodesWithText(soudays.name).apply { get(fetchSemanticsNodes().lastIndex).performClick() }; waitFor("Al-Baqara"); tap("Al-Baqara"); waitFor("Cette sourate demande Internet."); assertEquals(emptyList<String>(), played())
        type("youssouf"); type("yusuf"); shoot("quran-offline-reciter"); tap("Yusuf"); waitUntil { played() == listOf("e5") }; assertEquals(emptyList<Any>(), fake.asked.toList())
    }
    @Test fun `not found, then no answer`() {
        fake.answer = { null }; open(Route.Reciter(soudays.key)); waitFor("Al-Fatiha"); tap("Al-Fatiha"); waitFor("Pas trouvé chez ce récitateur. Essaie un autre."); shoot("quran-not-found")
        fake.answer = { throw java.io.IOException("no answer") }; tap("Al-Baqara"); waitFor("La recherche n’a pas marché. Réessaie."); assertFalse(shell.playerOpen); assertEquals(emptyList<String>(), played())
    }
    @Test fun `another touch replaces the first, and leaving forgets it`() {
        val slow = CompletableDeferred<Unit>(); fake.answer = { n -> if (n == 1) slow.await(); QueueItem("q$n", "سورة", "قناة", 900, "c1") }
        open(Route.Reciter(soudays.key)); waitFor("Al-Fatiha"); compose.onNodeWithText("Al-Fatiha").performClick(); compose.waitUntil(5_000) { fake.asked.size == 1 }
        tap("Al-Baqara"); waitUntil { played() == listOf("q2") }; slow.complete(Unit); compose.waitForIdle(); assertEquals(listOf("q2"), played())
        val late = CompletableDeferred<Unit>(); fake.answer = { n -> late.await(); QueueItem("q$n", "سورة", "قناة", 900, "c1") }
        shell.closePlayer(); compose.waitForIdle(); compose.onNodeWithText("Al-Fatiha").performClick(); compose.waitUntil(5_000) { fake.asked.size == 3 }
        compose.onNodeWithContentDescription("Retour").performClick(); late.complete(Unit); compose.waitForIdle(); assertEquals(listOf("q2"), played()); assertFalse(shell.playerOpen)
    }
    @Test fun `nothing found, nothing here yet`() {
        open(Route.Quran); waitFor("Récitateurs"); type("zzzz"); waitFor("Aucune récitation trouvée."); look("quran-nothing")
        fake.reciters.value = emptyList(); waitFor("Les leçons arrivent", substring = true)
        waitUntil { compose.onNodeWithText("Les leçons arrivent", substring = true).isDisplayed() } // the data comes from another thread
        online = false; waitFor("Pas d’Internet", substring = true)
    }
    @Test fun `closed by Android, the page and the words come back`() {
        open(Route.Quran); waitFor("Récitateurs"); type("kahf"); killAndReturn(); waitFor("Al-Kahf"); compose.onNodeWithText("Récitateurs").assertDoesNotExist()
    }
    @Test fun `Arabic, dark`() {
        fake.saved.value = listOf(recitation("e5", "سورة يوسف", soudays, 2_400))
        open(Route.Quran, "ar", dark = true); waitFor("عبد الرحمن السديس", true); look("quran-ar"); tap("عبد الرحمن السديس"); waitFor("البقرة", true); look("quran-ar-reciter")
        assertEquals(0, compose.onAllNodesWithText("Al-Baqara").fetchSemanticsNodes().size)
    }
    @Test fun `text at 200 percent on a small phone`() {
        fake.last.value = recitation("v1", "سورة الكهف كاملة", houdhayfi, 1_900, 0.4f)
        open(Route.Quran, w = 320, h = 640, font = 2f); waitFor("Coran"); look("quran-200", 2)
    }
    @Test fun `one reciter at 200 percent on a small phone`() { open(Route.Reciter(soudays.key), w = 320, h = 640, font = 2f); waitFor(soudays.name); look("quran-200-reciter", 2) }
    @Test fun `one surah at 200 percent on a small phone, in English`() { open(Route.Surah(2), "en", 320, 640, 2f); waitFor("Al-Baqara"); look("quran-200-surah", 2) }
    @Test fun `Explorer finds a surah too`() {
        open(); waitFor("Explorer"); type("kahf"); waitFor("Al-Kahf"); shoot("quran-explore"); tap("Al-Kahf"); waitFor("Choisis un récitateur"); assertEquals(Route.Surah(18), shell.current)
    }
}
