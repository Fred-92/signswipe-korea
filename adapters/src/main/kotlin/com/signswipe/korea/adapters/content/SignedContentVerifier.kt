package com.signswipe.korea.adapters.content

import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.util.Base64

data class SignedContentManifest(
    val version: String,
    val minimumAppVersion: Int,
    val payloadSha256: String,
    val signatureBase64: String,
)

class SignedContentVerifier(private val publicKey: PublicKey) {
    fun verify(manifest: SignedContentManifest, payload: ByteArray, appVersion: Int): Boolean {
        if (manifest.version.isBlank() || manifest.minimumAppVersion > appVersion) return false
        val digest = MessageDigest.getInstance("SHA-256").digest(payload).toHex()
        if (!MessageDigest.isEqual(digest.toByteArray(), manifest.payloadSha256.lowercase().toByteArray())) return false
        val signedFields = "${manifest.version}\n${manifest.minimumAppVersion}\n${manifest.payloadSha256.lowercase()}"
        return runCatching {
            Signature.getInstance("SHA256withECDSA").run {
                initVerify(publicKey)
                update(signedFields.toByteArray(Charsets.UTF_8))
                verify(Base64.getDecoder().decode(manifest.signatureBase64))
            }
        }.getOrDefault(false)
    }
}

private fun ByteArray.toHex(): String = joinToString("") { byte -> "%02x".format(byte) }
