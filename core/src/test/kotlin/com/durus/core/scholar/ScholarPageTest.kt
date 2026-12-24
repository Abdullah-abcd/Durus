package com.durus.core.scholar

import com.durus.core.util.Outcome
import com.durus.core.util.orNull
import org.junit.Assert.*
import org.junit.Test

/** The files in `resources/scholars` are real ones of BatchShuyukh `scholars/app`, copied on 24/12/2026. */
class ScholarPageTest {
    private fun file(name: String) = javaClass.getResource("/scholars/$name.json")!!.readText()
    private val proof = ScholarProof("p1", "eloge", "نص", "texte", "auteur", source = "livre", url = "https://shamela.ws/book/1/2", date = "")
    private fun page(points: List<ScholarPoint>, proofs: List<ScholarProof> = listOf(proof), bio: ScholarBio? = null) =
        ScholarFiles.page(ScholarData("S1", points = points, proofs = proofs, bio = bio))

    @Test fun realFilesAreShownWhole() {
        mapOf("S005" to listOf(4, 8, 9), "S034" to listOf(4, 7, 12)).forEach { (id, sizes) ->
            val p = ScholarFiles.page(file(id), id).orNull()!!
            assertEquals(id, emptyList<String>(), p.refused)
            assertEquals(id, sizes, listOf(p.points.size, p.sources.size, p.bio.size))
            assertTrue(p.points.all { it.by.isNotBlank() && it.proofs[0].quoteAr.isNotBlank() })
        }
        val p = ScholarFiles.page(file("S034"), "S034").orNull()!!
        assertNull("alive: nothing in the place of a date", p.death)
        assertNull("an empty date is no date", p.points[1].proofs[0].date)
    }

    @Test fun realIndex() {
        val index = ScholarFiles.index(file("index")).orNull()!!
        assertEquals(220, index.size)
        assertEquals(4, index.first { it.id == "S005" }.points)
        assertTrue(index.any { it.points == 0 && it.level == null })
    }

    @Test fun aPointWithoutAnExistingProofIsRefused() {
        val points = listOf(ScholarPoint("bon", listOf("p9", "p1")), ScholarPoint("mauvais", listOf("p9")), ScholarPoint("vide"), ScholarPoint(" ", listOf("p1")))
        val p = page(points)
        assertEquals(listOf("bon"), p.points.map { it.text })
        assertEquals(listOf("p1"), p.points[0].proofs.map { it.n })
        assertEquals(5, p.refused.size)
    }

    @Test fun aProofThatCannotBeCheckedIsNotAProof() {
        val point = listOf(ScholarPoint("point", listOf("p1")))
        listOf(
            proof.copy(quoteAr = " "), proof.copy(by = null), proof.copy(url = null), proof.copy(url = "javascript:alert(1)"),
            proof.copy(url = "file:///etc/x"), proof.copy(url = "https://"), proof.copy(url = "https://a b"),
        ).forEach { bad ->
            val p = page(point, listOf(bad))
            assertTrue("$bad", p.points.isEmpty() && p.sources.isEmpty() && p.refused.size == 3)
        }
        assertTrue("two proofs with one number", page(point, listOf(proof, proof.copy(by = "autre"))).points.isEmpty())
    }

    @Test fun nothingReceived() {
        val p = ScholarFiles.page("""{"id":"S7","new_field":1}""", "S7").orNull()!!
        assertTrue(p.points.isEmpty() && p.sources.isEmpty() && p.bio.isEmpty() && p.refused.isEmpty())
        assertTrue(page(emptyList()).sources.isEmpty())
        val bio = ScholarBio(listOf(BioLine("sans source"), BioLine("avec", listOf(ScholarSource("https://a.org/1")))))
        assertEquals(listOf("avec"), page(emptyList(), bio = bio).bio.map { it.text })
    }

    @Test fun badFiles() {
        assertEquals("scholar", (ScholarFiles.page("{", "S1") as Outcome.Fail).cause.kind)
        assertEquals("scholar_id", (ScholarFiles.page("""{"id":"S2"}""", "S1") as Outcome.Fail).cause.kind)
        assertEquals("scholar", (ScholarFiles.index("{}") as Outcome.Fail).cause.kind)
        assertEquals(listOf("S1"), ScholarFiles.index("""[{"id":"S1"},{"id":"S2"},{"id":"S2"},{"id":"../x"}]""").orNull()!!.map { it.id })
    }
}
