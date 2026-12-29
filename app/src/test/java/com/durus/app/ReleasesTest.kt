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

    @Test fun `a release without APK is ignored`() {
        assertNull(Releases.newest("""{"tag_name":"v90","assets":[]}""", 87))
        assertNull(Releases.newest(release("v90", asset = "notes.txt"), 87))
    }
}
