package com.signswipe.korea.application

import java.time.Duration
import java.time.Instant

data class FeatureFlagSnapshot(
    val values: Map<String, Any>,
    val fetchedAt: Instant,
)

class FeatureFlagResolver(
    private val safeDefaults: Map<FeatureFlag, Boolean>,
    private val timeToLive: Duration = Duration.ofHours(6),
) {
    fun resolve(flag: FeatureFlag, snapshot: FeatureFlagSnapshot?, now: Instant): Boolean {
        val fallback = safeDefaults[flag] ?: false
        if (snapshot == null || now.isAfter(snapshot.fetchedAt.plus(timeToLive))) return fallback
        return snapshot.values[flag.name.lowercase()] as? Boolean ?: fallback
    }
}
