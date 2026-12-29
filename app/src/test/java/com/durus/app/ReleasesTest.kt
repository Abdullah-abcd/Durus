package com.durus.app

import com.durus.app.update.Releases
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleasesTest {
    private fun release(tag: String, more: String = "", asset: String = "durus.apk") =
        """{"tag_name":"$tag"$more,"assets":[{"name":"$asset.sha256","browser_download_url":"u/no"},
           {"name":"$asset","size":12,"browser_download_url":"u/$tag"}]}"""

    @Test fun `family - one release`() {
        val u = Releases.newest(release("v90"), 87)!!
        assertEquals(90, u.versionCode); assertEquals("1.0.90", u.versionName)
        assertEquals("u/v90", u.apkUrl); assertEquals(12L, u.size)
        assertNull(Releases.newest(release("v87"), 87)) // the same one
        assertNull(Releases.newest(release("v80"), 87)) // never backwards
    }

    @Test fun `trial - the newest of the list, prerelease or not, never a draft`() {
        val list = "[${release("v1003", ""","draft":true""")},${release("v90")},${release("v1002", ""","prerelease":true""")},${release("essai")}]"
        assertEquals(1002, Releases.newest(list, 87)!!.versionCode)
        assertNull(Releases.newest(list, 1002))
        assertNull(Releases.newest("[]", 87))
    }

    @Test fun `what is new - in the language of the phone, else English, never the rest of the text`() {
        val notes = "Version d'essai.\r\n\r\n[fr]\r\n- Le Coran\r\n- Plus simple\r\n\r\n[en]\r\n- The Quran\r\n\r\n[ar]"
        assertEquals(listOf("Le Coran", "Plus simple"), Releases.news(notes, "fr"))
        assertEquals(listOf("The Quran"), Releases.news(notes, "ar"))
        assertEquals(emptyList<String>(), Releases.news("Automatic build. - nothing", "fr"))
        assertEquals("[fr]\n- a", Releases.newest(release("v90", ","+"\"body\":\"[fr]\\n- a\""), 87)!!.notes)
    }

    @Test fun `a release without APK is ignored`() {
        assertNull(Releases.newest("""{"tag_name":"v90","assets":[]}""", 87))
        assertNull(Releases.newest(release("v90", asset = "notes.txt"), 87))
    }
}
