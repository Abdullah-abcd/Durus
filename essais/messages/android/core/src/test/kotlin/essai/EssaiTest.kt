package essai

import org.json.JSONObject
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.security.SecureRandom
import kotlin.test.*

class Carnet : Memoire {
    val m = HashMap<String, String>()
    override fun lire(cle: String) = m[cle]
    override fun ecrire(cle: String, valeur: String) { m[cle] = valeur }
}

fun secret() = ByteArray(32).also { SecureRandom().nextBytes(it) }

class CoffreTest {
    @Test fun `le coffre ne s'ouvre qu'avec le meme secret`() {
        val s = secret()
        val ferme = Racine(s).fermer("clés", "cles")
        assertEquals("clés", Racine(s).ouvrir(ferme, "cles"))
        assertFails { Racine(secret()).ouvrir(ferme, "cles") }
        assertFails { Racine(s).ouvrir(ferme, "progres") }
    }

    @Test fun `un message ne s'ouvre ni par un tiers, ni modifie, ni sous un autre nom`() {
        val a = Cles.nouvelles(); val b = Cles.nouvelles(); val intrus = Cles.nouvelles()
        val env = Enveloppe.fermer("m1", "a", a, mapOf("b" to b.publiques), JSONObject().put("texte", "salam"))
        assertFalse(env.contains("salam"))
        assertEquals("salam", Enveloppe.ouvrir(env, "b", b) { a.publiques }.contenu.getString("texte"))
        assertFails { Enveloppe.ouvrir(env, "b", intrus) { a.publiques } }
        assertFails { Enveloppe.ouvrir(env, "b", b) { intrus.publiques } }
        assertFails { Enveloppe.ouvrir(JSONObject(env).put("de", "c").toString(), "b", b) { a.publiques } }
    }
}

/** Contre le serveur local : SERVEUR=http://127.0.0.1:8797 */
class BoutEnBoutTest {
    private val serveur = System.getenv("SERVEUR") ?: ""
    private val invitation = "essai-local"
    private fun tel(s: ByteArray) = Famille(serveur, Racine(s), Carnet())

    @Test fun `changer de telephone, puis secours par un proche`() {
        assumeTrue(serveur.isNotEmpty())
        val suffixe = System.currentTimeMillis() % 100000
        val sAli = secret(); val sBilal = secret(); val sCarim = secret()
        val ali = tel(sAli); ali.rejoindre(invitation, "Ali$suffixe")
        val bilal = tel(sBilal); bilal.rejoindre(invitation, "Bilal$suffixe")
        val carim = tel(sCarim); carim.rejoindre(invitation, "Carim$suffixe")
        assertEquals(409, assertFailsWith<Refus> { tel(secret()).rejoindre(invitation, "Ali$suffixe") }.code)
        assertEquals(403, assertFailsWith<Refus> { tel(secret()).rejoindre("faux", "X") }.code)

        ali.envoyer(bilal.compte, "salam en privé")
        bilal.actualiser(); bilal.envoyer(ali.compte, "wa alaykum")
        ali.envoyer(null, "à toute la famille")
        ali.envoyer(carim.compte, "secret pour Carim")
        repeat(230) { bilal.envoyer(ali.compte, "n$it") }  // plus d'une page
        ali.garderProgres(JSONObject().put("cartes", 42))

        // Changement de téléphone : appli vide, même clé d'accès.
        val neuf = tel(sAli); neuf.entrer()
        assertEquals("Ali$suffixe", neuf.nom)
        assertEquals(42, neuf.progres.getInt("cartes"))
        assertEquals(232, neuf.liste(bilal.compte).size)
        assertEquals("secret pour Carim", neuf.liste(carim.compte).single().texte)
        assertEquals(0, neuf.illisibles)
        carim.actualiser()
        assertTrue(carim.liste(bilal.compte).isEmpty(), "Carim ne voit pas le privé Ali-Bilal")
        assertEquals(listOf("secret pour Carim"), carim.liste(ali.compte).map { it.texte })

        // Clé d'accès perdue : Ali demande, Bilal le voit et scanne.
        val s2 = secret(); val apres = tel(s2)
        val demande = apres.demanderSecours(invitation, "Ali$suffixe")
        assertFalse(apres.secoursAccepte(demande))
        assertFails { bilal.secourir(demande.code.dropLast(4) + "0000", ali.compte) }
        assertFalse(apres.secoursAccepte(demande))
        val rendus = bilal.secourir(demande.code, ali.compte)
        assertTrue(apres.secoursAccepte(demande))
        apres.entrer()
        assertEquals("Ali$suffixe", apres.nom)
        assertEquals(232, apres.liste(bilal.compte).size, "le privé avec Bilal revient ($rendus rendus)")
        assertEquals("salam en privé", apres.liste(bilal.compte).first().texte)
        assertEquals(apres.compte, apres.liste(bilal.compte).first().de)
        assertNotNull(apres.liste(bilal.compte).first().transmisPar)
        assertTrue(apres.liste(carim.compte).isEmpty(), "Bilal ne peut pas rendre ce qu'il n'a pas")
        assertEquals("à toute la famille", apres.liste(null).single().texte)
        // L'ancien compte est fermé.
        assertEquals(401, assertFailsWith<Refus> { tel(sAli).entrer() }.code)
        // La suite marche, et Carim voit qui s'est porté garant.
        carim.actualiser()
        assertEquals(bilal.compte, carim.membre(carim.actuel(ali.compte))!!.garant)
        carim.envoyer(apres.compte, "tu es revenu")
        apres.actualiser()
        assertEquals("tu es revenu", apres.liste(carim.compte).single().texte)
        carim.actualiser()
        assertEquals(listOf("secret pour Carim", "tu es revenu"), carim.liste(apres.compte).map { it.texte })
        // Et un second changement de téléphone après le secours garde l'historique rendu.
        val encore = tel(s2); encore.entrer()
        assertEquals(232, encore.liste(bilal.compte).size)
        assertEquals(0, encore.illisibles)
    }
}
