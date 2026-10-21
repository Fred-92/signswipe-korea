package com.signswipe.korea.adapters.content

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.Base64

class SignedContentVerifierTest {
    @Test
    fun `accepts authentic compatible payload and rejects tampering`() {
        val keys = KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()
        val payload = "approved-content".toByteArray()
        val digest = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it) }
        val fields = "2.0.0\n1\n$digest"
        val signature = Signature.getInstance("SHA256withECDSA").run {
            initSign(keys.private)
            update(fields.toByteArray())
            Base64.getEncoder().encodeToString(sign())
        }
        val manifest = SignedContentManifest("2.0.0", 1, digest, signature)
        val verifier = SignedContentVerifier(keys.public)

        assertTrue(verifier.verify(manifest, payload, appVersion = 1))
        assertFalse(verifier.verify(manifest, "tampered".toByteArray(), appVersion = 1))
        assertFalse(verifier.verify(manifest.copy(minimumAppVersion = 2), payload, appVersion = 1))
    }
}
