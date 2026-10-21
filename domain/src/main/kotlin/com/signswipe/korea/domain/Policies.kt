package com.signswipe.korea.domain

import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

interface Randomizer {
    fun sessionSize(candidateCount: Int): Int
    fun <T> shuffle(values: List<T>): List<T>
}

class SessionFactory(private val randomizer: Randomizer) {
    fun create(
        deckId: DeckId,
        candidates: List<CardId>,
        sessionId: String,
        now: Instant,
    ): StudySession {
        val unique = candidates.distinct()
        require(unique.isNotEmpty()) { "A session needs at least one card" }
        val target = when {
            unique.size < MIN_FULL_SESSION -> unique.size
            else -> randomizer.sessionSize(unique.size).coerceIn(MIN_FULL_SESSION, MAX_SESSION)
        }
        return StudySession(
            id = sessionId,
            deckId = deckId,
            orderedCards = randomizer.shuffle(unique).take(target),
            startedAt = now,
        )
    }

    companion object {
        const val MIN_FULL_SESSION = 7
        const val MAX_SESSION = 8
    }
}

class ReviewScheduler {
    fun next(previous: ReviewSchedule?, answer: AnswerKind, today: LocalDate): ReviewSchedule {
        if (answer == AnswerKind.REVIEW) {
            return ReviewSchedule(today.plusDays(1), 1, 0, (previous?.lapses ?: 0) + 1)
        }
        val repetitions = (previous?.repetitions ?: 0) + 1
        val interval = when {
            previous == null -> 1
            repetitions <= 2 -> 3
            else -> ((previous?.intervalDays ?: 3) * 2.2).roundToInt().coerceAtLeast(3)
        }
        return ReviewSchedule(today.plusDays(interval.toLong()), interval, repetitions, previous?.lapses ?: 0)
    }
}

enum class QuizMode { PHOTO_TO_MEANING, MEANING_TO_SIGN, AUDIO_TO_CHOICE }

data class PerformanceSample(val correct: Boolean, val responseMillis: Long, val repetitions: Int)

class AdaptiveQuizPolicy {
    fun score(samples: List<PerformanceSample>): Int {
        if (samples.isEmpty()) return 50
        val accuracy = samples.count { it.correct }.toDouble() / samples.size
        val speedPenalty = samples.map { (it.responseMillis / 1_000.0).coerceAtMost(10.0) }.average() * 2
        return (100 - accuracy * 60 + speedPenalty + samples.map { it.repetitions }.average())
            .roundToInt().coerceIn(0, 100)
    }

    fun mode(score: Int, available: Set<QuizMode>): QuizMode = when {
        score >= 70 && QuizMode.PHOTO_TO_MEANING in available -> QuizMode.PHOTO_TO_MEANING
        score >= 45 && QuizMode.MEANING_TO_SIGN in available -> QuizMode.MEANING_TO_SIGN
        QuizMode.AUDIO_TO_CHOICE in available -> QuizMode.AUDIO_TO_CHOICE
        else -> available.firstOrNull() ?: QuizMode.PHOTO_TO_MEANING
    }
}
