package essai

import com.sun.net.httpserver.HttpServer
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL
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
    private fun tel(s: ByteArray) = Famille(serveur, Racine(s), Carnet())

    private fun menteur(mentir: (JSONArray) -> Unit, essai: (String) -> Unit) {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        s.createContext("/") { e ->
            val c = URL(serveur + e.requestURI).openConnection() as HttpURLConnection
            e.requestHeaders.getFirst("authorization")?.let { c.setRequestProperty("authorization", it) }
            var corps = c.inputStream.readBytes()
            if (e.requestURI.path == "/membres") corps = JSONArray(String(corps)).also(mentir).toString().toByteArray()
            e.sendResponseHeaders(200, corps.size.toLong()); e.responseBody.use { it.write(corps) }
        }
        s.start()
        try { essai("http://127.0.0.1:${s.address.port}") } finally { s.stop(0) }
    }

    @Test fun `changer de telephone, puis secours par un proche`() {
        assumeTrue(serveur.isNotEmpty())
        val suffixe = System.currentTimeMillis() % 100000
        val sAli = secret(); val sBilal = secret(); val sCarim = secret()
        val ali = tel(sAli); assertTrue(ali.familleVide(), "le serveur d'essai doit être neuf"); ali.rejoindre("", "Ali$suffixe")
        assertFalse(ali.familleVide())
        ali.garderProgres(JSONObject().put("cartes", 42))
        val pourBilal = ali.inviter()
        val bilal = tel(sBilal); bilal.rejoindre(pourBilal, "Bilal$suffixe")
        assertEquals(403, assertFailsWith<Refus> { tel(secret()).rejoindre(pourBilal, "Deux") }.code, "une invitation sert une fois")
        val carim = tel(sCarim); carim.rejoindre(bilal.inviter(), "Carim$suffixe")
        assertEquals(409, assertFailsWith<Refus> { tel(secret()).rejoindre(ali.inviter(), "Ali$suffixe") }.code)
        assertEquals(403, assertFailsWith<Refus> { tel(secret()).rejoindre("faux", "X") }.code)

        ali.envoyer(bilal.compte, "salam en privé")
        bilal.actualiser(); bilal.envoyer(ali.compte, "wa alaykum")
        ali.envoyer(null, "à toute la famille")
        ali.envoyer(carim.compte, "secret pour Carim")
        repeat(230) { bilal.envoyer(ali.compte, "n$it") }  // plus d'une page
        repeat(60) { ali.envoyer(null, "ب".repeat(LONGUEUR_MAX)) }  // de gros paquets à rendre
        assertFails { ali.envoyer(null, "x".repeat(LONGUEUR_MAX + 1)) }
        ali.rejoindre("", "Ali$suffixe")  // renvoi après coupure : sans effet
        ali.actualiser()  // simple ouverture : la copie part vers les proches arrivés depuis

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

        // Un appel : le signal n'arrive qu'à la personne appelée, une fois, et n'apparaît dans aucune discussion.
        neuf.actualiser(); bilal.actualiser(); carim.actualiser()
        val avant = neuf.liste(bilal.compte).size
        bilal.signaler(ali.compte, JSONObject().put("type", "offre"))
        neuf.actualiser(); carim.actualiser()
        assertEquals("offre", JSONObject(neuf.signaux.single().texte).getString("type"))
        assertEquals(bilal.compte, neuf.signaux.single().de)
        assertTrue(carim.signaux.isEmpty())
        assertEquals(avant, neuf.liste(bilal.compte).size)
        neuf.signaux.clear(); neuf.actualiser(); assertTrue(neuf.signaux.isEmpty())
        bilal.signaler(null, JSONObject().put("type", "entre"))  // appel de groupe : toute la famille est prévenue
        neuf.actualiser(); carim.actualiser()
        for (t in listOf(neuf, carim)) assertEquals("entre", JSONObject(t.signaux.single().texte).getString("type"))
        neuf.signaux.clear(); carim.signaux.clear()

        // L'ancien téléphone, resté ouvert avec 42, ne doit pas renvoyer ce vieux nombre.
        neuf.garderProgres(JSONObject().put("cartes", 57))
        tel(secret()).rejoindre(carim.inviter(), "Dina$suffixe")
        neuf.actualiser(); ali.actualiser()

        // Clé d'accès perdue : Ali demande, Bilal le voit et scanne.
        val s2 = secret(); val apres = tel(s2)
        val demande = apres.demanderSecours("Ali$suffixe")
        assertFalse(apres.secoursAccepte(demande))
        assertFails { bilal.secourir(demande.code.dropLast(4) + "0000", ali.compte) }
        assertFails { bilal.secourir(demande.code, carim.compte) }  // mauvaise personne touchée
        assertFalse(apres.secoursAccepte(demande))
        val rendus = bilal.secourir(demande.code, ali.compte)
        assertTrue(apres.secoursAccepte(demande))
        apres.entrer()
        assertEquals("Ali$suffixe", apres.nom)
        assertEquals(57, apres.progres.getInt("cartes"), "les progrès reviennent aussi avec l'aide d'un proche")
        assertEquals(232, apres.liste(bilal.compte).size, "le privé avec Bilal revient ($rendus rendus)")
        assertEquals("salam en privé", apres.liste(bilal.compte).first().texte)
        assertEquals(apres.compte, apres.liste(bilal.compte).first().de)
        assertNotNull(apres.liste(bilal.compte).first().transmisPar)
        assertTrue(apres.liste(carim.compte).isEmpty(), "Bilal ne peut pas rendre ce qu'il n'a pas")
        assertEquals(61, apres.liste(null).size)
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
        // Carim, qui n'était pas là, rend ensuite son privé.
        assertEquals(2, carim.rendre(apres.compte))
        apres.actualiser()
        assertEquals(listOf("secret pour Carim", "tu es revenu"), apres.liste(carim.compte).map { it.texte })
        // Un serveur menteur qui « remplace » Bilal par un autre compte n'est pas cru.
        val pirate = tel(secret()); pirate.rejoindre(carim.inviter(), "Pirate$suffixe")
        menteur({ a ->
            for (i in 0 until a.length()) a.getJSONObject(i).let {
                if (it.getString("compte") == bilal.compte) it.put("remplace_par", pirate.compte)
                if (it.getString("compte") == pirate.compte) it.put("garant", carim.compte).put("preuve", "AAAA")
            }
        }) { adresse ->
            val trompe = Famille(adresse, Racine(s2), Carnet()); trompe.entrer()
            assertEquals(bilal.compte, trompe.actuel(bilal.compte))
            assertNull(trompe.membre(pirate.compte))
        }
        // Et un second changement de téléphone après le secours garde l'historique rendu.
        val encore = tel(s2); encore.entrer()
        assertEquals(232, encore.liste(bilal.compte).size)
        assertEquals(0, encore.illisibles)
        assertEquals(57, encore.progres.getInt("cartes"))
        // Bilal perd aussi son accès ; une fois secouru, il peut à son tour rendre les cartes d'Ali.
        val bilal2 = tel(secret()); val d2 = bilal2.demanderSecours("Bilal$suffixe")
        carim.secourir(d2.code, bilal.compte); bilal2.entrer()
        val dernier = tel(secret()); val d3 = dernier.demanderSecours("Ali$suffixe")
        bilal2.secourir(d3.code, encore.compte); dernier.entrer()
        assertEquals(57, dernier.progres.getInt("cartes"))
    }
}
