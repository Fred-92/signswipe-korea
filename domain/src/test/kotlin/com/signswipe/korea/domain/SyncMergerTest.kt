package com.signswipe.korea.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SyncMergerTest {
    private val now = Instant.parse("2026-10-21T00:00:00Z")

    @Test
    fun `append only attempts are de-duplicated by event id`() {
        val event = SyncAttempt("event-1", "a", CardId("cafe"), AnswerKind.KNOWN, now)
        val result = SyncMerger().merge(
            SyncEnvelope(attempts = listOf(event)),
            SyncEnvelope(attempts = listOf(event, event.copy(eventId = "event-2"))),
            now,
        )
        assertEquals(listOf("event-1", "event-2"), result.envelope.attempts.map { it.eventId })
        assertFalse(result.clockSkewDetected)
    }

    @Test
    fun `last writer wins and device id breaks equal timestamp ties`() {
        val result = SyncMerger().merge(
            SyncEnvelope(review = mapOf(CardId("cafe") to VersionedValue(true, now, "device-a"))),
            SyncEnvelope(review = mapOf(CardId("cafe") to VersionedValue(false, now, "device-z"))),
            now,
        )
        assertEquals(false, result.envelope.review.getValue(CardId("cafe")).value)
    }

    @Test
    fun `future timestamps are merged deterministically and reported as clock skew`() {
        val settings = VersionedValue(UserSettings(slowPronunciation = true), now.plusSeconds(601), "device-b")
        val result = SyncMerger().merge(SyncEnvelope(), SyncEnvelope(settings = settings), now)
        assertTrue(result.clockSkewDetected)
        assertEquals(settings, result.envelope.settings)
    }
}
