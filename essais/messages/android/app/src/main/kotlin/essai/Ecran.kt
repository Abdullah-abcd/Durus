package fr.durus.essai.messages

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.lifecycle.lifecycleScope
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import essai.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors

private const val VERT = 0xFF1B7F5A.toInt()
// Toujours visible : savoir quelle version tourne sur chaque téléphone.
private val VERSION = "Version ${BuildConfig.VERSION_CODE}"

class Ecran : ComponentActivity() {
    private val travail = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var tiroir: Tiroir
    private var famille: Famille? = null
    private var page = "accueil"
    private var avec: String? = null
    private var demande: Famille.Demande? = null
    private var aSecourir: String? = null
    private var liste: LinearLayout? = null
    private var defilement: ScrollView? = null
    private var dessines = -1
    private val brouillons = HashMap<String, String>()
    private val envois = HashMap<String, Pair<String, String>>() // conversation -> (texte, identifiant) pour réessayer sans doublon

    private val carnet by lazy {
        val p = getSharedPreferences("cles-connues", Context.MODE_PRIVATE)
        object : Memoire {
            override fun lire(cle: String) = p.getString(cle, null)
            override fun ecrire(cle: String, valeur: String) = p.edit().putString(cle, valeur).apply()
        }
    }

    private val scanner = registerForActivityResult(ScanContract()) { r ->
        val lu = r.contents ?: return@registerForActivityResult
        if (lu.startsWith("DURUS:")) secourir(lu)
        else invitationDe(android.net.Uri.parse(lu))?.let { if (famille == null) accueil(it) else dire("Tu es déjà dans la famille.") }
            ?: dire("Ce code n'est pas un code de cette application.")
    }
    private var vus = ""

    /** Le jeton d'un lien d'invitation de notre serveur, sinon rien. */
    private fun invitationDe(u: android.net.Uri?): String? = u
        ?.takeIf { it.host == java.net.URI(BuildConfig.SERVEUR).host && it.pathSegments.size == 2 && it.pathSegments[0] == "i" }
        ?.pathSegments?.get(1)

    private val battement = object : Runnable {
        override fun run() {
            val f = famille
            val d = demande
            if (d != null && f != null) {
                faire({ if (f.secoursAccepte(d)) { f.entrer(); true } else false }, silencieux = true) {
                    if (it) { demande = null; tiroir.demande = null; discussions() }
                }
            } else if (f != null && page != "accueil") {
                faire({ f.actualiser() }, silencieux = true) {
                    if (page == "conversation") dessinerMessages() else if (page == "discussions" && signature(f) != vus) discussions()
                }
            }
            ui.postDelayed(this, 3000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tiroir = Tiroir(this)
        onBackPressedDispatcher.addCallback(this) { if (page == "accueil" || page == "discussions") finish() else discussions() }
        val secret = tiroir.lire()
        val code = tiroir.demande
        if (secret != null && code != null) {
            famille = Famille(BuildConfig.SERVEUR, Racine(secret), carnet)
            demande = Famille.Demande(code).also(::attente)
        } else if (secret == null) accueil(invitationDe(intent.data)) else {
            montrer(texte("Ouverture…"))
            val f = Famille(BuildConfig.SERVEUR, Racine(secret), carnet)
            faire({ f.entrer() }, echec = { reessayer(it) }) { famille = f; discussions() }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        val jeton = invitationDe(intent.data) ?: return
        if (tiroir.lire() == null) accueil(jeton) else dire("Tu es déjà dans la famille.")
    }

    private fun signature(f: Famille) = f.membres.joinToString { it.compte + it.remplacePar }

    override fun onStart() { super.onStart(); ui.post(battement) }
    override fun onStop() { ui.removeCallbacks(battement); super.onStop() }

    // ---- Outils ----

    private fun <T> faire(tache: () -> T, silencieux: Boolean = false, echec: (String) -> Unit = ::dire, fin: (T) -> Unit) {
        travail.execute {
            val r = runCatching(tache)
            ui.post {
                if (isDestroyed) return@post
                r.onSuccess(fin).onFailure { e ->
                    if (!silencieux) echec(if (e is java.io.IOException) "Pas de réseau, ou serveur injoignable." else if (e is Refus && e.code == 401) "Ce compte n'existe pas ici. Demande une invitation à un proche."
                    else e.message ?: "Erreur")
                }
            }
        }
    }

    private fun dire(m: String) { AlertDialog.Builder(this).setMessage(m).setPositiveButton("OK", null).show() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun fond(couleur: Int) = GradientDrawable().apply { setColor(couleur); cornerRadius = dp(14).toFloat() }

    private fun texte(t: String, taille: Float = 17f, couleur: Int = 0xFF17221D.toInt()) = TextView(this).apply {
        text = t; textSize = taille; setTextColor(couleur); setPadding(0, dp(6), 0, dp(6))
    }

    private fun bouton(t: String, principal: Boolean = true, action: () -> Unit) = Button(this).apply {
        text = t; textSize = 17f; isAllCaps = false; minHeight = dp(52)
        background = fond(if (principal) VERT else 0xFFE5F0EB.toInt())
        setTextColor(if (principal) Color.WHITE else VERT)
        stateListAnimator = null
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
    }

    private fun champ(indice: String) = EditText(this).apply { hint = indice; textSize = 18f; setSingleLine() }

    private fun colonne(vararg vues: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(12), dp(18), dp(12)); vues.forEach { addView(it) }
    }

    private fun montrer(vue: View, defilable: Boolean = true) {
        val v = if (defilable) ScrollView(this).apply { addView(vue) } else vue
        v.setBackgroundColor(0xFFFAFBF9.toInt())
        window.statusBarColor = 0xFFFAFBF9.toInt(); window.navigationBarColor = 0xFFFAFBF9.toInt()
        v.setOnApplyWindowInsetsListener { w, i ->
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val m = i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                w.setPadding(m.left, m.top, m.right, m.bottom)
            }
            i
        }
        if (android.os.Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
        setContentView(v)
        // Après setContentView : avant, la fenêtre n'a pas encore de contrôleur et l'appli plante.
        if (android.os.Build.VERSION.SDK_INT >= 30) window.insetsController?.setSystemBarsAppearance(24, 24)
    }

    // ---- Entrer ----

    private fun champPrenom() = champ("Ton prénom").apply { inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS }

    private fun rejoindre(nom: EditText, jeton: String) {
        val prenom = nom.text.toString().trim()
        if (prenom.isEmpty()) return dire("Écris ton prénom.")
        // Si la création a été coupée, on reprend la même clé d'accès au lieu d'en créer une autre.
        cle({ c -> tiroir.lire("neuf") ?: c.creer(prenom).also { tiroir.ranger(it, "neuf") } }) { f -> f.rejoindre(jeton, prenom) }
    }

    private fun accueil(invitation: String? = null) {
        page = "accueil"; demande = null; famille = null
        val vues = mutableListOf<View>(texte("Messages", 30f, VERT), texte("Essai. Écris seulement de faux messages."), texte(VERSION, 13f))
        if (invitation != null) {
            val nom = champPrenom()
            vues += listOf(texte("Tu es invité dans la famille.", 22f), nom, bouton("Rejoindre") { rejoindre(nom, invitation) },
                bouton("Retour", false) { accueil() })
            return montrer(colonne(*vues.toTypedArray()))
        }
        vues += bouton("Me connecter") { cle({ it.retrouver() }) { f -> f.entrer() } }
        val colle = champ("Colle ici le lien d'invitation")
        vues += colle
        vues += bouton("Utiliser ce lien", false) {
            // On accepte tout le message reçu : seul le lien dedans compte.
            val lien = Regex("https?://\\S+/i/[^\\s]+").find(colle.text.toString())?.value
            invitationDe(lien?.let(android.net.Uri::parse))?.let { accueil(it) } ?: dire("Colle le lien d'invitation que tu as reçu.")
        }
        vues += bouton("Scanner une invitation", false) { scanner.launch(lecteur("Code d'invitation")) }
        vues += bouton("J'ai perdu mon accès : un proche m'aide", false) { perdu() }
        val page0 = colonne(*vues.toTypedArray())
        montrer(page0)
        // Sur un serveur tout neuf seulement : la première personne crée la famille, sans invitation.
        val f = Famille(BuildConfig.SERVEUR, Racine(ByteArray(32)), carnet)
        faire({ f.familleVide() }, silencieux = true) { vide ->
            if (vide && page == "accueil") {
                val nom = champPrenom()
                page0.addView(nom); page0.addView(bouton("Créer la famille") { rejoindre(nom, "") })
            }
        }
    }

    private fun perdu() {
        val nom = champPrenom()
        AlertDialog.Builder(this).setTitle("Revenir avec l'aide d'un proche").setView(nom)
            .setPositiveButton("Continuer") { _, _ ->
                val prenom = nom.text.toString().trim()
                if (prenom.isEmpty()) return@setPositiveButton dire("Écris ton prénom, le même qu'avant.")
                lifecycleScope.launch {
                    try {
                        val secret = CleAcces(this@Ecran).creer(prenom)
                        val f = Famille(BuildConfig.SERVEUR, Racine(secret), carnet)
                        faire({ f.demanderSecours(prenom) }) {
                            tiroir.ranger(secret); tiroir.demande = it.code; famille = f; demande = it; attente(it)
                        }
                    } catch (e: Exception) { dire(e.message ?: "Erreur") }
                }
            }.setNegativeButton("Annuler", null).show()
    }

    private fun lecteur(titre: String) = ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setOrientationLocked(false)
        .setBeepEnabled(false).setPrompt(titre)

    // ---- Inviter ----

    private fun inviter() {
        val f = famille ?: return
        faire({ f.inviter() }) { jeton ->
            page = "invitation"
            val lien = "${BuildConfig.SERVEUR}/i/$jeton"
            val qr = ImageView(this).apply {
                setImageBitmap(BarcodeEncoder().encodeBitmap(lien, BarcodeFormat.QR_CODE, 700, 700))
                adjustViewBounds = true; contentDescription = "Code d'invitation"
            }
            montrer(colonne(
                texte("Inviter une personne", 24f, VERT),
                texte("À côté de toi : elle ouvre l'application et scanne ce code. Loin : envoie-lui le lien. Il sert une seule fois, pendant 7 jours."),
                qr,
                bouton("Envoyer le lien d'invitation") {
                    partager(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(android.content.Intent.EXTRA_TEXT, "Rejoins la famille : $lien"))
                },
                bouton("Copier le lien", false) { copier(lien) },
                bouton("Envoyer l'application", false) { envoyerAppli() },
                texte(lien, 12f).apply { setTextIsSelectable(true) },
                bouton("Retour", false) { discussions() },
            ))
        }
    }

    private fun copier(t: String) {
        (getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
            .setPrimaryClip(android.content.ClipData.newPlainText("Durus", t))
        Toast.makeText(this, "Copié", Toast.LENGTH_SHORT).show()
    }

    private fun partager(i: android.content.Intent) = startActivity(android.content.Intent.createChooser(i, "Envoyer avec"))

    private fun envoyerAppli() {
        faire({
            val copie = java.io.File(cacheDir, "appli/Messages-essai.apk").apply { parentFile!!.mkdirs() }
            java.io.File(applicationInfo.sourceDir).copyTo(copie, overwrite = true)
        }) { copie ->
            val adresse = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.partage", copie)
            partager(android.content.Intent(android.content.Intent.ACTION_SEND).setType("application/vnd.android.package-archive")
                .putExtra(android.content.Intent.EXTRA_STREAM, adresse).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }
    }

    private fun cle(obtenir: suspend (CleAcces) -> ByteArray, entrer: (Famille) -> Unit) {
        lifecycleScope.launch {
            try {
                val secret = obtenir(CleAcces(this@Ecran))
                val f = Famille(BuildConfig.SERVEUR, Racine(secret), carnet)
                faire({ entrer(f) }) { tiroir.vider(); tiroir.ranger(secret); famille = f; discussions() }
            } catch (e: Exception) { dire(e.message ?: "Erreur") }
        }
    }

    private fun reessayer(m: String) = montrer(colonne(
        texte(m), bouton("Réessayer") { recreate() }, bouton("Retour à l'accueil", false) { confirmerOubli { tiroir.vider(); accueil() } },
    ))

    private fun confirmerOubli(oublier: () -> Unit) {
        AlertDialog.Builder(this).setMessage("Ce téléphone va oublier le compte ou le code en cours. Continuer ?")
            .setPositiveButton("Oui, oublier") { _, _ -> oublier() }.setNegativeButton("Non", null).show()
    }

    private fun attente(d: Famille.Demande) {
        page = "accueil"
        val qr = ImageView(this).apply {
            setImageBitmap(BarcodeEncoder().encodeBitmap(d.code, BarcodeFormat.QR_CODE, 800, 800))
            adjustViewBounds = true; contentDescription = d.code
        }
        montrer(colonne(
            texte("Montre ce code à un proche", 24f, VERT),
            texte("Il doit te voir, en vrai ou en vidéo. Sur son téléphone : « Aider un proche à revenir ». Le code marche une heure."),
            qr, texte(d.code, 13f).apply { setTextIsSelectable(true) },
            bouton("Copier le code", false) { copier(d.code) },
            bouton("Annuler", false) { confirmerOubli { tiroir.vider(); famille = null; accueil() } },
        ))
    }

    // ---- Discussions ----

    private fun discussions() {
        val f = famille ?: return accueil()
        page = "discussions"; avec = null
        val vues = mutableListOf<View>(texte("Bonjour ${f.nom}", 26f, VERT), bouton("Toute la famille") { conversation(null) })
        for (m in f.autres()) {
            vues += bouton(m.nom, false) { conversation(m.compte) }
            m.garant?.let { g ->
                vues += texte("Nouveau compte de ${m.nom}, confirmé par ${if (g == f.compte) "toi" else f.membre(f.actuel(g))?.nom}.", 13f, 0xFF8A5A00.toInt())
                if (g != f.compte) vues += bouton("Rendre nos messages à ${m.nom}", false) { rendre(m) }
            }
        }
        val appris = f.progres.optInt("cartes")
        vues += texte("Mes progrès (essai) : $appris cartes apprises", 16f)
        vues += bouton("J'ai appris une carte (+1)", false) {
            faire({ f.garderProgres(JSONObject().put("cartes", appris + 1)) }) { discussions() }
        }
        vues += bouton("Inviter quelqu'un", false) { inviter() }
        vues += bouton("Aider un proche à revenir", false) { choisirProche() }
        vues += bouton("Quitter ce compte", false) { quitter() }
        vues += texte(VERSION, 13f)
        vus = signature(f)
        montrer(colonne(*vues.toTypedArray()))
    }

    private fun quitter() {
        AlertDialog.Builder(this)
            .setMessage("Ce téléphone oublie ton compte. Rien n'est effacé : tu reviens avec « Me connecter », ou avec l'aide d'un proche.")
            .setPositiveButton("Quitter") { _, _ -> tiroir.vider(); brouillons.clear(); envois.clear(); aSecourir = null; accueil() }
            .setNegativeButton("Annuler", null).show()
    }

    private fun rendre(m: Membre) {
        val f = famille ?: return
        AlertDialog.Builder(this).setMessage("Seulement si tu sais que c'est bien ${m.nom}. Ton téléphone lui rendra vos messages privés.")
            .setPositiveButton("Rendre") { _, _ -> faire({ f.rendre(m.compte) }) { dire("C'est fait : $it messages rendus.") } }
            .setNegativeButton("Annuler", null).show()
    }

    private fun choisirProche() {
        val f = famille ?: return
        faire({ f.actualiser() }) {
            val proches = f.autres()
            if (proches.isEmpty()) return@faire dire("Personne d'autre pour l'instant.")
            AlertDialog.Builder(this).setTitle("Qui veut revenir ?")
                .setItems(proches.map { it.nom }.toTypedArray()) { _, i -> confirmer(proches[i]) }.show()
        }
    }

    private fun confirmer(m: Membre) {
        val colle = champ("ou colle le code ici")
        AlertDialog.Builder(this).setTitle("Aider ${m.nom}")
            .setMessage("Seulement si tu vois ${m.nom} devant toi ou en vidéo. Un code reçu par message ne compte pas. " +
                "Ton téléphone lui rendra vos messages et ceux de la famille.")
            .setView(colle)
            .setPositiveButton("Valider le code collé") { _, _ ->
                aSecourir = m.compte
                val t = colle.text.toString()
                if (t.isBlank()) dire("Colle le code, ou touche « Scanner avec la caméra ».")
                else secourir(Regex("DURUS:[0-9a-fA-F-]{36}:[0-9a-fA-F]+").find(t)?.value ?: t)
            }
            .setNeutralButton("Scanner avec la caméra") { _, _ -> aSecourir = m.compte; scanner.launch(lecteur("Code de ${m.nom}")) }
            .setNegativeButton("Annuler", null).show()
    }

    private fun secourir(code: String) {
        val f = famille ?: return dire("Recommence : « Aider un proche à revenir ».")
        val ancien = aSecourir ?: return dire("Recommence : « Aider un proche à revenir ».")
        faire({ f.secourir(code, ancien) }) { dire("C'est fait : $it messages rendus."); discussions() }
    }

    // ---- Conversation ----

    private fun conversation(avecQui: String?) {
        val f = famille ?: return
        page = "conversation"; avec = avecQui; dessines = -1
        val cle = avecQui ?: "famille"
        val titre = if (avecQui == null) "Toute la famille" else f.membre(avecQui)?.nom ?: ""
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(12), dp(8)) }
        val s = ScrollView(this).apply { addView(l); layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        liste = l; defilement = s
        val saisie = EditText(this).apply {
            hint = "Message"; textSize = 17f; maxLines = 4; filters = arrayOf(android.text.InputFilter.LengthFilter(LONGUEUR_MAX)); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setText(brouillons[cle] ?: "")
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(e: android.text.Editable) { brouillons[cle] = e.toString() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        val envoyer = bouton("Envoyer") {}
        envoyer.layoutParams = LinearLayout.LayoutParams(-2, -2)
        envoyer.setOnClickListener {
            val t = saisie.text.toString().trim()
            if (t.isEmpty()) return@setOnClickListener
            val precedent = envois[cle]
            val id = if (precedent?.first == t) precedent.second else UUID.randomUUID().toString()
            envois[cle] = t to id
            envoyer.isEnabled = false
            faire({ f.envoyer(avecQui, t, id); f.actualiser() }, echec = { envoyer.isEnabled = true; dire("$it\nTon message est resté écrit.") }) {
                envoyer.isEnabled = true; envois.remove(cle)
                if (saisie.text.toString().trim() == t) saisie.setText("")
                if (page == "conversation" && avec == avecQui) dessinerMessages()
            }
        }
        val bas = LinearLayout(this).apply { gravity = Gravity.BOTTOM; setPadding(dp(12), dp(4), dp(12), dp(8)); addView(saisie); addView(envoyer) }
        val haut = colonne(texte("‹  $titre", 22f, VERT).apply { setOnClickListener { discussions() } })
        if (avecQui != null) f.membre(f.actuel(avecQui))?.let { m ->
            haut.addView(texte("Code de sécurité : ${Cles.empreinte(m.pub)}", 12f, 0xFF5B6B63.toInt()))
        }
        montrer(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(haut); addView(s); addView(bas) }, defilable = false)
        dessinerMessages()
    }

    private fun dessinerMessages() {
        val f = famille ?: return
        val l = liste ?: return
        val s = defilement ?: return
        val messages = f.liste(avec)
        if (messages.size == dessines) return
        val enBas = dessines < 0 || s.scrollY + s.height >= l.height - dp(80)
        dessines = messages.size
        l.removeAllViews()
        val heure = SimpleDateFormat("d MMM HH:mm", Locale.FRANCE)
        for (m in messages) {
            val moi = m.de == f.compte
            val bulle = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(8))
                background = fond(if (moi) 0xFFD7F0E3.toInt() else Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { gravity = if (moi) Gravity.END else Gravity.START; topMargin = dp(6) }
            }
            val largeur = resources.displayMetrics.widthPixels * 3 / 4
            fun ligne(t: String, taille: Float, c: Int = 0xFF17221D.toInt()) =
                bulle.addView(texte(t, taille, c).apply { setPadding(0, 0, 0, 0); maxWidth = largeur })
            if (!moi && avec == null) ligne(f.membre(m.de)?.nom ?: "?", 13f, VERT)
            ligne(m.texte, 17f)
            val transmis = m.transmisPar?.let { " · rendu par ${f.membre(f.actuel(it))?.nom}" } ?: ""
            ligne(heure.format(Date(m.quand)) + transmis, 11f, 0xFF5B6B63.toInt())
            l.addView(bulle)
        }
        if (enBas) s.post { s.fullScroll(View.FOCUS_DOWN) }
    }
}
