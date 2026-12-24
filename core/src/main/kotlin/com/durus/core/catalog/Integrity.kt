package com.durus.core.catalog

import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.util.Base64

object Integrity {
    private const val ALGORITHM = "SHA256withRSA"

    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }

    /** Is [signature] (`manifest.sig`: base64, line breaks allowed) the one of these exact bytes, made with the key of [key]? */
    fun signed(manifest: ByteArray, signature: ByteArray, key: PublicKey): Boolean = try {
        val raw = Base64.getDecoder().decode(String(signature, Charsets.US_ASCII).filterNot { it.isWhitespace() })
        Signature.getInstance(ALGORITHM).run { initVerify(key); update(manifest); verify(raw) }
    } catch (e: IllegalArgumentException) {
        false // not base64
    } catch (e: GeneralSecurityException) {
        false // wrong length, wrong kind of key
    }
}
