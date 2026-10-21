package com.signswipe.korea.domain

import java.time.Instant
import java.time.LocalDate

@JvmInline
value class CardId(val value: String) {
    init { require(value.isNotBlank()) }
}

@JvmInline
value class DeckId(val value: String) {
    init { require(value.isNotBlank()) }
}

@JvmInline
value class LocaleTag(val value: String) {
    init { require(value.isNotBlank()) }
}

data class LocalizedContent(
    val locale: LocaleTag,
    val meaning: String,
    val breakdown: String,
    val usageTip: String,
    val exampleTranslation: String,
    val culturalNote: String = "",
    val approved: Boolean = true,
)

data class SignCard(
    val id: CardId,
    val korean: String,
    val romanization: String,
    val exampleKorean: String,
    val deckIds: Set<DeckId>,
    val imageAsset: String,
    val audioAsset: String,
    val localized: Map<LocaleTag, LocalizedContent>,
    val active: Boolean = true,
) {
    init {
        require(korean.isNotBlank())
        require(deckIds.isNotEmpty())
        require(imageAsset.isNotBlank())
        require(audioAsset.isNotBlank())
    }

    fun content(locale: LocaleTag): LocalizedContent =
        localized[locale] ?: localized[LocaleTag("en")]
        ?: error("English fallback is missing for ${id.value}")
}

data class Deck(
    val id: DeckId,
    val titleKey: String,
    val cardIds: List<CardId>,
)

enum class SessionStage { QUESTION, ANSWER_REVEALED, COMPLETE }

enum class AnswerKind { KNOWN, REVIEW }

data class Attempt(
    val cardId: CardId,
    val kind: AnswerKind,
    val answeredAt: Instant,
)

data class SessionSnapshot(
    val currentIndex: Int,
    val stage: SessionStage,
    val attempts: List<Attempt>,
)

data class StudySession(
    val id: String,
    val deckId: DeckId,
    val orderedCards: List<CardId>,
    val currentIndex: Int = 0,
    val stage: SessionStage = SessionStage.QUESTION,
    val attempts: List<Attempt> = emptyList(),
    val undoSnapshot: SessionSnapshot? = null,
    val startedAt: Instant,
) {
    init {
        require(id.isNotBlank())
        require(orderedCards.isNotEmpty())
        require(orderedCards.distinct().size == orderedCards.size) { "Session cards must be unique" }
        require(currentIndex in 0..orderedCards.size)
        require((currentIndex == orderedCards.size) == (stage == SessionStage.COMPLETE))
    }

    val currentCardId: CardId? get() = orderedCards.getOrNull(currentIndex)
    val knownCount: Int get() = attempts.count { it.kind == AnswerKind.KNOWN }
    val reviewCount: Int get() = attempts.count { it.kind == AnswerKind.REVIEW }
    val isComplete: Boolean get() = stage == SessionStage.COMPLETE
    val canUndo: Boolean get() = undoSnapshot != null

    fun revealUnknown(cardId: CardId): StudySession {
        requireCurrent(cardId)
        check(stage == SessionStage.QUESTION) { "Answer can only be revealed from question state" }
        return copy(stage = SessionStage.ANSWER_REVEALED)
    }

    fun answer(cardId: CardId, kind: AnswerKind, at: Instant): StudySession {
        requireCurrent(cardId)
        check(stage != SessionStage.COMPLETE)
        if (kind == AnswerKind.REVIEW) {
            check(stage == SessionStage.ANSWER_REVEALED) { "Review answer requires revealed content" }
        } else {
            check(stage == SessionStage.QUESTION) { "Known answer requires question state" }
        }
        val snapshot = SessionSnapshot(currentIndex, stage, attempts)
        val nextIndex = currentIndex + 1
        return copy(
            currentIndex = nextIndex,
            stage = if (nextIndex == orderedCards.size) SessionStage.COMPLETE else SessionStage.QUESTION,
            attempts = attempts + Attempt(cardId, kind, at),
            undoSnapshot = snapshot,
        )
    }

    fun undo(): StudySession {
        val snapshot = checkNotNull(undoSnapshot) { "No answer is available to undo" }
        return copy(
            currentIndex = snapshot.currentIndex,
            stage = SessionStage.QUESTION,
            attempts = snapshot.attempts,
            undoSnapshot = null,
        )
    }

    private fun requireCurrent(cardId: CardId) {
        check(cardId == currentCardId) { "Stale card command" }
    }
}

data class ReviewSchedule(
    val dueDate: LocalDate,
    val intervalDays: Int,
    val repetitions: Int,
    val lapses: Int,
)

data class ReviewItem(
    val cardId: CardId,
    val schedule: ReviewSchedule,
    val addedAt: Instant,
)

data class ScanCandidate(
    val text: String,
    val confidence: Float,
    val boundingBox: NormalizedBox? = null,
)

data class NormalizedBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    init {
        require(left in 0f..1f && top in 0f..1f && right in 0f..1f && bottom in 0f..1f)
        require(left <= right && top <= bottom)
    }
}

data class UserSettings(
    val locale: LocaleTag = LocaleTag("en"),
    val slowPronunciation: Boolean = false,
    val haptics: Boolean = true,
    val reduceMotion: Boolean = false,
    val adaptiveQuiz: Boolean = true,
    val onboardingCompleted: Boolean = false,
)

data class ProgressSummary(
    val learned: Int = 0,
    val reviewCount: Int = 0,
    val streakDays: Int = 0,
    val weeklyActivity: List<Int> = List(7) { 0 },
)
