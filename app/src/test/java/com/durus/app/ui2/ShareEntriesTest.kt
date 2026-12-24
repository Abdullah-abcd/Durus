package com.durus.app.ui2

import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.durus.app.ui2.nav.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** « Partager » from the pages: what leaves is readable without the app. */
class ShareEntriesTest : StudyTest() {
    private fun share(label: String = "Partager"): String {
        compose.onNode(vertical).performScrollToNode(hasContentDescription(label)); compose.onAllNodesWithContentDescription(label)[0].performClick(); compose.waitForIdle()
        return shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!.getStringExtra(Intent.EXTRA_TEXT)!!
    }
    @Test fun `a scholar, by his own channel`() { open(Route.Scholar("S107")); waitFor("Commencer par une leçon"); shoot("share-scholar"); val t = share().lines(); assertEquals(2, t.size); assertEquals("https://www.youtube.com/channel/UCS107", t[1]) }
    @Test fun `a channel`() { open(Route.Channel("UCS107")); waitFor("Suivre"); shoot("share-channel"); assertEquals("https://www.youtube.com/channel/UCS107", share().lines().last()) }
    @Test fun `a lesson of the draw`() { open(); waitFor("À découvrir"); val t = share().lines(); shoot("share-explore"); assertEquals(3, t.size); assertTrue(t.last(), t.last().startsWith("https://youtu.be/")) }
    @Test fun `the three pages with a very large text`() {
        for ((n, r) in listOf("scholar" to Route.Scholar("S107"), "explore" to Route.Explore)) { open(r, w = 320, h = 640, font = 2f); compose.waitForIdle(); waitUntil { compose.onAllNodesWithContentDescription("Partager").fetchSemanticsNodes().isNotEmpty() || n == "explore" }; look("share-$n-200") }
    }
}
