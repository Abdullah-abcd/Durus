package com.durus.app

import com.durus.app.core.LinkGate
import com.durus.app.ui.navigation.LinkDesk
import com.durus.app.ui.navigation.Navigator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** A link opened without network is kept: it starts by itself when internet is back, as with the player of before. */
@OptIn(ExperimentalCoroutinesApi::class)
class LinkDeskTest {
    private val nav = Navigator()
    private val returns = MutableStateFlow(0)
    private var cut = true
    private var playing: Pair<Any?, Boolean> = 1 to false
    private val asked = mutableListOf<String>()
    private val told = mutableListOf<Int>()

    private fun TestScope.desk() =
        LinkDesk(backgroundScope, nav, { false }, { cut }, returns, { playing })

    private fun LinkDesk.link(id: String) = open("https://youtu.be/$id", {
        asked += it
        if (cut) LinkGate.Answer.UNKNOWN else LinkGate.Answer.PLAY
    }, { told += it })

    private fun back() { cut = false; returns.value++ }

    @Test fun `only the last link starts when internet is back`() = runTest(UnconfinedTestDispatcher()) {
        val desk = desk()
        desk.link("aaaaaaaaaa3"); desk.link("aaaaaaaaaa4")
        assertEquals(R.string.waiting_network, told.last())
        asked.clear(); back()
        assertEquals(listOf("aaaaaaaaaa4"), asked)
    }

    @Test fun `a kept link does not replace what the person started meanwhile`() = runTest(UnconfinedTestDispatcher()) {
        desk().link("aaaaaaaaaa3")
        playing = 2 to true; asked.clear(); back()
        assertEquals(emptyList<String>(), asked)
        assertEquals(R.string.link_not_checked, told.last())
    }

    @Test fun `with network, no answer is said at once`() = runTest(UnconfinedTestDispatcher()) {
        cut = false
        desk().open("https://youtu.be/aaaaaaaaaa3", { LinkGate.Answer.UNKNOWN }, { told += it })
        assertEquals(listOf(R.string.link_not_checked), told)
    }
}
