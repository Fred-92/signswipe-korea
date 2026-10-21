package com.signswipe.korea.adapters.storage

import androidx.room.withTransaction
import com.signswipe.korea.application.ClockPort
import com.signswipe.korea.application.StudyStorePort
import com.signswipe.korea.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomStudyStore @Inject constructor(
    private val database: SignSwipeDatabase,
    private val clock: ClockPort,
) : StudyStorePort {
    private val dao get() = database.studyDao()

    override suspend fun saveSession(session: StudySession) = dao.upsertSession(session.toEntity(null))
    override suspend fun session(id: String): StudySession? = dao.session(id)?.toDomain()
    override suspend fun activeSession(): StudySession? = dao.activeSession()?.toDomain()

    override suspend fun commitAnswer(session: StudySession, reviewCard: CardId?, reviewActive: Boolean?) = database.withTransaction {
        val previousReview = if (reviewCard != null && reviewActive != null) dao.reviewEntry(reviewCard.value) else null
        dao.upsertSession(session.toEntity(previousReview, reviewTouched = reviewActive != null))
        if (reviewCard != null && reviewActive == true) {
            val previousSchedule = previousReview?.toSchedule()
            val schedule = ReviewScheduler().next(previousSchedule, session.attempts.last().kind, clock.today())
            dao.upsertReview(
                ReviewEntity(
                    cardId = reviewCard.value,
                    active = true,
                    addedAtEpochMillis = previousReview?.addedAtEpochMillis ?: clock.now().toEpochMilli(),
                    dueDate = schedule.dueDate.toString(),
                    intervalDays = schedule.intervalDays,
                    repetitions = schedule.repetitions,
                    lapses = schedule.lapses,
                ),
            )
        }
        if (reviewCard != null && reviewActive == false) dao.deactivateReview(reviewCard.value)
        val today = clock.today().toString()
        val current = dao.progress(today) ?: ProgressEntity(today, 0, 0, 0, 0)
        val answer = session.attempts.last()
        dao.upsertProgress(
            current.copy(
                answered = current.answered + 1,
                known = current.known + if (answer.kind == AnswerKind.KNOWN) 1 else 0,
                review = current.review + if (answer.kind == AnswerKind.REVIEW) 1 else 0,
                completedSessions = current.completedSessions + if (session.isComplete) 1 else 0,
            ),
        )
    }

    override suspend fun commitUndo(session: StudySession) = database.withTransaction {
        val stored = checkNotNull(dao.session(session.id))
        val removedAttempt = stored.toDomain().attempts.last()
        if (stored.previousReviewActive != null) {
            if (stored.previousReviewActive == true && stored.previousReviewDueDate != null) {
                dao.upsertReview(stored.previousReviewEntity(removedAttempt.cardId))
            } else {
                dao.deactivateReview(removedAttempt.cardId.value)
            }
        }
        dao.upsertSession(session.toEntity(null))
        val today = clock.today().toString()
        val current = dao.progress(today) ?: ProgressEntity(today, 0, 0, 0, 0)
        dao.upsertProgress(
            current.copy(
                answered = (current.answered - 1).coerceAtLeast(0),
                known = (current.known - if (removedAttempt.kind == AnswerKind.KNOWN) 1 else 0).coerceAtLeast(0),
                review = (current.review - if (removedAttempt.kind == AnswerKind.REVIEW) 1 else 0).coerceAtLeast(0),
                completedSessions = (current.completedSessions - if (stored.stage == SessionStage.COMPLETE.name) 1 else 0).coerceAtLeast(0),
            ),
        )
    }

    override fun observeReviewIds(): Flow<Set<CardId>> = dao.observeReview()
        .map { rows -> rows.map { CardId(it.cardId) }.toSet() }
    override fun observeDueReviewIds(): Flow<Set<CardId>> = dao.observeDueReview(clock.today().toString())
        .map { rows -> rows.map { CardId(it.cardId) }.toSet() }
    override suspend fun reviewIds(): Set<CardId> = dao.review().map { CardId(it.cardId) }.toSet()
    override suspend fun dueReviewIds(): Set<CardId> = dao.dueReview(clock.today().toString()).map { CardId(it.cardId) }.toSet()
    override suspend fun addReview(cardId: CardId) = dao.upsertReview(
        ReviewEntity(cardId.value, true, clock.now().toEpochMilli(), clock.today().toString()),
    )
    override suspend fun removeReview(cardId: CardId) = dao.deactivateReview(cardId.value)

    override fun observeProgress(): Flow<ProgressSummary> = combine(
        dao.observeProgress(),
        dao.observeReview(),
    ) { rows, review ->
        val learned = rows.sumOf { it.answered }
        val activeDates = rows.filter { it.answered > 0 }.map { LocalDate.parse(it.localDate) }.toSet()
        var streak = 0
        var day = clock.today()
        while (day in activeDates) { streak++; day = day.minusDays(1) }
        val weekly = (6 downTo 0).map { offset -> rows.firstOrNull { it.localDate == clock.today().minusDays(offset.toLong()).toString() }?.answered ?: 0 }
        ProgressSummary(learned, review.count { it.active }, streak, weekly)
    }

    override suspend fun reset() = database.withTransaction {
        dao.deleteSessions(); dao.deleteReview(); dao.deleteProgress()
    }
}

private fun StudySession.toEntity(previousReview: ReviewEntity?, reviewTouched: Boolean = false) = SessionEntity(
    id = id,
    deckId = deckId.value,
    orderedCardIds = orderedCards.joinToString("|") { it.value },
    currentIndex = currentIndex,
    stage = stage.name,
    attempts = attempts.joinToString("|") { "${it.cardId.value},${it.kind.name},${it.answeredAt.toEpochMilli()}" },
    undoIndex = undoSnapshot?.currentIndex,
    undoStage = undoSnapshot?.stage?.name,
    undoAttempts = undoSnapshot?.attempts?.joinToString("|") { "${it.cardId.value},${it.kind.name},${it.answeredAt.toEpochMilli()}" },
    previousReviewActive = if (reviewTouched) previousReview?.active ?: false else null,
    previousReviewAddedAtEpochMillis = previousReview?.addedAtEpochMillis,
    previousReviewDueDate = previousReview?.dueDate,
    previousReviewIntervalDays = previousReview?.intervalDays,
    previousReviewRepetitions = previousReview?.repetitions,
    previousReviewLapses = previousReview?.lapses,
    startedAtEpochMillis = startedAt.toEpochMilli(),
)

private fun ReviewEntity.toSchedule() = ReviewSchedule(
    dueDate = LocalDate.parse(dueDate),
    intervalDays = intervalDays,
    repetitions = repetitions,
    lapses = lapses,
)

private fun SessionEntity.previousReviewEntity(cardId: CardId) = ReviewEntity(
    cardId = cardId.value,
    active = true,
    addedAtEpochMillis = checkNotNull(previousReviewAddedAtEpochMillis),
    dueDate = checkNotNull(previousReviewDueDate),
    intervalDays = checkNotNull(previousReviewIntervalDays),
    repetitions = checkNotNull(previousReviewRepetitions),
    lapses = checkNotNull(previousReviewLapses),
)

private fun SessionEntity.toDomain() = StudySession(
    id = id,
    deckId = DeckId(deckId),
    orderedCards = orderedCardIds.split("|").filter { it.isNotBlank() }.map(::CardId),
    currentIndex = currentIndex,
    stage = SessionStage.valueOf(stage),
    attempts = attempts.parseAttempts(),
    undoSnapshot = undoIndex?.let { index -> SessionSnapshot(index, SessionStage.valueOf(checkNotNull(undoStage)), undoAttempts.orEmpty().parseAttempts()) },
    startedAt = Instant.ofEpochMilli(startedAtEpochMillis),
)

private fun String.parseAttempts(): List<Attempt> = split("|").filter { it.isNotBlank() }.map { encoded ->
    val fields = encoded.split(",")
    Attempt(CardId(fields[0]), AnswerKind.valueOf(fields[1]), Instant.ofEpochMilli(fields[2].toLong()))
}
