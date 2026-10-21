package com.signswipe.korea.application

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class FeatureFlagResolverTest {
    private val now = Instant.parse("2026-10-21T00:00:00Z")
    private val resolver = FeatureFlagResolver(
        FeatureFlag.entries.associateWith { it != FeatureFlag.REMOTE_CONTENT },
    )

    @Test
    fun `valid remote boolean overrides default`() {
        val snapshot = FeatureFlagSnapshot(mapOf("remote_content" to true), now)
        assertTrue(resolver.resolve(FeatureFlag.REMOTE_CONTENT, snapshot, now))
    }

    @Test
    fun `expired or invalid values fall back to safe defaults`() {
        val expired = FeatureFlagSnapshot(mapOf("remote_content" to true), now.minusSeconds(7 * 60 * 60))
        val invalid = FeatureFlagSnapshot(mapOf("remote_content" to "yes"), now)
        assertFalse(resolver.resolve(FeatureFlag.REMOTE_CONTENT, expired, now))
        assertFalse(resolver.resolve(FeatureFlag.REMOTE_CONTENT, invalid, now))
    }
}
