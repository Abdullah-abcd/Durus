package com.durus.app.ui2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.data.LearningPath
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.data.PathProgress
import com.durus.app.ui2.data.PathStepState
import com.durus.app.ui2.data.parsePaths
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.screen.PathContent
import com.durus.app.ui2.screen.PathsContent
import com.durus.app.ui2.screen.PathsUi
import com.durus.app.ui2.screen.ScreenOf
import com.durus.app.ui2.screen.Phase
import com.durus.app.ui2.screen.TodayContent
import com.durus.app.ui2.screen.TodayUi
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** « Sentiers »: what the file of the app holds, what is heard, locked and next, and what the player receives. */
class PathsTest : ScreenTest() {
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun asset(name: String) = app.assets.open(name).bufferedReader().use { it.readText() }
    private val paths by lazy { parsePaths(asset("paths.json")) }
    private val salah get() = paths.first { it.id == "salah" }

    private fun progress(p: LearningPath, heard: Int, begun: Boolean = false) = PathProgress(
        p, p.lessons.take(heard + if (begun) 1 else 0).mapIndexed { i, l -> l.id to com.durus.app.data.userdb.schema.ProgressRow(l.id, 60_000, l.seconds * 1000L, i < heard, null, 0, i.toLong()) }.toMap(),
    )

    @Test fun `every path comes from an official channel of the white list`() {
        val channels = JSONObject(asset("whitelist.json")).getJSONArray("channels").let { a -> (0 until a.length()).map(a::getJSONObject) }
        val official = channels.filter { it.getBoolean("official") }.associateBy { it.getString("channel_id") }
        assertTrue(paths.size in 3..6)
        assertEquals("one per subject", paths.size, paths.map { it.subject }.distinct().size)
        for (p in paths) {
            assertTrue(p.id, p.channelId in official)
            assertTrue(p.id, p.lessons.size > 1 && p.lessons.all { it.id.length == 11 && it.title.isNotBlank() && it.seconds > 0 })
            assertEquals("no lesson twice", p.lessons.size, p.lessons.map { it.id }.distinct().size)
        }
    }

    @Test fun `the first lesson not heard is here, what comes after is locked, what was heard stays`() {
        val p = PathProgress(salah, listOf(0, 2).associate { salah.lessons[it].id to com.durus.app.data.userdb.schema.ProgressRow(salah.lessons[it].id, 1, 1, true, null, 0, 0) })
        assertEquals(listOf(PathStepState.DONE, PathStepState.HERE, PathStepState.DONE, PathStepState.LOCKED), p.states.take(4))
        assertEquals(2, p.done); assertEquals(1, p.here)
        val all = progress(salah, salah.lessons.size)
        assertTrue(all.finished); assertEquals(1f, all.fraction)
    }

    @Test fun `a finished lesson played again does not lock the path`() {
        fun row(i: Int) = com.durus.app.data.userdb.ProgressRule.apply(null, com.durus.core.player.Sample(salah.lessons[i].id, 1_000, 1_000, com.durus.core.player.SaveCause.Done, 0, 1))
        val again = com.durus.app.data.userdb.ProgressRule.apply(row(0), com.durus.core.player.Sample(salah.lessons[0].id, 10, 1_000, com.durus.core.player.SaveCause.Restart, 0, 2))
        assertTrue(!again.done)
        val p = PathProgress(salah, listOf(again, row(1)).associateBy { it.videoId })
        assertEquals(listOf(PathStepState.DONE, PathStepState.DONE, PathStepState.HERE, PathStepState.LOCKED), p.states.take(4))
        assertTrue(com.durus.app.ui2.data.pathOpens(p.queue(0), 1, listOf(again, row(1))))
    }

    @Test fun `next does not open a locked lesson of a path, and only of a path`() {
        val heard = listOf(com.durus.app.data.userdb.schema.ProgressRow(salah.lessons[0].id, 1, 1, true, 1, 0, 0))
        val path = progress(salah, 0).queue(0)
        assertTrue(com.durus.app.ui2.data.pathOpens(path, 1, heard))
        assertTrue(!com.durus.app.ui2.data.pathOpens(path, 2, heard))
        assertTrue(!com.durus.app.ui2.data.pathOpens(path, 1, emptyList()))
        assertTrue(com.durus.app.ui2.data.pathOpens(path.copy(key = "book:c:b"), 2, emptyList()))
    }

    @Test fun `the player receives the whole path, as a book, so that the next lesson follows`() {
        val q = progress(salah, 2).queue(2)
        assertTrue(q.key.startsWith(com.durus.app.ui2.data.Learner.BOOK)); assertEquals(2, q.index)
        assertEquals(salah.lessons.map { it.id }, q.items.map { it.videoId }); assertTrue(q.items.all { it.channelId == salah.channelId })
    }

    private fun mine(heard: Int = 2) = PathsUi(paths.map { progress(it, if (it.id == "salah") heard else 0, it.id == "salah") })

    private fun list(name: String, language: String = "fr", font: Float = 1f, dark: Boolean = false, w: Int = 360) {
        show(language, w, if (w == 320) 640 else 740, font, dark) { InShell(Route.Paths) { PathsContent(mine()) } }
        look("paths-$name")
    }
    private fun one(name: String, language: String = "fr", font: Float = 1f, dark: Boolean = false, heard: Int = 2) {
        show(language, fontScale = font, dark = dark) { InShell(Route.Path("salah")) { PathContent(mine(heard), "salah") } }
        look("path-$name")
    }
    @Test fun `picture, the paths`() = list("clear")
    @Test fun `picture, the paths, small phone, large text`() = list("130-small", font = 1.3f, w = 320)
    @Test fun `picture, the paths, Arabic, dark`() = list("ar", language = "ar", dark = true)
    @Test fun `picture, one path`() = one("clear")
    @Test fun `picture, one path, dark, 200 percent`() = one("200", font = 2f, dark = true)
    @Test fun `picture, one path, Arabic`() = one("ar", language = "ar")
    @Test fun `picture, one path, finished`() = one("finished", heard = 23)

    @Test fun `locked is not played, and Reprendre plays the lesson of here`() {
        val asked = mutableListOf<Int>()
        show { InShell(Route.Path("salah")) { PathContent(mine(), "salah") { _, i -> asked += i } } }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("step-4"))
        compose.onNodeWithTag("step-4").performClick(); compose.onNodeWithText("Termine d’abord la leçon précédente.").assertIsDisplayed(); assertTrue(asked.isEmpty())
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("step-0"))
        compose.onNodeWithTag("step-0").performClick(); assertEquals(listOf(0), asked)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("go-on"))
        compose.onNodeWithText("Reprendre").performClick(); assertEquals(listOf(0, 2), asked)
    }

    @Test fun `without network, the button of a lesson that is not in the phone is off`() {
        show { InShell(Route.Path("salah"), online = false) { PathContent(mine(), "salah") } }
        compose.onNodeWithTag("go-on").assertIsNotEnabled()
    }

    /** The whole way, as in the app: the file, the progress written by the player, the queue given to it. */
    @Test fun `heard by the player, seen on the path, and Reprendre goes on`() {
        Whole(app).use { whole ->
            val lessons = salah.lessons
            fun heard(i: Int) {
                val l = lessons[i]
                val item = QueueItem(l.id, l.title, salah.channelName, l.seconds.toLong(), salah.channelId, 0)
                whole.library.save(com.durus.core.player.Sample(l.id, l.seconds * 1000L, l.seconds * 1000L, com.durus.core.player.SaveCause.Done, 10_000, whole.clock.now()), QueueContext.single(item))
                whole.io { whole.library.flush() }
            }
            heard(0)
            whole.day { it.person.progress.any { r -> r.videoId == lessons[0].id && r.done } }
            show { CompositionLocalProvider(LocalLearner provides whole.learner) { InShell(Route.Path("salah")) { r -> Screen(r) } } }
            compose.waitUntil(15_000) { compose.onAllNodesWithText("1 leçons sur 23").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("go-on").performClick()
            compose.waitUntil(15_000) { whole.played.isNotEmpty() }
            assertEquals(lessons[1].id, whole.played.last().current!!.videoId); assertEquals(lessons.size, whole.played.last().items.size)
            heard(1)
            compose.waitUntil(15_000) { compose.onAllNodesWithText("2 leçons sur 23").fetchSemanticsNodes().isNotEmpty() }
        }
    }
    @Composable private fun Screen(r: Route) = ScreenOf(r)

    @Test fun `five tabs - the shorts keep them`() {
        show { InShell { ScreenOf(it) } }
        compose.onNodeWithText("Shorts").performClick(); compose.waitForIdle()
        compose.onNodeWithTag("shorts").assertIsDisplayed(); compose.onNodeWithTag("tabs").assertIsDisplayed()
        shoot("tab-shorts")
        compose.onNodeWithText("Sentiers").performClick(); compose.waitForIdle(); shoot("tab-paths-real")
    }

    @Test fun `Aujourd'hui leads to Mon fil, which has no tab any more`() {
        show { InShell { r -> if (r == Route.Today) TodayContent(TodayUi(Phase.READY, World.today)) else ScreenOf(r) } }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("to-thread"))
        compose.onNodeWithTag("to-thread").performClick(); compose.waitForIdle()
        assertEquals(Route.Thread, shell.current); compose.onNodeWithTag("tabs").assertIsDisplayed()
        back(); assertEquals(Route.Today, shell.current)
    }
}
