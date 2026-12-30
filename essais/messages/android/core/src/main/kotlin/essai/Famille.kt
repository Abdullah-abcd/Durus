package essai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class Refus(val code: Int, message: String) : Exception(message)

class Membre(val compte: String, val nom: String, val pub: String, val remplacePar: String?, val garant: String?)

/** conversation : "famille" ou les deux comptes. transmisPar : historique rendu par un proche (non signé par l'auteur). */
data class Message(val id: String, val de: String, val conversation: String, val texte: String, val quand: Long, val transmisPar: String?)

/** Clés publiques déjà vues : le serveur ne peut pas les échanger en silence. */
interface Memoire {
    fun lire(cle: String): String?
    fun ecrire(cle: String, valeur: String)
}

class Famille(private val serveur: String, private val racine: Racine, private val memoire: Memoire) {
    lateinit var cles: Cles private set
    var nom = ""; private set
    var progres = JSONObject(); private set
    var membres: List<Membre> = emptyList(); private set
    val messages = java.util.concurrent.ConcurrentHashMap<String, Message>()  // lu par l'écran pendant qu'il se remplit
    var illisibles = 0; private set
    private var apres = 0L
    val compte get() = racine.compte

    private fun http(methode: String, chemin: String, corps: JSONObject? = null, connecte: Boolean = true): String {
        val c = URL(serveur + chemin).openConnection() as HttpURLConnection
        c.requestMethod = methode; c.connectTimeout = 15000; c.readTimeout = 20000
        if (connecte) c.setRequestProperty("authorization", "Bearer ${racine.compte}.${racine.jeton}")
        if (corps != null) {
            c.doOutput = true; c.setRequestProperty("content-type", "application/json")
            c.outputStream.use { it.write(corps.toString().toByteArray()) }
        }
        val code = c.responseCode
        val texte = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        if (code >= 400) throw Refus(code, runCatching { JSONObject(texte).getString("erreur") }.getOrDefault("erreur $code"))
        return texte
    }

    private fun fiche(invitation: String, nom: String, neuves: Cles) = JSONObject()
        .put("invitation", invitation).put("compte", racine.compte).put("jeton", racine.jeton).put("nom", nom)
        .put("pub", neuves.publiques).put("coffre", racine.fermer(neuves.exporter(), "cles"))

    /** Première fois. */
    fun rejoindre(invitation: String, nom: String) {
        http("POST", "/rejoindre", fiche(invitation, nom, Cles.nouvelles()), connecte = false)
        entrer()
    }

    /** Même clé d'accès, même sur un téléphone neuf : tout revient. */
    fun entrer() {
        val j = JSONObject(http("GET", "/moi"))
        nom = j.getString("nom")
        cles = Cles.importer(racine.ouvrir(j.getString("coffre"), "cles"))
        if (!j.isNull("progres")) progres = JSONObject(racine.ouvrir(j.getString("progres"), "progres"))
        apres = 0; messages.clear()
        actualiser()
    }

    fun garderProgres(p: JSONObject) {
        http("PUT", "/progres", JSONObject().put("progres", racine.fermer(p.toString(), "progres")))
        progres = p
    }

    private fun lireMembres() {
        val a = JSONArray(http("GET", "/membres"))
        membres = (0 until a.length()).map { a.getJSONObject(it) }.map {
            val compte = it.getString("compte")
            var pub = it.getString("pub")
            val connue = memoire.lire("pub/$compte")
            // Une clé qui change pour un même compte est refusée : un vrai changement crée un nouveau compte, avec garant.
            if (connue == null) memoire.ecrire("pub/$compte", pub) else pub = connue
            Membre(compte, it.getString("nom"), pub,
                if (it.isNull("remplace_par")) null else it.getString("remplace_par"),
                if (it.isNull("garant")) null else it.getString("garant"))
        }
    }

    fun membre(compte: String) = membres.firstOrNull { it.compte == compte }
    /** Le compte actuel d'une personne, après d'éventuels changements de clé. */
    fun actuel(compte: String): String = membre(compte)?.remplacePar?.let { actuel(it) } ?: compte
    fun autres() = membres.filter { it.remplacePar == null && it.compte != compte }

    fun conversation(avec: String?) = if (avec == null) "famille" else listOf(compte, actuel(avec)).sorted().joinToString("+")
    private fun conversationActuelle(c: String) = if (c == "famille") c else c.split("+").map { actuel(it) }.sorted().joinToString("+")

    /** avec = null : message à toute la famille. L'identifiant permet de renvoyer sans doublon. */
    fun envoyer(avec: String?, texte: String, id: String = UUID.randomUUID().toString()) {
        lireMembres()
        val pour = (if (avec == null) autres().map { it.compte } else listOf(actuel(avec))) + compte
        val contenu = JSONObject().put("conversation", conversation(avec)).put("texte", texte).put("quand", System.currentTimeMillis())
        val env = Enveloppe.fermer(id, compte, cles, pour.associateWith { if (it == compte) cles.publiques else membre(it)!!.pub }, contenu)
        http("POST", "/messages", JSONObject().put("id", id).put("pour", JSONArray(pour)).put("env", env))
    }

    private fun lire(env: String): Message {
        val o = Enveloppe.ouvrir(env, compte, cles) { membre(it)?.pub ?: error("auteur inconnu") }
        val c = o.contenu
        val origine = if (c.has("origine")) c.getString("origine") else null
        // Seul le garant du compte peut transmettre de l'historique au nom d'un autre.
        if (origine != null) require(membre(compte)?.garant == o.de) { "transmis par une personne non autorisée" }
        val conversation = c.getString("conversation")
        // Un message privé ne peut pas se faire passer pour une autre conversation.
        if (conversation != "famille" && origine == null) require(conversation.split("+").map { actuel(it) }.let { actuel(o.de) in it && actuel(compte) in it })
        return Message(o.id, actuel(origine ?: o.de), conversationActuelle(conversation), c.getString("texte"), c.getLong("quand"),
            if (origine != null) o.de else null)
    }

    fun actualiser(): Int {
        lireMembres()
        var neufs = 0
        while (true) {
            val a = JSONArray(http("GET", "/messages?apres=$apres"))
            if (a.length() == 0) break
            for (i in 0 until a.length()) {
                val ligne = a.getJSONObject(i)
                apres = ligne.getLong("seq")
                runCatching { lire(ligne.getString("env")) }
                    .onSuccess { if (messages.putIfAbsent(it.id, it) == null) neufs++ }  // un identifiant réutilisé ne remplace rien
                    .onFailure { illisibles++ }
            }
        }
        return neufs
    }

    fun liste(avec: String?): List<Message> {
        val c = conversation(avec)
        return messages.values.map { it.copy(conversation = conversationActuelle(it.conversation), de = actuel(it.de)) }
            .filter { it.conversation == c }.sortedBy { it.quand }
    }

    // ---- Secours : la clé d'accès est perdue, un proche se porte garant ----

    class Demande(val code: String)

    /** Sur le nouveau téléphone. Le code (à montrer en QR) contient l'empreinte : le serveur ne peut pas substituer ses clés. */
    fun demanderSecours(invitation: String, nom: String): Demande {
        val neuves = Cles.nouvelles()
        val id = JSONObject(http("POST", "/secours", fiche(invitation, nom, neuves), connecte = false)).getString("id")
        return Demande("DURUS:$id:" + Cles.empreinte(neuves.publiques).replace(" ", ""))
    }

    fun secoursAccepte(d: Demande) =
        JSONObject(http("GET", "/secours/${d.code.split(":")[1]}", connecte = false)).optString("etat") == "acceptee"

    /** Sur le téléphone du proche : vérifie le code, rechiffre les conversations partagées, puis approuve. */
    fun secourir(code: String, ancien: String): Int {
        val morceaux = code.trim().split(":")
        require(morceaux.size == 3 && morceaux[0] == "DURUS") { "Ce n'est pas un code de secours Durus" }
        val (_, id, empreinte) = morceaux
        require(id.matches(Regex("[0-9a-fA-F-]{36}"))) { "code abîmé" }
        actualiser()
        val d = JSONObject(http("GET", "/secours/$id"))
        val pub = d.getString("pub"); val nouveau = d.getString("compte")
        require(Cles.empreinte(pub).replace(" ", "") == empreinte) { "La clé reçue n'est pas celle affichée sur son téléphone. Arrête." }
        // Conversation de famille où l'ancien compte était destinataire, ou privée entre nous deux.
        val partages = messages.values.filter { m ->
            val c = conversationActuelle(m.conversation)
            if (c == "famille") true else c == conversation(ancien)
        }
        var envoyes = 0
        partages.chunked(50).forEach { paquet ->
            val a = JSONArray()
            for (m in paquet) {
                val contenu = JSONObject()
                    .put("conversation", conversationActuelle(m.conversation).split("+").joinToString("+") { if (it == actuel(ancien)) nouveau else it })
                    .put("texte", m.texte).put("quand", m.quand).put("origine", if (actuel(m.de) == actuel(ancien)) nouveau else m.de)
                a.put(JSONObject().put("id", m.id).put("env", Enveloppe.fermer(m.id, compte, cles, mapOf(nouveau to pub), contenu)))
                envoyes++
            }
            http("POST", "/secours/$id/messages", JSONObject().put("ancien", actuel(ancien)).put("messages", a))
        }
        http("POST", "/secours/$id/approuver", JSONObject().put("ancien", actuel(ancien)))
        lireMembres()
        return envoyes
    }
}
