package com.signswipe.korea.domain

import java.time.Duration
import java.time.Instant

data class SyncAttempt(
    val eventId: String,
    val deviceId: String,
    val cardId: CardId,
    val kind: AnswerKind,
    val occurredAt: Instant,
) {
    init {
        require(eventId.isNotBlank())
        require(deviceId.isNotBlank())
    }
}

data class VersionedValue<T>(
    val value: T,
    val modifiedAt: Instant,
    val deviceId: String,
) {
    init { require(deviceId.isNotBlank()) }
}

data class SyncEnvelope(
    val attempts: List<SyncAttempt> = emptyList(),
    val review: Map<CardId, VersionedValue<Boolean>> = emptyMap(),
    val settings: VersionedValue<UserSettings>? = null,
)

data class SyncMergeResult(val envelope: SyncEnvelope, val clockSkewDetected: Boolean)

/** Pure, deterministic merge policy shared by local and future remote sync adapters. */
class SyncMerger(private val maximumClockSkew: Duration = Duration.ofMinutes(5)) {
    fun merge(local: SyncEnvelope, remote: SyncEnvelope, serverNow: Instant): SyncMergeResult {
        val attempts = (local.attempts + remote.attempts)
            .groupBy { it.eventId }
            .values
            .map { duplicates ->
                duplicates.maxWith(
                    compareBy<SyncAttempt>({ it.occurredAt }, { it.deviceId }, { it.cardId.value }, { it.kind.name }),
                )
            }
            .sortedWith(compareBy(SyncAttempt::occurredAt, SyncAttempt::eventId))
        val review = (local.review.keys + remote.review.keys).associateWith { cardId ->
            latest(local.review[cardId], remote.review[cardId])
        }
        val settings = latestNullable(local.settings, remote.settings)
        val timestamps = attempts.map { it.occurredAt } + review.values.map { it.modifiedAt } + listOfNotNull(settings?.modifiedAt)
        val skew = timestamps.any { it.isAfter(serverNow.plus(maximumClockSkew)) }
        return SyncMergeResult(SyncEnvelope(attempts, review, settings), skew)
    }

    private fun <T> latest(left: VersionedValue<T>?, right: VersionedValue<T>?): VersionedValue<T> =
        checkNotNull(latestNullable(left, right))

    private fun <T> latestNullable(left: VersionedValue<T>?, right: VersionedValue<T>?): VersionedValue<T>? =
        listOfNotNull(left, right).maxWithOrNull(compareBy<VersionedValue<T>>({ it.modifiedAt }, { it.deviceId }))
}
