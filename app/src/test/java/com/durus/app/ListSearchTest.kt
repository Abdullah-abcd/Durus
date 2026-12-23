package com.durus.app

import com.durus.app.data.islamic.Surahs
import com.durus.app.data.search.ListFilter
import org.junit.Assert.*
import org.junit.Test

class ListSearchTest {
    private fun finds(query: String, surah: Int, within: Int = 3) {
        val found = Surahs.search(query)
        assertTrue("« $query » -> ${found.take(8)}, wanted $surah", surah in found.take(within))
    }

    @Test fun surahByNumber() {
        assertEquals(18, Surahs.search("18").first())
        assertEquals(2, Surahs.search("sourate 2").first())
        assertEquals(114, Surahs.search("114").single())
        assertTrue(Surahs.search("115").isEmpty())
    }

    @Test fun surahByName() {
        finds("kahf", 18); finds("al kahf", 18); finds("Al-Kahf", 18); finds("sourate al-kahf", 18)
        finds("baqara", 2); finds("Baqarah", 2); finds("al baqarah", 2)
        finds("nisa", 4); finds("yasin", 36); finds("ya sin", 36); finds("Yassine", 36)
        finds("fatiha", 1); finds("rahman", 55); finds("mulk", 67); finds("maryam", 19); finds("ikhlas", 112)
    }

    @Test fun surahInArabic() {
        finds("الكهف", 18); finds("سورة الكهف", 18); finds("البقرة", 2); finds("البقره", 2); finds("يس", 36); finds("مريم", 19)
    }

    @Test fun surahByItsFirstLetters() {
        assertEquals(38, Surahs.search("ص").first())
        assertEquals(50, Surahs.search("ق").first())
        assertTrue(18 in Surahs.search("k"))
        assertTrue(2 in Surahs.search("al"))
        assertTrue(Surahs.search("x").isEmpty())
    }

    @Test fun surahListAndNothing() {
        assertEquals((1..114).toList(), Surahs.search(""))
        assertEquals((1..114).toList(), Surahs.search("   "))
        assertTrue(Surahs.search("zzzzqqqq").isEmpty())
        assertTrue(Surahs.search("!!!").isEmpty())
    }

    @Test fun everySurahIsFoundByItsOwnName() {
        for (n in 1..114) {
            assertTrue("${Surahs.names[n - 1]}", n in Surahs.search(Surahs.names[n - 1].first))
            assertTrue("${Surahs.names[n - 1]}", n in Surahs.search(Surahs.names[n - 1].second))
        }
    }

    @Test fun lineOfAList() {
        val line = listOf("Explication des Trois Fondements, épisode 4", "Cheikh Ibn Uthaymin")
        assertTrue(ListFilter.matches("", line))
        assertTrue(ListFilter.matches("fondements", line))
        assertTrue(ListFilter.matches("uthaymin fondements", line))
        assertTrue(ListFilter.matches("episode 4", line))
        assertTrue(ListFilter.matches("fondemants", line)) // one letter wrong
        assertFalse(ListFilter.matches("fondements tawhid", line))
        assertTrue(ListFilter.matches("الزواج", listOf("أحكام زواج")))
    }
}
