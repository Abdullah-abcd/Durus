package essai

import com.google.crypto.tink.InsecureSecretKeyAccess
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.PublicKeySign
import com.google.crypto.tink.PublicKeyVerify
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.TinkJsonProtoKeysetFormat
import com.google.crypto.tink.HybridDecrypt
import com.google.crypto.tink.HybridEncrypt
import com.google.crypto.tink.hybrid.HybridConfig
import com.google.crypto.tink.signature.SignatureConfig
import com.google.crypto.tink.subtle.AesGcmJce
import com.google.crypto.tink.subtle.Hkdf
import com.google.crypto.tink.subtle.Random
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Base64

fun b64(b: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(b)
fun unb64(s: String): ByteArray = Base64.getUrlDecoder().decode(s)

/** Tout ce qui se déduit du secret de la clé d'accès (PRF) : le serveur ne peut pas remonter au coffre. */
class Racine(private val secret: ByteArray) {
    init { require(secret.size >= 32) { "secret trop court" } }
    private fun deriver(usage: String, taille: Int) =
        Hkdf.computeHkdf("HMACSHA256", secret, ByteArray(0), "durus-essai-v1/$usage".toByteArray(), taille)
    val compte = b64(deriver("compte", 16))
    val jeton = b64(deriver("jeton", 32))
    private val aead = AesGcmJce(deriver("coffre", 32))
    fun fermer(clair: String, usage: String) = b64(aead.encrypt(clair.toByteArray(), "$compte/$usage".toByteArray()))
    fun ouvrir(ferme: String, usage: String) = String(aead.decrypt(unb64(ferme), "$compte/$usage".toByteArray()))
}

/** Les clés privées d'une personne : déchiffrer (HPKE) et signer (Ed25519). */
class Cles private constructor(private val dechiffre: KeysetHandle, private val signe: KeysetHandle) {
    val publiques: String
        get() = JSONObject()
            .put("c", TinkJsonProtoKeysetFormat.serializeKeysetWithoutSecret(dechiffre.publicKeysetHandle))
            .put("s", TinkJsonProtoKeysetFormat.serializeKeysetWithoutSecret(signe.publicKeysetHandle)).toString()

    fun exporter(): String = JSONObject()
        .put("d", TinkJsonProtoKeysetFormat.serializeKeyset(dechiffre, InsecureSecretKeyAccess.get()))
        .put("s", TinkJsonProtoKeysetFormat.serializeKeyset(signe, InsecureSecretKeyAccess.get())).toString()

    fun dechiffrer(c: ByteArray, contexte: ByteArray): ByteArray =
        dechiffre.getPrimitive(RegistryConfiguration.get(), HybridDecrypt::class.java).decrypt(c, contexte)

    fun signer(d: ByteArray): ByteArray = signe.getPrimitive(RegistryConfiguration.get(), PublicKeySign::class.java).sign(d)

    companion object {
        init { HybridConfig.register(); SignatureConfig.register() }

        fun nouvelles() = Cles(
            KeysetHandle.generateNew(com.google.crypto.tink.KeyTemplates.get("DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM")),
            KeysetHandle.generateNew(com.google.crypto.tink.KeyTemplates.get("ED25519")),
        )

        fun importer(s: String): Cles {
            val j = JSONObject(s)
            return Cles(
                TinkJsonProtoKeysetFormat.parseKeyset(j.getString("d"), InsecureSecretKeyAccess.get()),
                TinkJsonProtoKeysetFormat.parseKeyset(j.getString("s"), InsecureSecretKeyAccess.get()),
            )
        }

        private fun public(pub: String, k: String) = TinkJsonProtoKeysetFormat.parseKeysetWithoutSecret(JSONObject(pub).getString(k))

        fun chiffrerPour(pub: String, clair: ByteArray, contexte: ByteArray): ByteArray =
            public(pub, "c").getPrimitive(RegistryConfiguration.get(), HybridEncrypt::class.java).encrypt(clair, contexte)

        fun verifier(pub: String, signature: ByteArray, d: ByteArray) =
            public(pub, "s").getPrimitive(RegistryConfiguration.get(), PublicKeyVerify::class.java).verify(signature, d)

        /** Code court à comparer de vive voix ou par QR. */
        fun empreinte(pub: String): String = MessageDigest.getInstance("SHA-256").digest(pub.toByteArray())
            .take(10).joinToString("") { "%02x".format(it) }.chunked(4).joinToString(" ")
    }
}

/** Un message : chiffré avec une clé neuve, elle-même chiffrée pour chaque destinataire ; le tout signé. */
object Enveloppe {
    private fun aSigner(id: String, de: String, cles: JSONObject, ct: String) =
        (listOf("v1", id, de) + cles.keys().asSequence().sorted().map { "$it=${cles.getString(it)}" } + ct)
            .joinToString("\n").toByteArray()

    fun fermer(id: String, de: String, moi: Cles, pour: Map<String, String>, contenu: JSONObject): String {
        val k = Random.randBytes(32)
        val cles = JSONObject()
        for ((compte, pub) in pour) cles.put(compte, b64(Cles.chiffrerPour(pub, k, "$id/$compte".toByteArray())))
        val ct = b64(AesGcmJce(k).encrypt(contenu.toString().toByteArray(), "$id/$de".toByteArray()))
        return JSONObject().put("id", id).put("de", de).put("cles", cles).put("ct", ct)
            .put("sig", b64(moi.signer(aSigner(id, de, cles, ct)))).toString()
    }

    class Ouvert(val id: String, val de: String, val pour: Set<String>, val contenu: JSONObject)

    /** Échoue si la signature, le destinataire ou le contenu ne sont pas ceux attendus. */
    fun ouvrir(env: String, compte: String, moi: Cles, pubDe: (String) -> String): Ouvert {
        val j = JSONObject(env)
        val id = j.getString("id"); val de = j.getString("de"); val cles = j.getJSONObject("cles"); val ct = j.getString("ct")
        Cles.verifier(pubDe(de), unb64(j.getString("sig")), aSigner(id, de, cles, ct))
        val k = moi.dechiffrer(unb64(cles.getString(compte)), "$id/$compte".toByteArray())
        val clair = String(AesGcmJce(k).decrypt(unb64(ct), "$id/$de".toByteArray()))
        return Ouvert(id, de, cles.keys().asSequence().toSet(), JSONObject(clair))
    }
}
