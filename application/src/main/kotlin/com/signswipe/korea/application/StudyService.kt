package com.signswipe.korea.application

import com.signswipe.korea.domain.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

class StudyService(
    private val catalog: CardCatalogPort,
    private val store: StudyStorePort,
    private val clock: ClockPort,
    private val randomizer: RandomizerPort,
    private val events: EventTrackerPort,
) {
    private val locks = ConcurrentHashMap<String, Mutex>()

    suspend fun start(deckId: DeckId, sessionId: String = randomizer.id()): Result<StudySession> = runCatching {
        val cards = catalog.cards(deckId, LocaleTag("en"))
        val session = SessionFactory(randomizer).create(deckId, cards.map { it.id }, sessionId, clock.now())
        store.saveSession(session)
        events.track("session_started", mapOf("deck" to deckId.value, "size" to session.orderedCards.size.toString()))
        session
    }

    suspend fun resume(): StudySession? = store.activeSession()

    suspend fun startReview(sessionId: String = randomizer.id()): Result<StudySession> = runCatching {
        val ids = store.dueReviewIds().toList()
        require(ids.isNotEmpty()) { "Review queue is empty" }
        val session = SessionFactory(randomizer).create(DeckId("review"), ids, sessionId, clock.now())
        store.saveSession(session)
        events.track("review_session_started", mapOf("size" to session.orderedCards.size.toString()))
        session
    }

    suspend fun revealUnknown(sessionId: String, cardId: CardId): Result<StudySession> = mutate(sessionId) {
        val updated = it.revealUnknown(cardId)
        store.saveSession(updated)
        updated
    }

    suspend fun answerKnown(sessionId: String, cardId: CardId): Result<StudySession> = mutate(sessionId) {
        val updated = it.answer(cardId, AnswerKind.KNOWN, clock.now())
        store.commitAnswer(updated, cardId, reviewActive = if (it.deckId.value == "review") true else null)
        events.track("card_known")
        updated
    }

    suspend fun saveReview(sessionId: String, cardId: CardId): Result<StudySession> = mutate(sessionId) {
        val updated = it.answer(cardId, AnswerKind.REVIEW, clock.now())
        store.commitAnswer(updated, cardId, reviewActive = true)
        events.track("card_saved_review")
        updated
    }

    suspend fun undo(sessionId: String): Result<StudySession> = mutate(sessionId) {
        val updated = it.undo()
        store.commitUndo(updated)
        events.track("answer_undone")
        updated
    }

    private suspend fun mutate(
        sessionId: String,
        block: suspend (StudySession) -> StudySession,
    ): Result<StudySession> = runCatching {
        val lock = locks.getOrPut(sessionId) { Mutex() }
        lock.withLock {
            val session = checkNotNull(store.session(sessionId)) { "Session not found" }
            block(session)
        }
    }
}

class ObserveHome(
    private val catalog: CardCatalogPort,
    private val store: StudyStorePort,
) {
    suspend fun decks(locale: LocaleTag): List<Deck> = catalog.decks(locale)
    fun progress(): kotlinx.coroutines.flow.Flow<ProgressSummary> = store.observeProgress()
    fun reviewIds(): kotlinx.coroutines.flow.Flow<Set<CardId>> = store.observeReviewIds()
}

class PlayPronunciation(private val catalog: CardCatalogPort, private val player: AudioPlayerPort) {
    suspend operator fun invoke(cardId: CardId, locale: LocaleTag, slow: Boolean): Result<Unit> {
        val card = catalog.card(cardId, locale) ?: return Result.failure(IllegalArgumentException("Card not found"))
        return player.play(card.audioAsset, if (slow) 0.78f else 1f)
    }
}

class ResetLocalData(private val store: StudyStorePort, private val settings: SettingsPort) {
    suspend operator fun invoke(confirmed: Boolean): Result<Unit> = runCatching {
        require(confirmed) { "Reset requires explicit confirmation" }
        store.reset()
        settings.reset()
    }
}
