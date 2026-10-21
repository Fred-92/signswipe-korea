package com.signswipe.korea.application

import com.signswipe.korea.domain.*
import kotlinx.coroutines.flow.Flow
import java.net.URI
import java.time.Instant
import java.time.LocalDate

interface CardCatalogPort {
    suspend fun cards(deckId: DeckId, locale: LocaleTag): List<SignCard>
    suspend fun card(id: CardId, locale: LocaleTag): SignCard?
    suspend fun decks(locale: LocaleTag): List<Deck>
}

interface StudyStorePort {
    suspend fun saveSession(session: StudySession)
    suspend fun session(id: String): StudySession?
    suspend fun activeSession(): StudySession?
    suspend fun commitAnswer(session: StudySession, reviewCard: CardId?, reviewActive: Boolean? = null)
    suspend fun commitUndo(session: StudySession)
    fun observeReviewIds(): Flow<Set<CardId>>
    fun observeDueReviewIds(): Flow<Set<CardId>>
    suspend fun reviewIds(): Set<CardId>
    suspend fun dueReviewIds(): Set<CardId>
    suspend fun addReview(cardId: CardId)
    suspend fun removeReview(cardId: CardId)
    fun observeProgress(): Flow<ProgressSummary>
    suspend fun reset()
}

interface SettingsPort {
    val settings: Flow<UserSettings>
    suspend fun update(settings: UserSettings)
    suspend fun reset()
}

interface AudioPlayerPort {
    suspend fun play(asset: String, speed: Float): Result<Unit>
    fun stop()
}

interface ClockPort {
    fun now(): Instant
    fun today(): LocalDate
}

interface RandomizerPort : Randomizer {
    fun id(): String
}

interface OcrPort {
    suspend fun recognize(uri: URI): Result<List<ScanCandidate>>
}

interface AuthPort {
    val state: Flow<AuthState>
    suspend fun signInAnonymously(): Result<Unit>
    suspend fun signOut(): Result<Unit>
    suspend fun deleteAccount(): Result<Unit>
}

data class AuthState(val userId: String? = null, val signedIn: Boolean = false)

interface SyncPort {
    val state: Flow<SyncState>
    suspend fun synchronize(): Result<Unit>
}

data class SyncState(val running: Boolean = false, val lastSuccess: Instant? = null, val pending: Int = 0)

interface ContentUpdatePort {
    suspend fun checkAndStage(): Result<ContentUpdate>
    suspend fun activate(version: String): Result<Unit>
    suspend fun rollback(): Result<Unit>
}

data class ContentUpdate(val version: String, val compatible: Boolean, val checksum: String)

interface FeatureFlagPort {
    fun enabled(flag: FeatureFlag): Boolean
}

enum class FeatureFlag { OCR, ADAPTIVE_QUIZ, SYNC, REMOTE_CONTENT }

interface EventTrackerPort {
    fun track(name: String, attributes: Map<String, String> = emptyMap())
}
