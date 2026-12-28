package com.durus.app.ui2

import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ShellState
import com.durus.app.ui2.nav.Tab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellStateTest {
    private val s = ShellState()

    @Test fun `each tab keeps its own screens`() {
        s.select(Tab.EXPLORE); s.open(Route.Subject("fiqh")); s.open(Route.Scholar("a"))
        s.select(Tab.WORDS); assertEquals(Route.Words, s.current)
        s.select(Tab.EXPLORE); assertEquals(Route.Scholar("a"), s.current)
    }

    @Test fun `back - the player, then the screens, then Aujourd'hui, then out`() {
        s.select(Tab.EXPLORE); s.open(Route.Scholar("a")); s.openPlayer()
        assertTrue(s.back()); assertFalse(s.playerOpen); assertEquals(Route.Scholar("a"), s.current)
        assertTrue(s.back()); assertEquals(Route.Explore, s.current)
        assertTrue(s.back()); assertEquals(Tab.TODAY, s.tab)
        assertFalse(s.canGoBack); assertFalse(s.back())
    }

    @Test fun `the tab touched again goes to its first screen`() {
        s.open(Route.Settings); s.select(Tab.TODAY)
        assertEquals(listOf(Route.Today), s.stack(Tab.TODAY))
    }

    @Test fun `never twice the same screen in a stack - NavDisplay refuses it`() {
        s.open(Route.Scholar("a")); s.open(Route.Book("b")); s.open(Route.Scholar("a"))
        assertEquals(listOf(Route.Today, Route.Scholar("a")), s.stack(Tab.TODAY))
        s.open(Route.Scholar("a")); assertEquals(2, s.stack(Tab.TODAY).size)
    }

    @Test fun `the first screen of a tab opens that tab, never a second copy`() {
        s.open(Route.Words); assertEquals(Tab.WORDS, s.tab); assertEquals(1, s.stack(Tab.TODAY).size)
    }

    @Test fun `opening a screen from the player makes it small`() {
        s.openPlayer(); s.open(Route.Scholar("a")); assertFalse(s.playerOpen)
    }

    @Test fun `kept and found again, for every kind of screen`() {
        val all = listOf(
            Route.Welcome, Route.Subject("s"), Route.Scholar("s"), Route.Biography("s"), Route.Sources("s"), Route.Book("b"), Route.Channel("c"),
            Route.Compilation("c"), Route.Thread, Route.Path("p"), Route.Shorts("v"), Route.Quran, Route.Reciter("r"), Route.Surah(2), Route.Cards(), Route.Cards("v"), Route.Settings,
        )
        s.select(Tab.PATHS); all.forEach(s::open); s.openPlayer()
        val back = ShellState.restore(s.save())
        assertEquals(Tab.PATHS, back.tab); assertTrue(back.playerOpen); assertEquals(listOf<Route>(Route.Paths) + all, back.stack(Tab.PATHS))
    }

    @Test fun `the shorts tab keeps the tabs, a short opened from a page takes the whole phone`() {
        s.select(Tab.SHORTS); assertEquals(Tab.SHORTS, s.tab); assertTrue(s.atShortsTab); assertFalse(s.fullScreen)
        s.select(Tab.EXPLORE); s.open(Route.Shorts("v")); assertEquals(Tab.EXPLORE, s.tab); assertTrue(s.fullScreen)
    }

    @Test fun `a damaged or unknown state opens Aujourd'hui`() {
        for (bad in listOf("", "{", "{}", """{"tab":"GONE","stacks":{},"player":false}""", """{"tab":"TODAY","stacks":{"TODAY":[{"type":"gone"}]},"player":false}"""))
            assertEquals(bad, Route.Today, ShellState.restore(bad).current)
        assertEquals("an empty stack", Route.Explore, ShellState.restore("""{"tab":"EXPLORE","stacks":{"EXPLORE":[]},"player":false}""").current)
    }

    @Test fun `the family never gets the new interface`() {
        val new = com.durus.app.data.settings.Shell.NEW; val old = com.durus.app.data.settings.Shell.OLD
        assertFalse(Ui2Switch.isOn(false, new)); assertFalse(Ui2Switch.isOn(false, old)); assertFalse(Ui2Switch.isOn(true, old)); assertTrue(Ui2Switch.isOn(true, new))
        assertEquals("off by default", old, com.durus.app.data.settings.UserSettings().shell)
    }
}
