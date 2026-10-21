package com.signswipe.korea.application

import com.signswipe.korea.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class StudyServiceTest {
    @Test
    fun `start answer review and undo use only injected ports`() = runTest {
        val store = FakeStudyStore()
        val service = StudyService(FakeCatalog(), store, FixedClock(), FixedRandomizer(), NoOpEvents())
        var session = service.start(DeckId("food"), "session-1").getOrThrow()

        session = service.revealUnknown(session.id, session.currentCardId!!).getOrThrow()
        session = service.saveReview(session.id, session.currentCardId!!).getOrThrow()
        assertEquals(1, store.review.value.size)

        session = service.undo(session.id).getOrThrow()
        assertEquals(0, session.currentIndex)
        assertTrue(store.review.value.isEmpty())
    }
}

private class FakeCatalog : CardCatalogPort {
    private val ids = (1..8).map { CardId("card-$it") }
    override suspend fun cards(deckId: DeckId, locale: LocaleTag): List<SignCard> = ids.map {
        SignCard(
            id = it,
            korean = "간판",
            romanization = "ganpan",
            exampleKorean = "간판을 봐요.",
            deckIds = setOf(deckId),
            imageAsset = "${it.value}.webp",
            audioAsset = "${it.value}.mp3",
            localized = mapOf(LocaleTag("en") to LocalizedContent(LocaleTag("en"), "Sign", "Word", "Tip", "I see a sign.")),
        )
    }
    override suspend fun card(id: CardId, locale: LocaleTag): SignCard? = cards(DeckId("food"), locale).find { it.id == id }
    override suspend fun decks(locale: LocaleTag): List<Deck> = listOf(Deck(DeckId("food"), "food", ids))
}

private class FakeStudyStore : StudyStorePort {
    private val sessions = mutableMapOf<String, StudySession>()
    private var previousReview: Set<CardId> = emptySet()
    val review = MutableStateFlow<Set<CardId>>(emptySet())
    override suspend fun saveSession(session: StudySession) { sessions[session.id] = session }
    override suspend fun session(id: String): StudySession? = sessions[id]
    override suspend fun activeSession(): StudySession? = sessions.values.firstOrNull { !it.isComplete }
    override suspend fun commitAnswer(session: StudySession, reviewCard: CardId?, reviewActive: Boolean?) {
        previousReview = review.value
        sessions[session.id] = session
        if (reviewCard != null && reviewActive == true) review.value += reviewCard
        if (reviewCard != null && reviewActive == false) review.value -= reviewCard
    }
    override suspend fun commitUndo(session: StudySession) {
        sessions[session.id] = session
        review.value = previousReview
    }
    override fun observeReviewIds(): Flow<Set<CardId>> = review
    override fun observeDueReviewIds(): Flow<Set<CardId>> = review
    override suspend fun reviewIds(): Set<CardId> = review.value
    override suspend fun dueReviewIds(): Set<CardId> = review.value
    override suspend fun addReview(cardId: CardId) { review.value += cardId }
    override suspend fun removeReview(cardId: CardId) { review.value -= cardId }
    override fun observeProgress(): Flow<ProgressSummary> = MutableStateFlow(ProgressSummary())
    override suspend fun reset() { sessions.clear(); review.value = emptySet() }
}

private class FixedClock : ClockPort {
    override fun now(): Instant = Instant.EPOCH
    override fun today(): LocalDate = LocalDate.of(2026, 10, 21)
}

private class FixedRandomizer : RandomizerPort {
    override fun sessionSize(candidateCount: Int): Int = 8.coerceAtMost(candidateCount)
    override fun <T> shuffle(values: List<T>): List<T> = values
    override fun id(): String = "generated"
}

private class NoOpEvents : EventTrackerPort { override fun track(name: String, attributes: Map<String, String>) = Unit }
