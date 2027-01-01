package essai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class Refus(val code: Int, message: String) : Exception(message)

class Membre(val compte: String, val nom: String, val pub: String, val remplacePar: String?, val garant: String?, val preuve: String? = null)

const val LONGUEUR_MAX = 4000
private const val PROGRES = "progres:"
private const val APPEL = "appel:"
private fun lien(ancien: String, nouveau: String, pub: String) = "remplace\n$ancien\n$nouveau\n$pub".toByteArray()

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
    /** Sonneries, réponses et raccrochages reçus à l'instant, à traiter par l'écran. */
    val signaux = java.util.concurrent.ConcurrentLinkedQueue<Message>()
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

    /** Première fois : avec l'invitation d'un proche (vide pour la toute première personne). */
    fun rejoindre(invitation: String, nom: String) {
        http("POST", "/rejoindre", fiche(invitation, nom, Cles.nouvelles()), connecte = false)
        entrer()
    }

    fun familleVide() = JSONObject(http("GET", "/etat", connecte = false)).getBoolean("vide")
    fun inviter(): String = JSONObject(http("POST", "/inviter", JSONObject())).getString("jeton")

    /** Même clé d'accès, même sur un téléphone neuf : tout revient. */
    fun entrer() {
        val j = JSONObject(http("GET", "/moi"))
        nom = j.getString("nom")
        cles = Cles.importer(racine.ouvrir(j.getString("coffre"), "cles"))
        if (!j.isNull("progres")) progres = JSONObject(racine.ouvrir(j.getString("progres"), "progres"))
        apres = 0; messages.clear()
        actualiser()
        // Après un secours, le coffre est neuf : les progrès reviennent de la copie rendue par le proche.
        if (j.isNull("progres")) dernierProgres(compte)?.let { garderProgres(JSONObject(it.texte)) }
    }

    private fun dernierProgres(de: String) =
        messages.values.filter { conversationActuelle(it.conversation) == PROGRES + de }.maxByOrNull { it.quand }

    fun garderProgres(p: JSONObject) {
        http("PUT", "/progres", JSONObject().put("progres", racine.fermer(p.toString(), "progres")))
        progres = p
        lireMembres()
        partagerProgres()
    }

    /** Une copie chiffrée pour la famille, jamais affichée : c'est elle qu'un proche pourra rendre.
     *  Repart dès que les progrès ou la famille changent (nouveau membre, progrès d'une ancienne version). */
    private fun partagerProgres() {
        if (progres.length() == 0 || autres().isEmpty()) return
        val pour = autres().map { it.compte }.sorted() + compte
        val etat = "$progres|$pour"
        if (memoire.lire("progres/$compte") == etat) return
        // Un ancien téléphone resté ouvert ne doit pas renvoyer un vieux nombre : le serveur fait foi.
        val j = JSONObject(http("GET", "/moi"))
        if (!j.isNull("progres")) JSONObject(racine.ouvrir(j.getString("progres"), "progres")).let {
            if (it.toString() != progres.toString()) { progres = it; return partagerProgres() }
        }
        poster(pour, PROGRES + compte, progres.toString(), UUID.randomUUID().toString())
        memoire.ecrire("progres/$compte", etat)
    }

    private fun lireMembres() {
        val a = JSONArray(http("GET", "/membres"))
        val lus = (0 until a.length()).map { a.getJSONObject(it) }.map {
            fun champ(c: String) = if (it.isNull(c)) null else it.getString(c)
            val compte = it.getString("compte")
            var pub = it.getString("pub")
            val connue = memoire.lire("pub/$compte")
            // Une clé qui change pour un même compte est refusée : un vrai changement crée un nouveau compte, signé par un proche.
            if (connue == null) memoire.ecrire("pub/$compte", pub) else pub = connue
            Membre(compte, it.getString("nom"), pub, champ("remplace_par"), champ("garant"), champ("preuve"))
        }.associateBy { it.compte }
        // Le serveur ne peut pas décréter un remplacement : il faut la signature du garant.
        fun prouve(ancien: Membre, nouveau: Membre): Boolean {
            val garant = lus[nouveau.garant] ?: return false
            if (garant.compte == ancien.compte || garant.compte == nouveau.compte) return false
            return runCatching { Cles.verifier(garant.pub, unb64(nouveau.preuve!!), lien(ancien.compte, nouveau.compte, nouveau.pub)) }.isSuccess
        }
        val remplaces = lus.values.mapNotNull { m -> lus[m.remplacePar]?.takeIf { prouve(m, it) }?.let { m.compte to it.compte } }.toMap()
        val rejetes = lus.values.filter { it.garant != null && it.compte !in remplaces.values }.map { it.compte }.toSet()
        membres = lus.values.filter { it.compte !in rejetes }
            .map { Membre(it.compte, it.nom, it.pub, remplaces[it.compte], it.garant, it.preuve) }
    }

    fun membre(compte: String) = membres.firstOrNull { it.compte == compte }
    /** Le compte actuel d'une personne, après d'éventuels changements de clé. */
    fun actuel(compte: String): String = membre(compte)?.remplacePar?.let { actuel(it) } ?: compte
    fun autres() = membres.filter { it.remplacePar == null && it.compte != compte }

    fun conversation(avec: String?) = if (avec == null) "famille" else listOf(compte, actuel(avec)).sorted().joinToString("+")
    private fun conversationActuelle(c: String) = if (c.startsWith(APPEL)) c else if (c.startsWith(PROGRES)) PROGRES + actuel(c.removePrefix(PROGRES)) else if (c == "famille") c else c.split("+").map { actuel(it) }.sorted().joinToString("+")

    /** avec = null : message à toute la famille. L'identifiant permet de renvoyer sans doublon. */
    fun envoyer(avec: String?, texte: String, id: String = UUID.randomUUID().toString()) {
        require(texte.length <= LONGUEUR_MAX) { "Message trop long : coupe-le en plusieurs." }
        lireMembres()
        val pour = (if (avec == null) autres().map { it.compte } else listOf(actuel(avec))) + compte
        poster(pour, conversation(avec), texte, id)
    }

    /** Un signal d'appel : chiffré et signé comme un message, jamais affiché ni rendu par un proche. */
    fun signaler(avec: String?, contenu: JSONObject) {
        lireMembres()
        val pour = (if (avec == null) autres().map { it.compte } else listOf(actuel(avec))) + compte
        val ou = if (avec == null) "famille" else listOf(compte, actuel(avec)).sorted().joinToString("+")
        poster(pour, APPEL + ou, contenu.toString(), UUID.randomUUID().toString())
    }

    private fun poster(pour: List<String>, conversation: String, texte: String, id: String) {
        val contenu = JSONObject().put("conversation", conversation).put("texte", texte).put("quand", System.currentTimeMillis())
        val env = Enveloppe.fermer(id, compte, cles, pour.associateWith { if (it == compte) cles.publiques else membre(it)!!.pub }, contenu)
        http("POST", "/messages", JSONObject().put("id", id).put("pour", JSONArray(pour)).put("env", env))
    }

    private fun lire(env: String): Message {
        val o = Enveloppe.ouvrir(env, compte, cles) { membre(it)?.pub ?: error("auteur inconnu") }
        val c = o.contenu
        val origine = if (c.has("origine")) c.getString("origine") else null
        val conversation = c.getString("conversation")
        // Historique rendu : par le garant, ou par la personne même avec qui c'était en privé.
        if (origine != null) require(membre(compte)?.garant == o.de ||
            conversation.split("+").map { actuel(it) }.toSet() == setOf(actuel(o.de), compte) &&
            actuel(origine) in setOf(actuel(o.de), compte)) { "transmis par une personne non autorisée" }
        // Un message privé ne peut pas se faire passer pour une autre conversation.
        if (conversation.startsWith(APPEL)) require(origine == null &&
            (conversation == APPEL + "famille" ||
                conversation.removePrefix(APPEL).split("+").map { actuel(it) }.let { actuel(o.de) in it && actuel(compte) in it }))
        else if (conversation.startsWith(PROGRES)) require(actuel(conversation.removePrefix(PROGRES)) == actuel(origine ?: o.de))
        else if (conversation != "famille" && origine == null) require(conversation.split("+").map { actuel(it) }.let { actuel(o.de) in it && actuel(compte) in it })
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
                    .onSuccess {
                        if (messages.putIfAbsent(it.id, it) != null) return@onSuccess
                        neufs++
                        // Un vieil appel ne sonne pas.
                        if (it.conversation.startsWith(APPEL) && it.de != compte && System.currentTimeMillis() - it.quand < 90_000) signaux.add(it)
                    }  // un identifiant réutilisé ne remplace rien
                    .onFailure { illisibles++ }
            }
        }
        partagerProgres()
        return neufs
    }

    fun liste(avec: String?): List<Message> {
        val c = conversation(avec)
        return messages.values.map { it.copy(conversation = conversationActuelle(it.conversation), de = actuel(it.de)) }
            .filter { it.conversation == c }.sortedBy { it.quand }
    }

    // ---- Secours : la clé d'accès est perdue, un proche se porte garant ----

    class Demande(val code: String)  // le code suffit pour reprendre l'attente après fermeture

    /** Sur le nouveau téléphone. Le code (à montrer en QR) contient l'empreinte : le serveur ne peut pas substituer ses clés. */
    fun demanderSecours(nom: String): Demande {
        val neuves = Cles.nouvelles()
        val id = JSONObject(http("POST", "/secours", fiche("", nom, neuves), connecte = false)).getString("id")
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
        val cible = actuel(ancien)
        require(d.getString("nom").equals(membre(cible)?.nom, ignoreCase = true)) {
            "Ce code est au nom de « ${d.getString("nom")} », pas de « ${membre(cible)?.nom} ». Arrête."
        }
        memoire.ecrire("pub/$nouveau", pub)  // la clé vérifiée en vrai est celle qu'on gardera
        val partages = messages.values.filter { val c = conversationActuelle(it.conversation); c == "famille" || c == conversation(cible) }
        // La dernière copie de chacun, pas seulement la sienne : la personne secourue peut à son tour aider.
        val progresRendu = messages.values.map { conversationActuelle(it.conversation) }.toSet()
            .filter { it.startsWith(PROGRES) }.mapNotNull { dernierProgres(it.removePrefix(PROGRES)) }
        val envoyes = transmettre(partages + progresRendu, cible, nouveau, pub) { a ->
            http("POST", "/secours/$id/messages", JSONObject().put("ancien", cible).put("messages", a))
        }
        http("POST", "/secours/$id/approuver", JSONObject().put("ancien", cible).put("preuve", b64(cles.signer(lien(cible, nouveau, pub)))))
        lireMembres()
        return envoyes - progresRendu.size
    }

    /** Après le secours par un autre : je rends à cette personne nos messages privés. */
    fun rendre(qui: String): Int {
        actualiser()
        val nouveau = actuel(qui)
        val anciens = membres.filter { it.compte != nouveau && actuel(it.compte) == nouveau }.map { it.compte }
        require(anciens.isNotEmpty()) { "Cette personne n'a pas changé de compte." }
        val prives = messages.values.filter { conversationActuelle(it.conversation) == conversation(nouveau) }
        return anciens.sumOf { ancien ->
            transmettre(prives, ancien, nouveau, membre(nouveau)!!.pub) { a ->
                http("POST", "/rendre", JSONObject().put("ancien", ancien).put("nouveau", nouveau).put("messages", a))
            }
        }
    }

    /** Rechiffre pour la nouvelle clé, en paquets petits (le serveur refuse les gros envois). */
    private fun transmettre(quoi: List<Message>, ancien: String, nouveau: String, pub: String, envoyer: (JSONArray) -> Unit): Int {
        fun devient(c: String) = if (actuel(c) == actuel(ancien) || actuel(c) == nouveau) nouveau else actuel(c)
        var paquet = JSONArray(); var taille = 0
        for (m in quoi) {
            val contenu = JSONObject()
                .put("conversation", if (m.conversation == "famille") "famille"
                    else if (m.conversation.startsWith(PROGRES)) PROGRES + devient(m.conversation.removePrefix(PROGRES)) else m.conversation.split("+").map(::devient).sorted().joinToString("+"))
                .put("texte", m.texte).put("quand", m.quand).put("origine", devient(m.de))
            val env = Enveloppe.fermer(m.id, compte, cles, mapOf(nouveau to pub), contenu)
            if (paquet.length() >= 50 || taille + env.length > 300_000) { envoyer(paquet); paquet = JSONArray(); taille = 0 }
            paquet.put(JSONObject().put("id", m.id).put("env", env)); taille += env.length
        }
        if (paquet.length() > 0) envoyer(paquet)
        return quoi.size
    }
}
