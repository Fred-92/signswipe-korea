package com.signswipe.korea.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class StudySessionTest {
    private val cards = (1..12).map { CardId("card-$it") }

    @Test
    fun `session factory selects seven or eight unique cards deterministically`() {
        val first = SessionFactory(FixedRandomizer(8)).create(DeckId("food"), cards, "s1", Instant.EPOCH)
        val second = SessionFactory(FixedRandomizer(8)).create(DeckId("food"), cards, "s2", Instant.EPOCH)

        assertEquals(8, first.orderedCards.size)
        assertEquals(first.orderedCards, second.orderedCards)
        assertEquals(first.orderedCards.size, first.orderedCards.distinct().size)
    }

    @Test
    fun `unknown reveals answer without advancing and review then advances`() {
        val session = sessionOf(cards.take(7))
        val revealed = session.revealUnknown(cards.first())
        assertEquals(SessionStage.ANSWER_REVEALED, revealed.stage)
        assertEquals(0, revealed.currentIndex)

        val answered = revealed.answer(cards.first(), AnswerKind.REVIEW, Instant.EPOCH)
        assertEquals(1, answered.currentIndex)
        assertEquals(1, answered.reviewCount)
    }

    @Test
    fun `undo restores final answer and completion atomically`() {
        var session = sessionOf(listOf(cards.first()))
        session = session.answer(cards.first(), AnswerKind.KNOWN, Instant.EPOCH)
        assertTrue(session.isComplete)

        session = session.undo()
        assertFalse(session.isComplete)
        assertEquals(0, session.currentIndex)
        assertEquals(0, session.knownCount)
    }

    @Test
    fun `undo after saving an unknown card restores its revealed answer`() {
        val card = cards.first()
        val answered = sessionOf(listOf(card)).revealUnknown(card).answer(card, AnswerKind.REVIEW, Instant.EPOCH)

        val restored = answered.undo()

        assertEquals(SessionStage.ANSWER_REVEALED, restored.stage)
        assertEquals(card, restored.currentCardId)
    }

    @Test(expected = IllegalStateException::class)
    fun `review answer requires revealed state`() {
        sessionOf(cards.take(7)).answer(cards.first(), AnswerKind.REVIEW, Instant.EPOCH)
    }

    @Test
    fun `scheduler is deterministic for known and lapse answers`() {
        val scheduler = ReviewScheduler()
        val today = LocalDate.of(2026, 10, 21)
        val first = scheduler.next(null, AnswerKind.REVIEW, today)
        val second = scheduler.next(first, AnswerKind.KNOWN, today.plusDays(1))

        assertEquals(today.plusDays(1), first.dueDate)
        assertEquals(today.plusDays(4), second.dueDate)
    }

    private fun sessionOf(ids: List<CardId>) = StudySession(
        id = "session",
        deckId = DeckId("food"),
        orderedCards = ids,
        startedAt = Instant.EPOCH,
    )
}

private class FixedRandomizer(private val size: Int) : Randomizer {
    override fun sessionSize(candidateCount: Int): Int = size.coerceAtMost(candidateCount)
    override fun <T> shuffle(values: List<T>): List<T> = values.reversed()
}
