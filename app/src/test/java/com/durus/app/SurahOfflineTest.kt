package com.durus.app

import com.durus.app.data.repo.Recitations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.fail
import org.junit.Test

/** Without internet, a surah that is not in the phone is not « not found »: nothing is searched nor told to us. */
class SurahOfflineTest {
    private fun never(): String? { fail("searched without internet"); return null }

    @Test fun `offline, only the phone`() {
        assertEquals("here", Recitations.fromPhoneOrSearch(true, { "here" }, ::never))
        assertThrows(Recitations.Offline::class.java) { Recitations.fromPhoneOrSearch<String>(true, { null }, ::never) }
    }

    @Test fun `online, the search as before`() {
        assertEquals("found", Recitations.fromPhoneOrSearch(false, { "here" }, { "found" }))
    }
}
