package fr.durus.essai.messages

import android.app.Activity
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import essai.b64
import essai.unb64
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private fun alea(n: Int) = ByteArray(n).also { SecureRandom().nextBytes(it) }

/** La clé d'accès Google rend toujours le même secret (PRF), sur n'importe quel téléphone du même compte Google. */
class CleAcces(private val ecran: Activity) {
    private val domaine = URI(BuildConfig.SERVEUR).host
    private val sel = b64("durus-messages-essai-v1".toByteArray())
    private fun prf() = JSONObject().put("prf", JSONObject().put("eval", JSONObject().put("first", sel)))

    private fun resultat(reponse: String): ByteArray? = JSONObject(reponse).optJSONObject("clientExtensionResults")
        ?.optJSONObject("prf")?.optJSONObject("results")?.optString("first")?.takeIf { it.isNotEmpty() }?.let(::unb64)

    suspend fun creer(nom: String): ByteArray {
        if (BuildConfig.CLE_ESSAI) return fausse(true)
        val demande = JSONObject()
            .put("challenge", b64(alea(32)))
            .put("rp", JSONObject().put("id", domaine).put("name", "Messages essai"))
            .put("user", JSONObject().put("id", b64(alea(16))).put("name", nom).put("displayName", nom))
            .put("pubKeyCredParams", JSONArray().put(JSONObject().put("type", "public-key").put("alg", -7))
                .put(JSONObject().put("type", "public-key").put("alg", -257)))
            .put("authenticatorSelection", JSONObject().put("residentKey", "required").put("requireResidentKey", true)
                .put("userVerification", "required"))
            .put("extensions", prf())
        val r = CredentialManager.create(ecran).createCredential(ecran, CreatePublicKeyCredentialRequest(demande.toString()))
        return resultat((r as CreatePublicKeyCredentialResponse).registrationResponseJson) ?: retrouver()
    }

    suspend fun retrouver(): ByteArray {
        if (BuildConfig.CLE_ESSAI) return fausse(false)
        val demande = JSONObject().put("challenge", b64(alea(32))).put("rpId", domaine)
            .put("userVerification", "required").put("extensions", prf())
        val r = CredentialManager.create(ecran)
            .getCredential(ecran, GetCredentialRequest(listOf(GetPublicKeyCredentialOption(demande.toString()))))
        val c = r.credential as PublicKeyCredential
        return resultat(c.authenticationResponseJson)
            ?: error("Cette clé d'accès ne donne pas le secret nécessaire (PRF). Note ce message.")
    }

    // Téléphones virtuels seulement : le « compte Google » est un mot passé au lancement.
    private fun fausse(nouvelle: Boolean): ByteArray {
        val compte = ecran.intent.getStringExtra("compte_essai") ?: "defaut"
        val p = ecran.getSharedPreferences("fausse-cle", Context.MODE_PRIVATE)
        // Après effacement des données (téléphone neuf), on retrouve la première clé créée.
        val graine = (if (nouvelle) p.getInt(compte, 0) + 1 else maxOf(p.getInt(compte, 0), 1)).also { p.edit().putInt(compte, it).apply() }
        return java.security.MessageDigest.getInstance("SHA-256").digest("$compte/$graine".toByteArray())
    }
}

/** Sur ce téléphone, le secret est rangé sous une clé matérielle : pas de clé d'accès à chaque ouverture. */
class Tiroir(context: Context) {
    private val p = context.getSharedPreferences("tiroir", Context.MODE_PRIVATE)

    private fun cle(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey("tiroir", null) as SecretKey?)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("tiroir", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }

    /** nom = "secret" (compte ouvert) ou "neuf" (créé mais pas encore confirmé par le serveur). */
    fun ranger(secret: ByteArray, nom: String = "secret") {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, cle()) }
        p.edit().putString("$nom/iv", b64(c.iv)).putString(nom, b64(c.doFinal(secret))).apply()
    }

    // Rien de rangé : ne pas réveiller le coffre matériel pour rien à la première ouverture.
    fun lire(nom: String = "secret"): ByteArray? = if (!p.contains(nom)) null else runCatching {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, cle(), GCMParameterSpec(128, unb64(p.getString("$nom/iv", null)!!)))
        c.doFinal(unb64(p.getString(nom, null)!!))
    }.getOrNull()

    /** Code de secours en attente : il survit à la fermeture de l'appli. */
    var demande: String?
        get() = p.getString("demande", null)
        set(v) = p.edit().putString("demande", v).apply()

    fun vider() = p.edit().clear().apply()
}
